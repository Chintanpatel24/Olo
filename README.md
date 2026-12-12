# Olo

**Olo** is a minimal, pure UI-layer Android home launcher designed for speed, legibility, and strict privacy. It runs no background services, makes no network requests, and requests only the single permission Android requires to list your installed apps.

## Features

- **Favorites-Only Home Screen**: Keeps your home screen calm with a clean Clock/Date header and your pinned apps. Long-press any app to add or remove it from favorites.
- **Smooth A–Z Wave Scrubber**: Slide along the right edge to browse all installed apps with an animated wave curve, haptic tick feedback, and scroll-synced letter highlighting.
- **7 Built-In Themes with Adaptive Icon Styling**: Tap the palette icon (bottom-right) or long-press the clock header to switch themes. Icons automatically adapt to match each theme:
  - **Wallpaper** — Transparent over your system wallpaper with full-color icons
  - **Obsidian (Monochrome)** — Deep OLED black with grayscale icons
  - **Paper (Light)** — Warm light background with dark system bars and monochrome icons
  - **Sage** — Deep forest-sage palette with sage-tinted icons
  - **Midnight** — Deep slate-navy palette with cool-blue tinted icons
  - **Amber** — Warm charcoal palette with amber-tinted icons
  - **Minimal Dots** — Wallpaper-backed with clean dot indicators instead of app icons
- **Instant App Search**: Tap the search icon in the bottom-right to filter installed apps immediately.
- **At-a-Glance Shortcuts**: Tap the clock to open Alarms, or tap the date to open Calendar.

## Privacy & Security

Olo is strictly a UI layer:

- **Single Permission**: Declares only `android.permission.QUERY_ALL_PACKAGES` (required on Android 11+ to query launchable apps).
- **Zero Network Access**: No `INTERNET` or `ACCESS_NETWORK_STATE` permission.
- **Zero Background Work**: No foreground/background services, `WorkManager` jobs, broadcast receivers, analytics, crash reporters, or usage-stats tracking.
- **No Cloud Backup**: `android:allowBackup="false"`; favorites and theme preferences stay strictly in local `SharedPreferences`.

## Download & Install

1. Download `olo-debug.apk` (and optionally `olo-debug.apk.sha256`) from the [Rolling Release](https://github.com/Chintanpatel24/Olo/releases/tag/rolling).
2. *(Optional)* Verify the checksum:
   ```bash
   sha256sum -c olo-debug.apk.sha256
   ```
3. Install `olo-debug.apk` on your Android device.
4. Set **Olo** as your default launcher in **Settings → Apps → Default apps → Home app**.

## Build from Source

Requires JDK 17 and Android SDK (API 35):

```bash
gradle assembleDebug --no-daemon
```

The output APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.
