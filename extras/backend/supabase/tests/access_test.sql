\set ON_ERROR_STOP on
\set QUIET on
create schema t;
create table t.results (n serial, name text, ok boolean);
create function t.is(p_name text, p_got text, p_want text) returns void language sql security definer as
$$ insert into t.results(name, ok) values (p_name || case when p_got is distinct from p_want then ' [got '||coalesce(p_got,'null')||', want '||coalesce(p_want,'null')||']' else '' end, p_got is not distinct from p_want) $$;
-- Runs a statement as the current user; returns rows affected, or the error code.
create function t.run(q text) returns text language plpgsql as $$
declare n int; begin execute q; get diagnostics n = row_count; return n::text;
exception when others then return sqlstate; end $$;
create function t.val(q text) returns text language plpgsql as $$
declare r text; begin execute q into r; return r; exception when others then return sqlstate; end $$;
create function t.login(u text) returns void language sql as
$$ select set_config('request.jwt.claim.sub', u, false) $$;
grant usage on schema t to anon, authenticated; grant execute on all functions in schema t to anon, authenticated;

\set asha '''00000000-0000-0000-0000-00000000000a'''
\set ravi '''00000000-0000-0000-0000-00000000000b'''
\set mallory '''00000000-0000-0000-0000-00000000000c'''
insert into auth.users(id,email,raw_user_meta_data) values
 (:asha,'asha@example.com','{"full_name":"Asha"}'),(:ravi,'ravi@example.com','{"full_name":"Ravi"}'),(:mallory,'m@example.com','{}');
select t.is('sign-up creates a profile with the name', (select full_name from public.profiles where id=:asha), 'Asha');

\o /dev/null
set role authenticated; select t.login(:asha);
\set mk 'select public.create_event(''{"id":"10000000-0000-0000-0000-000000000001","name":" Meera wedding ","category":"Wedding","starts_at":"2027-02-14T10:00:00Z","ends_at":"2027-02-14T18:00:00Z","time_zone":"Asia/Kolkata","budget_minor":150000000}'',''[{"title":"Book venue","due_on":"2027-01-01"},{"title":"Send invites"}]'')'
select t.is('owner creates event', t.val(:'mk'), '10000000-0000-0000-0000-000000000001');
select t.is('retrying the same create is harmless', t.val(:'mk'), '10000000-0000-0000-0000-000000000001');
select t.is('retry did not duplicate tasks', t.val('select count(*) from public.tasks'), '2');
select t.is('name is trimmed', t.val('select name from public.events'), 'Meera wedding');
select t.is('creator is owner', t.val('select my_role from public.event_overview'), 'owner');
select t.is('bad starter task rolls back the whole event', t.val('select public.create_event(''{"id":"10000000-0000-0000-0000-000000000002","name":"X","category":"Trip","starts_at":"2027-02-14T10:00:00Z","ends_at":"2027-02-14T18:00:00Z","time_zone":"UTC"}'',''[{"title":""}]'')'), '23514');
select t.is('no half-made event left', t.val('select count(*) from public.events'), '1');
select t.is('end before start rejected', t.run('update public.events set ends_at = starts_at - interval ''1 hour'''), '23514');
select t.is('negative budget rejected', t.run('update public.events set budget_minor=-1'), '23514');
select t.is('completing a task', t.run('update public.tasks set is_done=true where title=''Book venue'''), '1');
select t.is('completed time stamped', t.val('select completed_at is not null from public.tasks where is_done'), 'true');
select t.is('overview counts done', t.val('select task_done||''/''||task_total from public.event_overview'), '1/2');
select t.is('edit bumps version', t.run('update public.events set venue=''Jaipur'' where version=1'), '1');
select t.is('stale edit changes nothing', t.run('update public.events set venue=''Goa'' where version=1'), '0');
select t.is('owner cannot be reassigned by client', t.run('update public.events set owner_id='||quote_literal(:mallory)), '42501');
select t.is('version cannot be forged', t.run('update public.events set version=99'), '42501');

select t.login(:mallory);
select t.is('stranger sees no events', t.val('select count(*) from public.events'), '0');
select t.is('stranger sees no overview', t.val('select count(*) from public.event_overview'), '0');
select t.is('stranger sees no tasks', t.val('select count(*) from public.tasks'), '0');
select t.is('stranger sees no members', t.val('select count(*) from public.event_members'), '0');
select t.is('stranger sees only own profile', t.val('select count(*) from public.profiles'), '1');
select t.is('stranger cannot edit event', t.run('update public.events set name=''hacked'''), '0');
select t.is('stranger cannot delete event', t.run('delete from public.events'), '0');
select t.is('stranger cannot add task', t.run('insert into public.tasks(event_id,title) values (''10000000-0000-0000-0000-000000000001'',''x'')'), '42501');
select t.is('stranger cannot add self as member', t.run('insert into public.event_members values (''10000000-0000-0000-0000-000000000001'','||quote_literal(:mallory)||',''owner'')'), '42501');
select t.is('stranger cannot take over an existing id', t.val(:'mk'), '23505');
select t.is('stranger cannot edit another profile', t.run('update public.profiles set full_name=''x'' where id='||quote_literal(:asha)), '0');

reset role; insert into public.event_members values ('10000000-0000-0000-0000-000000000001', :ravi, 'viewer');
set role authenticated; select t.login(:ravi);
select t.is('viewer sees event', t.val('select count(*) from public.event_overview'), '1');
select t.is('viewer sees teammate profile', t.val('select count(*) from public.profiles'), '2');
select t.is('viewer cannot change tasks', t.run('update public.tasks set is_done=true'), '0');
select t.is('viewer cannot promote self', t.run('update public.event_members set role=''owner'''), '42501');
reset role; update public.event_members set role='editor' where user_id=:ravi; set role authenticated;
select t.is('editor changes tasks', t.run('update public.tasks set is_done=true where not is_done'), '1');
select t.is('editor cannot edit event', t.run('update public.events set name=''x'''), '0');
reset role; update public.event_members set role='admin' where user_id=:ravi; set role authenticated;
select t.is('admin edits event', t.run('update public.events set venue=''Udaipur'''), '1');
select t.is('admin cannot delete event', t.run('delete from public.events'), '0');
reset role; delete from public.event_members where user_id=:ravi; set role authenticated;
select t.is('removed member loses access at once', t.val('select count(*) from public.events'), '0');

reset role; set role anon; select t.login('');
select t.is('signed-out user cannot read events', t.val('select count(*) from public.events'), '42501');
select t.is('signed-out user cannot create', t.val(:'mk'), '42501');
reset role; set role authenticated; select t.login(:asha);
select t.is('owner deletes event', t.run('delete from public.events'), '1');
select t.is('tasks go with it', t.val('select count(*) from public.tasks'), '0');
reset role;
\o
\pset format unaligned
\pset tuples_only on
select case when ok then 'ok   ' else 'FAIL ' end || name from t.results order by n;
select count(*) filter (where ok) || ' passed, ' || count(*) filter (where not ok) || ' failed' from t.results;
do $$ begin if exists (select 1 from t.results where not ok) then raise exception 'tests failed'; end if; end $$;
