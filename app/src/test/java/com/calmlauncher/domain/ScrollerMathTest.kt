package com.calmlauncher.domain

import com.calmlauncher.data.model.ScrollerSide
import com.calmlauncher.data.model.ScrollerSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScrollerMathTest {

    @Test
    fun `indexFromTouchY maps top, middle, and bottom accurately and clamps`() {
        val top = 100f
        val bottom = 500f
        val count = 11 // indices 0..10

        assertEquals(0, ScrollerMath.indexFromTouchY(50f, top, bottom, count))
        assertEquals(0, ScrollerMath.indexFromTouchY(100f, top, bottom, count))
        assertEquals(5, ScrollerMath.indexFromTouchY(300f, top, bottom, count))
        assertEquals(10, ScrollerMath.indexFromTouchY(500f, top, bottom, count))
        assertEquals(10, ScrollerMath.indexFromTouchY(700f, top, bottom, count))
    }

    @Test
    fun `computeWheelItems forms straight line at rest and pushes selected letter out on wheel`() {
        val letters = listOf('A', 'B', 'C', 'D', 'E')
        val restItems = ScrollerMath.computeWheelItems(
            letters = letters,
            currentIndexFloat = 2f,
            selectedIndex = 2,
            wheelAmount = 0f,
            wheelCenterY = 300f,
            topY = 100f,
            bottomY = 500f,
            restXPx = 94f,
            side = ScrollerSide.RIGHT,
            scrollerSize = ScrollerSize.MEDIUM,
            curveDepthPercent = 60,
            density = 1f
        )

        // At rest, all letters sit at restXPx with scale 1f
        assertTrue(restItems.all { it.xPx == 94f && it.scale == 1f })

        val wheelItems = ScrollerMath.computeWheelItems(
            letters = letters,
            currentIndexFloat = 2f,
            selectedIndex = 2,
            wheelAmount = 1f,
            wheelCenterY = 300f,
            topY = 100f,
            bottomY = 500f,
            restXPx = 94f,
            side = ScrollerSide.RIGHT,
            scrollerSize = ScrollerSize.MEDIUM,
            curveDepthPercent = 60,
            density = 1f
        )

        val centerItem = wheelItems[2]
        val outerItem = wheelItems[0]
        assertTrue(centerItem.isSelected)
        // Selected letter on right edge is pushed furthest left (smaller xPx) and scaled largest
        assertTrue(centerItem.xPx < outerItem.xPx)
        assertTrue(centerItem.scale > outerItem.scale)
    }
}
