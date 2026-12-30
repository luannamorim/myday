<p align="center">
  <img src="docs/screenshots/brand.png" alt="MyDay" width="420">
</p>

# MyDay

A private, offline Android app that shows your day as a line: times on the left, what you do on the right. No account, no server, no ads, no internet permission. Available in English and Brazilian Portuguese. Sibling of [MyFit](https://github.com/luannamorim/myfit) and [MyFinance](https://github.com/luannamorim/myfinance).

## Features

- **Your activities:** wake up, lunch, sleep, whatever your day is made of. Each has a name and a start time, with an end if you want one, as many times a day as you need, on the weekdays you choose or on a single date, plus an optional description, link and photo.
- **Today, always:** the app opens on today, at the current time. The line is filled up to a green dot (now), what is over is dimmed, and a hint tells what comes next and how soon.
- **Until when:** an activity with an end takes up a thick stretch of the line, so busy and free time are told apart at a glance. While it is going on, the dot moves down beside it in proportion to the time, and the card tells how much is left.
- **Not today:** hold a card to take it off that day only, reminder included. Tap it to see its photo, description and link.
- **The next days:** swipe sideways, or tap a day at the top, to see each of the next six days on its own page.
- **Your phrases:** write the ones you like to read. One shows above the line, and changes each time you open the app or tap the logo.
- **Reminders:** a normal notification when the activity starts, also with the app closed and after a restart. On by default, off per activity.
- **Backup:** an encrypted file (AES-256-GCM, key derived from your recovery password), photos included, written to a folder you pick. Runs daily and after changes, keeps the last 7, and supports export and restore.
- **Dark (default), light or system theme.**

## Screenshots

<p>
  <img src="docs/screenshots/today_dark.png" width="200" alt="Today, with a phrase at the top and the current time inside the work block">
  <img src="docs/screenshots/next_day_dark.png" width="200" alt="Tomorrow, one swipe away">
  <img src="docs/screenshots/activities_dark.png" width="200" alt="Activities">
  <img src="docs/screenshots/editor_dark.png" width="200" alt="Editing an activity">
</p>
<p>
  <img src="docs/screenshots/today_light.png" width="200" alt="Today, light theme">
</p>

Made-up data; photo credits in [`docs/PHOTO_CREDITS.md`](docs/PHOTO_CREDITS.md).

## Install

Android 8.0 or later. Download the APK from [Releases](../../releases). MyDay is not on the Play Store and is not registered with Android developer verification, which is enforced in some countries (e.g. Brazil since September 2026). Use one of these:

1. **ADB:** enable *Developer options → USB debugging* (or *Wireless debugging*), connect the phone and run `adb install -r myday-<version>.apk`. ADB installs are not subject to verification.
2. **Advanced flow:** in *Developer options*, allow apps from unverified developers. Android asks for a restart, a 24-hour wait and re-authentication; after that the APK installs from the file manager.

Updates are signed with the same key, so installing over keeps your data. On Samsung and other phones that restrict apps in the background, set MyDay's battery use to *Unrestricted* (there is a shortcut in its Settings), so reminders aren't delayed.

## Privacy

Everything stays on the phone. The app doesn't have the internet permission: links open in your browser or in the app that handles them. Photos are copied into the app's private storage, reduced and without location data. Backups are encrypted before they leave the app.

## Backup to Google Drive (or any cloud)

1. *Activities → gear → Backup → Set password*. Keep it safe: backups cannot be restored without it.
2. Create a folder on the phone (e.g. `MyDay Backup`) and keep it synced with your cloud using a folder-sync app.
3. *Choose folder* in MyDay. From then on it writes `myday-backup-YYYYMMDD-HHmmss.myday` every day and a few minutes after changes, keeping the 7 most recent.
4. To restore (e.g. on a new phone): install MyDay, sync the folder, choose it under *Backup*, tap a file, confirm the date and enter the password.

## Build

Requirements: JDK 21 and the Android SDK (platform 37, build-tools 37.0.0).

```bash
export JAVA_HOME=/path/to/jdk-21 ANDROID_HOME=/path/to/Android/Sdk
echo "sdk.dir=$ANDROID_HOME" > local.properties

./gradlew assembleDebug            # debug APK (io.github.luannamorim.myday.debug)
./gradlew testDebugUnitTest        # tests (JVM + Robolectric)
./gradlew recordRoborazziDebug     # screenshots in app/build/outputs/roborazzi/
./gradlew lintDebug
./gradlew assembleRelease          # signed APK (needs the MYDAY_* properties below)
```

Release signing reads these from `~/.gradle/gradle.properties` (never commit them). Without them the release build is unsigned:

```properties
MYDAY_STORE_FILE=/path/to/release.jks
MYDAY_STORE_PASSWORD=...
MYDAY_KEY_ALIAS=...
MYDAY_KEY_PASSWORD=...
```

GitHub Actions runs the tests, lint and a debug build on every push and pull request.

## Tech stack

Kotlin 2.4 · Jetpack Compose + Material 3 (adaptive) · Navigation Compose (type-safe) · Hilt · Room · DataStore · WorkManager · AlarmManager · Coil · Tink · kotlinx.serialization · JUnit, Robolectric and Roborazzi. A single `:app` module in layers: `ui/` → `domain/` ← `data/`, with reminders and backup workers in `platform/`. The rules of what happens when are pure Kotlin in `domain/day/`.

Visual identity in [`docs/BRAND.md`](docs/BRAND.md); design and plan in [`docs/superpowers`](docs/superpowers).

## License

[MIT](LICENSE). The Geist font is under the SIL Open Font License 1.1 ([`docs/licenses/GEIST_OFL.txt`](docs/licenses/GEIST_OFL.txt)).
