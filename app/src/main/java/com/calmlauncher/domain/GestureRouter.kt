package com.calmlauncher.domain

import com.calmlauncher.data.model.GestureAction
import com.calmlauncher.data.model.GestureSlot
import com.calmlauncher.data.model.LauncherSettings
import kotlin.math.abs

object GestureRouter {

    fun resolve(
        slot: GestureSlot,
        mapping: Map<GestureSlot, GestureAction>
    ): GestureAction {
        return mapping[slot] ?: GestureAction.Nothing
    }

    fun reassign(
        mapping: Map<GestureSlot, GestureAction>,
        slot: GestureSlot,
        newAction: GestureAction
    ): Map<GestureSlot, GestureAction> {
        return mapping.toMutableMap().apply {
            this[slot] = newAction
        }
    }

    fun defaults(): Map<GestureSlot, GestureAction> = LauncherSettings.defaultGestureMap()

    /**
     * Classifies a single-finger vertical swipe on the home screen.
     * - Swipes starting in the bottom system-reserved strip return null (left to Android).
     * - Swipes starting in the very top edge return null (left to Android's shade).
     */
    fun classifyVerticalSwipe(
        startX: Float,
        startY: Float,
        deltaX: Float,
        deltaY: Float,
        screenWidth: Float,
        screenHeight: Float,
        topShadeReservedPx: Float,
        bottomSystemReservedPx: Float,
        minSwipeDistancePx: Float
    ): GestureSlot? {
        if (screenWidth <= 0f || screenHeight <= 0f) return null
        if (startY <= topShadeReservedPx) return null
        if (startY >= screenHeight - bottomSystemReservedPx) return null

        // Require predominantly vertical swipe
        if (abs(deltaY) < minSwipeDistancePx || abs(deltaY) <= abs(deltaX) * 1.15f) {
            return null
        }

        return if (deltaY > 0f) {
            // Swipe down
            if (startX < screenWidth * 0.5f) {
                GestureSlot.SWIPE_DOWN_LEFT
            } else {
                GestureSlot.SWIPE_DOWN_RIGHT
            }
        } else {
            // Swipe up from middle (above bottom system strip)
            GestureSlot.SWIPE_UP_MIDDLE
        }
    }
}
