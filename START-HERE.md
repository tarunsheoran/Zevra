# Zevra: start here

**This folder is the project.** Open this folder itself in Android Studio.

## Run the app

1. Update Android Studio first: **Help > Check for Updates**. You need Rabbit 2 (2026.2.2) or newer.
2. Close any open project with **File > Close Project**.
3. In File Explorer, extract `Zevra.zip` to a new folder, such as `C:\Users\tarun\AndroidStudioProjects\Zevra-app`. Don't extract it into an old project.
4. Check that folder shows `app`, `gradle`, `gradlew` and `settings.gradle.kts` straight away. If you see only another folder, open that one instead.
5. In Android Studio choose **Open**, select that folder and click **OK**. Choose **Trust Project** if asked.
6. Wait for the sync to finish. The first one downloads a lot. If it offers to install Android SDK 37.1, accept.
7. Choose a phone or emulator at the top and press the green **Run** button.

You should see the flower opening, then the introduction, then Home with sample events.

No username, password, key or account is needed.

### Use your own phone
Open Settings > About phone and tap **Build number** seven times. Turn on **USB debugging** in Developer options, connect a data cable and accept the message on the phone. Android 8.0 or newer.

## Make an APK to share

In Android Studio's **Terminal**:

- Windows: `.\gradlew.bat assembleDebug`
- Mac or Linux: `./gradlew assembleDebug`

The file is `app/build/outputs/apk/debug/app-debug.apk`. It is a test version, not one for the Play Store.

## If something goes wrong

| What you see | What to do |
|---|---|
| "does not contain a Gradle build" | The wrong folder is open. Close the project and open the folder that has `settings.gradle.kts` directly inside it |
| "Incompatible Gradle JVM" | In Settings > Build, Execution, Deployment > Build Tools > Gradle, set **Gradle JDK** to the one that comes with Android Studio, or to 21 |
| "incompatible version of the Android Gradle plugin" | Update Android Studio, as in step 1 |
| A box asks for a username and password | Cancel it. In Settings > Appearance & Behavior > System Settings > HTTP Proxy, choose **No proxy**, then sync again |
| "Could not resolve" or "Could not download" | Check the internet and turn off **Offline mode** in the Gradle panel. Office and college Wi-Fi can block downloads, so try a phone hotspot |
| "failed to find target android-37.1" | Open **SDK Manager** and install Android SDK Platform 37.1 |
| Red errors in a `.kt` file | Send me the **first** one, with its file name and line number |
| The app opens, then closes | Open **Logcat**, search `FATAL EXCEPTION` and send me that block |

## The extras folder

| Folder | What it is |
|---|---|
| `extras/previews` | Drawings of the screens, not phone screenshots |
| `extras/backend` | A separate, smaller app with real login and a Supabase database. Not joined to this one yet. Its `README.md` has the steps. Open it as its own project |

Leave `extras` where it is. It isn't part of the app and doesn't affect the build.
