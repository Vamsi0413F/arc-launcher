package com.calmlauncher.ui.pane

import android.provider.Settings
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AirplanemodeActive
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.Brightness6
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DataSaverOn
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.FilterBAndW
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MobiledataOff
import androidx.compose.material.icons.outlined.Nfc
import androidx.compose.material.icons.outlined.Nightlight
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.ScreenLockPortrait
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.Screenshot
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material.icons.outlined.Wallet
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.WifiTethering
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calmlauncher.data.model.ControlCategory
import com.calmlauncher.data.model.ControlTileType
import com.calmlauncher.data.model.LauncherSettings
import com.calmlauncher.data.model.MediaPlaybackState
import com.calmlauncher.service.LauncherNotificationListenerService
import com.calmlauncher.service.SystemActionsHelper
import com.calmlauncher.ui.theme.LocalLauncherTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ControlPanePage(
    settings: LauncherSettings,
    mediaState: MediaPlaybackState,
    onUpdateTiles: (List<ControlTileType>) -> Unit,
    onToggleReelsBlocker: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val theme = LocalLauncherTheme.current

    var editMode by remember { mutableStateOf(false) }
    var showAddSheet by remember { mutableStateOf(false) }
    var torchOn by remember { mutableStateOf(false) }
    var brightness by remember { mutableFloatStateOf(SystemActionsHelper.getBrightnessFraction(context)) }
    var volume by remember { mutableFloatStateOf(SystemActionsHelper.getVolumeFraction(context)) }

    val jiggleTransition = rememberInfiniteTransition(label = "jiggle")
    val jiggleAngle by jiggleTransition.animateFloat(
        initialValue = -1.2f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(tween(320), RepeatMode.Reverse),
        label = "jiggleAngle"
    )

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // Top Edit / Done pill
        item(key = "pane_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (editMode) theme.softAccent else Color.White.copy(alpha = 0.14f)
                        )
                        .clickable { editMode = !editMode }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    if (!editMode) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                    }
                    Text(
                        text = if (editMode) "Done" else "Edit",
                        color = if (editMode) theme.deepTint else Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Pinned Music Player (always at the very top, never removable)
        item(key = "pinned_music") {
            PinnedMusicCard(
                mediaState = mediaState,
                onPlayPause = { LauncherNotificationListenerService.togglePlayPause(context) },
                onPrev = { LauncherNotificationListenerService.skipPrevious() },
                onNext = { LauncherNotificationListenerService.skipNext() },
                onSeek = { pos -> LauncherNotificationListenerService.seekTo(pos) }
            )
        }

        // Core structural row: Connectivity cluster (2x2) + Brightness (1x2) + Volume (1x2)
        val hasCoreCluster = settings.controlPaneTiles.any {
            it == ControlTileType.CONNECTIVITY_CLUSTER ||
                it == ControlTileType.BRIGHTNESS_SLIDER ||
                it == ControlTileType.VOLUME_SLIDER
        }
        if (hasCoreCluster) {
            item(key = "core_controls") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(152.dp)
                ) {
                    if (ControlTileType.CONNECTIVITY_CLUSTER in settings.controlPaneTiles) {
                        RemovableTileWrapper(
                            editMode = editMode,
                            jiggleAngle = jiggleAngle,
                            onRemove = {
                                onUpdateTiles(settings.controlPaneTiles - ControlTileType.CONNECTIVITY_CLUSTER)
                            },
                            modifier = Modifier
                                .weight(2f)
                                .fillMaxHeight()
                        ) {
                            ConnectivityClusterTile()
                        }
                    }

                    if (ControlTileType.BRIGHTNESS_SLIDER in settings.controlPaneTiles) {
                        RemovableTileWrapper(
                            editMode = editMode,
                            jiggleAngle = jiggleAngle,
                            onRemove = {
                                onUpdateTiles(settings.controlPaneTiles - ControlTileType.BRIGHTNESS_SLIDER)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            VerticalControlSlider(
                                value = brightness,
                                icon = Icons.Outlined.Brightness6,
                                onValueChange = { next ->
                                    brightness = next
                                    SystemActionsHelper.setBrightnessFraction(context, next)
                                }
                            )
                        }
                    }

                    if (ControlTileType.VOLUME_SLIDER in settings.controlPaneTiles) {
                        RemovableTileWrapper(
                            editMode = editMode,
                            jiggleAngle = jiggleAngle,
                            onRemove = {
                                onUpdateTiles(settings.controlPaneTiles - ControlTileType.VOLUME_SLIDER)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            VerticalControlSlider(
                                value = volume,
                                icon = Icons.Outlined.VolumeUp,
                                onValueChange = { next ->
                                    volume = next
                                    SystemActionsHelper.setVolumeFraction(context, next)
                                }
                            )
                        }
                    }
                }
            }
        }

        // Shortcut 1x1 tiles in 4-column rows
        val shortcutTiles = settings.controlPaneTiles.filter {
            it != ControlTileType.CONNECTIVITY_CLUSTER &&
                it != ControlTileType.BRIGHTNESS_SLIDER &&
                it != ControlTileType.VOLUME_SLIDER
        }
        val rows = shortcutTiles.chunked(4)
        items(rows.size) { rowIndex ->
            val rowItems = rows[rowIndex]
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                for (tile in rowItems) {
                    val isActive = when (tile) {
                        ControlTileType.FLASHLIGHT -> torchOn
                        ControlTileType.AUTO_ROTATE -> SystemActionsHelper.isAutoRotateEnabled(context)
                        ControlTileType.REELS_BLOCKER -> settings.reelsBlockerActive
                        else -> false
                    }
                    RemovableTileWrapper(
                        editMode = editMode,
                        jiggleAngle = jiggleAngle,
                        onRemove = {
                            onUpdateTiles(settings.controlPaneTiles - tile)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        ShortcutTile(
                            tile = tile,
                            isActive = isActive,
                            onClick = {
                                if (editMode) {
                                    // Tap in edit mode moves tile forward for quick reordering
                                    val list = settings.controlPaneTiles.toMutableList()
                                    val idx = list.indexOf(tile)
                                    if (idx > 0) {
                                        list.removeAt(idx)
                                        list.add(idx - 1, tile)
                                        onUpdateTiles(list)
                                    }
                                } else {
                                    SystemActionsHelper.handleControlTileClick(
                                        context = context,
                                        tile = tile,
                                        currentActive = isActive,
                                        onToggleReelsBlocker = onToggleReelsBlocker,
                                        onTorchChanged = { torchOn = it }
                                    )
                                }
                            }
                        )
                    }
                }
                repeat(4 - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        // Add controls slot in Edit mode
        if (editMode) {
            item(key = "add_controls_slot") {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                        .clickable { showAddSheet = true }
                        .padding(vertical = 14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Add controls",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }

    if (showAddSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAddSheet = false },
            sheetState = sheetState,
            containerColor = Color(0xFF1E1228).copy(alpha = 0.96f),
            contentColor = Color.White
        ) {
            AddControlsSheetContent(
                addedTiles = settings.controlPaneTiles.toSet(),
                onAddTile = { tile ->
                    if (tile !in settings.controlPaneTiles) {
                        onUpdateTiles(settings.controlPaneTiles + tile)
                    }
                },
                onDone = { showAddSheet = false }
            )
        }
    }
}

@Composable
private fun PinnedMusicCard(
    mediaState: MediaPlaybackState,
    onPlayPause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit
) {
    val theme = LocalLauncherTheme.current
    val progress = if (mediaState.durationMs > 0L) {
        (mediaState.positionMs.toFloat() / mediaState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White.copy(alpha = 0.16f))
            .border(0.5.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(20.dp))
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFFF3A35C), Color(0xFFC8577A), Color(0xFF3A1F45))
                        )
                    )
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = mediaState.title,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Outlined.PushPin,
                        contentDescription = "Pinned",
                        tint = theme.softAccent,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Text(
                    text = mediaState.artist,
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Slider(
            value = progress,
            onValueChange = { frac ->
                onSeek((frac * mediaState.durationMs).toLong())
            },
            colors = SliderDefaults.colors(
                thumbColor = theme.softAccent,
                activeTrackColor = theme.softAccent,
                inactiveTrackColor = Color.White.copy(alpha = 0.22f)
            ),
            modifier = Modifier.height(18.dp)
        )

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Outlined.SkipPrevious,
                contentDescription = "Previous",
                tint = Color.White,
                modifier = Modifier
                    .size(24.dp)
                    .clickable(onClick = onPrev)
            )
            Spacer(modifier = Modifier.width(28.dp))
            if (!mediaState.hasActiveSession && !mediaState.isPlaying) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(theme.softAccent)
                        .clickable(onClick = onPlayPause)
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PlayArrow,
                        contentDescription = "Resume",
                        tint = theme.deepTint,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Resume",
                        color = theme.deepTint,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            } else {
                Icon(
                    imageVector = if (mediaState.isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                    contentDescription = if (mediaState.isPlaying) "Pause" else "Play",
                    tint = theme.softAccent,
                    modifier = Modifier
                        .size(28.dp)
                        .clickable(onClick = onPlayPause)
                )
            }
            Spacer(modifier = Modifier.width(28.dp))
            Icon(
                imageVector = Icons.Outlined.SkipNext,
                contentDescription = "Next",
                tint = Color.White,
                modifier = Modifier
                    .size(24.dp)
                    .clickable(onClick = onNext)
            )
        }
    }
}

