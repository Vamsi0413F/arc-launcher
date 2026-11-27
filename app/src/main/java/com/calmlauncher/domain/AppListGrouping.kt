package com.calmlauncher.domain

import com.calmlauncher.data.model.AppInfo

data class AppSection(
    val letter: Char,
    val apps: List<AppInfo>
)

data class GroupedAppList(
    val sections: List<AppSection>,
    val availableLetters: List<Char>,
    val letterToHeaderIndex: Map<Char, Int>,
    val letterToFirstAppIndex: Map<Char, Int>,
    val totalVisibleCount: Int
)

object AppListGrouping {

    fun sectionLetterFor(label: String): Char {
        val first = label.trim().firstOrNull()?.uppercaseChar() ?: return '#'
        return if (first in 'A'..'Z') first else '#'
    }

    /**
     * Groups visible apps into A-Z sections (plus '#' for non-alpha if present).
     * Only letters that actually have apps are included in [availableLetters].
     */
    fun groupApps(
        apps: List<AppInfo>,
        includeHidden: Boolean = false,
        showSectionHeaders: Boolean = true
    ): GroupedAppList {
        val filtered = if (includeHidden) apps else apps.filterNot { it.isHidden }
        val sorted = filtered.sortedWith(
            compareBy<AppInfo>(
                { sectionLetterFor(it.effectiveLabel) == '#' },
                { it.effectiveLabel.lowercase() }
            )
        )

        val groupedMap = linkedMapOf<Char, MutableList<AppInfo>>()
        for (app in sorted) {
            val letter = sectionLetterFor(app.effectiveLabel)
            groupedMap.getOrPut(letter) { mutableListOf() }.add(app)
        }

        val sections = groupedMap.entries.map { (letter, list) ->
            AppSection(letter = letter, apps = list)
        }

        // Scroller shows only A..Z letters that have apps (per spec section 6)
        val availableLetters = sections
            .map { it.letter }
            .filter { it in 'A'..'Z' }

        val letterToHeaderIndex = mutableMapOf<Char, Int>()
        val letterToFirstAppIndex = mutableMapOf<Char, Int>()
        var cursor = 0
        for (section in sections) {
            if (showSectionHeaders) {
                letterToHeaderIndex[section.letter] = cursor
                cursor += 1
                letterToFirstAppIndex[section.letter] = cursor
            } else {
                letterToHeaderIndex[section.letter] = cursor
                letterToFirstAppIndex[section.letter] = cursor
            }
            cursor += section.apps.size
        }

        return GroupedAppList(
            sections = sections,
            availableLetters = availableLetters,
            letterToHeaderIndex = letterToHeaderIndex,
            letterToFirstAppIndex = letterToFirstAppIndex,
            totalVisibleCount = sorted.size
        )
    }

    /**
     * Filters apps for Search. Hidden apps are excluded unless [showHiddenInExactSearch]
     * is enabled AND the query exactly matches the app's effective label (case-insensitive).
     */
    fun filterForSearch(
        apps: List<AppInfo>,
        query: String,
        showHiddenInExactSearch: Boolean
    ): List<AppInfo> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()

        return apps.filter { app ->
            if (app.isHidden) {
                showHiddenInExactSearch && app.effectiveLabel.equals(trimmed, ignoreCase = true)
            } else {
                app.effectiveLabel.contains(trimmed, ignoreCase = true)
            }
        }.sortedWith(
            compareByDescending<AppInfo> { it.effectiveLabel.startsWith(trimmed, ignoreCase = true) }
                .thenBy { it.effectiveLabel.lowercase() }
        )
    }
}
