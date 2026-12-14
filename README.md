# Olo

**Olo** is a minimal, pure UI-layer Android home launcher designed for speed, legibility, and strict privacy. It runs no background services, makes no network requests, and requests only the permissions Android requires to list your installed apps and Private Space.

> [!IMPORTANT]
> **Only tested on Google Pixel 9 Pro.** Other devices and Android OEM skins are untested.

<div align=center>
<img width="574" alt="olo" src="https://github.com/user-attachments/assets/c62da670-c4de-4469-bcc7-040cdbb25705" />
</div>

## Features

- **Favorites-Only Home Screen**: Keeps your home screen calm with a clean Clock/Date header and your pinned apps. Long-press any app to add or remove it from favorites.
- **Smooth A–Z Wave Scrubber**: Slide along the right edge to browse all installed apps with an animated wave curve, haptic tick feedback, and scroll-synced letter highlighting.
- **Google Private Space Support (Android 15+)**: When Olo is set as your default launcher, scroll to the bottom of All Apps to unlock/lock your Pixel's Private Space using your device PIN or biometrics and launch Private Space apps directly.
- **Swipe Right-to-Left Theme Switching**: Swipe right-to-left anywhere on the home screen to cycle through your enabled theme templates with matching adaptive icon styling:
  - **Wallpaper** — Transparent over your system wallpaper with full-color icons
  - **Obsidian (Monochrome)** — Deep OLED black with grayscale icons
  - **Paper (Light)** — Warm light background with dark system bars and monochrome icons
  - **Sage** — Deep forest-sage palette with sage-tinted icons
  - **Midnight** — Deep slate-navy palette with cool-blue tinted icons
  - **Amber** — Warm charcoal palette with amber-tinted icons
  - **Minimal Dots** — Wallpaper-backed with clean dot indicators instead of app icons
- **Olo Settings** (long-press the Clock/Date header or tap **Olo settings** in an app's long-press menu):
  - Adjust the **A–Z Wave Curve** depth (`0–52 dp`).
  - Enable/disable themes in the swipe cycle or **+ Add Custom Template** (custom background, accent/icon tint, and icon style).
  - Set **Olo** as your default launcher.
- **Instant App Search**: Tap the search icon in the bottom-right to filter installed apps immediately.
- **At-a-Glance Shortcuts**: Tap the clock to open Alarms, or tap the date to open Calendar.

## Privacy & Security

Olo is strictly a UI layer:

- **Minimal Permissions**: Declares only `android.permission.QUERY_ALL_PACKAGES` (required on Android 11+ to query launchable apps) and `android.permission.ACCESS_HIDDEN_PROFILES` (required on Android 15+ to show Private Space when Olo is the default launcher).
- **Zero Network Access**: No `INTERNET` or `ACCESS_NETWORK_STATE` permission.
- **Zero Background Work**: No foreground/background services, `WorkManager` jobs, broadcast receivers, analytics, crash reporters, or usage-stats tracking.
- **No Cloud Backup**: `android:allowBackup="false"`; favorites, custom templates, and preferences stay strictly in local `SharedPreferences`.

## Download & Install

1. Download `olo-debug.apk` (and optionally `olo-debug.apk.sha256`) from the [Rolling Release](https://github.com/Chintanpatel24/Olo/releases/tag/rolling).
2. *(Optional)* Verify the checksum:
   ```bash
   sha256sum -c olo-debug.apk.sha256
   ```
3. Install `olo-debug.apk` on your Google Pixel 9 Pro.
4. Accept the prompt to set **Olo** as your default launcher (or go to **Settings → Apps → Default apps → Home app**).

## Build from Source

Requires JDK 17 and Android SDK (API 35):

```bash
gradle assembleDebug --no-daemon
```

The output APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.
