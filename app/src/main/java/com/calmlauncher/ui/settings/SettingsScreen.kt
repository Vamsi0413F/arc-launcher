package com.calmlauncher.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Abc
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.List
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Photo
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calmlauncher.data.model.AnimationSpeed
import com.calmlauncher.data.model.AppInfo
import com.calmlauncher.data.model.ClockSizeOption
import com.calmlauncher.data.model.DateFormatOption
import com.calmlauncher.data.model.FontSizeOption
import com.calmlauncher.data.model.FontStyleOption
import com.calmlauncher.data.model.GestureAction
import com.calmlauncher.data.model.GestureSlot
import com.calmlauncher.data.model.GlassStyle
import com.calmlauncher.data.model.HapticStrength
import com.calmlauncher.data.model.IconShape
import com.calmlauncher.data.model.IconSize
import com.calmlauncher.data.model.IconStyle
import com.calmlauncher.data.model.LauncherPreset
import com.calmlauncher.data.model.LauncherSettings
import com.calmlauncher.data.model.RowSpacing
import com.calmlauncher.data.model.ScrollerSide
import com.calmlauncher.data.model.ScrollerSize
import com.calmlauncher.data.model.ThemeMode
import com.calmlauncher.data.model.WeatherUnits
import com.calmlauncher.service.IconLoader
import com.calmlauncher.service.SystemActionsHelper
import com.calmlauncher.service.WallpaperHelper
import com.calmlauncher.ui.components.AppIconView
import com.calmlauncher.ui.theme.LocalLauncherTheme
import kotlinx.coroutines.launch

enum class SettingsPage {
    MAIN,
    LOOK_AND_FEEL,
    TEXT_AND_CLOCK,
    ICONS,
    TOP_AREA,
    APP_LIST,
    ALPHABET_SCROLLER,
    GESTURES,
    HIDDEN_APPS_SETTINGS,
    LOCK_SCREEN,
    PRESETS,
    BACKUP_RESET
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: LauncherSettings,
    allApps: List<AppInfo>,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onApplyPreset: (LauncherPreset) -> Unit,
    onExportJson: () -> String,
    onImportJson: (String) -> Unit,
    onResetDefaults: () -> Unit,
    onSetAppHidden: (AppInfo, Boolean) -> Unit,
    onSetAppCustomLabel: (AppInfo, String?) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val theme = LocalLauncherTheme.current

