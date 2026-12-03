package com.masjidconnect.app.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Formatters {

    private val idLocale = Locale.Builder().setLanguage("id").setRegion("ID").build()

    private val rupiahFormat = NumberFormat.getCurrencyInstance(idLocale).apply {
        maximumFractionDigits = 0
    }

    fun rupiah(amount: Double): String {
        return rupiahFormat.format(amount).replace("Rp", "Rp ")
    }

    fun initials(name: String?): String {
        val parts = name?.trim()?.split(Regex("\\s+"))?.filter { it.isNotBlank() }.orEmpty()
        if (parts.isEmpty()) return "MC"
        if (parts.size == 1) return parts[0].take(2).uppercase()
        return "${parts[0].first()}${parts[1].first()}".uppercase()
    }

    fun todayIndonesianFull(): String {
        return SimpleDateFormat("EEEE, dd MMMM yyyy", idLocale).format(Date())
    }

    fun monthShortBadge(isoDate: String?): String {
        if (isoDate.isNullOrBlank()) return "BLN"
        return try {
            val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(isoDate.take(10)) ?: return "BLN"
            SimpleDateFormat("MMM", idLocale).format(parsed).uppercase()
        } catch (_: Exception) {
            "BLN"
        }
    }

    fun dayBadge(isoDate: String?): String {
        if (isoDate.isNullOrBlank() || isoDate.length < 10) return "--"
        return isoDate.substring(8, 10)
    }

    fun shortDate(isoDate: String?): String {
        if (isoDate.isNullOrBlank()) return "-"
        val datePart = isoDate.take(10)
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val formatter = SimpleDateFormat("dd MMM yyyy", idLocale)
            val parsed = parser.parse(datePart) ?: return datePart
            formatter.format(parsed)
        } catch (_: Exception) {
            datePart
        }
    }

    fun isoDateOnly(isoDate: String?): String {
        if (isoDate.isNullOrBlank()) return todayIso()
        return isoDate.take(10)
    }

    fun todayIso(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    fun shortTime(timeStr: String?): String {
        if (timeStr.isNullOrBlank()) return "--:--"
        return timeStr.take(5)
    }

    fun currentYearMonth(): String {
        return SimpleDateFormat("yyyy-MM", Locale.US).format(Date())
    }

    fun activityStatusLabel(status: String?): String = when (status) {
        "scheduled" -> "Terjadwal"
        "ongoing" -> "Berlangsung"
        "completed" -> "Selesai"
        "cancelled" -> "Dibatalkan"
        else -> status ?: "Terjadwal"
    }

    fun donationStatusLabel(status: String?): String = when (status) {
        "verified" -> "Terverifikasi"
        "pending" -> "Menunggu"
        "rejected" -> "Ditolak"
        else -> status ?: "Menunggu"
    }

    fun paymentMethodLabel(method: String?): String = when (method) {
        "qris" -> "QRIS"
        "transfer" -> "Transfer Bank"
        "cash" -> "Tunai"
        else -> method ?: "-"
    }

    fun textPart(value: String): RequestBody {
        return value.toRequestBody("text/plain".toMediaTypeOrNull())
    }

    fun uriToMultipart(context: Context, uri: Uri, partName: String): MultipartBody.Part? {
        return try {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri) ?: "application/octet-stream"
            var fileName = "upload_${System.currentTimeMillis()}"
            resolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0 && cursor.moveToFirst()) {
                    fileName = cursor.getString(nameIndex) ?: fileName
                }
            }
            val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
            val body = bytes.toRequestBody(mimeType.toMediaTypeOrNull())
            MultipartBody.Part.createFormData(partName, fileName, body)
        } catch (_: Exception) {
            null
        }
    }
}
