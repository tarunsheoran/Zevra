-- Zevra foundation: profiles, events, members, tasks.
-- Every table has row level security. The app is never trusted to check access itself.

create schema if not exists private;
revoke all on schema private from public;
grant usage on schema private to authenticated;

create type public.member_role as enum ('viewer', 'editor', 'manager', 'admin', 'owner');

create table public.profiles (
  id uuid primary key references auth.users (id) on delete cascade,
  full_name text not null default '' check (char_length(full_name) <= 80),
  created_at timestamptz not null default now()
);

create table public.events (
  id uuid primary key default gen_random_uuid(),
  owner_id uuid not null default auth.uid() references auth.users (id) on delete cascade,
  name text not null check (char_length(btrim(name)) between 1 and 80),
  category text not null check (char_length(btrim(category)) between 1 and 40),
  description text not null default '' check (char_length(description) <= 2000),
  starts_at timestamptz not null,
  ends_at timestamptz not null,
  time_zone text not null check (char_length(time_zone) between 1 and 64),
  venue text not null default '' check (char_length(venue) <= 200),
  expected_guests integer not null default 0 check (expected_guests between 0 and 1000000),
  -- Money is always a whole number of the smallest unit (paise, cents), never a decimal.
  budget_minor bigint not null default 0 check (budget_minor between 0 and 100000000000000),
  currency text not null default 'INR' check (currency ~ '^[A-Z]{3}$'),
  accent text not null default 'marigold'
    check (accent in ('marigold', 'rose', 'peacock', 'leaf', 'indigo', 'plum')),
  version integer not null default 1,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  check (ends_at > starts_at)
);
create index events_owner_idx on public.events (owner_id);

create table public.event_members (
  event_id uuid not null references public.events (id) on delete cascade,
  user_id uuid not null references auth.users (id) on delete cascade,
  role public.member_role not null,
  created_at timestamptz not null default now(),
  primary key (event_id, user_id)
);
create index event_members_user_idx on public.event_members (user_id);

create table public.tasks (
  id uuid primary key default gen_random_uuid(),
  event_id uuid not null references public.events (id) on delete cascade,
  title text not null check (char_length(btrim(title)) between 1 and 140),
  due_on date,
  is_done boolean not null default false,
  completed_at timestamptz,
  created_by uuid default auth.uid() references auth.users (id) on delete set null,
  created_at timestamptz not null default now()
);
create index tasks_event_idx on public.tasks (event_id);
create index tasks_open_due_idx on public.tasks (due_on) where not is_done;

-- Role lookup. Security definer so policies on event_members do not recurse.
create function private.has_role(p_event uuid, p_min public.member_role)
returns boolean language sql stable security definer set search_path = '' as $$
  select exists (
    select 1 from public.event_members m
    where m.event_id = p_event and m.user_id = (select auth.uid()) and m.role >= p_min
  );
$$;
create function private.shares_event(p_user uuid)
returns boolean language sql stable security definer set search_path = '' as $$
  select exists (
    select 1 from public.event_members a
    join public.event_members b on b.event_id = a.event_id
    where a.user_id = (select auth.uid()) and b.user_id = p_user
  );
$$;

create function private.on_user_created() returns trigger
language plpgsql security definer set search_path = '' as $$
begin
  insert into public.profiles (id, full_name)
  values (new.id, left(coalesce(new.raw_user_meta_data ->> 'full_name', ''), 80));
  return new;
end $$;
create trigger on_auth_user_created after insert on auth.users
  for each row execute function private.on_user_created();

create function private.on_event_created() returns trigger
language plpgsql security definer set search_path = '' as $$
begin
  insert into public.event_members (event_id, user_id, role) values (new.id, new.owner_id, 'owner');
  return new;
end $$;
create trigger on_event_created after insert on public.events
  for each row execute function private.on_event_created();

create function private.touch_event() returns trigger
language plpgsql set search_path = '' as $$
begin
  new.version := old.version + 1;
  new.updated_at := now();
  return new;
end $$;
create trigger touch_event before update on public.events
  for each row execute function private.touch_event();

create function private.stamp_task() returns trigger
language plpgsql set search_path = '' as $$
begin
  if not new.is_done then new.completed_at := null;
  elsif tg_op = 'INSERT' or not old.is_done then new.completed_at := now();
  else new.completed_at := old.completed_at;
  end if;
  return new;
end $$;
create trigger stamp_task before insert or update on public.tasks
  for each row execute function private.stamp_task();

revoke all on all functions in schema private from public;
grant execute on function private.has_role(uuid, public.member_role) to authenticated;
grant execute on function private.shares_event(uuid) to authenticated;

