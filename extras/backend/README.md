# Zevra for Android

An event planner for any kind of event. Kotlin, Jetpack Compose and Supabase.
To change the name people see, edit `app/src/main/res/values/strings.xml` and the title in `AuthScreen.kt`.

## Set up

### 1. Create the backend

1. Create a project at [supabase.com](https://supabase.com).
2. Open **SQL Editor**, paste all of `supabase/migrations/20261223000001_foundation.sql` and run it once.
3. While testing, turn off **Confirm email** in the Email sign-in settings under **Authentication**. Turn it back on before launch.

### 2. Connect the app

1. Open this folder in Android Studio. It creates a file called `local.properties`.
2. Add your two values from the project's API settings:

   ```properties
   SUPABASE_URL=https://your-project-ref.supabase.co
   SUPABASE_KEY=your-publishable-key
   ```

   Use the publishable (or legacy `anon`) key. **Never put the secret or `service_role` key in the app.** It skips every access rule.
3. Sync Gradle, choose your phone and press Run.

You need Android Studio Rabbit 2 (2026.2.2) or newer.

## What works in this version

- Create an account, sign in, sign out and change your name
- Home: next event, tasks that need attention, coming up and past events
- Create an event in three steps, with a dated starter checklist for seven kinds of event, including your own kind
- Edit and delete events
- Event hub: countdown, details, progress and checklist
- Checklist: add, edit, tick, delete and undo
- Light and dark mode, six soft accent colours, and a different flower cover for each event
- Read the last loaded plans while offline. Changes need a connection.

## Tests

| What | Command |
|---|---|
| App logic | `./gradlew testDebugUnitTest` |
| Database access rules (needs local PostgreSQL) | `supabase/tests/run.sh` |

### Results on 29 December 2026

| Check | Result |
|---|---|
| App logic tests, run with the Kotlin 2.5.0 compiler | 25 of 25 passed |
| Database and access tests, PostgreSQL 16 | 41 of 41 passed |
| Type check of all app code against hand-written copies of the library signatures | No errors |
| Full Gradle build | **Not run** |
| Running on a phone or emulator | **Not run** |
| Connecting to a live Supabase project | **Not run** |

The Android SDK could not be downloaded where this was built, so the first real build happens on your computer.

## Where things are

| Folder | Contents |
|---|---|
| `domain/` | Rules with no Android code: money, dates, templates, checklist, form checks |
| `data/` | Supabase calls, offline copy, settings, error messages |
| `ui/theme`, `ui/components` | Colours, type, flower covers and shared parts |
| `ui/home`, `ui/editor`, `ui/event`, `ui/settings`, `ui/auth` | One folder per screen |
| `supabase/` | Database setup and its tests |

## How it protects data

- Every table has row level security. The app only hides buttons; the database makes the decision.
- Clients cannot change an event's owner, its version or anyone's role.
- If two people edit the same event, the second save is refused instead of overwriting the first.
- Creating an event twice with the same id, such as after a dropped connection, makes only one.
- Money is stored in whole paise or cents.

## Known limits

- No password reset yet.
- No way to invite teammates yet. The database already has and enforces roles.
- Teammates' changes appear when the page is reopened or pulled down, not live.
- Event times use the time zone of the phone that created the event.
- Release builds are not shrunk or signed yet.

## Planned next

1. Guests, invitations and a browser RSVP page
2. Budget, expenses and vendors
3. Team invitations, roles, live updates and push notifications
4. Task board, calendar and timeline views
5. Files, search, reports and custom templates

## Fonts

Figtree, under the SIL Open Font License. A copy is in `licenses/`.
