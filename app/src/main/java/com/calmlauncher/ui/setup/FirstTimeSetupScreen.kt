package com.calmlauncher.ui.setup

import android.Manifest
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Message
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.calmlauncher.data.model.AppInfo
import com.calmlauncher.data.model.GestureAction
import com.calmlauncher.data.model.GestureSlot
import com.calmlauncher.data.model.GlassStyle
import com.calmlauncher.data.model.IconStyle
import com.calmlauncher.data.model.LauncherSettings
import com.calmlauncher.data.model.ScrollerSide
import com.calmlauncher.service.LauncherAccessibilityService
import com.calmlauncher.service.LauncherNotificationListenerService
import com.calmlauncher.service.SystemActionsHelper
import com.calmlauncher.service.WallpaperPalette
import com.calmlauncher.service.WeatherBatteryUsageProvider
import com.calmlauncher.ui.components.GlassSurface
import com.calmlauncher.ui.theme.LocalLauncherTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FirstTimeSetupScreen(
    settings: LauncherSettings,
    palette: WallpaperPalette,
    allApps: List<AppInfo>,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onFinishSetup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val theme = LocalLauncherTheme.current

    var step by remember { mutableIntStateOf(0) } // 0..6
    var isDefaultHome by remember { mutableStateOf(SystemActionsHelper.isDefaultLauncher(context)) }
    var editingSlot by remember { mutableStateOf<GestureSlot?>(null) }
    var showAppPicker by remember { mutableStateOf(false) }

    val locationPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isDefaultHome = SystemActionsHelper.isDefaultLauncher(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val scrimAlpha = if (step == 6) 0.30f else 0.55f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0E0816).copy(alpha = scrimAlpha))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = statusTop + 16.dp, bottom = navBottom + 18.dp, start = 20.dp, end = 20.dp)
        ) {
            // 7-segment progress bar
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                for (i in 0..6) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(
                                if (i <= step) theme.softAccent else Color.White.copy(alpha = 0.22f)
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            AnimatedContent(
                targetState = step,
                label = "setupStep",
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { currentStep ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    when (currentStep) {
                        0 -> {
                            Spacer(modifier = Modifier.height(40.dp))
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(theme.softAccent.copy(alpha = 0.20f))
                                    .border(0.5.dp, theme.softAccent.copy(alpha = 0.50f), RoundedCornerShape(20.dp))
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Apps,
                                    contentDescription = null,
                                    tint = theme.softAccent,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(22.dp))
                            Text(
                                text = "Welcome",
                                color = Color.White,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "A calm, one-handed home screen that's yours to shape. Setup takes about a minute.",
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 13.sp,
                                lineHeight = 20.sp
                            )
                        }

                        1 -> {
                            SetupHeading(
                                title = "Make it your home screen",
                                subtitle = "Android will ask which app to use as Home. Pick this launcher; you can switch back anytime in phone settings."
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            SetupActionCard(
                                icon = Icons.Outlined.Home,
                                title = "Set as default",
                                subtitle = "Opens Android's Home app chooser",
                                pillLabel = if (isDefaultHome) "Done" else "Set",
                                isDone = isDefaultHome,
                                onClick = { SystemActionsHelper.openHomeChooser(context) }
                            )
                            if (!isDefaultHome) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Setting Calm Launcher as your default Home app is required to continue.",
                                    color = theme.softAccent.copy(alpha = 0.85f),
                                    fontSize = 11.sp
                                )
                            }
                        }

                        2 -> {
                            SetupHeading(
                                title = "A few permissions",
                                subtitle = "Each one powers a specific feature. Skip any and turn it on later."
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            val notifOk = LauncherNotificationListenerService.isConnected.value
                            val accessOk = LauncherAccessibilityService.isConnected.value
                            val usageOk = WeatherBatteryUsageProvider.hasUsageStatsPermission(context)

                            SetupActionCard(
                                icon = Icons.Outlined.Notifications,
                                title = "Notification access",
                                subtitle = "Notifications page and music player",
                                pillLabel = if (notifOk) "Allowed" else "Allow",
                                isDone = notifOk,
                                onClick = { SystemActionsHelper.openNotificationListenerSettings(context) }
                            )
                            Spacer(modifier = Modifier.height(9.dp))
                            SetupActionCard(
                                icon = Icons.Outlined.AccessibilityNew,
                                title = "Accessibility",
                                subtitle = "Double-tap to lock and recents",
                                pillLabel = if (accessOk) "Allowed" else "Allow",
                                isDone = accessOk,
                                onClick = { SystemActionsHelper.openAccessibilitySettings(context) }
                            )
                            Spacer(modifier = Modifier.height(9.dp))
                            SetupActionCard(
                                icon = Icons.Outlined.LocationOn,
                                title = "Location",
                                subtitle = "Local weather at the top",
                                pillLabel = "Allow",
                                isDone = false,
                                onClick = {
                                    locationPermLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                }
                            )
                            Spacer(modifier = Modifier.height(9.dp))
                            SetupActionCard(
                                icon = Icons.Outlined.HourglassBottom,
                                title = "Usage access",
                                subtitle = "Today's screen time at the top",
                                pillLabel = if (usageOk) "Allowed" else "Allow",
                                isDone = usageOk,
                                onClick = { SystemActionsHelper.openUsageAccessSettings(context) }
                            )
                        }

                        3 -> {
                            SetupHeading(title = "Pick your look", subtitle = "")
                            Spacer(modifier = Modifier.height(10.dp))

                            // Live preview
                            val stripTint = if (settings.glassColorAuto) {
                                palette.primaryAccent
                            } else {
                                Color(settings.glassCustomColorArgb)
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.Black.copy(alpha = 0.22f))
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = "Friday, 27 November",
                                    color = Color.White.copy(alpha = 0.80f),
                                    fontSize = 10.sp
                                )
                                Text(
                                    text = "13:37",
                                    color = Color.White,
                                    fontSize = 30.sp
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                GlassSurface(
                                    style = settings.glassStyle,
                                    tintColor = stripTint,
                                    tintPercent = settings.glassTintPercent,
                                    blurredWallpaper = palette.blurredBitmap,
                                    isDark = theme.isDark,
                                    cornerRadius = 12.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp, horizontal = 4.dp)
                                    ) {
                                        PreviewCell("28° Cloudy", "Chennai")
                                        PreviewCell("82%", "Battery")
                                        PreviewCell("2h 14m", "Today")
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    val previewIcons = listOf(
                                        Icons.Outlined.Phone to Color(0xFF4FB06D),
                                        Icons.Outlined.Message to Color(0xFF3F7FE0),
                                        Icons.Outlined.CameraAlt to Color(0xFFE5584F),
                                        Icons.Outlined.MusicNote to Color(0xFFE8913A)
                                    )
                                    for ((icon, origColor) in previewIcons) {
                                        val bg = when (settings.iconStyle) {
                                            IconStyle.TINTED -> theme.softAccent.copy(alpha = 0.22f)
                                            IconStyle.MONO -> Color.White.copy(alpha = 0.14f)
                                            IconStyle.ORIGINAL -> origColor
                                        }
                                        val fg = when (settings.iconStyle) {
                                            IconStyle.TINTED -> theme.softAccent
                                            IconStyle.MONO -> Color.White
                                            IconStyle.ORIGINAL -> Color.White
                                        }
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(bg)
                                        ) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = null,
                                                tint = fg,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            SetupLabel("TOP STRIP")
                            SegmentedRow(
                                options = listOf("Clear" to GlassStyle.CLEAR, "Tinted" to GlassStyle.TINTED, "Solid" to GlassStyle.SOLID),
                                selected = settings.glassStyle,
                                onSelect = { s -> onUpdateSettings { it.copy(glassStyle = s) } }
                            )

                            if (settings.glassStyle != GlassStyle.SOLID) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color.White.copy(alpha = 0.08f))
                                        .border(0.5.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(14.dp))
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    if (settings.glassStyle == GlassStyle.TINTED) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("Tint", color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp, modifier = Modifier.width(42.dp))
                                            Slider(
                                                value = settings.glassTintPercent.toFloat(),
                                                onValueChange = { v -> onUpdateSettings { it.copy(glassTintPercent = v.toInt()) } },
                                                valueRange = 5f..85f,
                                                colors = SliderDefaults.colors(thumbColor = theme.softAccent, activeTrackColor = Color(0xFFE58AA6)),
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text("${settings.glassTintPercent}%", color = theme.softAccent, fontSize = 10.sp, modifier = Modifier.width(34.dp))
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("Blur", color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp, modifier = Modifier.width(42.dp))
                                        Slider(
                                            value = settings.glassBlurRadius.toFloat(),
                                            onValueChange = { v -> onUpdateSettings { it.copy(glassBlurRadius = v.toInt()) } },
                                            valueRange = 0f..30f,
                                            colors = SliderDefaults.colors(thumbColor = theme.softAccent, activeTrackColor = Color(0xFFE58AA6)),
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text("${settings.glassBlurRadius}", color = theme.softAccent, fontSize = 10.sp, modifier = Modifier.width(34.dp))
                                    }
                                    if (settings.glassStyle == GlassStyle.TINTED) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text("Colour", color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp)
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(Color.White.copy(alpha = 0.14f))
                                                    .border(
                                                        width = if (settings.glassColorAuto) 1.5.dp else 0.5.dp,
                                                        color = if (settings.glassColorAuto) Color.White else Color.Transparent,
                                                        shape = RoundedCornerShape(12.dp)
                                                    )
                                                    .clickable { onUpdateSettings { it.copy(glassColorAuto = true) } }
                                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Text("Auto", color = Color.White, fontSize = 10.sp)
                                            }
                                            val swatches = listOf(0xFF7A5CE0L, 0xFF2FA3B5L, 0xFFE8913AL, 0xFF3C3C48L)
                                            for (c in swatches) {
                                                val selected = !settings.glassColorAuto && settings.glassCustomColorArgb == c
                                                Box(
                                                    modifier = Modifier
                                                        .size(22.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(c))
                                                        .border(
                                                            width = if (selected) 2.dp else 0.dp,
                                                            color = if (selected) Color.White else Color.Transparent,
                                                            shape = CircleShape
                                                        )
                                                        .clickable {
                                                            onUpdateSettings {
                                                                it.copy(glassColorAuto = false, glassCustomColorArgb = c)
                                                            }
                                                        }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            SetupLabel("ICONS")
                            SegmentedRow(
                                options = listOf("Tinted" to IconStyle.TINTED, "Mono" to IconStyle.MONO, "Original" to IconStyle.ORIGINAL),
                                selected = settings.iconStyle,
                                onSelect = { st -> onUpdateSettings { it.copy(iconStyle = st) } }
                            )
                        }

                        4 -> {
                            SetupHeading(
                                title = "Alphabet scroller",
                                subtitle = "Slide along the letters to jump through your apps. Choose the side that suits your thumb."
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            SetupLabel("SIDE")
                            SegmentedRow(
                                options = listOf("Left" to ScrollerSide.LEFT, "Right" to ScrollerSide.RIGHT),
                                selected = settings.scrollerSide,
                                onSelect = { side -> onUpdateSettings { it.copy(scrollerSide = side) } }
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White.copy(alpha = 0.10f))
                                    .border(0.5.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(16.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Haptic ticks", color = Color.White, fontSize = 13.sp)
                                    Text("A light tap as each letter passes", color = Color.White.copy(alpha = 0.65f), fontSize = 10.sp)
                                }
                                Switch(
                                    checked = settings.scrollerHapticsEnabled,
                                    onCheckedChange = { checked ->
                                        onUpdateSettings { it.copy(scrollerHapticsEnabled = checked) }
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = Color(0xFFC8577A)
                                    )
                                )
                            }
                        }

                        5 -> {
                            SetupHeading(
                                title = "Your gestures",
                                subtitle = "Tap any gesture to change what it does."
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            for (slot in GestureSlot.entries) {
                                val action = settings.gestureMap[slot] ?: GestureAction.Nothing
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { editingSlot = slot }
                                        .padding(vertical = 11.dp, horizontal = 4.dp)
                                ) {
                                    Text(
                                        text = slot.displayName,
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = action.displayLabel(),
                                        color = if (action is GestureAction.Nothing) {
                                            Color.White.copy(alpha = 0.50f)
                                        } else {
                                            theme.softAccent
                                        },
                                        fontSize = 12.sp
                                    )
                                    Icon(
                                        imageVector = Icons.Outlined.ChevronRight,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.45f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.10f))
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Sideways swipe always switches between notifications and the control pane.",
                                color = Color.White.copy(alpha = 0.55f),
                                fontSize = 11.sp
                            )
                        }

                        6 -> {
                            Spacer(modifier = Modifier.height(48.dp))
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(theme.softAccent)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = theme.deepTint,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(22.dp))
                            Text(
                                text = "You're all set",
                                color = Color.White,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Everything you picked can be changed anytime in Settings, and you can restore defaults whenever you like.",
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 13.sp,
                                lineHeight = 20.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Bottom navigation buttons
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (step in 1..5) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.12f))
                            .clickable { step -= 1 }
                            .padding(vertical = 13.dp)
                    ) {
                        Text("Back", color = Color.White, fontSize = 13.sp)
                    }
                }

                val canProceed = step != 1 || isDefaultHome
                val nextLabel = when (step) {
                    0 -> "Get started"
                    6 -> "Go to home screen"
                    else -> "Next"
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (canProceed) theme.softAccent else theme.softAccent.copy(alpha = 0.35f)
                        )
                        .clickable(enabled = canProceed) {
                            if (step < 6) {
                                step += 1
                            } else {
                                onFinishSetup()
                            }
                        }
                        .padding(vertical = 13.dp)
                ) {
                    Text(
                        text = nextLabel,
                        color = theme.deepTint,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }

    // Gesture action picker sheet
    val activeSlot = editingSlot
    if (activeSlot != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { editingSlot = null; showAppPicker = false },
            sheetState = sheetState,
            containerColor = Color(0xFF1E1228).copy(alpha = 0.96f),
            contentColor = Color.White
        ) {
            if (!showAppPicker) {
                val options: List<Pair<String, GestureAction?>> = listOf(
                    "Notifications" to GestureAction.OpenNotifications,
                    "Control pane" to GestureAction.OpenControlPane,
                    "Search" to GestureAction.OpenSearch,
                    "Hidden apps" to GestureAction.OpenHiddenApps,
                    "Lock screen" to GestureAction.LockScreen,
                    "Recents" to GestureAction.OpenRecents,
                    "Open an app…" to null,
                    "Nothing" to GestureAction.Nothing
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = activeSlot.displayName,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                    for ((label, action) in options) {
                        val current = settings.gestureMap[activeSlot]
                        val isSelected = action != null && current == action
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) theme.softAccent.copy(alpha = 0.15f) else Color.Transparent)
                                .clickable {
                                    if (action == null) {
                                        showAppPicker = true
                                    } else {
                                        onUpdateSettings { s ->
                                            s.copy(gestureMap = s.gestureMap + (activeSlot to action))
                                        }
                                        editingSlot = null
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 11.dp)
                        ) {
                            Text(text = label, color = Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f))
                            if (isSelected) {
                                Icon(Icons.Outlined.Check, contentDescription = null, tint = theme.softAccent, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text("Choose an app", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color.White)
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyColumn(modifier = Modifier.height(380.dp)) {
                        items(allApps.sortedBy { it.effectiveLabel.lowercase() }, key = { it.uniqueKey }) { app ->
                            Text(
                                text = app.effectiveLabel,
                                color = Color.White,
                                fontSize = 13.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onUpdateSettings { s ->
                                            s.copy(
                                                gestureMap = s.gestureMap + (activeSlot to GestureAction.LaunchApp(app.packageName, app.effectiveLabel))
                                            )
                                        }
                                        showAppPicker = false
                                        editingSlot = null
                                    }
                                    .padding(vertical = 10.dp, horizontal = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SetupHeading(title: String, subtitle: String) {
    Text(
        text = title,
        color = Color.White,
        fontSize = 21.sp,
        fontWeight = FontWeight.Medium
    )
    if (subtitle.isNotBlank()) {
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            color = Color.White.copy(alpha = 0.72f),
            fontSize = 12.sp,
            lineHeight = 18.sp
        )
    }
}

@Composable
private fun SetupLabel(text: String) {
    Text(
        text = text,
        color = Color.White.copy(alpha = 0.55f),
        fontSize = 10.sp,
        letterSpacing = 0.5.sp,
        modifier = Modifier.padding(bottom = 6.dp)
    )
}

@Composable
private fun SetupActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    pillLabel: String,
    isDone: Boolean,
    onClick: () -> Unit
) {
    val theme = LocalLauncherTheme.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.10f))
            .border(0.5.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(theme.softAccent.copy(alpha = 0.20f))
        ) {
            Icon(icon, contentDescription = null, tint = theme.softAccent, modifier = Modifier.size(16.dp))
        }
        Spacer(modifier = Modifier.width(11.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = Color.White.copy(alpha = 0.65f), fontSize = 10.sp)
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(if (isDone) theme.softAccent else Color.White.copy(alpha = 0.16f))
                .padding(horizontal = 11.dp, vertical = 5.dp)
        ) {
            Text(
                text = pillLabel,
                color = if (isDone) theme.deepTint else Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun PreviewCell(primary: String, secondary: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(primary, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        Text(secondary, color = Color.White.copy(alpha = 0.72f), fontSize = 9.sp)
    }
}

@Composable
private fun <T> SegmentedRow(
    options: List<Pair<String, T>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    val theme = LocalLauncherTheme.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        for ((label, value) in options) {
            val isOn = value == selected
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isOn) theme.softAccent else Color.White.copy(alpha = 0.10f))
                    .border(
                        0.5.dp,
                        if (isOn) theme.softAccent else Color.White.copy(alpha = 0.15f),
                        RoundedCornerShape(12.dp)
                    )
                    .clickable { onSelect(value) }
                    .padding(vertical = 9.dp)
            ) {
                Text(
                    text = label,
                    color = if (isOn) theme.deepTint else Color.White,
                    fontSize = 11.sp,
                    fontWeight = if (isOn) FontWeight.Medium else FontWeight.Normal
                )
            }
        }
    }
}
