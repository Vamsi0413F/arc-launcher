package com.calmlauncher.ui.hidden

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calmlauncher.data.model.AppInfo
import com.calmlauncher.data.model.LauncherNotification
import com.calmlauncher.data.model.LauncherSettings
import com.calmlauncher.service.WallpaperPalette
import com.calmlauncher.ui.components.AppIconView
import com.calmlauncher.ui.components.GlassSurface
import com.calmlauncher.ui.theme.LocalLauncherTheme
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HiddenAppsScreen(
    allApps: List<AppInfo>,
    hiddenNotifications: List<LauncherNotification>,
    settings: LauncherSettings,
    palette: WallpaperPalette,
    onLaunchApp: (AppInfo) -> Unit,
    onToggleHidden: (AppInfo, Boolean) -> Unit,
    onDismissNotification: (String) -> Unit,
    onClearAllNotifications: () -> Unit,
    onOpenNotification: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalLauncherTheme.current
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val hiddenApps = remember(allApps) {
        allApps.filter { it.isHidden }.sortedBy { it.effectiveLabel.lowercase() }
    }

    var notifExpanded by remember { mutableStateOf(false) }
    var showManageSheet by remember { mutableStateOf(false) }
    var recentlyUnhidden by remember { mutableStateOf<AppInfo?>(null) }
    val undoProgress = remember { Animatable(1f) }

    LaunchedEffect(recentlyUnhidden) {
        val app = recentlyUnhidden ?: return@LaunchedEffect
        undoProgress.snapTo(1f)
        undoProgress.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 4000, easing = LinearEasing)
        )
        if (recentlyUnhidden == app) {
            recentlyUnhidden = null
        }
    }

    val tint = if (settings.glassColorAuto) palette.primaryAccent else Color(settings.glassCustomColorArgb)

    GlassSurface(
        style = settings.glassStyle,
        tintColor = tint,
        tintPercent = settings.glassTintPercent.coerceAtLeast(38),
        blurredWallpaper = palette.blurredBitmap,
        isDark = theme.isDark,
        cornerRadius = 0.dp,
        modifier = modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        top = statusTop + 14.dp,
                        bottom = navBottom + 14.dp,
                        start = 16.dp,
                        end = 16.dp
                    )
            ) {
                // Header: "Hidden apps" + "Manage" pill (No search bar per spec)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Hidden apps",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.14f))
                            .clickable { showManageSheet = true }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Manage",
                            color = Color.White,
                            fontSize = 12.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Pinned notification bar at the top
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(0.5.dp, Color(0xFFFFE6D7).copy(alpha = 0.30f), RoundedCornerShape(16.dp))
                        .animateContentSize()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = hiddenNotifications.isNotEmpty()) {
                                notifExpanded = !notifExpanded
                            }
                            .padding(horizontal = 12.dp, vertical = 11.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = null,
                            tint = theme.softAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(9.dp))
                        Text(
                            text = if (hiddenNotifications.isEmpty()) "No new notifications" else "Notifications",
                            color = Color.White,
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f)
                        )
                        if (hiddenNotifications.isNotEmpty()) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(theme.softAccent)
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = hiddenNotifications.size.toString(),
                                    color = theme.deepTint,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = if (notifExpanded) {
                                    Icons.Outlined.KeyboardArrowUp
                                } else {
                                    Icons.Outlined.KeyboardArrowDown
                                },
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.65f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    if (notifExpanded && hiddenNotifications.isNotEmpty()) {
                        for (notif in hiddenNotifications) {
                            HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.10f))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onOpenNotification(notif.key)
                                        onDismissNotification(notif.key)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = notif.appName,
                                        color = Color.White.copy(alpha = 0.65f),
                                        fontSize = 10.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Dismiss",
                                        tint = Color.White.copy(alpha = 0.6f),
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clickable { onDismissNotification(notif.key) }
                                    )
                                }
                                Text(
                                    text = notif.title,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (notif.text.isNotBlank()) {
                                    Text(
                                        text = notif.text,
                                        color = Color.White.copy(alpha = 0.78f),
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.10f))
                        Box(
                            contentAlignment = Alignment.CenterEnd,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onClearAllNotifications)
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "Clear all",
                                color = theme.softAccent,
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "HIDDEN APPS",
                    color = Color.White.copy(alpha = 0.50f),
                    fontSize = 10.sp,
                    letterSpacing = 0.5.sp,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                )

                if (hiddenApps.isEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(0.5.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                            .padding(24.dp)
                    ) {
                        Text(
                            text = "No hidden apps. Tap Manage to hide apps.",
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 12.sp
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(0.5.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                    ) {
                        items(
                            items = hiddenApps,
                            key = { it.uniqueKey }
                        ) { app ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onLaunchApp(app) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                AppIconView(
                                    app = app,
                                    iconStyle = settings.iconStyle,
                                    iconShape = settings.iconShape,
                                    iconSize = 26.dp,
                                    iconPackPackage = settings.selectedIconPackPackage,
                                    showNotificationDot = true
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = app.effectiveLabel,
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    imageVector = Icons.Outlined.Visibility,
                                    contentDescription = "Unhide",
                                    tint = Color.White.copy(alpha = 0.65f),
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clickable {
                                            onToggleHidden(app, false)
                                            recentlyUnhidden = app
                                        }
                                )
                            }
                            HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.07f))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Launcher-hiding does not hide apps from phone settings, the Play Store, other launchers or recents. Private Space (Android 15+) is the real option.",
                    color = Color.White.copy(alpha = 0.45f),
                    fontSize = 10.sp,
                    lineHeight = 14.sp,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            // 4-second Undo snackbar
            AnimatedVisibility(
                visible = recentlyUnhidden != null,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 16.dp, end = 16.dp, bottom = navBottom + 18.dp)
            ) {
                val app = recentlyUnhidden
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF140E1C).copy(alpha = 0.94f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp)
                    ) {
                        Text(
                            text = "${app?.effectiveLabel ?: "App"} unhidden",
                            color = Color.White,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "Undo",
                            color = theme.softAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.clickable {
                                app?.let { onToggleHidden(it, true) }
                                recentlyUnhidden = null
                            }
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(undoProgress.value)
                            .height(2.dp)
                            .background(theme.softAccent)
                    )
                }
            }
        }
    }

    if (showManageSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showManageSheet = false },
            sheetState = sheetState,
            containerColor = Color(0xFF1E1228).copy(alpha = 0.96f),
            contentColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Choose apps to hide",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White
                    )
                    Text(
                        text = "Done",
                        color = theme.deepTint,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(theme.softAccent)
                            .clickable { showManageSheet = false }
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                val sortedAll = remember(allApps) {
                    allApps.sortedBy { it.effectiveLabel.lowercase() }
                }
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.height(420.dp)
                ) {
                    items(items = sortedAll, key = { it.uniqueKey }) { app ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleHidden(app, !app.isHidden) }
                                .padding(vertical = 8.dp)
                        ) {
                            AppIconView(
                                app = app,
                                iconStyle = settings.iconStyle,
                                iconShape = settings.iconShape,
                                iconSize = 24.dp,
                                iconPackPackage = settings.selectedIconPackPackage,
                                showNotificationDot = false
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = app.effectiveLabel,
                                color = Color.White,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Checkbox(
                                checked = app.isHidden,
                                onCheckedChange = { checked -> onToggleHidden(app, checked) },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = theme.softAccent,
                                    checkmarkColor = theme.deepTint,
                                    uncheckedColor = Color.White.copy(alpha = 0.5f)
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
