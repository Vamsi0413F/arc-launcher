package com.calmlauncher.domain

import com.calmlauncher.data.model.AppInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppListGroupingTest {

    private fun app(label: String, hidden: Boolean = false, customLabel: String? = null) = AppInfo(
        packageName = "com.example.${label.lowercase().replace(" ", "")}",
        activityName = "MainActivity",
        label = label,
        customLabel = customLabel,
        isHidden = hidden
    )

    @Test
    fun `groupApps excludes hidden apps and includes only populated A-Z letters`() {
        val apps = listOf(
            app("YouTube"),
            app("Amazon"),
            app("WhatsApp", hidden = true),
            app("Calculator"),
            app("Chrome")
        )

        val grouped = AppListGrouping.groupApps(apps, includeHidden = false, showSectionHeaders = true)

        assertEquals(listOf('A', 'C', 'Y'), grouped.availableLetters)
        assertEquals(3, grouped.sections.size)
        assertEquals(4, grouped.totalVisibleCount)

        // Header indices: A@0 (Amazon@1), C@2 (Calculator@3, Chrome@4), Y@5 (YouTube@6)
        assertEquals(0, grouped.letterToHeaderIndex['A'])
        assertEquals(2, grouped.letterToHeaderIndex['C'])
        assertEquals(5, grouped.letterToHeaderIndex['Y'])
    }

    @Test
    fun `groupApps uses customLabel for sorting and sectioning`() {
        val apps = listOf(
            app("Phone", customLabel = "Dialer"),
            app("Amazon")
        )

        val grouped = AppListGrouping.groupApps(apps, showSectionHeaders = false)

        assertEquals(listOf('A', 'D'), grouped.availableLetters)
        assertEquals(0, grouped.letterToHeaderIndex['A'])
        assertEquals(1, grouped.letterToHeaderIndex['D'])
    }

    @Test
    fun `filterForSearch hides hidden apps unless exact name option is enabled`() {
        val apps = listOf(
            app("Discord", hidden = true),
            app("Drive", hidden = false)
        )

        val partialDefault = AppListGrouping.filterForSearch(apps, "di", showHiddenInExactSearch = false)
        assertTrue(partialDefault.isEmpty())

        val partialWithOption = AppListGrouping.filterForSearch(apps, "dis", showHiddenInExactSearch = true)
        assertTrue(partialWithOption.isEmpty())

        val exactWithOption = AppListGrouping.filterForSearch(apps, "discord", showHiddenInExactSearch = true)
        assertEquals(1, exactWithOption.size)
        assertEquals("Discord", exactWithOption.first().label)
        assertFalse(exactWithOption.first().packageName.isEmpty())
    }
}
