package com.maylove.launcher.apps

/** Logika murni (tanpa dependensi Android) untuk menyusun daftar aplikasi, sehingga mudah diuji. */
enum class SectionKind { Favorites, Apps, Results }

sealed interface ListRow {
    val key: String

    data class Section(val kind: SectionKind) : ListRow {
        override val key: String get() = "section_${kind.name}"
    }

    data class Header(val letter: Char) : ListRow {
        override val key: String get() = "header_$letter"
    }

    data class Item(val app: AppInfo, val favorite: Boolean) : ListRow {
        override val key: String get() = "app_${app.packageName}"
    }
}

/** Kata kunci khusus di kotak pencarian untuk menampilkan semua aplikasi. */
const val SHOW_ALL_QUERY = "#"

fun filterApps(apps: List<AppInfo>, query: String): List<AppInfo> {
    val q = query.trim()
    if (q.isEmpty() || q == SHOW_ALL_QUERY) return apps
    // Yang diawali kata kunci tampil lebih dulu; sortedByDescending stabil, urutan A-Z tetap terjaga.
    return apps
        .filter { it.label.contains(q, ignoreCase = true) }
        .sortedByDescending { it.label.startsWith(q, ignoreCase = true) }
}

/** Huruf bagian untuk sebuah label; selain huruf (angka, simbol) masuk ke '#'. */
fun sectionLetter(label: String): Char {
    val first = label.trim().firstOrNull() ?: return '#'
    return if (first.isLetter()) first.uppercaseChar() else '#'
}

private val letterOrder = compareBy<Char> { if (it == '#') Char.MAX_VALUE else it }

fun buildRows(apps: List<AppInfo>, favorites: Set<String>, query: String): List<ListRow> {
    val filtered = filterApps(apps, query)
    if (filtered.isEmpty()) return emptyList()

    val rows = mutableListOf<ListRow>()
    if (query.isNotBlank()) {
        // Saat mencari, semua hasil ditampilkan (termasuk favorit).
        rows.add(ListRow.Section(SectionKind.Results))
        filtered.forEach { rows.add(ListRow.Item(it, it.packageName in favorites)) }
        return rows
    }

    val favs = filtered.filter { it.packageName in favorites }
    if (favs.isNotEmpty()) {
        rows.add(ListRow.Section(SectionKind.Favorites))
        favs.forEach { rows.add(ListRow.Item(it, true)) }
    }

    val others = filtered.filterNot { it.packageName in favorites }
    if (others.isNotEmpty()) {
        rows.add(ListRow.Section(SectionKind.Apps))
        val grouped = others.groupBy { sectionLetter(it.label) }.toSortedMap(letterOrder)
        for ((letter, group) in grouped) {
            rows.add(ListRow.Header(letter))
            group.forEach { rows.add(ListRow.Item(it, false)) }
        }
    }
    return rows
}


/**
 * Mengelompokkan baris A–Z menjadi peta huruf → (Header + Item).
 * Dibangun sekali; filter huruf kemudian hanya lookup O(1).
 * Section diabaikan. Urutan huruf mengikuti urutan kemunculan di [rows].
 */
fun groupRowsByLetter(rows: List<ListRow>): LinkedHashMap<Char, List<ListRow>> {
    val result = LinkedHashMap<Char, List<ListRow>>()
    var bucket: MutableList<ListRow>? = null
    for (row in rows) {
        when (row) {
            is ListRow.Header -> {
                bucket = mutableListOf(row)
                result[row.letter] = bucket
            }
            is ListRow.Item -> bucket?.add(row)
            else -> Unit
        }
    }
    return result
}

/** Peta huruf ke posisi header untuk pengujian model daftar berkelompok. */
fun headerIndexes(rows: List<ListRow>): Map<Char, Int> {
    val result = LinkedHashMap<Char, Int>()
    rows.forEachIndexed { index, row -> if (row is ListRow.Header) result[row.letter] = index }
    return result
}

/** Aplikasi favorit sesuai urutan pengguna; paket yang sudah tidak terpasang dilewati. */
fun orderedFavorites(apps: List<AppInfo>, order: List<String>): List<AppInfo> {
    val byPackage = apps.associateBy { it.packageName }
    // Defense in depth: corrupted/legacy order data must not duplicate launcher tiles.
    return order.asSequence().distinct().mapNotNull { byPackage[it] }.toList()
}

/**
 * Menerapkan urutan manual ke daftar aplikasi yang baru ditemukan.
 * Entri usang dan duplikat dibuang; aplikasi baru ditambahkan di bagian akhir.
 */
fun applyAppOrder(discovered: List<AppInfo>, savedOrder: List<String>): List<AppInfo> {
    if (savedOrder.isEmpty()) return discovered
    val byPackage = discovered.associateBy { it.packageName }
    val seen = HashSet<String>()
    return buildList {
        savedOrder.forEach { packageName ->
            val app = byPackage[packageName]
            if (app != null && seen.add(packageName)) add(app)
        }
        discovered.forEach { app ->
            if (seen.add(app.packageName)) add(app)
        }
    }
}

/** Memindahkan paket sebanyak [delta] posisi; urutan asli dikembalikan bila tidak valid. */
fun movePackageInOrder(order: List<String>, packageName: String, delta: Int): List<String> {
    val from = order.indexOf(packageName)
    if (from < 0 || delta == 0) return order
    val to = (from + delta).coerceIn(0, order.lastIndex)
    if (to == from) return order
    return order.toMutableList().also {
        val item = it.removeAt(from)
        it.add(to, item)
    }
}

/** Mengganti urutan pada slot yang terlihat tanpa menggeser slot aplikasi tersembunyi. */
fun replaceVisibleOrder(currentOrder: List<String>, movedVisibleOrder: List<String>): List<String> {
    val visible = movedVisibleOrder.toHashSet()
    if (visible.isEmpty()) return currentOrder
    var index = 0
    return currentOrder.map { packageName ->
        if (packageName in visible && index < movedVisibleOrder.size) movedVisibleOrder[index++]
        else packageName
    }
}

