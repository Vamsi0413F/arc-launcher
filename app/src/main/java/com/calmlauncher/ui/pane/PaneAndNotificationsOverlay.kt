package com.calmlauncher.ui.pane

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.calmlauncher.data.model.ControlTileType
import com.calmlauncher.data.model.LauncherNotification
import com.calmlauncher.data.model.LauncherSettings
import com.calmlauncher.data.model.MediaPlaybackState
import com.calmlauncher.service.WallpaperPalette
import com.calmlauncher.ui.components.GlassSurface
import com.calmlauncher.ui.theme.LocalLauncherTheme

@Composable
fun PaneAndNotificationsOverlay(
    initialPage: Int, // 0 = Notifications, 1 = Control Pane
    settings: LauncherSettings,
    palette: WallpaperPalette,
    notifications: List<LauncherNotification>,
    listenerConnected: Boolean,
    mediaState: MediaPlaybackState,
    onDismissNotification: (String) -> Unit,
    onClearAllNotifications: () -> Unit,
    onOpenNotification: (String) -> Unit,
    onUpdateTiles: (List<ControlTileType>) -> Unit,
    onToggleReelsBlocker: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalLauncherTheme.current
    val pagerState = rememberPagerState(initialPage = initialPage.coerceIn(0, 1), pageCount = { 2 })
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val tint = if (settings.glassColorAuto) palette.primaryAccent else Color(settings.glassCustomColorArgb)

    GlassSurface(
        style = settings.glassStyle,
        tintColor = tint,
        tintPercent = settings.glassTintPercent.coerceAtLeast(35),
        blurredWallpaper = palette.blurredBitmap,
        isDark = theme.isDark,
        cornerRadius = 0.dp,
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = statusTop + 10.dp, bottom = navBottom + 12.dp)
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { page ->
                if (page == 0) {
                    NotificationsPage(
                        notifications = notifications,
                        listenerConnected = listenerConnected,
                        onDismiss = onDismissNotification,
                        onClearAll = onClearAllNotifications,
                        onOpenNotification = onOpenNotification
                    )
                } else {
                    ControlPanePage(
                        settings = settings,
                        mediaState = mediaState,
                        onUpdateTiles = onUpdateTiles,
                        onToggleReelsBlocker = onToggleReelsBlocker
                    )
                }
            }

            // Bottom page dots + close handle
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
            ) {
                for (idx in 0..1) {
                    val active = pagerState.currentPage == idx
                    val widthDp by animateDpAsState(if (active) 18.dp else 6.dp, label = "dotW")
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .height(6.dp)
                            .width(widthDp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (active) theme.softAccent else Color.White.copy(alpha = 0.35f))
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Icon(
                    imageVector = Icons.Outlined.KeyboardArrowUp,
                    contentDescription = "Close",
                    tint = Color.White.copy(alpha = 0.6f),
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .clickable(onClick = onClose)
                )
            }
        }
    }
}
