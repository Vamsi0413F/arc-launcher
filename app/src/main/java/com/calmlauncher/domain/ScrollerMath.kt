package com.calmlauncher.domain

import com.calmlauncher.data.model.ScrollerSide
import com.calmlauncher.data.model.ScrollerSize
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

data class WheelLetterLayout(
    val letter: Char,
    val index: Int,
    val xPx: Float,
    val yPx: Float,
    val scale: Float,
    val alpha: Float,
    val isSelected: Boolean
)

/**
 * Pure geometry and index-mapping math for the straight-to-wheel alphabet scroller.
 * Matches the HTML prototype (`launcher_straight_to_wheel_scroller.html` and
 * `launcher_home_v3_weather_location.html`) while scaling cleanly to any screen density.
 */
object ScrollerMath {

    private const val STEP_RAD = 0.20f
    private const val MAX_ANGLE_RAD = 1.45f

    fun indexFromTouchY(
        touchY: Float,
        topY: Float,
        bottomY: Float,
        letterCount: Int
    ): Int {
        if (letterCount <= 0) return -1
        if (letterCount == 1) return 0
        val span = (bottomY - topY).coerceAtLeast(1f)
        val fraction = ((touchY - topY) / span).coerceIn(0f, 1f)
        return (fraction * (letterCount - 1)).toInt().coerceIn(0, letterCount - 1)
    }

    fun wheelRadiusPx(size: ScrollerSize, density: Float): Float {
        val dp = when (size) {
            ScrollerSize.SMALL -> 125f
            ScrollerSize.MEDIUM -> 155f
            ScrollerSize.LARGE -> 185f
        }
        return dp * density
    }

    fun computeWheelItems(
        letters: List<Char>,
        currentIndexFloat: Float,
        selectedIndex: Int,
        wheelAmount: Float, // 0f = straight vertical line, 1f = full arc wheel
        wheelCenterY: Float,
        topY: Float,
        bottomY: Float,
        restXPx: Float,
        side: ScrollerSide,
        scrollerSize: ScrollerSize,
        curveDepthPercent: Int, // 20..100, default 60
        density: Float
    ): List<WheelLetterLayout> {
        if (letters.isEmpty()) return emptyList()

        val count = letters.size
        val gap = if (count > 1) (bottomY - topY) / (count - 1).toFloat() else 0f
        val radius = wheelRadiusPx(scrollerSize, density)
        val dir = if (side == ScrollerSide.RIGHT) -1f else 1f
        val depthFactor = (curveDepthPercent.coerceIn(20, 100) / 100f)
        val cosMax = cos(MAX_ANGLE_RAD.toDouble()).toFloat()

        return letters.mapIndexed { i, letter ->
            // Straight line position at rest
            val yRest = topY + i * gap
            val xRest = restXPx

            // Circular wheel position when pressed/dragged
            val angle = (i - currentIndexFloat) * STEP_RAD
            val clampedAngle = angle.coerceIn(-MAX_ANGLE_RAD, MAX_ANGLE_RAD)
            val absClamped = min(abs(angle), MAX_ANGLE_RAD)

            val xWheel = restXPx + dir * (radius * cos(absClamped.toDouble()).toFloat() - radius * cosMax) * depthFactor
            val yWheel = wheelCenterY + radius * sin(clampedAngle.toDouble()).toFloat() * 0.78f

            val dist = abs(i - currentIndexFloat)
            val scaleWheel = 1f + 1.1f * max(0f, 1f - dist)
            val alphaWheel = if (abs(angle) < MAX_ANGLE_RAD) {
                max(0.15f, cos(angle.toDouble()).toFloat())
            } else {
                0f
            }

            // Interpolate between rest and wheel
            val x = xRest + (xWheel - xRest) * wheelAmount
            val y = yRest + (yWheel - yRest) * wheelAmount
            val scale = 1f + (scaleWheel - 1f) * wheelAmount
            val alpha = 0.82f + (alphaWheel - 0.82f) * wheelAmount

            WheelLetterLayout(
                letter = letter,
                index = i,
                xPx = x,
                yPx = y,
                scale = scale,
                alpha = alpha.coerceIn(0f, 1f),
                isSelected = i == selectedIndex && wheelAmount > 0.05f
            )
        }
    }
}
