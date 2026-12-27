# AURELIA

> *"Your Life, Your Dreams, Your Choices — Your Trusted Companion Through Every Chapter."*

AURELIA is a complete, offline-first, privacy-focused women's lifestyle, wellness, personal management, fashion, finance, memories, and personal safety Android application built with Kotlin and Jetpack Compose.

## Zero Authentication & Zero App Lock Promise
AURELIA opens **directly to your Dashboard** with:
- No login, sign up, or account creation
- No OTP, email, or phone verification
- No PIN, password, pattern lock, or biometric lock screen
- 100% local on-device storage with optional local personalization profile

## Implemented Modules
1. **Dashboard**: Personalized greeting, current date, customizable widgets (Today's Tasks, Upcoming Reminders, Upcoming Events, Wellness & Hydration, Recent Memories), quick actions, and module hub.
2. **My Style Studio**: 13 fashion categories, catalog search, Android Photo Picker & Share (`ACTION_SEND`) wardrobe import, Outfit Projects across 9 occasions, and **GENERATE MY OUTFIT** composing an honest on-device Local Outfit Preview Board PNG.
3. **My Health Care**: Private menstrual cycle tracker, period calendar distinguishing recorded vs estimated dates, irregular cycle support, symptoms/mood/sleep logs, personal care reminders, educational wellness library, and PDF Health Report export.
4. **My Exercise**: 9 workout categories, duration/sets/reps/rest configuration, multi-media attachments (images, videos with playback, PDFs), live interactive workout timer with pause/resume, streaks, and daily reminders.
5. **My Nutrition**: Meal planner & food charts, media/PDF attachments, customizable hydration tracker (`ml`, `glass`, `oz`), meal/water reminders, and automatic grocery shopping list builder.
6. **My Wallet**: `BigDecimal`-accurate Income & Expense tracker, receipt photo attachments, Donut category breakdown chart, monthly & category budgets with warnings, savings goals, recurring schedules separated from actuals, and CSV/PDF export.
7. **My Memory**: Scrapbook-inspired albums, multi-photo/video timeline, tags, favorites, search, and slideshow mode.
8. **My Personal Space**: Colored folders, Storage Access Framework document uploads (PDF, Office, TXT, media), rich notes, **real `MediaRecorder` Voice Recorder** (start/pause/resume/stop/save/rename/play), and Recycle Bin.
9. **My Calendar**: Signature soft-pink digital planner across all 5 themes, Month/Week/Day/Events views, Birthday & Anniversary countdowns, yearly recurrence, conflict detection, and one-tap Task creation.
10. **My Tasks**: Priority/category filters, checklists/subtasks, repeat rules, overdue detection, snooze/reschedule, and completion percentage.
11. **AURELIA SAFE**: Trusted contacts, prominent SOS button with optional cancellation countdown & Test Mode, live GPS / last-known location fallback (`FusedLocationProviderClient` + `LocationManager`), network status indicator, prefilled SMS composer (`ACTION_SENDTO`) & Emergency Dialer (`ACTION_DIAL`), and Safe Journey check-in tracker via WorkManager.
12. **Centralized Reminder Engine**: Shared `AlarmManager` + `WorkManager` engine with reboot/timezone recovery, master toggle, vibration, custom notification audio picker, default sound fallback, and notification action buttons (Complete / Snooze / Dismiss).
13. **Settings, Localization & Backup**: 5 themes (*Royal Lavender*, *Blurry Magenta*, *Mint Blossom*, *Soft Cream*, *Powder Blue*), Light & Dark appearance, complete **English & বাংলা** localization, storage breakdown, and versioned JSON Backup & Restore with validation and duplicate prevention.

## Architecture & Technologies
- **UI**: Jetpack Compose + Material 3 + Adaptive `NavigationBar` / `NavigationRail`
- **Architecture**: MVVM (`AureliaViewModel`) + Repository (`AureliaRepository`)
- **Database**: Room (`AureliaDatabase`, 24 normalized entities) + KSP
- **Preferences**: Jetpack DataStore
- **Background & Alarms**: `AlarmManager`, `BroadcastReceiver`, `WorkManager`
- **Media**: Android Photo Picker (`PickVisualMedia`), SAF (`OpenDocument`), `MediaRecorder`, `MediaPlayer`, `VideoView`, `PdfDocument`, `FileProvider`

## Permissions & Privacy
Permissions are requested only when activating the specific feature:
- `POST_NOTIFICATIONS` / `SCHEDULE_EXACT_ALARM` / `RECEIVE_BOOT_COMPLETED` / `VIBRATE`: Reminders & Safe Journey check-ins
- `RECORD_AUDIO`: Voice Recorder in My Personal Space
- `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION`: AURELIA SAFE SOS & location snapshot
- Zero broad storage permissions (`READ_EXTERNAL_STORAGE` / `READ_MEDIA_*` are never requested)

## Build & Testing Instructions
```bash
# Run unit & Robolectric tests
gradle :app:testDebugUnitTest

# Build debug APK
gradle :app:assembleDebug
```
Debug APK output path: `app/build/outputs/apk/debug/app-debug.apk`.

## Platform & External Limitations
- **Virtual Try-On**: No external AI server is bundled; `GENERATE MY OUTFIT` transparently generates an on-device Local Outfit Preview Board.
- **Emergency SMS**: Respecting Google Play policy, AURELIA SAFE opens the device SMS composer (`ACTION_SENDTO`) prefilled with your message and location link rather than silently sending background SMS; it cannot guarantee cellular delivery or emergency response.
- **Exact Alarms**: On Android 12+, if exact alarm permission is denied by the user, the engine falls back to `setAndAllowWhileIdle` and `WorkManager`.
