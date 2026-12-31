package com.sa4ac3n.umr.packing

import androidx.annotation.StringRes
import com.sa4ac3n.umr.R

enum class PackingCategory(@StringRes val label: Int) {
    IHRAM(R.string.cat_ihram),
    CLOTHING(R.string.cat_clothing),
    HYGIENE(R.string.cat_hygiene),
    HEALTH(R.string.cat_health),
    ELECTRONICS(R.string.cat_electronics),
    DOCUMENTS(R.string.cat_documents)
}

enum class PackingStatus { NEEDED, BOUGHT, PACKED, NOT_NEEDED }

const val MAX_QUANTITY = 99

/** A built-in item has [nameRes]; an item added by the user has [customName]. */
data class PackingItem(
    val id: String,
    val category: PackingCategory,
    @StringRes val nameRes: Int? = null,
    val customName: String? = null,
    val status: PackingStatus = PackingStatus.NEEDED,
    val quantity: Int = 1
) {
    val isCustom: Boolean get() = customName != null

    /** Stored as category|status|quantity|name. The name is last so it may contain '|'. */
    fun encode(): String = "${category.name}|${status.name}|$quantity|${customName.orEmpty()}"
}

val defaultPackingItems = listOf(
    PackingItem("ihram", PackingCategory.IHRAM, nameRes = R.string.item_ihram),
    PackingItem("belt", PackingCategory.IHRAM, nameRes = R.string.item_belt),
    PackingItem("clothes", PackingCategory.CLOTHING, nameRes = R.string.item_clothes),
    PackingItem("shoes", PackingCategory.CLOTHING, nameRes = R.string.item_shoes),
    PackingItem("soap", PackingCategory.HYGIENE, nameRes = R.string.item_soap),
    PackingItem("brush", PackingCategory.HYGIENE, nameRes = R.string.item_brush),
    PackingItem("meds", PackingCategory.HEALTH, nameRes = R.string.item_meds),
    PackingItem("sun", PackingCategory.HEALTH, nameRes = R.string.item_sun),
    PackingItem("charger", PackingCategory.ELECTRONICS, nameRes = R.string.item_charger),
    PackingItem("powerbank", PackingCategory.ELECTRONICS, nameRes = R.string.item_powerbank),
    PackingItem("passport", PackingCategory.DOCUMENTS, nameRes = R.string.item_passport),
    PackingItem("permit", PackingCategory.DOCUMENTS, nameRes = R.string.item_permit),
    PackingItem("tickets", PackingCategory.DOCUMENTS, nameRes = R.string.item_tickets)
)

private fun decode(id: String, value: String, builtIn: PackingItem?): PackingItem? {
    val parts = value.split("|", limit = 4)
    if (parts.size != 4) return builtIn
    val category = PackingCategory.entries.find { it.name == parts[0] } ?: return builtIn
    val status = PackingStatus.entries.find { it.name == parts[1] } ?: return builtIn
    val quantity = parts[2].toIntOrNull()?.coerceIn(1, MAX_QUANTITY) ?: return builtIn
    if (builtIn != null) return builtIn.copy(status = status, quantity = quantity)
    if (parts[3].isBlank()) return null
    return PackingItem(id, category, customName = parts[3], status = status, quantity = quantity)
}

/** Built-in items with their saved changes, followed by the user's own items. */
fun mergePackingItems(saved: Map<String, String>): List<PackingItem> {
    val builtIn = defaultPackingItems.map { item ->
        saved[item.id]?.let { decode(item.id, it, item) } ?: item
    }
    val builtInIds = defaultPackingItems.map { it.id }.toSet()
    val custom = saved.filterKeys { it !in builtInIds }
        .toSortedMap()
        .mapNotNull { (id, value) -> decode(id, value, null) }
    return builtIn + custom
}

/** Packed items out of those still wanted. */
fun packingProgress(items: List<PackingItem>): Pair<Int, Int> {
    val wanted = items.filter { it.status != PackingStatus.NOT_NEEDED }
    return wanted.count { it.status == PackingStatus.PACKED } to wanted.size
}
