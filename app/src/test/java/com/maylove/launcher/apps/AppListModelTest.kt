package com.maylove.launcher.apps

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppListModelTest {
    private fun app(label: String) = AppInfo(label = label, packageName = "pkg.$label", isSystemApp = false)

    @Test
    fun filter_blank_query_returns_everything() {
        val apps = listOf(app("Chrome"), app("Kamera"))
        assertEquals(apps, filterApps(apps, "   "))
    }

    @Test
    fun filter_ignores_case_and_surrounding_spaces() {
        val apps = listOf(app("Chrome"), app("Kamera"))
        assertEquals(listOf("Chrome"), filterApps(apps, " chr ").map { it.label })
    }

    @Test
    fun section_letter_maps_non_letters_to_hash() {
        assertEquals('A', sectionLetter("amazon"))
        assertEquals('#', sectionLetter("1Password"))
        assertEquals('#', sectionLetter("   "))
    }

    @Test
    fun blank_query_lists_favorites_first_then_alphabet() {
        val chrome = app("Chrome")
        val kamera = app("Kamera")
        val rows = buildRows(listOf(chrome, kamera), setOf(chrome.packageName), "")
        assertEquals(
            listOf(
                ListRow.Section(SectionKind.Favorites),
                ListRow.Item(chrome, true),
                ListRow.Section(SectionKind.Apps),
                ListRow.Header('K'),
                ListRow.Item(kamera, false)
            ),
            rows
        )
    }

    @Test
    fun favorites_still_appear_in_search_results() {
        val chrome = app("Chrome")
        val rows = buildRows(listOf(chrome, app("Kamera")), setOf(chrome.packageName), "chr")
        assertEquals(
            listOf(ListRow.Section(SectionKind.Results), ListRow.Item(chrome, true)),
            rows
        )
    }

    @Test
    fun hash_section_is_sorted_last() {
        val rows = buildRows(listOf(app("1Password"), app("Zoom"), app("Amazon")), emptySet(), "")
        val letters = rows.filterIsInstance<ListRow.Header>().map { it.letter }
        assertEquals(listOf('A', 'Z', '#'), letters)
    }

    @Test
    fun header_indexes_point_at_header_rows() {
        val rows = buildRows(listOf(app("Amazon"), app("Zoom")), emptySet(), "")
        // [Section(Apps), Header(A), Item, Header(Z), Item]
        assertEquals(mapOf('A' to 1, 'Z' to 3), headerIndexes(rows))
    }

    @Test
    fun no_match_gives_no_rows() {
        assertTrue(buildRows(listOf(app("Chrome")), emptySet(), "xyz").isEmpty())
    }

    @Test
    fun ordered_favorites_follow_user_order_and_skip_missing() {
        val a = app("Amazon")
        val b = app("Bank")
        val result = orderedFavorites(listOf(a, b), listOf("pkg.Bank", "pkg.Hilang", "pkg.Amazon"))
        assertEquals(listOf(b, a), result)
    }
    @Test
    fun empty_label_is_grouped_under_hash() {
        assertEquals('#', sectionLetter(""))
        assertEquals('#', sectionLetter("   "))
    }

    @Test
    fun search_does_not_duplicate_favorite_items() {
        val chrome = app("Chrome")
        val rows = buildRows(listOf(chrome), setOf(chrome.packageName), "Chrome")
        assertEquals(1, rows.filterIsInstance<ListRow.Item>().size)
    }

    @Test
    fun header_indexes_are_empty_for_search_results() {
        val rows = buildRows(listOf(app("Chrome")), emptySet(), "chr")
        assertTrue(headerIndexes(rows).isEmpty())
    }


    @Test
    fun search_puts_prefix_matches_before_contains_matches() {
        val apps = listOf(app("Kamera"), app("Chrome Beta"), app("Synchro"), app("Chrome"))
        assertEquals(
            listOf("Chrome Beta", "Chrome", "Synchro"),
            filterApps(apps, "chr").map { it.label }
        )
    }

    @Test
    fun header_indexes_point_to_header_rows() {
        val rows = buildRows(listOf(app("Amazon"), app("Zoom"), app("1Password")), emptySet(), "")
            .filterNot { it is ListRow.Section }
        val indexes = headerIndexes(rows)
        assertEquals(listOf('A', 'Z', '#'), indexes.keys.toList())
        indexes.forEach { (letter, i) -> assertEquals(ListRow.Header(letter), rows[i]) }
    }

    @Test
    fun group_rows_by_letter_keeps_header_and_items_per_letter() {
        val rows = buildRows(listOf(app("Amazon"), app("Zoom"), app("1Password")), emptySet(), "")
            .filterNot { it is ListRow.Section }
        val groups = groupRowsByLetter(rows)
        assertEquals(listOf('A', 'Z', '#'), groups.keys.toList())
        assertEquals(listOf("Amazon"), groups.getValue('A').filterIsInstance<ListRow.Item>().map { it.app.label })
        assertEquals(listOf("Zoom"), groups.getValue('Z').filterIsInstance<ListRow.Item>().map { it.app.label })
        assertEquals(listOf("1Password"), groups.getValue('#').filterIsInstance<ListRow.Item>().map { it.app.label })
        // Header is the first row of each bucket.
        assertTrue(groups.getValue('A').first() is ListRow.Header)
    }

    @Test
    fun group_rows_by_letter_lookup_is_empty_for_missing_letter() {
        val rows = buildRows(listOf(app("Chrome")), emptySet(), "").filterNot { it is ListRow.Section }
        val groups = groupRowsByLetter(rows)
        assertTrue(groups['X'].orEmpty().isEmpty())
        assertEquals(1, groups.getValue('C').filterIsInstance<ListRow.Item>().size)
    }

    @Test
    fun group_rows_by_letter_ignores_search_section_rows() {
        val rows = buildRows(listOf(app("Chrome"), app("Kamera")), emptySet(), "chr")
        // Search results have Section(Results) + Items, no Headers.
        assertTrue(groupRowsByLetter(rows).isEmpty())
    }


    @Test
    fun manual_app_order_preserves_saved_order_and_appends_new_apps() {
        val chrome = app("Chrome")
        val kamera = app("Kamera")
        val maps = app("Maps")
        assertEquals(
            listOf(maps, chrome, kamera),
            applyAppOrder(listOf(chrome, kamera, maps), listOf("pkg.Maps", "pkg.Chrome"))
        )
    }

    @Test
    fun manual_app_order_drops_missing_and_duplicate_packages() {
        val chrome = app("Chrome")
        val kamera = app("Kamera")
        assertEquals(
            listOf(chrome, kamera),
            applyAppOrder(listOf(chrome, kamera), listOf("pkg.Chrome", "pkg.Chrome", "pkg.Removed"))
        )
    }

    @Test
    fun moving_app_supports_multiple_positions_and_clamps_to_bounds() {
        val initial = listOf("a", "b", "c", "d")
        assertEquals(listOf("b", "c", "a", "d"), movePackageInOrder(initial, "a", 2))
        assertEquals(listOf("a", "b", "d", "c"), movePackageInOrder(initial, "c", 99))
        assertEquals(initial, movePackageInOrder(initial, "missing", 1))
    }

    @Test
    fun drag_reorder_preserves_hidden_app_slots() {
        assertEquals(
            listOf("c", "hidden-1", "a", "hidden-2", "b"),
            replaceVisibleOrder(
                currentOrder = listOf("a", "hidden-1", "b", "hidden-2", "c"),
                movedVisibleOrder = listOf("c", "a", "b")
            )
        )
    }

    @Test
    fun replace_visible_order_does_not_change_order_when_no_visible_apps() {
        val current = listOf("hidden-1", "hidden-2")
        assertEquals(current, replaceVisibleOrder(current, emptyList()))
    }


    @Test
    fun drawer_order_puts_recent_first_then_alphabetical() {
        val apps = listOf(app("Zoom"), app("Amazon"), app("Chrome"), app("Kamera"))
        val result = recentThenAlphabetical(apps, listOf("pkg.Zoom", "pkg.Kamera"))
        assertEquals(listOf("Zoom", "Kamera", "Amazon", "Chrome"), result.map { it.label })
    }

    @Test
    fun drawer_order_skips_missing_recent_and_sorts_hash_last() {
        val apps = listOf(app("1Password"), app("bank"), app("Amazon"))
        val result = recentThenAlphabetical(apps, listOf("pkg.Hilang"))
        assertEquals(listOf("Amazon", "bank", "1Password"), result.map { it.label })
    }

    @Test
    fun drawer_order_limits_recent_and_keeps_rest_alphabetical() {
        val apps = listOf(app("A"), app("B"), app("C"), app("D"))
        val result = recentThenAlphabetical(apps, listOf("pkg.D", "pkg.C", "pkg.B"), limit = 2)
        assertEquals(listOf("D", "C", "A", "B"), result.map { it.label })
    }

    @Test
    fun push_recent_moves_to_front_without_duplicates() {
        assertEquals(listOf("c", "a", "b"), pushRecent(listOf("a", "b", "c"), "c"))
        assertEquals(listOf("a", "b"), pushRecent(listOf("b", "c"), "a", max = 2))
    }
}