    var currentPage by remember { mutableStateOf(SettingsPage.MAIN) }
    var searchQuery by remember { mutableStateOf("") }
    var editingApp by remember { mutableStateOf<AppInfo?>(null) }
    var editingSlot by remember { mutableStateOf<GestureSlot?>(null) }
    var showImportDialog by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val wallpaperPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val ok = WallpaperHelper.setWallpaperFromUri(context, uri, setLockScreen = false)
                statusMessage = if (ok) "Wallpaper updated" else "Could not update wallpaper"
            }
        }
    }

    val lockWallpaperPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val ok = WallpaperHelper.setWallpaperFromUri(context, uri, setLockScreen = true)
                statusMessage = if (ok) "Lock screen wallpaper updated" else "Could not update lock wallpaper"
            }
        }
    }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF1A1424))
    ) {
        AnimatedContent(
            targetState = currentPage,
            label = "settingsPage",
            modifier = Modifier
                .fillMaxSize()
                .padding(top = statusTop + 12.dp, bottom = navBottom + 12.dp, start = 14.dp, end = 14.dp)
        ) { page ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                if (page == SettingsPage.MAIN) {
                    // Top bar with Back to Home & Basic/Advanced toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onBack)
                                .padding(vertical = 4.dp, horizontal = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Home",
                                tint = theme.softAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Home", color = theme.softAccent, fontSize = 12.sp)
                        }

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .padding(2.dp)
                        ) {
                            val basicSelected = !settings.advancedSettingsVisible
                            Text(
                                text = "Basic",
                                color = if (basicSelected) Color(0xFF4A2350) else Color.White.copy(alpha = 0.7f),
                                fontSize = 10.sp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (basicSelected) theme.softAccent else Color.Transparent)
                                    .clickable { onUpdateSettings { it.copy(advancedSettingsVisible = false) } }
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                            Text(
                                text = "Advanced",
                                color = if (!basicSelected) Color(0xFF4A2350) else Color.White.copy(alpha = 0.7f),
                                fontSize = 10.sp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (!basicSelected) theme.softAccent else Color.Transparent)
                                    .clickable { onUpdateSettings { it.copy(advancedSettingsVisible = true) } }
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Text(
                        text = "Settings",
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(top = 8.dp, bottom = 10.dp)
                    )

                    // Search bar in settings
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .padding(horizontal = 10.dp, vertical = 9.dp)
                    ) {
                        Icon(Icons.Outlined.Search, contentDescription = null, tint = Color.White.copy(alpha = 0.5f), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text("Search settings", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp)
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = TextStyle(color = Color.White, fontSize = 12.sp),
                                cursorBrush = SolidColor(theme.softAccent),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val q = searchQuery.trim()
                    fun matches(title: String, sub: String) =
                        q.isEmpty() || title.contains(q, true) || sub.contains(q, true)

                    // LOOK AND FEEL
                    SettingsSectionLabel("LOOK AND FEEL")
                    SettingsCard {
                        if (matches("Wallpaper and theme", "Dark Light System Accent")) {
                            SettingsNavRow(
                                icon = Icons.Outlined.Photo,
                                title = "Wallpaper and theme",
                                subtitle = "${settings.themeMode.name.lowercase().replaceFirstChar { it.uppercase() }} · ${if (settings.accentAuto) "Auto accent" else "Custom accent"}",
                                onClick = { currentPage = SettingsPage.LOOK_AND_FEEL }
                            )
                        }
                        if (matches("Text and clock", "Font size style 24 hour date")) {
                            SettingsDivider()
                            SettingsNavRow(
                                icon = Icons.Outlined.TextFields,
                                title = "Text and clock",
                                subtitle = "${settings.fontSize.name.lowercase().replaceFirstChar { it.uppercase() }} · ${if (settings.is24HourClock) "24 hour" else "12 hour"}",
                                onClick = { currentPage = SettingsPage.TEXT_AND_CLOCK }
                            )
                        }
                        if (matches("Icons", "Tinted Mono Original Shape Size Pack")) {
                            SettingsDivider()
                            SettingsNavRow(
                                icon = Icons.Outlined.Apps,
                                title = "Icons",
                                subtitle = if (settings.hideIcons) "Hidden (text only)" else settings.iconStyle.name.lowercase().replaceFirstChar { it.uppercase() },
                                onClick = { currentPage = SettingsPage.ICONS }
                            )
                        }
                    }

                    // HOME
                    SettingsSectionLabel("HOME")
                    SettingsCard {
                        if (matches("Top area", "Date Weather Battery Screen time Glass strip Blur Tint")) {
                            SettingsNavRow(
                                icon = Icons.Outlined.ViewAgenda,
                                title = "Top area",
                                subtitle = "${settings.glassStyle.name.lowercase().replaceFirstChar { it.uppercase() }} glass",
                                onClick = { currentPage = SettingsPage.TOP_AREA }
                            )
                        }
                        if (matches("App list", "Hide rename section letters spacing dots")) {
                            SettingsDivider()
                            SettingsNavRow(
                                icon = Icons.Outlined.List,
                                title = "App list",
                                subtitle = "${if (settings.showSectionLetters) "Letters shown" else "Letters hidden"} · ${settings.rowSpacing.name.lowercase().replaceFirstChar { it.uppercase() }} spacing",
                                onClick = { currentPage = SettingsPage.APP_LIST }
                            )
                        }
                        if (matches("Alphabet scroller", "Side Left Right Wheel Haptics")) {
                            SettingsDivider()
                            SettingsNavRow(
                                icon = Icons.Outlined.Abc,
                                title = "Alphabet scroller",
                                subtitle = "${settings.scrollerSide.name.lowercase().replaceFirstChar { it.uppercase() }} · Haptics ${if (settings.scrollerHapticsEnabled) "on" else "off"}",
                                onClick = { currentPage = SettingsPage.ALPHABET_SCROLLER }
                            )
                        }
                    }

                    // BEHAVIOUR
                    SettingsSectionLabel("BEHAVIOUR")
                    SettingsCard {
                        if (matches("Gestures", "Swipe down up double tap two finger")) {
                            SettingsNavRow(
                                icon = Icons.Outlined.Gesture,
                                title = "Gestures",
                                subtitle = "Tap to customize actions",
                                onClick = { currentPage = SettingsPage.GESTURES }
                            )
                        }
                        if (matches("Hidden apps", "Exact name search Private space")) {
                            SettingsDivider()
                            SettingsNavRow(
                                icon = Icons.Outlined.VisibilityOff,
                                title = "Hidden apps",
                                subtitle = "${allApps.count { it.isHidden }} hidden · Locked",
                                onClick = { currentPage = SettingsPage.HIDDEN_APPS_SETTINGS }
                            )
                        }
                        if (matches("Lock screen", "Wallpaper system editor")) {
                            SettingsDivider()
                            SettingsNavRow(
                                icon = Icons.Outlined.Lock,
                                title = "Lock screen",
                                subtitle = "System-owned · Wallpaper shortcut",
                                onClick = { currentPage = SettingsPage.LOCK_SCREEN }
                            )
                        }
                    }

                    SettingsCard {
                        if (matches("Presets", "Minimal Classic Focus Power User")) {
                            SettingsNavRow(
                                icon = Icons.Outlined.AutoFixHigh,
                                title = "Presets",
                                subtitle = "Minimal, Classic, Focus, Power User",
                                onClick = { currentPage = SettingsPage.PRESETS }
                            )
                        }
                        if (matches("Backup and reset", "Export JSON restore default")) {
                            SettingsDivider()
                            SettingsNavRow(
                                icon = Icons.Outlined.CloudUpload,
                                title = "Backup and reset",
                                subtitle = "Export, import, or restore defaults",
                                onClick = { currentPage = SettingsPage.BACKUP_RESET }
                            )
                        }
                    }
                } else {
                    // Sub-page back header
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { currentPage = SettingsPage.MAIN }
                            .padding(vertical = 4.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = theme.softAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Settings", color = theme.softAccent, fontSize = 12.sp)
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    when (page) {
                        SettingsPage.LOOK_AND_FEEL -> {
                            SubPageTitle("Wallpaper and theme")
                            SettingsCard {
                                SettingsActionRow("Pick home wallpaper", "Choose an image from your phone") {
                                    wallpaperPicker.launch("image/*")
                                }
                                SettingsDivider()
                                SettingsSegmentedRow(
                                    title = "Theme",
                                    options = listOf("System" to ThemeMode.SYSTEM, "Light" to ThemeMode.LIGHT, "Dark" to ThemeMode.DARK),
                                    selected = settings.themeMode,
                                    onSelect = { m -> onUpdateSettings { it.copy(themeMode = m) } }
                                )
                                SettingsDivider()
                                SettingsToggleRow(
                                    title = "Auto accent from wallpaper",
                                    checked = settings.accentAuto,
                                    onCheckedChange = { c -> onUpdateSettings { it.copy(accentAuto = c) } }
                                )
                            }
                            if (settings.advancedSettingsVisible) {
                                SettingsSectionLabel("ORIENTATION")
                                SettingsCard {
                                    SettingsToggleRow(
                                        title = "Allow landscape on tablets",
                                        checked = settings.allowLandscapeOnTablet,
                                        onCheckedChange = { c -> onUpdateSettings { it.copy(allowLandscapeOnTablet = c) } }
                                    )
                                }
                            }
                        }

                        SettingsPage.TEXT_AND_CLOCK -> {
                            SubPageTitle("Text and clock")
                            SettingsCard {
                                SettingsSegmentedRow(
                                    title = "Font size",
                                    options = listOf("Small" to FontSizeOption.SMALL, "Med" to FontSizeOption.MEDIUM, "Large" to FontSizeOption.LARGE),
                                    selected = settings.fontSize,
                                    onSelect = { s -> onUpdateSettings { it.copy(fontSize = s) } }
                                )
                                SettingsDivider()
                                SettingsSegmentedRow(
                                    title = "Font style",
                                    options = listOf("Sys" to FontStyleOption.SYSTEM, "Sans" to FontStyleOption.SANS, "Serif" to FontStyleOption.SERIF, "Mono" to FontStyleOption.MONO),
                                    selected = settings.fontStyle,
                                    onSelect = { s -> onUpdateSettings { it.copy(fontStyle = s) } }
                                )
                                SettingsDivider()
                                SettingsSegmentedRow(
                                    title = "Clock size",
                                    options = listOf("Compact" to ClockSizeOption.COMPACT, "Med" to ClockSizeOption.MEDIUM, "Large" to ClockSizeOption.LARGE),
                                    selected = settings.clockSize,
                                    onSelect = { s -> onUpdateSettings { it.copy(clockSize = s) } }
                                )
                                SettingsDivider()
                                SettingsToggleRow(
                                    title = "24-hour clock",
                                    checked = settings.is24HourClock,
                                    onCheckedChange = { c -> onUpdateSettings { it.copy(is24HourClock = c) } }
                                )
                                SettingsDivider()
                                SettingsSegmentedRow(
                                    title = "Date format",
                                    options = listOf("Full" to DateFormatOption.FULL, "Short" to DateFormatOption.SHORT, "Num" to DateFormatOption.NUMERIC),
                                    selected = settings.dateFormat,
                                    onSelect = { d -> onUpdateSettings { it.copy(dateFormat = d) } }
                                )
                            }
                        }

                        SettingsPage.ICONS -> {
                            SubPageTitle("Icons")
                            SettingsCard {
                                SettingsToggleRow(
                                    title = "Hide icons (text-only list)",
                                    checked = settings.hideIcons,
                                    onCheckedChange = { c -> onUpdateSettings { it.copy(hideIcons = c) } }
                                )
                                if (!settings.hideIcons) {
                                    SettingsDivider()
                                    SettingsSegmentedRow(
                                        title = "Style",
                                        options = listOf("Tinted" to IconStyle.TINTED, "Mono" to IconStyle.MONO, "Orig" to IconStyle.ORIGINAL),
                                        selected = settings.iconStyle,
                                        onSelect = { s -> onUpdateSettings { it.copy(iconStyle = s) } }
                                    )
                                    SettingsDivider()
                                    SettingsSegmentedRow(
                                        title = "Shape",
                                        options = listOf("Square" to IconShape.ROUNDED_SQUARE, "Circle" to IconShape.CIRCLE, "Squircle" to IconShape.SQUIRCLE),
                                        selected = settings.iconShape,
                                        onSelect = { sh -> onUpdateSettings { it.copy(iconShape = sh) } }
                                    )
                                    SettingsDivider()
                                    SettingsSegmentedRow(
                                        title = "Size",
                                        options = listOf("Small" to IconSize.SMALL, "Med" to IconSize.MEDIUM, "Large" to IconSize.LARGE),
                                        selected = settings.iconSize,
                                        onSelect = { sz -> onUpdateSettings { it.copy(iconSize = sz) } }
                                    )
                                }
                            }

                            val packs = remember { IconLoader.getInstalledIconPacks(context) }
                            SettingsSectionLabel("ICON PACKS")
                            SettingsCard {
                                SettingsActionRow(
                                    title = "System default",
                                    subtitle = if (settings.selectedIconPackPackage == null) "Selected" else "Tap to use default"
                                ) {
                                    onUpdateSettings { it.copy(selectedIconPackPackage = null) }
                                }
                                for (pack in packs) {
                                    SettingsDivider()
                                    SettingsActionRow(
                                        title = pack.label,
                                        subtitle = if (settings.selectedIconPackPackage == pack.packageName) "Selected" else pack.packageName
                                    ) {
                                        onUpdateSettings { it.copy(selectedIconPackPackage = pack.packageName) }
                                    }
                                }
                            }
                        }

                        SettingsPage.TOP_AREA -> {
                            SubPageTitle("Top area")
                            SettingsSectionLabel("SHOW")
                            SettingsCard {
                                SettingsToggleRow("Date", settings.showDate) { c -> onUpdateSettings { it.copy(showDate = c) } }
                                SettingsDivider()
                                SettingsToggleRow("Weather", settings.showWeather) { c -> onUpdateSettings { it.copy(showWeather = c) } }
                                SettingsDivider()
                                SettingsToggleRow("Battery", settings.showBattery) { c -> onUpdateSettings { it.copy(showBattery = c) } }
                                SettingsDivider()
                                SettingsToggleRow("Screen time", settings.showScreenTime) { c -> onUpdateSettings { it.copy(showScreenTime = c) } }
                            }
                            SettingsSectionLabel("WEATHER")
                            SettingsCard {
                                SettingsSegmentedRow(
                                    title = "Units",
                                    options = listOf("°C" to WeatherUnits.CELSIUS, "°F" to WeatherUnits.FAHRENHEIT),
                                    selected = settings.weatherUnits,
                                    onSelect = { u -> onUpdateSettings { it.copy(weatherUnits = u) } }
                                )
                                SettingsDivider()
                                SettingsToggleRow(
                                    title = "Automatic location",
                                    checked = settings.weatherAutoLocation,
                                    onCheckedChange = { c -> onUpdateSettings { it.copy(weatherAutoLocation = c) } }
                                )
                                if (!settings.weatherAutoLocation) {
                                    SettingsDivider()
                                    OutlinedTextField(
                                        value = settings.weatherFixedCity,
                                        onValueChange = { city -> onUpdateSettings { it.copy(weatherFixedCity = city) } },
                                        label = { Text("City") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp)
                                    )
                                }
                            }
                            SettingsSectionLabel("STRIP STYLE")
                            SettingsCard {
                                SettingsSegmentedRow(
                                    title = "Style",
                                    options = listOf("Clear" to GlassStyle.CLEAR, "Tinted" to GlassStyle.TINTED, "Solid" to GlassStyle.SOLID),
                                    selected = settings.glassStyle,
                                    onSelect = { st -> onUpdateSettings { it.copy(glassStyle = st) } }
                                )
                                if (settings.glassStyle != GlassStyle.SOLID) {
                                    SettingsDivider()
                                    SettingsSliderRow("Blur", settings.glassBlurRadius, 0..30) { v ->
                                        onUpdateSettings { it.copy(glassBlurRadius = v) }
                                    }
                                    if (settings.glassStyle == GlassStyle.TINTED) {
                                        SettingsDivider()
                                        SettingsSliderRow("Tint", settings.glassTintPercent, 5..85, suffix = "%") { v ->
                                            onUpdateSettings { it.copy(glassTintPercent = v) }
                                        }
                                    }
                                }
                            }
                        }

                        SettingsPage.APP_LIST -> {
                            SubPageTitle("App list")
                            SettingsCard {
                                SettingsToggleRow("Show section letters (A, B, C…)", settings.showSectionLetters) { c ->
                                    onUpdateSettings { it.copy(showSectionLetters = c) }
                                }
                                SettingsDivider()
                                SettingsToggleRow("Notification dots", settings.showNotificationDots) { c ->
                                    onUpdateSettings { it.copy(showNotificationDots = c) }
                                }
                                SettingsDivider()
                                SettingsSegmentedRow(
                                    title = "Row spacing",
                                    options = listOf("Compact" to RowSpacing.COMPACT, "Normal" to RowSpacing.NORMAL, "Roomy" to RowSpacing.ROOMY),
                                    selected = settings.rowSpacing,
                                    onSelect = { sp -> onUpdateSettings { it.copy(rowSpacing = sp) } }
                                )
                            }
                            SettingsSectionLabel("PER-APP OVERRIDES (TAP AN APP)")
                            SettingsCard {
                                val sorted = remember(allApps) { allApps.sortedBy { it.effectiveLabel.lowercase() } }
                                sorted.forEachIndexed { idx, app ->
                                    if (idx > 0) SettingsDivider()
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { editingApp = app }
                                            .padding(horizontal = 12.dp, vertical = 9.dp)
                                    ) {
                                        AppIconView(
                                            app = app,
                                            iconStyle = settings.iconStyle,
                                            iconShape = settings.iconShape,
                                            iconSize = 22.dp,
                                            iconPackPackage = settings.selectedIconPackPackage,
                                            showNotificationDot = false
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(app.effectiveLabel, color = Color.White, fontSize = 12.sp, modifier = Modifier.weight(1f))
                                        if (app.isHidden) {
                                            Text("Hidden", color = theme.softAccent, fontSize = 10.sp)
                                        }
                                    }
                                }
                            }
                        }

                        SettingsPage.ALPHABET_SCROLLER -> {
                            SubPageTitle("Alphabet scroller")
                            SettingsCard {
                                SettingsSegmentedRow(
                                    title = "Side",
                                    options = listOf("Left" to ScrollerSide.LEFT, "Right" to ScrollerSide.RIGHT),
                                    selected = settings.scrollerSide,
                                    onSelect = { s -> onUpdateSettings { it.copy(scrollerSide = s) } }
                                )
                            }
                            SettingsSectionLabel("WHEEL")
                            SettingsCard {
                                SettingsSegmentedRow(
                                    title = "Wheel size",
                                    options = listOf("Small" to ScrollerSize.SMALL, "Med" to ScrollerSize.MEDIUM, "Large" to ScrollerSize.LARGE),
                                    selected = settings.scrollerSize,
                                    onSelect = { sz -> onUpdateSettings { it.copy(scrollerSize = sz) } }
                                )
                                SettingsDivider()
                                SettingsSliderRow("Curve depth", settings.scrollerCurveDepth, 20..100, suffix = "%") { v ->
                                    onUpdateSettings { it.copy(scrollerCurveDepth = v) }
                                }
                                SettingsDivider()
                                SettingsSliderRow("Letter size", settings.scrollerLetterSizeSp, 8..13, suffix = "sp") { v ->
                                    onUpdateSettings { it.copy(scrollerLetterSizeSp = v) }
                                }
                                SettingsDivider()
                                SettingsSegmentedRow(
                                    title = "Animation",
                                    options = listOf("Relaxed" to AnimationSpeed.RELAXED, "Normal" to AnimationSpeed.NORMAL, "Snappy" to AnimationSpeed.SNAPPY),
                                    selected = settings.scrollerAnimationSpeed,
                                    onSelect = { sp -> onUpdateSettings { it.copy(scrollerAnimationSpeed = sp) } }
                                )
                            }
                            SettingsSectionLabel("HAPTICS")
                            SettingsCard {
                                SettingsToggleRow("Tick on each letter", settings.scrollerHapticsEnabled) { c ->
                                    onUpdateSettings { it.copy(scrollerHapticsEnabled = c) }
                                }
                                if (settings.scrollerHapticsEnabled) {
                                    SettingsDivider()
                                    SettingsSegmentedRow(
                                        title = "Strength",
                                        options = listOf("Light" to HapticStrength.LIGHT, "Med" to HapticStrength.MEDIUM, "Strong" to HapticStrength.STRONG),
                                        selected = settings.scrollerHapticStrength,
                                        onSelect = { st -> onUpdateSettings { it.copy(scrollerHapticStrength = st) } }
                                    )
                                }
                            }
                        }

                        SettingsPage.GESTURES -> {
                            SubPageTitle("Gestures")
                            SettingsSectionLabel("TAP TO CHANGE")
                            SettingsCard {
                                GestureSlot.entries.forEachIndexed { idx, slot ->
                                    if (idx > 0) SettingsDivider()
                                    val action = settings.gestureMap[slot] ?: GestureAction.Nothing
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { editingSlot = slot }
                                            .padding(horizontal = 12.dp, vertical = 11.dp)
                                    ) {
                                        Text(slot.displayName, color = Color.White, fontSize = 12.sp, modifier = Modifier.weight(1f))
                                        Text(action.displayLabel(), color = theme.softAccent, fontSize = 11.sp)
                                    }
                                }
                            }
                            Text(
                                text = "Each gesture can open the pane, notifications, search, hidden apps, lock the screen, launch any app, or do nothing.",
                                color = Color.White.copy(alpha = 0.45f),
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }

                        SettingsPage.HIDDEN_APPS_SETTINGS -> {
                            SubPageTitle("Hidden apps")
                            SettingsCard {
                                SettingsToggleRow(
                                    title = "Show hidden app in search on exact name",
                                    checked = settings.showHiddenInExactSearch,
                                    onCheckedChange = { c -> onUpdateSettings { it.copy(showHiddenInExactSearch = c) } }
                                )
                                SettingsDivider()
                                SettingsToggleRow(
                                    title = "Show Private Space section (Android 15+)",
                                    checked = settings.showPrivateSpaceSection,
                                    onCheckedChange = { c -> onUpdateSettings { it.copy(showPrivateSpaceSection = c) } }
                                )
                            }
                            Text(
                                text = "Launcher-hiding does not hide apps from phone settings, the Play Store, other launchers or recents. Private Space (Android 15+) is the real option.",
                                color = Color.White.copy(alpha = 0.50f),
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }

                        SettingsPage.LOCK_SCREEN -> {
                            SubPageTitle("Lock screen")
                            SettingsCard {
                                SettingsActionRow("Set lock screen wallpaper", "Choose an image for your lock screen") {
                                    lockWallpaperPicker.launch("image/*")
                                }
                                SettingsDivider()
                                SettingsActionRow("Open phone lock screen settings", "Customize clock & widgets in system settings") {
                                    SystemActionsHelper.openLockScreenSettings(context)
                                }
                            }
                            Text(
                                text = "The lock screen belongs to Android; Calm Launcher keeps it system-owned.",
                                color = Color.White.copy(alpha = 0.50f),
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }

                        SettingsPage.PRESETS -> {
                            SubPageTitle("Presets")
                            SettingsCard {
                                LauncherPreset.entries.forEachIndexed { idx, preset ->
                                    if (idx > 0) SettingsDivider()
                                    SettingsActionRow(preset.title, preset.subtitle) {
                                        onApplyPreset(preset)
                                        statusMessage = "Applied ${preset.title} preset"
                                    }
                                }
                            }
                        }

                        SettingsPage.BACKUP_RESET -> {
                            SubPageTitle("Backup and reset")
                            SettingsCard {
                                SettingsActionRow("Copy backup & theme JSON", "Exports all settings and theme to clipboard") {
                                    val json = onExportJson()
                                    clipboard.setText(AnnotatedString(json))
                                    statusMessage = "Backup JSON copied to clipboard"
                                }
                                SettingsDivider()
                                SettingsActionRow("Restore from JSON", "Paste an exported backup or theme JSON") {
                                    showImportDialog = true
                                }
                                SettingsDivider()
                                SettingsActionRow("Reset to defaults", "Restores all launcher settings to factory defaults") {
                                    onResetDefaults()
                                    statusMessage = "Settings reset to defaults"
                                }
                            }
                        }

                        SettingsPage.MAIN -> Unit
                    }

                    statusMessage?.let { msg ->
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = msg,
                            color = theme.softAccent,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
            }
        }
    }

    // Per-app override dialog (rename / hide)
    val appToEdit = editingApp
    if (appToEdit != null) {
        var nameInput by remember(appToEdit.uniqueKey) { mutableStateOf(appToEdit.effectiveLabel) }
        AlertDialog(
            onDismissRequest = { editingApp = null },
            title = { Text(appToEdit.label) },
            text = {
                Column {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Display name") },
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Hidden", modifier = Modifier.weight(1f))
                        Switch(
                            checked = appToEdit.isHidden,
                            onCheckedChange = { hidden ->
                                onSetAppHidden(appToEdit, hidden)
                                editingApp = appToEdit.copy(isHidden = hidden)
                            }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val custom = if (nameInput.trim() == appToEdit.label) null else nameInput.trim()
                    onSetAppCustomLabel(appToEdit, custom)
                    editingApp = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingApp = null }) { Text("Cancel") }
            }
        )
    }

    // Gesture action picker sheet
    val activeSlot = editingSlot
    if (activeSlot != null) {
        var showApps by remember { mutableStateOf(false) }
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { editingSlot = null },
            sheetState = sheetState,
            containerColor = Color(0xFF1E1228).copy(alpha = 0.96f),
            contentColor = Color.White
        ) {
            if (!showApps) {
                val options: List<Pair<String, GestureAction?>> = listOf(
                    "Control pane" to GestureAction.OpenControlPane,
                    "Notifications" to GestureAction.OpenNotifications,
                    "Search" to GestureAction.OpenSearch,
                    "Hidden apps" to GestureAction.OpenHiddenApps,
                    "Lock screen" to GestureAction.LockScreen,
                    "Recents" to GestureAction.OpenRecents,
                    "Open an app…" to null,
                    "Nothing" to GestureAction.Nothing
                )
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(activeSlot.displayName, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Spacer(modifier = Modifier.height(10.dp))
                    for ((lbl, act) in options) {
                        Text(
                            text = lbl,
                            fontSize = 13.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (act == null) showApps = true
                                    else {
                                        onUpdateSettings { s -> s.copy(gestureMap = s.gestureMap + (activeSlot to act)) }
                                        editingSlot = null
                                    }
                                }
                                .padding(vertical = 10.dp)
                        )
                    }
                }
            } else {
                LazyColumn(modifier = Modifier.height(380.dp).padding(16.dp)) {
                    items(allApps.sortedBy { it.effectiveLabel.lowercase() }, key = { it.uniqueKey }) { app ->
                        Text(
                            text = app.effectiveLabel,
                            fontSize = 13.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onUpdateSettings { s ->
                                        s.copy(gestureMap = s.gestureMap + (activeSlot to GestureAction.LaunchApp(app.packageName, app.effectiveLabel)))
                                    }
                                    editingSlot = null
                                }
                                .padding(vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Restore from JSON") },
            text = {
                OutlinedTextField(
                    value = importText,
                    onValueChange = { importText = it },
                    label = { Text("Paste exported JSON") },
                    maxLines = 6
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onImportJson(importText)
                    showImportDialog = false
                    importText = ""
                    statusMessage = "Settings restored"
                }) { Text("Restore") }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SubPageTitle(text: String) {
    Text(
        text = text,
        color = Color.White,
        fontSize = 22.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(bottom = 12.dp)
    )
}

@Composable
private fun SettingsSectionLabel(text: String) {
    Text(
        text = text,
        color = Color.White.copy(alpha = 0.50f),
        fontSize = 10.sp,
        letterSpacing = 0.4.sp,
        modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 5.dp)
    )
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .border(0.5.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
    ) {
        content()
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.07f))
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val theme = LocalLauncherTheme.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 10.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(26.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(theme.softAccent.copy(alpha = 0.18f))
        ) {
            Icon(icon, contentDescription = null, tint = theme.softAccent, modifier = Modifier.size(14.dp))
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 13.sp)
            Text(subtitle, color = Color.White.copy(alpha = 0.50f), fontSize = 10.sp)
        }
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = Color.White.copy(alpha = 0.35f), modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun SettingsActionRow(title: String, subtitle: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(title, color = Color.White, fontSize = 13.sp)
        Text(subtitle, color = Color.White.copy(alpha = 0.50f), fontSize = 10.sp)
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(title, color = Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFFC8577A))
        )
    }
}

@Composable
private fun <T> SettingsSegmentedRow(
    title: String,
    options: List<Pair<String, T>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    val theme = LocalLauncherTheme.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(title, color = Color.White, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White.copy(alpha = 0.10f))
                .padding(2.dp)
        ) {
            for ((lbl, value) in options) {
                val isOn = value == selected
                Text(
                    text = lbl,
                    color = if (isOn) Color(0xFF4A2350) else Color.White.copy(alpha = 0.75f),
                    fontSize = 10.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isOn) theme.softAccent else Color.Transparent)
                        .clickable { onSelect(value) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun SettingsSliderRow(
    title: String,
    value: Int,
    range: IntRange,
    suffix: String = "",
    onValueChange: (Int) -> Unit
) {
    val theme = LocalLauncherTheme.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Text(title, color = Color.White, fontSize = 12.sp, modifier = Modifier.width(80.dp))
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.toInt()) },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            colors = SliderDefaults.colors(thumbColor = theme.softAccent, activeTrackColor = Color(0xFFE58AA6)),
            modifier = Modifier.weight(1f)
        )
        Text("$value$suffix", color = theme.softAccent, fontSize = 11.sp, modifier = Modifier.width(38.dp))
    }
}