@Composable
private fun ConnectivityClusterTile() {
    val context = LocalContext.current
    val theme = LocalLauncherTheme.current

    Column(
        verticalArrangement = Arrangement.SpaceEvenly,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White.copy(alpha = 0.12f))
            .border(0.5.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(20.dp))
            .padding(12.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier.fillMaxWidth()
        ) {
            ClusterButton(
                icon = Icons.Outlined.AirplanemodeActive,
                active = false,
                activeBg = theme.softAccent,
                activeFg = theme.deepTint,
                onClick = { SystemActionsHelper.openConnectivityPanel(context, Settings.ACTION_AIRPLANE_MODE_SETTINGS) }
            )
            ClusterButton(
                icon = Icons.Outlined.MobiledataOff,
                active = true,
                activeBg = theme.softAccent,
                activeFg = theme.deepTint,
                onClick = { SystemActionsHelper.openConnectivityPanel(context, Settings.ACTION_NETWORK_OPERATOR_SETTINGS) }
            )
        }
        Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier.fillMaxWidth()
        ) {
            ClusterButton(
                icon = Icons.Outlined.Wifi,
                active = true,
                activeBg = theme.softAccent,
                activeFg = theme.deepTint,
                onClick = {
                    val action = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                        Settings.Panel.ACTION_WIFI
                    } else {
                        Settings.ACTION_WIFI_SETTINGS
                    }
                    SystemActionsHelper.openConnectivityPanel(context, action)
                }
            )
            ClusterButton(
                icon = Icons.Outlined.Bluetooth,
                active = true,
                activeBg = theme.softAccent,
                activeFg = theme.deepTint,
                onClick = { SystemActionsHelper.openConnectivityPanel(context, Settings.ACTION_BLUETOOTH_SETTINGS) }
            )
        }
    }
}

