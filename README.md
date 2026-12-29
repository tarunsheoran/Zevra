# Zevra UI

The Android front end for an event planner. Kotlin and Jetpack Compose, running on sample data. There is no backend, sign-in or internet access in this version.

## Run it

See `START-HERE.md`. Sample data lives in memory, so anything you add resets when the app closes. Theme, switches and the finished introduction are remembered.

## Versions

| Part | Version |
|---|---|
| Gradle | 9.6.0 |
| Android Gradle Plugin | 9.5.3, with its built-in Kotlin support |
| Kotlin | 2.5.0 |
| Compose | BOM 2026.12.00 |
| Built against | Android SDK 37.1. Runs on Android 8.0 and newer |

## Screens

- Splash and a three-page introduction
- Home, Events, Calendar, Team and Profile, on a floating bar (a side bar on tablets and in landscape)
- Create and edit event, with your own cover photo, and a success page
- Event page with Overview, Tasks, Budget, Guests, Schedule, Vendors and Files
- Tasks as a list, a drag-and-drop board or a calendar
- Vendor details and side-by-side comparison
- Notifications, people and access, comments with mentions
- Edit profile, look and colours, notification and privacy switches, help and about

## Checks on 29 December 2026

| Check | Result |
|---|---|
| Logic and sample data tests, Kotlin 2.5.0 | 45 of 45 passed |
| Type check of all app code against hand-written copies of the library signatures, Kotlin 2.5.0 | No errors |
| Those copies compared with the newest published Compose signatures | Matches after replacing one outdated function |
| All 59 icons exist in the icon library | Yes |
| Gradle 9.6.0 reads the project settings | Yes, up to the library downloads |
| Full Gradle build | **Not run** |
| Emulator or phone, including animation smoothness | **Not run** |
| `AppFlowTest`, the on-device test | **Written, not run or compiled** |

The Android SDK could not be downloaded where this was built.

Run the tests yourself:

```
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

## Where things are

| Folder | Contents |
|---|---|
| `model/` | Events, tasks, guests and the other shapes of data |
| `utils/` | Money, dates, budget and calendar sums. No Android code |
| `data/PlannerRepository.kt` | The only door between screens and data |
| `data/mock/` | Sample data and the in-memory version of that door |
| `ui/theme/` | Colours, type and shapes |
| `ui/animations/`, `ui/modifiers/` | Shared motion and touch feedback |
| `ui/components/`, `ui/widgets/`, `ui/dialogs/` | Reusable parts, charts and forms |
| `ui/screens/`, `ui/navigation/` | One folder per area, and how they connect |

## Connect a backend later

1. Write a class that implements `PlannerRepository`.
2. Use it in `ZevraApp.kt`, in place of `MockPlannerRepository`.
3. Add the internet permission to `AndroidManifest.xml`.

The screens use roles only to decide which buttons to show. **The backend must check access too.**

## Good to know

- Links such as `zevra://event/wedding` open that event.
- Compose and Lottie follow Android's setting for removing animations.
- Pull to refresh waits a moment and returns the same data, because there is nothing to fetch yet.
- Notification and privacy switches are saved, but nothing is sent or shared yet.
- Inviting someone adds them to the sample team. No email is sent.
- The sample files have no real file behind them. Files you add open normally until the app closes.
- Task and guest lists show 30 at a time.

## Credits

Illustrations, portraits and Lottie animations were drawn for this app. The font is Figtree, under the SIL Open Font License (see `licenses/`).
