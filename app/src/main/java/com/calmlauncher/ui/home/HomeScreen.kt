package com.calmlauncher.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calmlauncher.data.model.AppInfo
import com.calmlauncher.data.model.GestureSlot
import com.calmlauncher.data.model.LauncherSettings
import com.calmlauncher.data.model.ScrollerSide
import com.calmlauncher.data.model.WeatherInfo
import com.calmlauncher.domain.AppListGrouping
import com.calmlauncher.domain.GestureRouter
import com.calmlauncher.service.WallpaperPalette
import com.calmlauncher.ui.components.AlphabetScroller
import com.calmlauncher.ui.components.AppIconView
import com.calmlauncher.ui.components.GlassSurface
import com.calmlauncher.ui.theme.LocalLauncherTheme
import com.calmlauncher.ui.theme.formatClock
import com.calmlauncher.ui.theme.formatDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Date

@Composable
fun HomeScreen(
    apps: List<AppInfo>,
    settings: LauncherSettings,
    palette: WallpaperPalette,
    weather: WeatherInfo,
    batteryPercent: Int,
    screenTimeFormatted: String?,
    listState: LazyListState,
    privateSpaceUnlocked: Boolean,
    onUnlockPrivateSpace: () -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onGestureTriggered: (GestureSlot) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalLauncherTheme.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(15_000L)
        }
    }

    val primaryApps = remember(apps) { apps.filterNot { it.isPrivateSpace } }
    val privateApps = remember(apps) { apps.filter { it.isPrivateSpace } }

    val grouped = remember(primaryApps, settings.showSectionLetters) {
        AppListGrouping.groupApps(
            apps = primaryApps,
            includeHidden = false,
            showSectionHeaders = settings.showSectionLetters
        )
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var screenWidthPx by remember { mutableStateOf(0f) }
    var screenHeightPx by remember { mutableStateOf(0f) }

    val topShadeReservedPx = with(density) { (statusBarTop + 14.dp).toPx() }
    val bottomSystemReservedPx = with(density) { (navBarBottom + 44.dp).toPx() }
    val minSwipePx = with(density) { 48.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF08080E).copy(alpha = 0.28f))
            .onSizeChanged {
                screenWidthPx = it.width.toFloat()
                screenHeightPx = it.height.toFloat()
            }
            // Double-tap empty space
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { onGestureTriggered(GestureSlot.DOUBLE_TAP_EMPTY) }
                )
            }
            // Single-finger and two-finger swipe gesture detection
            .pointerInput(screenWidthPx, screenHeightPx, topShadeReservedPx, bottomSystemReservedPx) {
                awaitEachGesture {
                    val firstDown = awaitFirstDown(requireUnconsumed = false)
                    val startX = firstDown.position.x
                    val startY = firstDown.position.y
                    var maxPointers = 1
                    var lastX = startX
                    var lastY = startY
                    var secondStartY: Float? = null
                    var secondLastY: Float? = null

                    while (true) {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.filter { it.pressed }
                        if (pressed.size >= 2) {
                            maxPointers = maxOf(maxPointers, pressed.size)
                            val p2 = pressed[1]
                            if (secondStartY == null) secondStartY = p2.position.y
                            secondLastY = p2.position.y
                        }
                        val p1 = event.changes.firstOrNull { it.id == firstDown.id }
                        if (p1 != null) {
                            lastX = p1.position.x
                            lastY = p1.position.y
                        }
                        if (pressed.isEmpty()) break
                    }

                    val dx = lastX - startX
                    val dy = lastY - startY

                    if (maxPointers >= 2) {
                        val dy2 = if (secondStartY != null && secondLastY != null) {
                            secondLastY!! - secondStartY!!
                        } else {
                            dy
                        }
                        if (dy < -minSwipePx && dy2 < -minSwipePx) {
                            onGestureTriggered(GestureSlot.TWO_FINGER_SWIPE_UP)
                        }
                    } else {
                        val slot = GestureRouter.classifyVerticalSwipe(
                            startX = startX,
                            startY = startY,
                            deltaX = dx,
                            deltaY = dy,
                            screenWidth = screenWidthPx,
                            screenHeight = screenHeightPx,
                            topShadeReservedPx = topShadeReservedPx,
                            bottomSystemReservedPx = bottomSystemReservedPx,
                            minSwipeDistancePx = minSwipePx
                        )
                        if (slot != null) {
                            onGestureTriggered(slot)
                        }
                    }
                }
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = statusBarTop + 16.dp, bottom = navBarBottom)
        ) {
            // Top area: Date + Large Clock + subtle Settings button
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        if (settings.showDate) {
                            Text(
                                text = formatDate(now, settings.dateFormat),
                                style = TextStyle(
                                    color = theme.textSecondary,
                                    fontSize = 12.sp,
                                    fontFamily = theme.fontFamily,
                                    letterSpacing = 0.3.sp,
                                    shadow = Shadow(Color.Black.copy(alpha = 0.45f), blurRadius = 4f)
                                )
                            )
                        }
                        Text(
                            text = formatClock(now, settings.is24HourClock),
                            style = TextStyle(
                                color = theme.textPrimary,
                                fontSize = theme.clockSize,
                                fontWeight = FontWeight.Normal,
                                fontFamily = theme.fontFamily,
                                letterSpacing = (-1).sp,
                                shadow = Shadow(Color.Black.copy(alpha = 0.45f), blurRadius = 4f)
                            )
                        )
                    }

                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Settings",
                            tint = theme.textSecondary.copy(alpha = 0.65f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Glass strip under the clock
                val anyStripItem = settings.showWeather || settings.showBattery || settings.showScreenTime
                if (anyStripItem) {
                    Spacer(modifier = Modifier.height(10.dp))
                    val stripTint = if (settings.glassColorAuto) {
                        palette.primaryAccent
                    } else {
                        Color(settings.glassCustomColorArgb)
                    }
                    GlassSurface(
                        style = settings.glassStyle,
                        tintColor = stripTint,
                        tintPercent = settings.glassTintPercent,
                        blurredWallpaper = palette.blurredBitmap,
                        isDark = theme.isDark,
                        cornerRadius = 14.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                                .padding(vertical = 9.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            var needsDivider = false

                            if (settings.showWeather) {
                                StripItem(
                                    icon = Icons.Outlined.Cloud,
                                    primary = "${weather.formattedTemp(settings.weatherUnits)} ${weather.condition}",
                                    secondary = weather.locationName,
                                    accent = theme.softAccent,
                                    modifier = Modifier.weight(1f)
                                )
                                needsDivider = true
                            }

                            if (settings.showBattery) {
                                if (needsDivider) StripDivider()
                                StripItem(
                                    icon = Icons.Outlined.BatteryStd,
                                    primary = "$batteryPercent%",
                                    secondary = "Battery",
                                    accent = theme.softAccent,
                                    modifier = Modifier.weight(1f)
                                )
                                needsDivider = true
                            }

                            if (settings.showScreenTime) {
                                if (needsDivider) StripDivider()
                                StripItem(
                                    icon = Icons.Outlined.HourglassBottom,
                                    primary = screenTimeFormatted ?: "—",
                                    secondary = "Today",
                                    accent = theme.softAccent,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // App list + Alphabet Scroller
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                val listStartPadding = if (settings.scrollerSide == ScrollerSide.LEFT) 68.dp else 20.dp
                val listEndPadding = if (settings.scrollerSide == ScrollerSide.RIGHT) 68.dp else 20.dp

                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(
                        start = listStartPadding,
                        end = listEndPadding,
                        top = 4.dp,
                        bottom = 32.dp
                    ),
                    modifier = Modifier.fillMaxSize()
                ) {
                    for (section in grouped.sections) {
                        if (settings.showSectionLetters) {
                            item(key = "sec_${section.letter}") {
                                Text(
                                    text = section.letter.toString(),
                                    style = TextStyle(
                                        color = theme.textMuted,
                                        fontSize = theme.sectionLabelSize,
                                        fontWeight = FontWeight.Medium,
                                        fontFamily = theme.fontFamily,
                                        shadow = Shadow(Color.Black.copy(alpha = 0.55f), blurRadius = 2f)
                                    ),
                                    modifier = Modifier.padding(top = 10.dp, bottom = 3.dp)
                                )
                            }
                        }

                        items(
                            items = section.apps,
                            key = { it.uniqueKey }
                        ) { app ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onLaunchApp(app) }
                                    .padding(vertical = theme.rowVerticalPadding)
                            ) {
                                if (!settings.hideIcons) {
                                    AppIconView(
                                        app = app,
                                        iconStyle = settings.iconStyle,
                                        iconShape = settings.iconShape,
                                        iconSize = theme.iconSizeDp,
                                        iconPackPackage = settings.selectedIconPackPackage,
                                        showNotificationDot = settings.showNotificationDots
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                }

                                Text(
                                    text = app.effectiveLabel,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(
                                        color = theme.textPrimary.copy(alpha = 0.90f),
                                        fontSize = theme.appLabelSize,
                                        fontFamily = theme.fontFamily,
                                        shadow = Shadow(Color.Black.copy(alpha = 0.6f), blurRadius = 3f)
                                    )
                                )

                                if (app.isWorkProfile) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Work",
                                        fontSize = 9.sp,
                                        color = theme.softAccent.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }
                    }

                    // Optional Android 15+ Private Space section at the bottom
                    if (settings.showPrivateSpaceSection && privateApps.isNotEmpty()) {
                        item(key = "private_space_header") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 18.dp, bottom = 6.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { if (!privateSpaceUnlocked) onUnlockPrivateSpace() }
                                    .padding(vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = null,
                                    tint = theme.softAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (privateSpaceUnlocked) "Private Space" else "Private Space · Tap to unlock",
                                    color = theme.textSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        if (privateSpaceUnlocked) {
                            items(items = privateApps, key = { "priv_${it.uniqueKey}" }) { app ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onLaunchApp(app) }
                                        .padding(vertical = theme.rowVerticalPadding)
                                ) {
                                    if (!settings.hideIcons) {
                                        AppIconView(
                                            app = app,
                                            iconStyle = settings.iconStyle,
                                            iconShape = settings.iconShape,
                                            iconSize = theme.iconSizeDp,
                                            iconPackPackage = settings.selectedIconPackPackage,
                                            showNotificationDot = settings.showNotificationDots
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                    }
                                    Text(
                                        text = app.effectiveLabel,
                                        color = theme.textPrimary.copy(alpha = 0.90f),
                                        fontSize = theme.appLabelSize
                                    )
                                }
                            }
                        }
                    }
                }

                // Straight-to-wheel Alphabet Scroller
                val highlightColor = if (settings.scrollerHighlightAuto) {
                    Color(0xFF3F7FE0)
                } else {
                    Color(settings.scrollerHighlightColorArgb)
                }

                AlphabetScroller(
                    letters = grouped.availableLetters,
                    side = settings.scrollerSide,
                    scrollerSize = settings.scrollerSize,
                    curveDepthPercent = settings.scrollerCurveDepth,
                    letterSizeSp = settings.scrollerLetterSizeSp,
                    highlightColor = highlightColor,
                    animationSpeed = settings.scrollerAnimationSpeed,
                    hapticsEnabled = settings.scrollerHapticsEnabled,
                    hapticStrength = settings.scrollerHapticStrength,
                    onLetterSelected = { letter ->
                        val targetIndex = grouped.letterToHeaderIndex[letter]
                            ?: grouped.letterToFirstAppIndex[letter]
                        if (targetIndex != null) {
                            scope.launch {
                                listState.scrollToItem(targetIndex)
                            }
                        }
                    },
                    modifier = Modifier.align(
                        if (settings.scrollerSide == ScrollerSide.RIGHT) {
                            Alignment.CenterEnd
                        } else {
                            Alignment.CenterStart
                        }
                    )
                )
            }
        }
    }
}

@Composable
private fun StripItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    primary: String,
    secondary: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.padding(horizontal = 4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = primary,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = secondary,
            color = Color.White.copy(alpha = 0.72f),
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StripDivider() {
    Box(
        modifier = Modifier
            .width(0.5.dp)
            .fillMaxHeight()
            .padding(vertical = 4.dp)
            .background(Color.White.copy(alpha = 0.22f))
    )
}
