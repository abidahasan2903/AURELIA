# 🌸 AURELIA

**AURELIA is a private, offline-first Android companion for style, wellness, planning, personal organization, and safety.** It brings everyday tools together in one Jetpack Compose app, with personal records stored locally on the device.

## ✨ Project purpose

AURELIA helps people organize routines and personal information in one place. Modules are designed to work locally; permissions are requested when a feature needs them.

## 👗 Style Studio

- Browse fashion catalogs across 13 categories and search collections.
- Organize wardrobe photos, create outfit projects, and customize garment silhouettes, colors, patterns, and details.
- Compose outfits and export an on-device preview board with vector garment illustrations, fabric shading, seams, and folds.
- This is a local outfit planner, not camera-based or AI virtual try-on.

## 🚨 AURELIA SAFE and SOS

- Save and manage trusted emergency contacts.
- Start an SOS preparation flow with a cancellable countdown, location status, contact validation, and duplicate-trigger protection.
- The app requests the current device location asynchronously. It accepts a valid recent fix, reports its measured accuracy, and labels a last-known fallback with its age and accuracy.
- The prepared message includes latitude, longitude, and a Google Maps link when coordinates are available. If location cannot be obtained, the message explicitly says coordinates are unavailable.
- After the one-time Android SMS permission grant, submit the prepared alert directly to each valid trusted contact; reopening a saved summary does not send it again. The permission prompt appears only when needed.
- Open the dialer for a user-reviewed call.
- Safe Journey check-ins can raise a local notification when the expected arrival time passes.

**Communication limits:** The app submits SMS using Android's `SmsManager` after the user grants `SEND_SMS`; it does not open a messaging composer. Android accepting a send request is not confirmation that the carrier delivered it. Dual-SIM defaults, mobile service, carrier support, and device SMS capability can affect sending. The dialer is opened for the user; AURELIA does not place an emergency call automatically. Google Play restricts SMS permission use to eligible/default SMS or Assistant handlers, so this direct-send feature is for GitHub APK distribution and is not configured for Play Store publication. Location can be unavailable or less precise indoors, with permissions denied, or when device services are disabled. Do not use the app as a substitute for local emergency services.

## 🎨 Other features

- **Planning:** dashboard, calendar, tasks, reminders, recurring schedules, and travel plans.
- **Wellness:** health and cycle logs, exercise tracking, nutrition planning, hydration, and reminders.
- **Personal organization:** wallet with decimal-safe accounting and exports, memories, notes, files, and voice recordings.
- **Personalization:** English and বাংলা, light/dark appearance, and multiple color themes.
- **Backup:** versioned JSON backup and restore for local app data.

## ⚙️ Technology

- Kotlin, Jetpack Compose, Material 3, and MVVM
- Room database with KSP and Jetpack DataStore
- WorkManager, AlarmManager, Android Photo Picker, and Storage Access Framework
- Google Play services location with Android `LocationManager` fallback
- Robolectric and Compose UI regression tests

## 🔒 Privacy and permissions

App records are stored on-device using Room and DataStore. This repository does not configure a cloud account, Gemini service, or Firebase backend. AURELIA SAFE uses location access and, after the user grants Android's SMS permission, can submit SOS texts directly to saved trusted contacts without opening a messaging app. Permission denial stops sending; Android's acceptance is not proof of carrier delivery. The voice recorder uses microphone access; reminders and Safe Journey use notifications and scheduled work. Android's system pickers provide access to media and documents selected by the user. The app does not request broad storage access. Google Play restricts SMS permissions to eligible/default SMS or Assistant handlers, so this direct-send build is intended for GitHub APK distribution and is not configured as a Play Store app.

## 🛠️ Build and verify

Requirements: Android Studio with JDK 21 and Android SDK platform 36.1/build tools 36.1.0. Open the project in Android Studio, sync Gradle, and run the `app` configuration on an emulator or Android device.

```bash
# Run unit and Robolectric tests
./gradlew testDebugUnitTest

# Run Android lint
./gradlew lintDebug

# Build an installable debug APK
./gradlew assembleDebug
```

On Windows, use `gradlew.bat` in place of `./gradlew`. The local APK is written to `app/build/outputs/apk/debug/app-debug.apk`. No API keys or local secrets are needed for the current features.

GitHub Actions runs unit/Robolectric tests, lint, APK build, and APK package/signature verification on pushes to `main`; it can also be started manually. An Android emulator SOS screen/countdown/cancel smoke test runs when the runner exposes KVM hardware acceleration; it does not send an SMS or place a call. The direct-distribution APK uses Android's debug signing key and is not a Play Store production-signed build. Allow installation from the browser or file manager when Android prompts. Export an in-app backup before uninstalling because removing the app can remove its local data.

## 🗂️ Repository map

```text
app/src/main/java/com/example/
├── data/          Room entities, DAOs, repositories, and preferences
├── service/       reminders, safety/location, media, and export helpers
└── ui/            Compose screens, navigation, themes, and Style Studio
app/src/test/      unit, Robolectric, and Compose UI regression tests
.github/workflows/ Android verification and rolling APK release
```

## 👩‍💻 Contributing

Report bugs with reproduction steps or open a focused enhancement proposal. Pull requests should include relevant regression coverage and pass `testDebugUnitTest` and `lintDebug`.

## 📥 Download AURELIA

[📥 Download AURELIA](https://github.com/abidahasan2903/AURELIA/releases/latest/download/Aurelia.apk)