@Composable
private fun ClusterButton(
    icon: ImageVector,
    active: Boolean,
    activeBg: Color,
    activeFg: Color,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(50.dp)
            .clip(CircleShape)
            .background(if (active) activeBg else Color.White.copy(alpha = 0.16f))
            .clickable(onClick = onClick)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) activeFg else Color.White,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun VerticalControlSlider(
    value: Float,
    icon: ImageVector,
    onValueChange: (Float) -> Unit
) {
    val theme = LocalLauncherTheme.current
    var heightPx by remember { mutableFloatStateOf(1f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White.copy(alpha = 0.12f))
            .border(0.5.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(20.dp))
            .onSizeChanged { heightPx = it.height.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, dragAmount ->
                    change.consume()
                    val delta = -dragAmount / heightPx
                    onValueChange((value + delta).coerceIn(0f, 1f))
                }
            }
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(value.coerceIn(0.05f, 1f))
                .background(theme.softAccent)
        )
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = theme.deepTint,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp)
                .size(20.dp)
        )
    }
}

@Composable
private fun ShortcutTile(
    tile: ControlTileType,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val theme = LocalLauncherTheme.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(20.dp))
            .background(if (isActive) theme.softAccent else Color.White.copy(alpha = 0.12f))
            .border(0.5.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(4.dp)
    ) {
        Icon(
            imageVector = tileIcon(tile),
            contentDescription = tile.label,
            tint = if (isActive) theme.deepTint else Color.White,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = tile.label,
            color = if (isActive) theme.deepTint else Color.White.copy(alpha = 0.80f),
            fontSize = 9.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun RemovableTileWrapper(
    editMode: Boolean,
    jiggleAngle: Float,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier.graphicsLayer {
            rotationZ = if (editMode) jiggleAngle else 0f
        }
    ) {
        content()
        if (editMode) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = (-4).dp, y = (-4).dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFF0F0F2))
                    .clickable(onClick = onRemove)
            ) {
                Text(
                    text = "−",
                    color = Color(0xFF3A1F45),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun AddControlsSheetContent(
    addedTiles: Set<ControlTileType>,
    onAddTile: (ControlTileType) -> Unit,
    onDone: () -> Unit
) {
    val theme = LocalLauncherTheme.current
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
                text = "Add controls",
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
                    .clickable(onClick = onDone)
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            contentPadding = PaddingValues(bottom = 28.dp),
            modifier = Modifier.height(420.dp)
        ) {
            for (cat in ControlCategory.entries) {
                val itemsInCat = ControlTileType.entries.filter { it.category == cat }
                item(key = "cat_${cat.name}") {
                    Text(
                        text = cat.title,
                        color = Color.White.copy(alpha = 0.50f),
                        fontSize = 10.sp,
                        letterSpacing = 0.5.sp,
                        modifier = Modifier.padding(top = 12.dp, bottom = 8.dp)
                    )
                }
                val rows = itemsInCat.chunked(4)
                items(rows.size) { rowIndex ->
                    val rowItems = rows[rowIndex]
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    ) {
                        for (tile in rowItems) {
                            val isAdded = tile in addedTiles
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .alpha(if (isAdded) 0.42f else 1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .clickable(enabled = !isAdded) { onAddTile(tile) }
                                    .padding(vertical = 10.dp, horizontal = 4.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = tileIcon(tile),
                                        contentDescription = tile.label,
                                        tint = theme.softAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = tile.label,
                                        color = Color.White,
                                        fontSize = 9.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isAdded) {
                                    Text(
                                        text = "Added",
                                        color = theme.softAccent,
                                        fontSize = 7.sp,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(end = 4.dp)
                                    )
                                }
                            }
                        }
                        repeat(4 - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

private fun tileIcon(tile: ControlTileType): ImageVector = when (tile) {
    ControlTileType.HOTSPOT -> Icons.Outlined.WifiTethering
    ControlTileType.NFC -> Icons.Outlined.Nfc
    ControlTileType.LOCATION -> Icons.Outlined.LocationOn
    ControlTileType.VPN -> Icons.Outlined.VpnKey
    ControlTileType.CAST -> Icons.Outlined.Cast
    ControlTileType.QUICK_SHARE -> Icons.Outlined.Share
    ControlTileType.DARK_MODE -> Icons.Outlined.DarkMode
    ControlTileType.NIGHT_LIGHT -> Icons.Outlined.Nightlight
    ControlTileType.AUTO_ROTATE -> Icons.Outlined.ScreenRotation
    ControlTileType.SCREEN_RECORD -> Icons.Outlined.Videocam
    ControlTileType.SCREENSHOT -> Icons.Outlined.Screenshot
    ControlTileType.SCREEN_OFF -> Icons.Outlined.ScreenLockPortrait
    ControlTileType.DND -> Icons.Outlined.DoNotDisturbOn
    ControlTileType.SILENT -> Icons.Outlined.VolumeOff
    ControlTileType.VIBRATE -> Icons.Outlined.Vibration
    ControlTileType.EQUALIZER -> Icons.Outlined.Equalizer
    ControlTileType.FLASHLIGHT -> Icons.Outlined.FlashlightOn
    ControlTileType.CAMERA -> Icons.Outlined.CameraAlt
    ControlTileType.QR_SCANNER -> Icons.Outlined.QrCodeScanner
    ControlTileType.TIMER -> Icons.Outlined.Timer
    ControlTileType.ALARM -> Icons.Outlined.Alarm
    ControlTileType.STOPWATCH -> Icons.Outlined.Timer
    ControlTileType.CALCULATOR -> Icons.Outlined.Calculate
    ControlTileType.RECORDER -> Icons.Outlined.Mic
    ControlTileType.WALLET -> Icons.Outlined.Wallet
    ControlTileType.BATTERY_SAVER -> Icons.Outlined.BatterySaver
    ControlTileType.DATA_SAVER -> Icons.Outlined.DataSaverOn
    ControlTileType.FOCUS_MODE -> Icons.Outlined.VisibilityOff
    ControlTileType.REELS_BLOCKER -> Icons.Outlined.VisibilityOff
    ControlTileType.GRAYSCALE -> Icons.Outlined.FilterBAndW
    else -> Icons.Outlined.Brightness6
}
