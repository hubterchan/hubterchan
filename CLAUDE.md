# hubterchan

Android app project (HackScreen). Plain Java, no libraries, Android Gradle Plugin 8.7.3, compile/target SDK 35, minSdk 24. Use the `android-app` skill for setup, building and sending APKs.

## Layout
- `app/src/main/java/com/hubterchan/hello/`
  - `HackerView.java`: the animated cyan retro-hacker screen (falling characters, typing terminal lines, scanlines, flicker, ACCESS GRANTED).
  - `UnlockService.java`: foreground service. Listens for unlock (`USER_PRESENT`) and shows `HackerView` as an overlay until tapped.
  - `MainActivity.java`: setup screen (overlay permission, on/off switch, preview).
  - `PreviewActivity.java`: shows `HackerView` in-app. `BootReceiver.java`: restarts the service after a reboot.
- `app/src/main/res/values/strings.xml`: all UI text.

## Working rules (keep sessions cheap)
- The layout above is accurate. Open only the files the task touches; don't re-explore the repo.
- Keep replies short: what changed, the APK, and anything the user must do. No long explanations unless asked.
- Make targeted edits instead of rewriting whole files.
- Build only after code changes, with `./gradlew assembleDebug --no-daemon -q`, and pipe through `grep -v Picked` to drop Java proxy noise.
- Ask the user at most one round of questions, and only when a choice really changes what gets built.
- Keep this file's layout section up to date when files are added or removed.
