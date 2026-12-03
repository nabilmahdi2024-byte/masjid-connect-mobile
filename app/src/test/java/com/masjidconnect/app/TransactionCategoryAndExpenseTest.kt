package com.masjidconnect.app

import com.masjidconnect.app.data.model.TransactionCategoryDto
import com.masjidconnect.app.data.model.TransactionRequest
import com.masjidconnect.app.data.remote.ApiClient
import com.masjidconnect.app.data.remote.ApiErrorParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TransactionCategoryAndExpenseTest {

    @Test
    fun filterExpenseCategoriesOnly() {
        val categories = listOf(
            TransactionCategoryDto(id = 1, name = "Infaq Jumat", type = "income"),
            TransactionCategoryDto(id = 2, name = "Listrik Masjid", type = "expense"),
            TransactionCategoryDto(id = 3, name = "Air PDAM", type = "expense")
        )

        val expenseCategories = categories.filter { it.type == "expense" }
        assertEquals(2, expenseCategories.size)
        assertTrue(expenseCategories.all { it.type == "expense" })
        assertEquals("Listrik Masjid", expenseCategories[0].name)
        assertEquals(2, expenseCategories[0].id)
    }

    @Test
    fun transactionRequestJsonSerialization() {
        val request = TransactionRequest(
            categoryId = 2,
            type = "expense",
            amount = 150000.0,
            description = "Bayar listrik bulanan",
            transactionDate = "2026-06-01"
        )

        val json = ApiClient.gson.toJson(request)
        assertTrue(json.contains("\"category_id\":2"))
        assertTrue(json.contains("\"type\":\"expense\""))
        assertTrue(json.contains("\"amount\":150000.0"))
        assertTrue(json.contains("\"transaction_date\":\"2026-06-01\""))
    }

    @Test
    fun parseTransactionErrorResponse() {
        val errorJson = """
            {
              "message": "The given data was invalid.",
              "errors": {
                "category_id": ["Kategori tidak valid."],
                "amount": ["Nominal harus bernilai positif."]
              }
            }
        """.trimIndent()

        val parsed = ApiErrorParser.parseRaw(errorJson, 422)
        assertTrue(parsed.contains("Kategori tidak valid.") || parsed.contains("Nominal harus bernilai positif."))
    }
}
