# AURELIA

**A private, offline-first Android companion for style, wellness, planning, and personal organization.** AURELIA brings everyday tools together in one Jetpack Compose app, with local Room storage and optional features that request permissions only when used.

## 📲 Download for Android

**[Download the latest AURELIA APK](https://github.com/abidahasan2903/AURELIA/releases/latest/download/Aurelia.apk)**

If no release exists yet, open the repository's **Actions** tab and wait for the first successful **Android CI and APK release** run. Then return here and download again. On your phone, open the APK and follow Android's prompt to allow installation from the browser or file manager you used. AURELIA requires Android 7.0 (API 24) or newer.

The downloadable APK is signed with Android's debug key for direct GitHub distribution; it is not a Play Store production-signed package. Keep the same installation when updating. Uninstalling can remove local data, so create an in-app backup first.

## ✨ What AURELIA includes

- **Style Studio:** browse fashion catalogs, organize wardrobe photos into collections, customize garment silhouettes/colors/patterns/details, compose outfits, and export an on-device outfit preview board. The vector illustrations use fabric shading, seams, and folds; this is not a camera-based or AI virtual try-on.
- **AURELIA SAFE:** keep trusted contacts, prepare an SOS message with available location details, open the SMS composer or emergency dialer, and set up Safe Journey check-ins.
- **Planning:** dashboard, calendar, tasks, reminders, recurring schedules, and travel plans.
- **Wellness:** health and cycle logs, exercise tracking, nutrition planning, hydration, and reminders.
- **Personal organization:** wallet with precise decimal accounting and exports, memories, personal space, notes, files, and voice recordings.
- **Language and appearance:** English and বাংলা, light/dark appearance, and multiple color themes.
- **Backup and restore:** export and restore versioned JSON data stored on your device.

## 🆘 SOS behavior and limits

SOS prepares a message and can open the phone's SMS app with recipient/message details. **It does not send SMS silently, place an emergency call automatically, or confirm message delivery.** The user reviews and sends from the messaging app. Location may be unavailable or stale when permissions, GPS, Google Play services, or network conditions limit a fix. Safe Journey reminders also depend on Android notification and background-work settings. Do not rely on AURELIA as a replacement for local emergency services.

## 🔐 Data and permissions

App records are stored locally using Room and DataStore. The repository does not configure a cloud account, Gemini service, or Firebase backend. Location is used by AURELIA SAFE, microphone access by the voice recorder, and notification/exact-alarm permissions by reminders and Safe Journey. Android's document/photo pickers provide user-selected media access; AURELIA does not request broad storage access.

## 🧰 Technology

- Kotlin, Jetpack Compose, Material 3, and MVVM
- Room database (KSP) and DataStore
- WorkManager, AlarmManager, Android Photo Picker, and Storage Access Framework
- Google Play services location with Android `LocationManager` fallback
- Robolectric and Compose UI tests

## 🏗️ Build and run locally

Requirements: Android Studio with JDK 21 and Android SDK platform 36.1/build tools 36.1.0. Open this repository in Android Studio and let Gradle sync, then run the `app` configuration on a device or emulator.

From a terminal:

```bash
# Run unit and Robolectric tests
./gradlew testDebugUnitTest

# Run Android lint
./gradlew lintDebug

# Build an installable debug APK
./gradlew assembleDebug
```

On Windows, use `gradlew.bat` in place of `./gradlew`. The APK is written to `app/build/outputs/apk/debug/app-debug.apk`. No API keys or local secrets are needed for the current app features.

## 🗂️ Repository map

```text
app/src/main/java/com/example/
├── data/          Room entities, DAOs, repositories, and preferences
├── service/       reminders, safety/location, media, and export helpers
└── ui/            Compose screens, navigation, themes, and Style Studio
app/src/test/      unit, Robolectric, and Compose UI regression tests
.github/workflows/ Android test, lint, APK build, and rolling release
```

## 👩‍💻 Contributing

Open an issue with reproduction steps for bugs or a focused proposal for enhancements. Pull requests should include relevant regression coverage and pass `testDebugUnitTest` and `lintDebug`.

---

**Direct APK link:** https://github.com/abidahasan2903/AURELIA/releases/latest/download/Aurelia.apk
