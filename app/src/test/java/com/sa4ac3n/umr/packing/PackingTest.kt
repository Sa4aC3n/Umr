package com.sa4ac3n.umr.packing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PackingTest {
    @Test
    fun savedChangesApplyToBuiltInItems() {
        val item = defaultPackingItems.first().copy(status = PackingStatus.PACKED, quantity = 2)
        val merged = mergePackingItems(mapOf(item.id to item.encode()))
        assertEquals(item, merged.first())
        assertEquals(defaultPackingItems.size, merged.size)
    }

    @Test
    fun customItemKeepsSeparatorInName() {
        val item = PackingItem("custom_1", PackingCategory.HEALTH, customName = "a|b")
        assertEquals(item, mergePackingItems(mapOf(item.id to item.encode())).last())
    }

    @Test
    fun brokenValuesAreIgnored() {
        val merged = mergePackingItems(mapOf("passport" to "bad", "custom_2" to "bad"))
        assertEquals(defaultPackingItems, merged)
    }

    @Test
    fun progressSkipsItemsThatAreNotNeeded() {
        val base = defaultPackingItems.take(3)
        val items = listOf(
            base[0].copy(status = PackingStatus.PACKED),
            base[1].copy(status = PackingStatus.NOT_NEEDED),
            base[2].copy(status = PackingStatus.BOUGHT)
        )
        assertEquals(1 to 2, packingProgress(items))
    }

    @Test
    fun profileFilterIncludesSharedAndProfileSpecificAndCustomItems() {
        val custom = PackingItem("custom_1", PackingCategory.HEALTH, customName = "Glasses")
        val all = defaultPackingItems + custom

        val womenList = filterPackingByProfile(all, PackingProfile.WOMEN)
        assertTrue(womenList.any { it.id == "women_attire" })
        assertTrue(womenList.any { it.id == "passport" })
        assertTrue(womenList.any { it.id == "custom_1" })
        assertFalse(womenList.any { it.id == "ihram" })

        val menList = filterPackingByProfile(all, PackingProfile.MEN)
        assertTrue(menList.any { it.id == "ihram" })
        assertFalse(menList.any { it.id == "women_attire" })
        assertTrue(menList.any { it.id == "custom_1" })
    }
}
