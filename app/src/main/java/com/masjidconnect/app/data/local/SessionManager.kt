package com.masjidconnect.app.data.local

import android.content.Context
import android.content.SharedPreferences
import com.masjidconnect.app.BuildConfig

class SessionManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveSession(
        token: String,
        userId: Int,
        name: String,
        email: String,
        role: String,
        mosqueId: Int?
    ) {
        prefs.edit()
            .putString(KEY_TOKEN, token)
            .putInt(KEY_USER_ID, userId)
            .putString(KEY_USER_NAME, name)
            .putString(KEY_USER_EMAIL, email)
            .putString(KEY_USER_ROLE, role)
            .putInt(KEY_MOSQUE_ID, mosqueId ?: -1)
            .apply()
    }

    fun saveMosqueName(name: String) {
        prefs.edit().putString(KEY_MOSQUE_NAME, name).apply()
    }

    fun getToken(): String? = prefs.getString(KEY_TOKEN, null)

    fun getUserId(): Int = prefs.getInt(KEY_USER_ID, -1)

    fun getUserName(): String = prefs.getString(KEY_USER_NAME, "Pengurus Masjid") ?: "Pengurus Masjid"

    fun getUserEmail(): String = prefs.getString(KEY_USER_EMAIL, "") ?: ""

    fun getUserRole(): String = prefs.getString(KEY_USER_ROLE, "admin") ?: "admin"

    fun getMosqueId(): Int? {
        val id = prefs.getInt(KEY_MOSQUE_ID, -1)
        return if (id > 0) id else null
    }

    fun getMosqueName(): String = prefs.getString(KEY_MOSQUE_NAME, "Masjid Connect") ?: "Masjid Connect"

    fun isLoggedIn(): Boolean = !getToken().isNullOrBlank()

    fun setBaseUrl(url: String) {
        val normalized = normalizeBaseUrl(url)
        prefs.edit().putString(KEY_BASE_URL, normalized).apply()
    }

    fun getBaseUrl(): String {
        val saved = prefs.getString(KEY_BASE_URL, null)
        return if (saved.isNullOrBlank()) BuildConfig.DEFAULT_BASE_URL else normalizeBaseUrl(saved)
    }

    fun resolveStorageUrl(relativeOrFull: String?): String? {
        if (relativeOrFull.isNullOrBlank()) return null
        if (relativeOrFull.startsWith("http://") || relativeOrFull.startsWith("https://")) {
            return relativeOrFull
        }
        val clean = relativeOrFull.removePrefix("/")
        val path = if (clean.startsWith("storage/")) clean else "storage/$clean"
        return getBaseUrl() + path
    }

    fun clearSession() {
        val currentBaseUrl = getBaseUrl()
        prefs.edit().clear().putString(KEY_BASE_URL, currentBaseUrl).apply()
    }

    companion object {
        private const val PREFS_NAME = "masjid_connect_session"
        private const val KEY_TOKEN = "auth_token"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_USER_EMAIL = "user_email"
        private const val KEY_USER_ROLE = "user_role"
        private const val KEY_MOSQUE_ID = "mosque_id"
        private const val KEY_MOSQUE_NAME = "mosque_name"
        private const val KEY_BASE_URL = "api_base_url"

        fun normalizeBaseUrl(raw: String): String {
            var trimmed = raw.trim()
            if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
                trimmed = "http://$trimmed"
            }
            if (trimmed.endsWith("/api/")) {
                trimmed = trimmed.removeSuffix("api/")
            } else if (trimmed.endsWith("/api")) {
                trimmed = trimmed.removeSuffix("api")
            }
            if (!trimmed.endsWith("/")) {
                trimmed += "/"
            }
            return trimmed
        }
    }
}
