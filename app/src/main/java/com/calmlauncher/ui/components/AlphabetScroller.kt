package com.calmlauncher.ui.components

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calmlauncher.data.model.AnimationSpeed
import com.calmlauncher.data.model.HapticStrength
import com.calmlauncher.data.model.ScrollerSide
import com.calmlauncher.data.model.ScrollerSize
import com.calmlauncher.domain.ScrollerMath
import com.calmlauncher.ui.theme.LocalLauncherTheme
import kotlin.math.roundToInt

@Composable
fun AlphabetScroller(
    letters: List<Char>,
    side: ScrollerSide,
    scrollerSize: ScrollerSize,
    curveDepthPercent: Int,
    letterSizeSp: Int,
    highlightColor: Color,
    animationSpeed: AnimationSpeed,
    hapticsEnabled: Boolean,
    hapticStrength: HapticStrength,
    onLetterSelected: (Char) -> Unit,
    modifier: Modifier = Modifier
) {
    if (letters.isEmpty()) return

    val context = LocalContext.current
    val density = LocalDensity.current
    val theme = LocalLauncherTheme.current

    var boxWidthPx by remember { mutableFloatStateOf(0f) }
    var boxHeightPx by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var selectedIndex by remember { mutableIntStateOf(-1) }
    var targetIndexFloat by remember { mutableFloatStateOf(0f) }
    var fingerY by remember { mutableFloatStateOf(0f) }

    val animDuration = when (animationSpeed) {
        AnimationSpeed.RELAXED -> 280
        AnimationSpeed.NORMAL -> 180
        AnimationSpeed.SNAPPY -> 100
    }

    val wheelAmount by animateFloatAsState(
        targetValue = if (isDragging) 1f else 0f,
        animationSpec = tween(durationMillis = animDuration),
        label = "wheelAmount"
    )

    val animatedIndexFloat by animateFloatAsState(
        targetValue = targetIndexFloat,
        animationSpec = tween(durationMillis = animDuration / 2),
        label = "indexFloat"
    )

    val wheelCenterY by animateFloatAsState(
        targetValue = if (isDragging) {
            fingerY.coerceIn(boxHeightPx * 0.22f, boxHeightPx * 0.78f)
        } else {
            boxHeightPx * 0.5f
        },
        animationSpec = tween(durationMillis = animDuration),
        label = "wheelCenterY"
    )

    // Inset letters slightly from the edge so deliberate touches beat Android's back swipe
    val edgeInsetPx = with(density) { 18.dp.toPx() }
    val exclusionHeightPx = with(density) { 196.dp.toPx() } // Android caps exclusion at ~200dp per side
    val restXPx = if (side == ScrollerSide.RIGHT) {
        (boxWidthPx - edgeInsetPx).coerceAtLeast(0f)
    } else {
        edgeInsetPx
    }

    val topPaddingPx = with(density) { 12.dp.toPx() }
    val bottomPaddingPx = with(density) { 16.dp.toPx() }
    val topY = topPaddingPx
    val bottomY = (boxHeightPx - bottomPaddingPx).coerceAtLeast(topY + 1f)

    Box(
        modifier = modifier
            .width(120.dp)
            .fillMaxHeight()
            .onSizeChanged { size ->
                boxWidthPx = size.width.toFloat()
                boxHeightPx = size.height.toFloat()
            }
            .systemGestureExclusion { coords ->
                // Reserve the middle portion of the edge where the thumb lands
                val h = coords.size.height.toFloat()
                val w = coords.size.width.toFloat()
                val center = h * 0.5f
                val halfExcl = (exclusionHeightPx * 0.5f).coerceAtMost(h * 0.5f)
                Rect(
                    left = if (side == ScrollerSide.RIGHT) (w - 48f).coerceAtLeast(0f) else 0f,
                    top = (center - halfExcl).coerceAtLeast(0f),
                    right = if (side == ScrollerSide.RIGHT) w else 48f.coerceAtMost(w),
                    bottom = (center + halfExcl).coerceAtMost(h)
                )
            }
            .pointerInput(letters, topY, bottomY, hapticsEnabled, hapticStrength) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    // Only capture if touch starts near the letters column
                    val touchNearLetters = if (side == ScrollerSide.RIGHT) {
                        down.position.x >= boxWidthPx - with(density) { 46.dp.toPx() }
                    } else {
                        down.position.x <= with(density) { 46.dp.toPx() }
                    }
                    if (!touchNearLetters) return@awaitEachGesture

                    down.consume()
                    isDragging = true
                    fingerY = down.position.y
                    val initialIdx = ScrollerMath.indexFromTouchY(down.position.y, topY, bottomY, letters.size)
                    if (initialIdx in letters.indices) {
                        selectedIndex = initialIdx
                        targetIndexFloat = initialIdx.toFloat()
                        onLetterSelected(letters[initialIdx])
                        if (hapticsEnabled) triggerScrollerHaptic(context, hapticStrength)
                    }

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                        change.consume()
                        fingerY = change.position.y
                        val idx = ScrollerMath.indexFromTouchY(change.position.y, topY, bottomY, letters.size)
                        if (idx in letters.indices) {
                            targetIndexFloat = idx.toFloat()
                            if (idx != selectedIndex) {
                                selectedIndex = idx
                                onLetterSelected(letters[idx])
                                if (hapticsEnabled) triggerScrollerHaptic(context, hapticStrength)
                            }
                        }
                    }

                    isDragging = false
                    selectedIndex = -1
                }
            }
    ) {
        if (boxHeightPx > 0f) {
            val layouts = ScrollerMath.computeWheelItems(
                letters = letters,
                currentIndexFloat = animatedIndexFloat,
                selectedIndex = selectedIndex,
                wheelAmount = wheelAmount,
                wheelCenterY = wheelCenterY,
                topY = topY,
                bottomY = bottomY,
                restXPx = restXPx,
                side = side,
                scrollerSize = scrollerSize,
                curveDepthPercent = curveDepthPercent,
                density = density.density
            )

            for (item in layouts) {
                if (item.alpha <= 0.02f) continue
                Text(
                    text = item.letter.toString(),
                    style = TextStyle(
                        color = if (item.isSelected) Color.White else theme.textPrimary.copy(alpha = 0.85f),
                        fontSize = letterSizeSp.sp,
                        fontWeight = if (item.isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.65f),
                            blurRadius = 3f
                        )
                    ),
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = item.xPx.roundToInt() - with(density) { 6.dp.roundToPx() },
                                y = item.yPx.roundToInt() - with(density) { 6.dp.roundToPx() }
                            )
                        }
                        .graphicsLayer {
                            scaleX = item.scale
                            scaleY = item.scale
                            alpha = item.alpha
                        }
                )
            }

            // Blue bubble beside the list showing the current letter
            val activeLetter = letters.getOrNull(selectedIndex)
            AnimatedVisibility(
                visible = isDragging && activeLetter != null,
                enter = fadeIn(tween(100)) + scaleIn(tween(100), initialScale = 0.7f),
                exit = fadeOut(tween(150)) + scaleOut(tween(150), targetScale = 0.7f),
                modifier = Modifier.offset {
                    val bubbleX = if (side == ScrollerSide.RIGHT) {
                        with(density) { 8.dp.roundToPx() }
                    } else {
                        (boxWidthPx - with(density) { 56.dp.toPx() }).roundToInt()
                    }
                    val bubbleY = (wheelCenterY - with(density) { 24.dp.toPx() }).roundToInt()
                        .coerceIn(0, (boxHeightPx - with(density) { 48.dp.toPx() }).roundToInt().coerceAtLeast(0))
                    IntOffset(bubbleX, bubbleY)
                }
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(highlightColor)
                ) {
                    Text(
                        text = activeLetter?.toString().orEmpty(),
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

private fun triggerScrollerHaptic(context: Context, strength: HapticStrength) {
    val durationMs = when (strength) {
        HapticStrength.LIGHT -> 6L
        HapticStrength.MEDIUM -> 12L
        HapticStrength.STRONG -> 22L
    }
    val amplitude = when (strength) {
        HapticStrength.LIGHT -> 60
        HapticStrength.MEDIUM -> 140
        HapticStrength.STRONG -> 230
    }
    runCatching {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(durationMs)
        }
    }
}
