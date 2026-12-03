package com.masjidconnect.app.data.model

import com.google.gson.annotations.SerializedName

data class ApiResponse<T>(
    val success: Boolean = false,
    val message: String? = null,
    val data: T? = null
)

data class LoginRequest(
    val email: String,
    val password: String
)

data class LoginResponse(
    val success: Boolean = false,
    val message: String? = null,
    val data: UserDto? = null,
    val token: String? = null
)

data class RegisterRequest(
    @SerializedName("mosque_name") val mosqueName: String,
    val address: String,
    val city: String,
    val phone: String? = null,
    @SerializedName("mosque_email") val mosqueEmail: String? = null,
    val name: String,
    val email: String,
    val password: String
)

data class UserDto(
    val id: Int = 0,
    val name: String = "",
    val email: String = "",
    @SerializedName("mosque_id") val mosqueId: Int? = null,
    val role: String = "admin"
)

data class MosqueDto(
    val id: Int = 0,
    val name: String = "",
    val address: String? = null,
    val city: String? = null,
    val district: String? = null,
    val phone: String? = null,
    val email: String? = null,
    val logo: String? = null,
    @SerializedName("logo_url") val logoUrl: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val timezone: String? = "Asia/Jakarta",
    @SerializedName("tv_access_token") val tvAccessToken: String? = null,
    @SerializedName("qris_image") val qrisImage: String? = null,
    @SerializedName("qris_image_url") val qrisImageUrl: String? = null,
    @SerializedName("bank_name") val bankName: String? = null,
    @SerializedName("bank_account_number") val bankAccountNumber: String? = null,
    @SerializedName("bank_account_name") val bankAccountName: String? = null,
    @SerializedName("friday_khatib") val fridayKhatib: String? = null,
    @SerializedName("friday_imam") val fridayImam: String? = null,
    @SerializedName("friday_auto_mode") val fridayAutoMode: Boolean = false
)
