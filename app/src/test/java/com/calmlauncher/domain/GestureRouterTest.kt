package com.calmlauncher.domain

import com.calmlauncher.data.model.GestureAction
import com.calmlauncher.data.model.GestureSlot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GestureRouterTest {

    @Test
    fun `default gesture mapping matches approved spec`() {
        val defaults = GestureRouter.defaults()
        assertEquals(GestureAction.OpenControlPane, GestureRouter.resolve(GestureSlot.SWIPE_DOWN_LEFT, defaults))
        assertEquals(GestureAction.OpenNotifications, GestureRouter.resolve(GestureSlot.SWIPE_DOWN_RIGHT, defaults))
        assertEquals(GestureAction.OpenSearch, GestureRouter.resolve(GestureSlot.SWIPE_UP_MIDDLE, defaults))
        assertEquals(GestureAction.LockScreen, GestureRouter.resolve(GestureSlot.DOUBLE_TAP_EMPTY, defaults))
        assertEquals(GestureAction.OpenHiddenApps, GestureRouter.resolve(GestureSlot.TWO_FINGER_SWIPE_UP, defaults))
    }

    @Test
    fun `reassign updates single slot without mutating others`() {
        val defaults = GestureRouter.defaults()
        val launchSpotify = GestureAction.LaunchApp("com.spotify.music", "Spotify")
        val updated = GestureRouter.reassign(defaults, GestureSlot.DOUBLE_TAP_EMPTY, launchSpotify)

        assertEquals(launchSpotify, GestureRouter.resolve(GestureSlot.DOUBLE_TAP_EMPTY, updated))
        assertEquals(GestureAction.OpenSearch, GestureRouter.resolve(GestureSlot.SWIPE_UP_MIDDLE, updated))
    }

    @Test
    fun `classifyVerticalSwipe respects system bottom and top reserved strips`() {
        // Swipe starting in bottom system strip -> null
        assertNull(
            GestureRouter.classifyVerticalSwipe(
                startX = 500f,
                startY = 2350f,
                deltaX = 0f,
                deltaY = -300f,
                screenWidth = 1080f,
                screenHeight = 2400f,
                topShadeReservedPx = 80f,
                bottomSystemReservedPx = 120f,
                minSwipeDistancePx = 100f
            )
        )

        // Swipe up from middle -> SWIPE_UP_MIDDLE
        assertEquals(
            GestureSlot.SWIPE_UP_MIDDLE,
            GestureRouter.classifyVerticalSwipe(
                startX = 500f,
                startY = 1400f,
                deltaX = 10f,
                deltaY = -250f,
                screenWidth = 1080f,
                screenHeight = 2400f,
                topShadeReservedPx = 80f,
                bottomSystemReservedPx = 120f,
                minSwipeDistancePx = 100f
            )
        )

        // Swipe down on left half -> SWIPE_DOWN_LEFT
        assertEquals(
            GestureSlot.SWIPE_DOWN_LEFT,
            GestureRouter.classifyVerticalSwipe(
                startX = 300f,
                startY = 400f,
                deltaX = 0f,
                deltaY = 250f,
                screenWidth = 1080f,
                screenHeight = 2400f,
                topShadeReservedPx = 80f,
                bottomSystemReservedPx = 120f,
                minSwipeDistancePx = 100f
            )
        )
    }
}
