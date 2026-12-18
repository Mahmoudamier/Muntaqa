# مُنتقى — Muntaqa

**A private, offline short-video library for Android.** Muntaqa turns the videos already stored on your
phone into a calm, full-screen vertical feed — like a short-video app, but with no account, no cloud,
no algorithm and no internet permission.

**Why I built it:** I had downloaded many useful clips onto my phone, then realized I was not actually
watching most of them — they were sitting in storage, never opened. So I made something that makes me
watch them: instead of hunting for a specific video I never make time for, Muntaqa surfaces my own
videos one by one in a calm feed, so the useful clips I kept saving finally get watched.

<p align="center">
  <img src="docs/screenshots/01-onboarding.png" width="200" alt="Onboarding" />
  <img src="docs/screenshots/02-home-feed.png" width="200" alt="Home feed" />
  <img src="docs/screenshots/07-library.png" width="200" alt="My Library" />
  <img src="docs/screenshots/11-settings-ar.png" width="200" alt="Settings" />
</p>

---

## Table of contents

1. [Highlights](#highlights)
2. [Feature tour](#feature-tour)
3. [Screenshots](#screenshots)
4. [Privacy and permissions](#privacy-and-permissions)
5. [Architecture and tech stack](#architecture-and-tech-stack)
6. [Project structure](#project-structure)
7. [Building from source](#building-from-source)
8. [Installing the APKs](#installing-the-apks)
9. [Release build and signing](#release-build-and-signing)
10. [Testing](#testing)
11. [Notes and limitations](#notes-and-limitations)

---

## Highlights

- **Arabic-first, fully bilingual** — complete Arabic (RTL) and English (LTR) interfaces with a bundled
  IBM Plex Sans Arabic typeface; the language can be switched at any time from Settings.
- **Light, Dark and System themes** — persisted across launches, with a hand-tuned gold-on-ink palette
  that follows the brand mark.
- **Built for modest hardware** — targets Android 10+ (minSdk 29) and a Galaxy A16-class device:
  a single Activity, one shared ExoPlayer session, two-level thumbnail cache, no background services,
  no periodic work, and only the storage permission needed to read videos.
- **Offline by design** — the manifest declares only the media read permissions. No `INTERNET`,
  no analytics, no ads, no accounts, no cloud sync. Nothing ever leaves the device.
- **Read-only with your files** — Muntaqa never modifies, moves, renames or deletes your videos.
  It only reads metadata through `MediaStore` and keeps its own state (favorites, watch history,
  preferences) in a local database and DataStore.
- **Smart random playback** — prefers unwatched videos, never repeats a video until every eligible
  video has appeared in the current cycle, persists the cycle across restarts, and never starts a
  new cycle with the video that was shown last.
- **Small release build** — ~5.4 MB signed release APK with R8 minification and resource shrinking.

---

## Feature tour

### Home — vertical feed

- One video per page in a full-screen vertical pager (swipe up/down). Playback starts automatically,
  loops are avoided by the planner, and the aspect ratio is preserved (landscape videos are letterboxed
  on black rather than cropped or stretched).
- **Tap** to pause/resume (recognized after the short system double-tap window so it is not confused
  with a double-tap), **replay** overlay when a video ends, and a **loading indicator** while a
  video buffers.
- **Speed control** in the top bar: 0.75×, 1×, 1.25×, 1.5×, 2× — the chosen speed is applied to every
  video and can be changed on the fly.
- **Volume control**: a pill with an inline slider and a mute toggle. "Start muted" is a setting.
- **Full-width seek bar** with elapsed/total time, drawn edge to edge with even 16 dp side padding and
  a generous 40 dp touch target. Drag anywhere on the bar to scrub: playback pauses while dragging,
  the thumb and time preview follow the finger (no fighting with the live timer), and playback resumes
  on release (or stays paused if it was paused). A single touch on the bar also seeks to that point.
  The horizontal drag is claimed by the bar, so it never triggers the vertical pager or the tap-to-pause.
- **Double-tap quick seek**: double-tap the **physical left** side of the video to rewind 10 seconds
  and the **physical right** side to fast-forward 10 seconds, with a brief "10 s" indicator on the
  tapped side. The direction is physical (not mirrored), so left is always rewind and right is always
  fast-forward — in both Arabic (RTL) and English (LTR). Double-tapping near the end rewinds and
  resumes playback. The seek bar and the page also expose accessible seek/rewind/forward actions.
- **Playback position** is remembered per video and resumed on the next visit (unless the video was
  completed or the position is near the end).
- **Action rail**: Favorite, Save for later, Mark watched, More. "More" opens a sheet with quick
  toggles plus Share, Details, Exclude from random playback and Reset watch status.
- **Playback modes** (chip in the top bar): **Random** (default), **Unwatched only**, and
  **Recently watched** — the mode can also be changed from Settings.
- **Daily session** — an optional, self-imposed daily limit (5, 10, 15 or unlimited) with a calm
  "limit reached" wall that offers to change the limit or browse the library. It resets at midnight.
  There are no streaks, rewards, push notifications or social features.

### Smart random playback

The planner (`domain/PlaybackPlanner.kt`) is pure, deterministic Kotlin and fully unit-tested:

- Eligible videos = all videos minus excluded videos, minus videos in excluded folders, and — in
  "Unwatched" mode — minus watched videos.
- A **cycle** is a shuffled permutation of all eligible videos. Every eligible video appears exactly
  once per cycle, so nothing repeats until the whole library has been shown.
- The cycle is **persisted** (`FeedCycle`), so closing and reopening the app continues where the
  cycle left off instead of restarting the shuffle.
- The first video of a new cycle is never the video that was shown last — including across app
  restarts and cycle boundaries.
- In "Random" mode unwatched videos are placed before watched ones inside each cycle.
- Removed/excluded videos are dropped from the persisted cycle gracefully.

### My Library

- Filters: **All / Unwatched / Watched / Saved / Excluded**, each with a live count.
- Search by name, sort by date added / duration / name (ascending or descending), and a grid/list
  toggle — all persisted.
- Every card shows a thumbnail, duration badge, title, folder and state badges (watched, favorite).
- Handles missing, moved, corrupted or unsupported files without crashing: unreadable entries get a
  placeholder, zero-duration entries are shown as `0:00`, and files removed from the device disappear
  on the next refresh.
- Fast with thousands of videos: MediaStore scanning and DB writes happen on `Dispatchers.IO` /
  `Dispatchers.Default`, thumbnails load asynchronously from a memory + disk cache.

### Favorites

- A dedicated screen listing favorited videos, with search, grid/list toggle and unfavorite.
- Tapping a card opens the direct player, which lets you swipe through the favorites queue.

### Settings

- **Language**: العربية / English — applies instantly to the whole app, including dialogs and sheets.
- **Theme**: System / Light / Dark.
- **Default playback mode** and **default playback speed**.
- **Start muted** switch.
- **Daily session**: enable/disable the daily limit and choose 5 / 10 / 15 / unlimited, with a simple
  "watched X of Y today" summary and progress bar.
- **Library**: refresh library, manage folders and exclusions (see below).
- **Data & privacy**: reset watch history, clear thumbnail cache.
- **About**: version, privacy statement and technology credits.

### Onboarding and permissions

- A cinematic first-run gate explains, in plain language, that Muntaqa only reads videos from the
  device and never uploads anything.
- On Android 13+ the app requests `READ_MEDIA_VIDEO` (and `READ_MEDIA_VISUAL_USER_SELECTED` for the
  system's partial-access picker); on Android 10–12 it requests `READ_EXTERNAL_STORAGE`.
- **Partial access** is fully supported: if the user grants access to only some videos, the library
  shows a clear banner with a one-tap "Allow all videos" action, and the Manage Library screen shows
  the current access level.
- If permission is permanently denied, the gate offers a shortcut to the system app settings.

### Manage Library

- Shows the current access level and lets you request broader access when running in partial mode.
- Lists every folder that contains videos with a switch per folder: turning a folder off excludes
  all of its videos from random playback (they stay visible in the library and marked as excluded).
- Individual videos can be excluded from the "More" sheet in the feed or from the library card menu.
- A short guidance card explains individual vs. folder-level exclusion.

---

## Screenshots

| | | |
|---|---|---|
| ![Home feed](docs/screenshots/02-home-feed.png) | ![Playback mode](docs/screenshots/03-playback-mode-sheet.png) | ![Actions](docs/screenshots/04-actions-sheet.png) |
| Home feed | Playback mode sheet | Actions sheet |
| ![Details](docs/screenshots/05-details-dialog.png) | ![Daily limit](docs/screenshots/06-daily-limit.png) | ![Library](docs/screenshots/07-library.png) |
| Details dialog | Daily limit wall | My Library |
| ![Partial access](docs/screenshots/08-partial-access-banner.png) | ![Favorites](docs/screenshots/09-favorites.png) | ![Direct player](docs/screenshots/10-direct-player.png) |
| Partial-access banner | Favorites | Direct player |
| ![Settings AR](docs/screenshots/11-settings-ar.png) | ![Settings dark](docs/screenshots/12-settings-dark.png) | ![Settings EN](docs/screenshots/13-settings-en.png) |
| Settings (Arabic) | Settings (dark) | Settings (English) |
| ![Manage library](docs/screenshots/14-manage-library.png) | ![About](docs/screenshots/15-about.png) | ![Scrubbing](docs/screenshots/16-scrub-preview.png) |
| Manage library | About | Scrubbing (paused while dragging) |
| ![Quick seek](docs/screenshots/17-quick-seek.png) | | |
| Double-tap rewind 10 s | | |

All screenshots were captured from the app running on an Android 15 (API 35) emulator.

---

## Privacy and permissions

| Permission | Why it is needed |
|---|---|
| `android.permission.READ_MEDIA_VIDEO` (Android 13+) | Read video files via `MediaStore`. |
| `android.permission.READ_MEDIA_VISUAL_USER_SELECTED` (Android 14+) | Support the system's partial-access ("Select photos and videos") flow. |
| `android.permission.READ_EXTERNAL_STORAGE` (`maxSdkVersion="32"`) | Same, for Android 10–12. |

That is the complete list. `ACCESS_NETWORK_STATE` and `INTERNET` are explicitly **removed** from the
merged manifest (`tools:node="remove"`), even though some libraries pull them in transitively.

- No accounts, no login, no cloud, no ads, no analytics, no crash reporting.
- The database, preferences and thumbnail cache live in the app's private storage and are removed when
  the app is uninstalled.
- Clearing the thumbnail cache from Settings only deletes cached JPEG thumbnails generated by the app;
  your videos are never touched.

---

## Architecture and tech stack

| Layer | Technology |
|---|---|
| Language | Kotlin 2.0.21 (JVM target 17) |
| UI | Jetpack Compose (BOM 2024.12.01), Material 3 (1.3.1), Navigation Compose 2.8.5 |
| Playback | AndroidX Media3 ExoPlayer 1.5.0 (`PlayerView` with `RESIZE_MODE_FIT`, controllers disabled) |
| Persistence | Room 2.6.1 (single `videos` table) + DataStore Preferences 1.1.1 |
| Concurrency | Kotlin Coroutines 1.9.0 + Flow |
| Images | Two-level thumbnail cache (in-memory LRU + on-disk cache directory) built on `ContentResolver.loadThumbnail` |
| Build | Gradle 8.11.1, Android Gradle Plugin 8.7.3, KSP 2.0.21-1.0.27 |
| SDK | `compileSdk` / `targetSdk` 35, `minSdk` 29 |

### Key design decisions

- **Single Activity, single player session.** `MainActivity` hosts a `NavHost`; the Home feed and the
  direct player each own a `PlayerViewModel`, which owns one `ExoPlayer` and exposes a `FeedUiState`
  through a `FeedController` interface. The player is released when the screen leaves the composition
  or the app goes to the background, and playback state is flushed to the database.
- **MediaStore + Room in one model.** `VideoEntity` combines the MediaStore metadata (id, uri, name,
  folder, duration, size, resolution, date added) with app state (favorite, saved, watched, excluded,
  watch progress, last watched timestamp). A library refresh upserts MediaStore rows with no
  duplicates; files that disappeared are deleted in full-access mode, while in partial-access mode
  rows are marked unavailable first so favorites and history for unselected videos survive until
  access is restored.
- **Pure planner.** All randomness and ordering rules live in `PlaybackPlanner`, free of Android
  dependencies, which keeps the behavior testable (31 JVM unit tests) and reproducible.
- **Locale at the Activity level.** `MainActivity.attachBaseContext` applies the saved language to the
  Activity itself (via a small SharedPreferences mirror read synchronously at startup), so Compose
  content, dialogs, bottom sheets, menus and the system share the same configuration and layout
  direction. Switching language restarts the Activity through a clean launch
  (`MainActivity.restart`) and reopens the Settings tab, so the new locale applies everywhere
  immediately.
- **Design system.** A small set of tokens in `ui/theme` (brand ink `#0B0C10`, gold `#F6B843`,
  warm paper surfaces for light mode, a deep ink surface for dark mode), bundled IBM Plex Sans Arabic
  typography, and reusable components (`VideoCard`, `Thumbnail`, `IconBadge`, `SegmentedToggle`,
  `GlassCircleButton`, `MuntaqaBottomBar`, …). System bar icon contrast is adjusted per destination
  (light icons over the always-dark feed, theme-aware elsewhere).

---

## Project structure

```
.
├── app/
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/muntaqa/app/
│       │   │   ├── MainActivity.kt              # single Activity, locale, edge-to-edge, restart helper
│       │   │   ├── MuntaqaApplication.kt        # owns AppContainer
│       │   │   ├── di/AppContainer.kt           # manual dependency injection
│       │   │   ├── data/
│       │   │   │   ├── local/                   # Room database, DAO, VideoEntity
│       │   │   │   ├── media/                   # MediaStore source + permission helpers
│       │   │   │   ├── preferences/             # DataStore repository + boot-language mirror
│       │   │   │   └── repository/              # VideoRepository, ThumbnailRepository
│       │   │   ├── domain/                      # Models, PlaybackPlanner (pure logic)
│       │   │   ├── ui/
│       │   │   │   ├── MuntaqaRoot.kt           # theme/locale root, nav graph, bottom bar, snackbars
│       │   │   │   ├── components/              # VideoCard, Thumbnail, VideoActionsSheet, shared UI
│       │   │   │   ├── feed/                    # VideoFeedScreen, PlayerViewModel, FeedController,
│       │   │   │   │                            # PlayerQueueStore, PermissionGate
│       │   │   │   ├── library/                 # LibraryScreen + LibraryViewModel
│       │   │   │   ├── settings/                # Settings, ManageLibrary, About screens + ViewModels
│       │   │   │   └── theme/                   # Color, Type, Theme
│       │   │   └── util/                        # Formatters, Context extensions
│       │   └── res/                             # strings (ar + values-en), theme, fonts, icons, logo
│       └── test/java/com/muntaqa/app/
│           ├── domain/PlaybackPlannerTest.kt    # 26 tests: cycles, modes, persistence, speeds, resume
│           └── util/FormattersTest.kt           # 5 tests: duration, speed, count, date, percent
├── docs/screenshots/                            # screenshots used in this README
├── gradle/                                      # version catalog + wrapper
├── keystore/muntaqa-release.jks                 # self-signed release keystore (see below)
├── keystore.properties                          # keystore credentials (see below)
├── release/
│   ├── Muntaqa-1.0.0-debug.apk                  # installable debug build (id com.muntaqa.app.debug)
│   └── Muntaqa-1.0.0-release.apk                # signed, minified release build (id com.muntaqa.app)
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
└── README.md
```

---

## Building from source

### Requirements

- **JDK 17** (the project compiles with `sourceCompatibility` / `targetCompatibility` 17 and
  `jvmTarget = 17`).
- **Android SDK Platform 35** and **Build-Tools 35.0.0** (or newer 35.x).
- **Gradle 8.11.1** — either through the included wrapper (`./gradlew` / `gradlew.bat`) or a local
  Gradle 8.11.1 installation.
- `local.properties` with `sdk.dir=...` pointing at your Android SDK (already present in this
  workspace; do not commit it).

### Build commands

```bash
# Debug APK  -> app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleDebug

# Release APK (R8 minify + resource shrinking + signing) -> app/build/outputs/apk/release/app-release.apk
./gradlew assembleRelease

# JVM unit tests
./gradlew testDebugUnitTest
```

On Windows use `gradlew.bat` instead of `./gradlew`.

### Two environment notes for this workspace

1. **Non-ASCII project path.** The project folder is named `مُنتقى`, so the path contains Arabic
   characters. `gradle.properties` therefore enables `android.overridePathCheck=true` (AGP prints an
   experimental-option warning; the build is unaffected). If `gradlew.bat` cannot find
   `GradleWrapperMain` from this path on your machine, call a local Gradle 8.11.1 directly, e.g.:

   ```powershell
   & "C:\path\to\gradle-8.11.1\bin\gradle.bat" assembleDebug
   ```

   Building from an ASCII-only path (for example `C:\projects\muntaqa`) avoids both quirks entirely.

2. **Unit tests on Windows with a non-ASCII path.** Gradle launches its test worker with a long
   classpath passed through an `@argfile`. On a Windows machine whose ANSI code page cannot represent
   Arabic (for example Cp1252), the JDK 17 launcher reads that file with the wrong encoding and the
   test worker cannot find the test classes (`ClassNotFoundException` on `initializationError`). The
   tests themselves are fine: they pass when the project lives under an ASCII path, on Linux/macOS,
   or when run directly. In this workspace they were verified with JUnit directly:

   ```
   OK (31 tests)
   ```

---

## Installing the APKs

The `release/` folder at the project root contains both ready-to-install builds:

| File | Package id | Size | Notes |
|---|---|---|---|
| `release/Muntaqa-1.0.0-release.apk` | `com.muntaqa.app` | ~5.4 MB | Signed with the release key, R8-minified, resource-shrunk. Recommended. |
| `release/Muntaqa-1.0.0-debug.apk` | `com.muntaqa.app.debug` | ~66 MB | Debuggable, unminified. Installs alongside the release build. |

Because the debug build uses a `.debug` application id suffix, both APKs can be installed at the same
time without conflicts.

### Via ADB

```bash
adb install -r release/Muntaqa-1.0.0-release.apk
# or
adb install -r release/Muntaqa-1.0.0-debug.apk
```

### On the device

Copy the APK to the phone (USB, Bluetooth, file manager), tap it and allow "Install unknown apps"
for the file manager when prompted. The app appears in the launcher as **مُنتقى**.

On first launch, tap **السماح بالوصول إلى الفيديوهات** ("Allow access to videos") and choose
"Allow all" (or "Allow limited access" to hand-pick videos).

---

## Release build and signing

- Release builds enable `isMinifyEnabled = true` and `isShrinkResources = true` with
  `proguard-android-optimize.txt` plus `app/proguard-rules.pro` (which keeps Room's generated
  `MuntaqaDatabase_Impl`).
- `keystore/muntaqa-release.jks` is a **self-signed personal release key** (alias `muntaqa`); its
  credentials are read from `keystore.properties` at build time. It exists so that the supplied
  `Muntaqa-1.0.0-release.apk` is a properly signed, upgradeable release build.
- For distribution on Google Play, generate your own keystore, update `keystore.properties`, and keep
  both files private (they are not needed to build debug APKs; if `keystore.properties` is missing the
  release build falls back to the debug signing config).
- Verify a build with:

  ```bash
  apksigner verify --print-certs release/Muntaqa-1.0.0-release.apk
  aapt2 dump badging release/Muntaqa-1.0.0-release.apk | grep -E "package|uses-permission"
  ```

  The release APK reports `package: name='com.muntaqa.app' versionCode='1' versionName='1.0.0'`,
  `minSdk 29`, `targetSdk 35`, and only the three media permissions listed above.

---

## Testing

### Unit tests (31, all passing)

`app/src/test/java/com/muntaqa/app/`

- **`PlaybackPlannerTest`** — cycle contains every eligible video exactly once; unwatched videos come
  first; the avoided video never opens a cycle across 200 seeds; a single unwatched video is placed
  last; a single eligible video repeats; "Unwatched" mode never returns watched videos and is empty
  when everything is watched; "Recently watched" ordering skips never-watched videos and avoids the
  most recent one; restoring a persisted cycle drops removed ids, promotes a new current when needed,
  ignores cycles from other modes and rebuilds when empty; extending a cycle never repeats the
  current video; a simulated 4-cycle run over 9 videos has no adjacent repeats and a full permutation
  per cycle; a simulated restart continues from the persisted position; eligibility rules; speed
  snapping and supported speeds; resume-point rules; title cleanup.
- **`FormattersTest`** — duration formatting (`0:00`, `0:07`, `1:05`, `59:59`, `1:00:00`, `2:03:04`),
  speed labels (`1×`, `2×`, `0.75×`, `1.25×`, `1.5×`), count formatting with locale separators, date
  formatting (empty for non-positive values, English and Arabic output), percent clamping.

### Manual QA on an Android 15 (API 35) emulator

The following flows were exercised on the emulator with both the debug and the release (R8) builds,
using a sample library of nine videos (portrait, landscape, square, short and a corrupted 29-byte
file) spread across `DCIM/Camera`, `Movies` and `Download`:

- Onboarding gate → system permission dialog → **Allow all**, **Allow limited access** (system picker
  with two videos selected), and denied/permanently-denied states.
- Partial-access banner in the library and in Manage Library; access card states.
- Home feed: autoplay, poster→video hand-off, tap to pause/resume, replay, swipe navigation, landscape
  letterboxing, speed change, volume pill, favorite / save / watched toggles, actions sheet, details
  dialog, exclude, reset watch status.
- Random cycle behavior across swipes and app restarts; playback mode sheet (Random / Unwatched /
  Recently watched); mode persisted from Settings.
- Daily limit: enable, pick 5, watch to the limit, limit wall, "Change limit" sheet, back to unlimited.
- Library: filters with counts, search, sort, grid/list toggle, watched badges, refresh snackbar,
  corrupted file placeholder, folder names.
- Favorites: favorite from the feed, list, search, open direct player, back.
- Direct player: top bar with back, hidden bottom navigation, swipe through the queue.
- Settings: language switch Arabic ↔ English (including sheets/dialogs in the new language), theme
  System / Light / Dark, start muted, library refresh, manage folders, reset history, clear cache,
  About screen, privacy note and version footer.
- Release build: launch, permission flow, partial access, playback without `ACCESS_NETWORK_STATE`,
  Room database access under R8, About screen with version.

---

## Notes and limitations

- **Discovery is MediaStore-based.** Videos are found through Android's media index. A file that is
  not indexed yet (for example a freshly copied file in a folder without a media scanner) appears
  after the system indexes it or after "Refresh library".
- **No file modification.** Renaming, moving, deleting, trimming or exporting videos is intentionally
  out of scope; share opens the system share sheet with the original content URI.
- **Codec support follows the device.** Unsupported or corrupted files are skipped with a clear
  message instead of crashing.
- **Language switching restarts the Activity.** The new language is applied by a clean relaunch that
  returns to the Settings tab (Android's `recreate()` does not reliably preserve edge-to-edge layout
  on Android 15).
- **Daily limit** counts videos you finish watching or explicitly mark as watched; the limit resets at
  local midnight. Changing the limit from the wall is allowed by design — it is a gentle intention
  tool, not a lock.
- **RTL/LTR** — the interface follows the app language; system dialogs (such as the permission
  prompt) follow the device language.
- **Backup** is disabled (`android:allowBackup="false"`) so the app's private state is not copied to
  cloud backups.

---

<p align="center"><sub>مُنتقى — مكتبتك الشخصية من الفيديوهات القصيرة. Private by design, offline by default.</sub></p>