alter table public.profiles enable row level security;
alter table public.events enable row level security;
alter table public.event_members enable row level security;
alter table public.tasks enable row level security;

create policy "see own and teammates' profiles" on public.profiles for select to authenticated
  using (id = (select auth.uid()) or private.shares_event(id));
create policy "edit own profile" on public.profiles for update to authenticated
  using (id = (select auth.uid())) with check (id = (select auth.uid()));

create policy "members see events" on public.events for select to authenticated
  using (owner_id = (select auth.uid()) or private.has_role(id, 'viewer'));
create policy "create own events" on public.events for insert to authenticated
  with check (owner_id = (select auth.uid()));
create policy "managers edit events" on public.events for update to authenticated
  using (private.has_role(id, 'manager')) with check (private.has_role(id, 'manager'));
create policy "owners delete events" on public.events for delete to authenticated
  using (private.has_role(id, 'owner'));

create policy "members see the team" on public.event_members for select to authenticated
  using (private.has_role(event_id, 'viewer'));

create policy "members see tasks" on public.tasks for select to authenticated
  using (private.has_role(event_id, 'viewer'));
create policy "editors add tasks" on public.tasks for insert to authenticated
  with check (private.has_role(event_id, 'editor') and created_by = (select auth.uid()));
create policy "editors change tasks" on public.tasks for update to authenticated
  using (private.has_role(event_id, 'editor')) with check (private.has_role(event_id, 'editor'));
create policy "editors delete tasks" on public.tasks for delete to authenticated
  using (private.has_role(event_id, 'editor'));

-- Column grants stop clients from changing owners, versions or a task's event.
revoke all on public.profiles, public.events, public.event_members, public.tasks from anon, authenticated;
grant select, update (full_name) on public.profiles to authenticated;
grant select, delete on public.events to authenticated;
grant insert (id, name, category, description, starts_at, ends_at, time_zone, venue,
              expected_guests, budget_minor, currency, accent) on public.events to authenticated;
grant update (name, category, description, starts_at, ends_at, time_zone, venue,
              expected_guests, budget_minor, currency, accent) on public.events to authenticated;
grant select on public.event_members to authenticated;
grant select, delete on public.tasks to authenticated;
grant insert (id, event_id, title, due_on, is_done) on public.tasks to authenticated;
grant update (title, due_on, is_done) on public.tasks to authenticated;

-- One row per event the caller can see, with checklist totals and the caller's role.
create view public.event_overview with (security_invoker = true) as
select e.*, m.role as my_role,
  coalesce(t.total, 0)::int as task_total, coalesce(t.done, 0)::int as task_done
from public.events e
join public.event_members m on m.event_id = e.id and m.user_id = (select auth.uid())
left join lateral (
  select count(*) as total, count(*) filter (where is_done) as done
  from public.tasks where event_id = e.id
) t on true;
revoke all on public.event_overview from anon, authenticated;
grant select on public.event_overview to authenticated;

-- Creates an event and its starter checklist together, or not at all.
-- Sending the same id twice (a retry after a dropped connection) is harmless.
create function public.create_event(p_event jsonb, p_tasks jsonb default '[]'::jsonb)
returns uuid language plpgsql security invoker set search_path = '' as $$
declare v_id uuid := (p_event ->> 'id')::uuid;
begin
  if v_id is null then raise exception 'Event id is required' using errcode = '22023'; end if;
  if jsonb_array_length(p_tasks) > 100 then
    raise exception 'Too many starter tasks' using errcode = '22023';
  end if;
  if exists (select 1 from public.events where id = v_id and owner_id = (select auth.uid())) then
    return v_id;
  end if;
  insert into public.events (id, name, category, description, starts_at, ends_at, time_zone, venue,
                             expected_guests, budget_minor, currency, accent)
  values (v_id, btrim(p_event ->> 'name'), btrim(p_event ->> 'category'),
          coalesce(p_event ->> 'description', ''),
          (p_event ->> 'starts_at')::timestamptz, (p_event ->> 'ends_at')::timestamptz,
          p_event ->> 'time_zone', coalesce(p_event ->> 'venue', ''),
          coalesce((p_event ->> 'expected_guests')::int, 0),
          coalesce((p_event ->> 'budget_minor')::bigint, 0),
          coalesce(p_event ->> 'currency', 'INR'), coalesce(p_event ->> 'accent', 'marigold'));
  insert into public.tasks (event_id, title, due_on)
  select v_id, t ->> 'title', (t ->> 'due_on')::date from jsonb_array_elements(p_tasks) t;
  return v_id;
end $$;
revoke all on function public.create_event(jsonb, jsonb) from public, anon;
grant execute on function public.create_event(jsonb, jsonb) to authenticated;
