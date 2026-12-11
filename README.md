# Green Line

Android app (MVP). While you use a social media app, thin green vertical lines fall from the top of the screen:
10 min = faint, 20 min = brighter, 30+ min = strongest. With the screen off, 10 min drops one level and 20 min clears it.

## Get the APK without Android Studio
1. Push this folder to a GitHub repo (branch `main`).
2. Open the repo's **Actions** tab, then the "Build APK" run, then download the `green-line-debug-apk` artifact (zip).
3. Unzip it on your phone and install `app-debug.apk` (allow "install unknown apps" when asked).

## First run on the phone
1. Open Green Line, allow **usage access** and **display over other apps**, and turn off battery optimization.
2. Keep **Test mode** on, tap **Start**, then open Chrome. After ~10 seconds the first line falls (1 second = 1 minute).
3. Turn the screen off for ~10 seconds to see it drop a level, ~20 seconds to clear it.
4. For real use, turn Test mode off.

Tracked apps are listed in `Config.kt`.

## Build with Android Studio
Open the folder, let it sync (Android Studio supplies Gradle), and run on a device.
