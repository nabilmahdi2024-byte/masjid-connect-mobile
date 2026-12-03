package com.masjidconnect.app

import com.masjidconnect.app.data.local.SessionManager
import com.masjidconnect.app.data.remote.ApiErrorParser
import com.masjidconnect.app.util.Formatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FormattersAndSessionTest {

    @Test
    fun normalizeBaseUrlHandlesVariousInputs() {
        assertEquals("http://10.0.2.2:8000/", SessionManager.normalizeBaseUrl("10.0.2.2:8000"))
        assertEquals("http://192.168.1.5:8000/", SessionManager.normalizeBaseUrl("http://192.168.1.5:8000/api"))
        assertEquals("https://masjid.example.com/", SessionManager.normalizeBaseUrl("https://masjid.example.com/api/"))
    }

    @Test
    fun formatsDateAndTimeSafely() {
        assertEquals("18:30", Formatters.shortTime("18:30:00"))
        assertEquals("--:--", Formatters.shortTime(null))
        assertEquals("2026-12-01", Formatters.isoDateOnly("2026-12-01T00:00:00.000000Z"))
        assertTrue(Formatters.rupiah(250000.0).contains("250"))
    }

    @Test
    fun parsesLaravelValidationErrors() {
        val raw = """
            {
              "message": "The given data was invalid.",
              "errors": {
                "email": ["Email sudah digunakan."]
              }
            }
        """.trimIndent()
        assertEquals("Email sudah digunakan.", ApiErrorParser.parseRaw(raw, 422))
    }
}
