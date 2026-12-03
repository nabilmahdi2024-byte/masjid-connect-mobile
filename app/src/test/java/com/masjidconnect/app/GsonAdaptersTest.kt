package com.masjidconnect.app

import com.masjidconnect.app.data.model.ActivityDto
import com.masjidconnect.app.data.model.TransactionDto
import com.masjidconnect.app.data.remote.ApiClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GsonAdaptersTest {

    @Test
    fun parsesLaravelDecimalStringAndNumericAmount() {
        val json = """
            {
              "id": 10,
              "mosque_id": 2,
              "category_id": 5,
              "type": "income",
              "amount": "150000.00",
              "transaction_date": "2026-12-01T00:00:00.000000Z"
            }
        """.trimIndent()

        val dto = ApiClient.gson.fromJson(json, TransactionDto::class.java)
        assertEquals(10, dto.id)
        assertEquals(150000.0, dto.amount, 0.001)
        assertEquals("income", dto.type)
    }

    @Test
    fun parsesPhpNumericBooleanAndStandardBoolean() {
        val jsonTrueInt = """{"id":1,"title":"Kajian","is_displayed_on_tv":1}"""
        val jsonFalseInt = """{"id":2,"title":"Kajian 2","is_displayed_on_tv":0}"""
        val jsonTrueBool = """{"id":3,"title":"Kajian 3","is_displayed_on_tv":true}"""

        assertTrue(ApiClient.gson.fromJson(jsonTrueInt, ActivityDto::class.java).isDisplayedOnTv)
        assertFalse(ApiClient.gson.fromJson(jsonFalseInt, ActivityDto::class.java).isDisplayedOnTv)
        assertTrue(ApiClient.gson.fromJson(jsonTrueBool, ActivityDto::class.java).isDisplayedOnTv)
    }
}
