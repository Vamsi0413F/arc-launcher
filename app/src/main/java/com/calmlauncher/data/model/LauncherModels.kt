package com.calmlauncher.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class GlassStyle {
    CLEAR,
    TINTED,
    SOLID
}

@Serializable
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

@Serializable
enum class FontSizeOption {
    SMALL,
    MEDIUM,
    LARGE
}

@Serializable
enum class FontStyleOption {
    SYSTEM,
    SANS,
    SERIF,
    MONO
}

@Serializable
enum class ClockSizeOption {
    COMPACT,
    MEDIUM,
    LARGE
}

@Serializable
enum class DateFormatOption {
    FULL,       // Friday, 27 November
    SHORT,      // Fri, 27 Nov
    NUMERIC     // 27/11/2026
}

@Serializable
enum class IconStyle {
    TINTED,
    MONO,
    ORIGINAL
}

@Serializable
enum class IconShape {
    ROUNDED_SQUARE,
    CIRCLE,
    SQUIRCLE,
    SYSTEM
}

@Serializable
enum class IconSize {
    SMALL,
    MEDIUM,
    LARGE
}

@Serializable
enum class RowSpacing {
    COMPACT,
    NORMAL,
    ROOMY
}

@Serializable
enum class ScrollerSide {
    LEFT,
    RIGHT
}

@Serializable
enum class ScrollerSize {
    SMALL,
    MEDIUM,
    LARGE
}

@Serializable
enum class AnimationSpeed {
    RELAXED,
    NORMAL,
    SNAPPY
}

@Serializable
enum class HapticStrength {
    LIGHT,
    MEDIUM,
    STRONG
}

@Serializable
enum class WeatherUnits {
    CELSIUS,
    FAHRENHEIT
}

@Serializable
enum class GestureSlot(val displayName: String) {
    SWIPE_DOWN_LEFT("Swipe down on left"),
    SWIPE_DOWN_RIGHT("Swipe down on right"),
    SWIPE_UP_MIDDLE("Swipe up from middle"),
    DOUBLE_TAP_EMPTY("Double-tap empty space"),
    TWO_FINGER_SWIPE_UP("Two-finger swipe up")
}

@Serializable
sealed class GestureAction {
    @Serializable
    data object OpenControlPane : GestureAction()

    @Serializable
    data object OpenNotifications : GestureAction()

    @Serializable
    data object OpenSearch : GestureAction()

    @Serializable
    data object OpenHiddenApps : GestureAction()

    @Serializable
    data object LockScreen : GestureAction()

    @Serializable
    data object OpenRecents : GestureAction()

    @Serializable
    data class LaunchApp(val packageName: String, val appLabel: String) : GestureAction()

    @Serializable
    data object Nothing : GestureAction()

    fun displayLabel(): String = when (this) {
        is OpenControlPane -> "Control pane"
        is OpenNotifications -> "Notifications"
        is OpenSearch -> "Search"
        is OpenHiddenApps -> "Hidden apps"
        is LockScreen -> "Lock screen"
        is OpenRecents -> "Recents"
        is LaunchApp -> "Open $appLabel"
        is Nothing -> "Nothing"
    }
}

@Serializable
enum class ControlCategory(val title: String) {
    CONNECTIVITY("CONNECTIVITY"),
    DISPLAY("DISPLAY"),
    SOUND("SOUND"),
    UTILITIES("UTILITIES"),
    BATTERY("BATTERY"),
    FOCUS("FOCUS")
}

