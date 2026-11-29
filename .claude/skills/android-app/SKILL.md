---
name: android-app
description: Build, change and package Android apps in this repo into installable APK files. Use when the user wants to make an Android app, add a feature or screen to the app, change how it looks, or get a new APK to install on their phone.
---

# Making Android apps

This repo is an Android project: Gradle wrapper, Android Gradle Plugin 8.7.3, plain Java, no extra libraries. The app module is `app/`, with package `com.hubterchan.hello`. The user installs APKs by sideloading them on their phone. There's no emulator or device connected, so testing happens on the user's phone.

## 1. Make sure the SDK is installed

Cloud containers start fresh, so check first:

```bash
ls ~/android-sdk/platforms 2>/dev/null || bash .claude/skills/android-app/setup-sdk.sh
```

The script installs the command-line tools, `platforms;android-35`, `build-tools;35.0.0` and `platform-tools` into `~/android-sdk`, then writes `local.properties`. It accepts the SDK licences automatically, so if the user hasn't already agreed to that, ask them first.

## 2. Build

```bash
./gradlew assembleDebug --no-daemon -q
```

The output is `app/build/outputs/apk/debug/app-debug.apk`. If the build fails, read the error, fix the code and build again. Don't hand over an APK from a failed build.

## 3. Hand the APK to the user

Copy the APK to the scratchpad with a descriptive name, for example `myapp-v2.apk`. Then send it with SendUserFile (`display: "attach"`). Remind the user to allow "install unknown apps" the first time.

Each time the app changes:
- Bump `versionCode` (and usually `versionName`) in `app/build.gradle.kts`. Otherwise the phone may refuse to install the new APK over the old one.
- Keep `applicationId` the same, or the phone installs a second copy of the app.

## 4. Writing app code

- Start with the simplest thing that works: `android.app.Activity`, built-in widgets (`TextView`, `Button`, `EditText`, `LinearLayout`, `ScrollView`) and the `@android:style/Theme.Material.Light` theme. No dependencies are needed.
- Add libraries such as AndroidX, Material or Jetpack Compose only when a feature needs them. Add them under `dependencies {}` in `app/build.gradle.kts`, and add the Kotlin plugin if you move to Kotlin or Compose.
- Every new screen (Activity) must be declared in `app/src/main/AndroidManifest.xml`.
- Permissions such as internet, camera or notifications go in the manifest. Dangerous permissions also need a runtime request in code. Ask for only what the feature needs.
- Put user-facing text in `app/src/main/res/values/strings.xml` when it's more than a quick prototype.
- To change the app name, edit `app_name` in `strings.xml`. For an icon, add `res/mipmap-*/ic_launcher.png` (or an adaptive icon) and set `android:icon` on `<application>`.
- `minSdk` is 24 (Android 7.0). Don't call newer APIs without a `Build.VERSION.SDK_INT` check.

## 5. Save the work

Commit on the session's working branch and push. The container is temporary, so code that isn't pushed gets lost. Don't commit `local.properties` or `build/` folders; they're already in `.gitignore`.

## Release builds (only when asked)

To publish on the Play Store, the user needs a signed release build (`./gradlew bundleRelease`) made with a keystore. Never commit the keystore or its passwords to the repo. Keep them out of git, or in GitHub Actions secrets if builds run there.
