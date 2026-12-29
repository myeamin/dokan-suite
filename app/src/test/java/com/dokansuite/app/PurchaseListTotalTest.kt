package com.dokansuite.app

import com.dokansuite.app.data.PurchaseListEntity
import com.dokansuite.app.data.PurchaseListItemEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class PurchaseListTotalTest {

    @Test
    fun testPurchaseListTotalSummation() {
        val items = listOf(
            PurchaseListItemEntity(
                id = 1L,
                listId = 1L,
                productName = "চাল",
                unitPriceTaka = 60L,
                unitType = "কেজি",
                quantity = 2.0,
                itemTotalTaka = 120L
            ),
            PurchaseListItemEntity(
                id = 2L,
                listId = 1L,
                productName = "ডাল",
                unitPriceTaka = 100L,
                unitType = "কেজি",
                quantity = 1.5,
                itemTotalTaka = 150L
            )
        )

        val total = items.sumOf { it.itemTotalTaka }
        assertEquals(270L, total)

        val listEntity = PurchaseListEntity(
            id = 1L,
            title = "আজ",
            totalCostTaka = total,
            name = "মুদিমাল"
        )

        assertEquals(270L, listEntity.totalCostTaka)
    }

    @Test
    fun testEmptyListTotal() {
        val items = emptyList<PurchaseListItemEntity>()
        val total = items.sumOf { it.itemTotalTaka }
        assertEquals(0L, total)
    }
}