@Serializable
enum class ControlTileType(
    val label: String,
    val spanCols: Int,
    val spanRows: Int,
    val category: ControlCategory? = null
) {
    // Core structural tiles (removable in Edit mode)
    CONNECTIVITY_CLUSTER("Connectivity", 2, 2, null),
    BRIGHTNESS_SLIDER("Brightness", 1, 2, null),
    VOLUME_SLIDER("Volume", 1, 2, null),

    // Connectivity
    HOTSPOT("Hotspot", 1, 1, ControlCategory.CONNECTIVITY),
    NFC("NFC", 1, 1, ControlCategory.CONNECTIVITY),
    LOCATION("Location", 1, 1, ControlCategory.CONNECTIVITY),
    VPN("VPN", 1, 1, ControlCategory.CONNECTIVITY),
    CAST("Cast", 1, 1, ControlCategory.CONNECTIVITY),
    QUICK_SHARE("Quick Share", 1, 1, ControlCategory.CONNECTIVITY),

    // Display
    DARK_MODE("Dark mode", 1, 1, ControlCategory.DISPLAY),
    NIGHT_LIGHT("Night light", 1, 1, ControlCategory.DISPLAY),
    AUTO_ROTATE("Auto-rotate", 1, 1, ControlCategory.DISPLAY),
    SCREEN_RECORD("Screen record", 1, 1, ControlCategory.DISPLAY),
    SCREENSHOT("Screenshot", 1, 1, ControlCategory.DISPLAY),
    SCREEN_OFF("Screen off", 1, 1, ControlCategory.DISPLAY),

    // Sound
    DND("Do not disturb", 1, 1, ControlCategory.SOUND),
    SILENT("Silent", 1, 1, ControlCategory.SOUND),
    VIBRATE("Vibrate", 1, 1, ControlCategory.SOUND),
    EQUALIZER("Equalizer", 1, 1, ControlCategory.SOUND),

    // Utilities
    FLASHLIGHT("Flashlight", 1, 1, ControlCategory.UTILITIES),
    CAMERA("Camera", 1, 1, ControlCategory.UTILITIES),
    QR_SCANNER("QR scanner", 1, 1, ControlCategory.UTILITIES),
    TIMER("Timer", 1, 1, ControlCategory.UTILITIES),
    ALARM("Alarm", 1, 1, ControlCategory.UTILITIES),
    STOPWATCH("Stopwatch", 1, 1, ControlCategory.UTILITIES),
    CALCULATOR("Calculator", 1, 1, ControlCategory.UTILITIES),
    RECORDER("Recorder", 1, 1, ControlCategory.UTILITIES),
    WALLET("Wallet", 1, 1, ControlCategory.UTILITIES),

    // Battery
    BATTERY_SAVER("Battery saver", 1, 1, ControlCategory.BATTERY),
    DATA_SAVER("Data saver", 1, 1, ControlCategory.BATTERY),

    // Focus
    FOCUS_MODE("Focus mode", 1, 1, ControlCategory.FOCUS),
    REELS_BLOCKER("Reels blocker", 1, 1, ControlCategory.FOCUS),
    GRAYSCALE("Grayscale", 1, 1, ControlCategory.FOCUS)
}

@Serializable
enum class LauncherPreset(val title: String, val subtitle: String) {
    MINIMAL("Minimal", "Text-only, compact spacing, no section letters"),
    CLASSIC("Classic", "Tinted glass, small icons, balanced defaults"),
    FOCUS("Focus", "Solid strip, hidden dots, muted monochrome"),
    POWER_USER("Power User", "Roomy spacing, large scroller, snappy animations")
}

