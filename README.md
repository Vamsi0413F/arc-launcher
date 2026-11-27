<p align="center">
  <img src="docs/logo.svg" width="96" height="96" alt="Arc Launcher Logo" />
</p>

# Arc Launcher

A minimalist, one-handed, highly customizable Android home-screen launcher built in **Kotlin** and **Jetpack Compose**, inspired by Niagara Launcher.

## Features

- **Home Screen**: Date & large clock, macOS-style glass strip (weather with location, battery, screen time today), single-column A–Z app list via `LauncherApps` with work-profile and Android 15+ Private Space support.
- **Glass Strip Styles**: Clear, Tinted (default), and Solid with configurable Blur, Tint %, and Auto/custom colour backed by a downscaled blurred wallpaper bitmap.
- **Straight-to-Wheel Alphabet Scroller**: Straight vertical line at rest; rolls into a circular wheel/arc on press/drag with a floating highlight bubble, configurable haptic ticks, left/right side, and `systemGestureExclusionRects` to avoid back-gesture conflicts.
- **Two-Way Notifications & Control Pane**: Swipe down on left for Control Pane (pinned Music Player with Last-Played Resume, connectivity cluster, brightness & volume vertical sliders, Edit mode with jiggle, remove `−`, and 30-tile Add Controls library) and swipe down on right for Notifications (grouped, swipe-to-dismiss, inline reply, hidden-app filtering); swipe sideways to switch between them.
- **Hidden Apps**: Biometric-locked (`BiometricPrompt`) with immediate re-lock on leaving, pinned expandable notification bar, Manage checklist, 4-second Undo on unhide, and honest platform-limit notice.
- **Swipe-Up Search**: Auto-focused keyboard, Frequent apps empty state, Quick Math answers, Apps, Contacts (Call/Message), System Settings, Play Store row (elevated when no matching app is installed), and Web fallback.
- **First-Time Setup & Full Settings**: 7-step skippable onboarding (except setting as Home) with live Look preview, searchable Settings, Basic/Advanced split, Presets (`Minimal`, `Classic`, `Focus`, `Power User`), and JSON backup/restore/reset.

## Setup & Build

1. Open the project in **Android Studio** (or build from CLI with JDK 17+ and Android SDK 35).
2. Run unit tests and build debug APK:
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```
3. Install on a device or emulator:
   ```bash
   ./gradlew installDebug
   ```
4. Press the Home button and select **Arc Launcher** as your default Home app (or complete the first-time setup flow).

## Design References

All original HTML mockups and design specification notes are organized in [`references/`](references/).

## Permissions Explained

All permissions except setting Calm Launcher as the Home app are optional and can be skipped during setup:

- **Notification Access (`BIND_NOTIFICATION_LISTENER_SERVICE`)**: Powers the in-launcher Notifications page, app icon unread dots, hidden-app notification bar, and Control Pane music player (`MediaSessionManager`).
- **Accessibility Service (`BIND_ACCESSIBILITY_SERVICE`)**: Enables double-tap empty space to lock the screen (`GLOBAL_ACTION_LOCK_SCREEN`, Android 9+) and Recents on 3-button navigation. Never reads screen content or keystrokes.
- **Location (`ACCESS_COARSE_LOCATION`)**: Fetches local weather for the top glass strip (falls back to a user-chosen fixed city).
- **Usage Access (`PACKAGE_USAGE_STATS`)**: Displays today's screen time in the top glass strip.
- **Modify System Settings (`WRITE_SETTINGS`)**: Allows the Control Pane brightness slider and Auto-rotate toggle to update system settings.
- **Contacts (`READ_CONTACTS`)**: Shows matching contacts with Call and Message buttons in Swipe-up Search.
- **Biometric (`USE_BIOMETRIC`)**: Locks Hidden Apps and Private Space.

## Architecture

- `com.calmlauncher.data`: `LauncherModels`, Room `LauncherDatabase`/`AppOverrideDao`, `SettingsDataStore`, `AppRepository` (`LauncherApps` + `LauncherApps.Callback`).
- `com.calmlauncher.domain`: Pure unit-tested `AppListGrouping`, `ScrollerMath`, `GestureRouter`, `MathEvaluator`.
- `com.calmlauncher.service`: `LauncherNotificationListenerService`, `LauncherAccessibilityService`, `IconLoader`, `WallpaperHelper`, `WeatherBatteryUsageProvider`, `SystemActionsHelper`.
- `com.calmlauncher.ui`: `HomeScreen`, `AlphabetScroller`, `GlassSurface`, `AppIconView`, `PaneAndNotificationsOverlay`, `NotificationsPage`, `ControlPanePage`, `HiddenAppsScreen`, `SearchOverlay`, `SettingsScreen`, `FirstTimeSetupScreen`.
