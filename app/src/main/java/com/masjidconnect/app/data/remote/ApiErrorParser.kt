package com.masjidconnect.app.data.remote

import com.google.gson.JsonObject
import retrofit2.Response

object ApiErrorParser {

    fun <T> parse(response: Response<T>, fallback: String = "Terjadi kesalahan pada server."): String {
        val raw = try {
            response.errorBody()?.string()
        } catch (_: Exception) {
            null
        }
        return parseRaw(raw, response.code(), fallback)
    }

    fun parseRaw(rawBody: String?, statusCode: Int, fallback: String = "Terjadi kesalahan pada server."): String {
        if (!rawBody.isNullOrBlank()) {
            try {
                val obj = ApiClient.gson.fromJson(rawBody, JsonObject::class.java)
                val errorsEl = obj?.get("errors")
                if (errorsEl != null && errorsEl.isJsonObject) {
                    val entries = errorsEl.asJsonObject.entrySet()
                    val firstMsg = entries.firstOrNull()?.value?.asJsonArray?.firstOrNull()?.asString
                    if (!firstMsg.isNullOrBlank()) return firstMsg
                }
                val msg = obj?.get("message")?.asString
                if (!msg.isNullOrBlank()) return msg
            } catch (_: Exception) {
                // Ignore JSON parse fallback
            }
        }
        return when (statusCode) {
            401 -> "Sesi login berakhir atau tidak valid. Silakan login kembali."
            403 -> "Akses ditolak. Akun Anda tidak memiliki izin untuk aksi ini."
            404 -> "Data tidak ditemukan."
            422 -> "Data yang dimasukkan tidak valid."
            in 500..599 -> "Server backend mengalami gangguan ($statusCode)."
            else -> fallback
        }
    }
}