@Serializable
data class LauncherSettings(
    val setupCompleted: Boolean = false,
    val allowLandscapeOnTablet: Boolean = false,

    // Theme & Typography
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentAuto: Boolean = true,
    val customAccentArgb: Long = 0xFFC8577AL,
    val fontSize: FontSizeOption = FontSizeOption.SMALL,
    val fontStyle: FontStyleOption = FontStyleOption.SYSTEM,
    val clockSize: ClockSizeOption = ClockSizeOption.LARGE,
    val is24HourClock: Boolean = true,
    val dateFormat: DateFormatOption = DateFormatOption.FULL,

    // Top Area & Glass Strip
    val showDate: Boolean = true,
    val showWeather: Boolean = true,
    val showBattery: Boolean = true,
    val showScreenTime: Boolean = true,
    val weatherUnits: WeatherUnits = WeatherUnits.CELSIUS,
    val weatherAutoLocation: Boolean = true,
    val weatherFixedCity: String = "Chennai",
    val glassStyle: GlassStyle = GlassStyle.TINTED,
    val glassBlurRadius: Int = 14, // 0..30
    val glassTintPercent: Int = 38, // 5..85
    val glassColorAuto: Boolean = true,
    val glassCustomColorArgb: Long = 0xFFC8577AL,

    // App List & Icons
    val showSectionLetters: Boolean = true,
    val rowSpacing: RowSpacing = RowSpacing.NORMAL,
    val hideIcons: Boolean = false,
    val iconStyle: IconStyle = IconStyle.TINTED,
    val iconShape: IconShape = IconShape.ROUNDED_SQUARE,
    val iconSize: IconSize = IconSize.SMALL,
    val selectedIconPackPackage: String? = null,
    val showNotificationDots: Boolean = true,

    // Alphabet Scroller
    val scrollerSide: ScrollerSide = ScrollerSide.RIGHT,
    val scrollerSize: ScrollerSize = ScrollerSize.MEDIUM,
    val scrollerCurveDepth: Int = 60, // 20..100
    val scrollerLetterSizeSp: Int = 9, // 8..13
    val scrollerHighlightAuto: Boolean = true,
    val scrollerHighlightColorArgb: Long = 0xFF3F7FE0L,
    val scrollerAnimationSpeed: AnimationSpeed = AnimationSpeed.NORMAL,
    val scrollerHapticsEnabled: Boolean = true,
    val scrollerHapticStrength: HapticStrength = HapticStrength.MEDIUM,

    // Hidden apps
    val showHiddenInExactSearch: Boolean = false,
    val showPrivateSpaceSection: Boolean = true,

    // Gestures mapping table
    val gestureMap: Map<GestureSlot, GestureAction> = defaultGestureMap(),

    // Control pane tiles (Music is always pinned at top, not in this list)
    val controlPaneTiles: List<ControlTileType> = defaultControlPaneTiles(),
    val reelsBlockerActive: Boolean = false,

    // Settings UI mode
    val advancedSettingsVisible: Boolean = false
) {
    companion object {
        fun defaultGestureMap(): Map<GestureSlot, GestureAction> = mapOf(
            GestureSlot.SWIPE_DOWN_LEFT to GestureAction.OpenControlPane,
            GestureSlot.SWIPE_DOWN_RIGHT to GestureAction.OpenNotifications,
            GestureSlot.SWIPE_UP_MIDDLE to GestureAction.OpenSearch,
            GestureSlot.DOUBLE_TAP_EMPTY to GestureAction.LockScreen,
            GestureSlot.TWO_FINGER_SWIPE_UP to GestureAction.OpenHiddenApps
        )

        fun defaultControlPaneTiles(): List<ControlTileType> = listOf(
            ControlTileType.CONNECTIVITY_CLUSTER,
            ControlTileType.BRIGHTNESS_SLIDER,
            ControlTileType.VOLUME_SLIDER,
            ControlTileType.FLASHLIGHT,
            ControlTileType.DND,
            ControlTileType.AUTO_ROTATE,
            ControlTileType.CAMERA
        )
    }
}

data class AppInfo(
    val packageName: String,
    val activityName: String,
    val label: String,
    val userSerialNumber: Long = 0L,
    val isWorkProfile: Boolean = false,
    val isPrivateSpace: Boolean = false,
    val customLabel: String? = null,
    val customIconKey: String? = null,
    val isHidden: Boolean = false,
    val unreadCount: Int = 0,
    val launchCount: Int = 0
) {
    val effectiveLabel: String
        get() = customLabel?.takeIf { it.isNotBlank() } ?: label

    val uniqueKey: String
        get() = "$packageName/$activityName/$userSerialNumber"
}

data class LauncherNotification(
    val key: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val text: String,
    val timestampMillis: Long,
    val canReply: Boolean = false
)

data class MediaPlaybackState(
    val title: String,
    val artist: String,
    val isPlaying: Boolean,
    val positionMs: Long,
    val durationMs: Long,
    val packageName: String? = null,
    val hasActiveSession: Boolean = false
)

data class WeatherInfo(
    val temperatureCelsius: Int,
    val condition: String,
    val locationName: String
) {
    fun formattedTemp(units: WeatherUnits): String {
        val value = if (units == WeatherUnits.CELSIUS) {
            temperatureCelsius
        } else {
            (temperatureCelsius * 9 / 5) + 32
        }
        return "$value°"
    }
}
