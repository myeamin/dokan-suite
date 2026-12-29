package com.dokansuite.app

import com.dokansuite.app.data.BalanceCalculator
import com.dokansuite.app.data.CustomerBackup
import com.dokansuite.app.data.CustomerWithBalance
import com.dokansuite.app.data.DokanKhataBackup
import com.dokansuite.app.data.TransactionBackup
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupRestoreTest {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private fun computeCustomersWithBalance(
        customers: List<CustomerBackup>,
        transactions: List<TransactionBackup>
    ): List<CustomerWithBalance> {
        return customers.map { c ->
            val txs = transactions.filter { it.customerId == c.id }
            CustomerWithBalance(
                id = c.id,
                name = c.name,
                createdAt = c.createdAt,
                totalDue = txs.filter { it.type == "DUE" }.sumOf { it.amountTaka }.takeIf { it > 0 },
                totalPayment = txs.filter { it.type == "PAYMENT" }.sumOf { it.amountTaka }.takeIf { it > 0 },
                lastTransactionDate = txs.maxOfOrNull { it.dateMillis }
            )
        }
    }

    @Test
    fun newV2Backup_preservesFullDateAndTime_order_balances_andTotals() {
        val customers = listOf(
            CustomerBackup(id = 1L, name = "রহিম ভাই", createdAt = 1000L),
            CustomerBackup(id = 2L, name = "করিম এন্টারপ্রাইজ", createdAt = 1000L),
            CustomerBackup(id = 3L, name = "সফিক ট্রেডার্স", createdAt = 1000L)
        )
        val transactions = listOf(
            TransactionBackup(id = 1L, customerId = 1L, type = "DUE", amountTaka = 500L, dateMillis = 1766466000000L, note = "সকালের বাকি", hasTime = true),
            TransactionBackup(id = 2L, customerId = 1L, type = "DUE", amountTaka = 350L, dateMillis = 1766487600000L, note = "বিকালের বাকি", hasTime = true),
            TransactionBackup(id = 3L, customerId = 1L, type = "PAYMENT", amountTaka = 200L, dateMillis = 1766400000000L, note = "আগের দিনের জমা", hasTime = false),
            TransactionBackup(id = 4L, customerId = 2L, type = "DUE", amountTaka = 1000L, dateMillis = 1766470000000L, note = "তেল বাকি", hasTime = true),
            TransactionBackup(id = 5L, customerId = 3L, type = "PAYMENT", amountTaka = 1000L, dateMillis = 1766475000000L, note = "অগ্রিম জমা", hasTime = true)
        )

        val original = DokanKhataBackup(
            formatVersion = 2,
            customers = customers,
            transactions = transactions
        )

        val exportedJson = json.encodeToString(original)
        assertTrue(exportedJson.contains("\"formatVersion\": 2"))
        assertTrue(exportedJson.contains("\"hasTime\": true"))
        assertTrue(exportedJson.contains("\"hasTime\": false"))
        assertTrue(exportedJson.contains("\"dateMillis\": 1766487600000"))

        val restored = json.decodeFromString<DokanKhataBackup>(exportedJson)
        assertEquals(2, restored.formatVersion)

        // Order (dateMillis DESC, id DESC) matches
        val originalOrder = original.transactions.filter { it.customerId == 1L }
            .sortedWith(compareByDescending<TransactionBackup> { it.dateMillis }.thenByDescending { it.id })
        val restoredOrder = restored.transactions.filter { it.customerId == 1L }
            .sortedWith(compareByDescending<TransactionBackup> { it.dateMillis }.thenByDescending { it.id })
        assertEquals(originalOrder, restoredOrder)

        // Date and time formatting matches
        for (i in originalOrder.indices) {
            val orig = originalOrder[i]
            val rest = restoredOrder[i]
            assertEquals(orig.dateMillis, rest.dateMillis)
            assertEquals(orig.hasTime, rest.hasTime)
            assertEquals(
                BanglaUtils.formatDateTime(orig.dateMillis, orig.hasTime),
                BanglaUtils.formatDateTime(rest.dateMillis, rest.hasTime)
            )
        }
        assertTrue(BanglaUtils.formatDateTime(restoredOrder[0].dateMillis, restoredOrder[0].hasTime).contains(":"))
        assertFalse(BanglaUtils.formatDateTime(restoredOrder[2].dateMillis, restoredOrder[2].hasTime).contains(":"))

        // Balances and both totals (পাবো and দেবো) match
        val originalSummary = BalanceCalculator.calculateSummary(computeCustomersWithBalance(original.customers, original.transactions))
        val restoredSummary = BalanceCalculator.calculateSummary(computeCustomersWithBalance(restored.customers, restored.transactions))
        assertEquals(1650L, originalSummary.totalReceivable)
        assertEquals(1000L, originalSummary.totalPayable)
        assertEquals(originalSummary, restoredSummary)
    }

    @Test
    fun oldV1Backup_withoutHasTime_defaultsToDateOnlyWithoutFakeTime() {
        val oldV1Json = """
            {
              "formatVersion": 1,
              "exportDateMillis": 1700000000000,
              "exportDateFormatted": "2023-11-14 22:13:20",
              "customers": [
                { "id": 1, "name": "রহিম ভাই", "createdAt": 1700000000000 },
                { "id": 2, "name": "সফিক ট্রেডার্স", "createdAt": 1700000000000 }
              ],
              "transactions": [
                { "id": 1, "customerId": 1, "type": "DUE", "amountTaka": 800, "dateMillis": 1700000000000, "note": "পুরানো বাকি" },
                { "id": 2, "customerId": 1, "type": "PAYMENT", "amountTaka": 300, "dateMillis": 1700086400000, "note": "পুরানো জমা" },
                { "id": 3, "customerId": 2, "type": "PAYMENT", "amountTaka": 450, "dateMillis": 1700000000000, "note": "অগ্রিম" }
              ]
            }
        """.trimIndent()

        val restored = json.decodeFromString<DokanKhataBackup>(oldV1Json)
        assertEquals(1, restored.formatVersion)
        assertEquals(3, restored.transactions.size)

        // All v1 transactions without hasTime must restore with hasTime = false (no fake time shown)
        for (tx in restored.transactions) {
            assertFalse("Transaction ${tx.id} from v1 backup must have hasTime=false", tx.hasTime)
            val displayed = BanglaUtils.formatDateTime(tx.dateMillis, tx.hasTime)
            assertEquals(BanglaUtils.formatDate(tx.dateMillis), displayed)
            assertFalse("Displayed text must not contain time separator", displayed.contains("•"))
        }

        // Order matches (dateMillis DESC, id DESC)
        val rahimTx = restored.transactions.filter { it.customerId == 1L }
            .sortedWith(compareByDescending<TransactionBackup> { it.dateMillis }.thenByDescending { it.id })
        assertEquals(listOf(2L, 1L), rahimTx.map { it.id })

        // Balances and both totals match: পাবো = 500, দেবো = 450
        val summary = BalanceCalculator.calculateSummary(computeCustomersWithBalance(restored.customers, restored.transactions))
        assertEquals(500L, summary.totalReceivable)
        assertEquals(450L, summary.totalPayable)
    }
}
