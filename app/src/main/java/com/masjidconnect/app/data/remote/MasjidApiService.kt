package com.masjidconnect.app.data.remote

import com.masjidconnect.app.data.model.ActivityDto
import com.masjidconnect.app.data.model.ActivityRequest
import com.masjidconnect.app.data.model.AnnouncementDto
import com.masjidconnect.app.data.model.AnnouncementRequest
import com.masjidconnect.app.data.model.ApiResponse
import com.masjidconnect.app.data.model.CreateCampaignRequest
import com.masjidconnect.app.data.model.CreateCategoryRequest
import com.masjidconnect.app.data.model.DisplayContentDto
import com.masjidconnect.app.data.model.DonationCampaignDto
import com.masjidconnect.app.data.model.DonationDto
import com.masjidconnect.app.data.model.FridaySettingsRequest
import com.masjidconnect.app.data.model.LoginRequest
import com.masjidconnect.app.data.model.LoginResponse
import com.masjidconnect.app.data.model.MosqueDto
import com.masjidconnect.app.data.model.PrayerScheduleDto
import com.masjidconnect.app.data.model.PrayerSettingsRequest
import com.masjidconnect.app.data.model.RegisterRequest
import com.masjidconnect.app.data.model.ReorderDisplayRequest
import com.masjidconnect.app.data.model.SignageStatusResponse
import com.masjidconnect.app.data.model.TransactionCategoryDto
import com.masjidconnect.app.data.model.TransactionDto
import com.masjidconnect.app.data.model.TransactionRequest
import com.masjidconnect.app.data.model.TvDisplayResponse
import com.masjidconnect.app.data.model.UpdateDisplayContentRequest
import com.masjidconnect.app.data.model.UpdateDonationRequest
import com.masjidconnect.app.data.model.UserDto
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.PartMap
import retrofit2.http.Path

interface MasjidApiService {

    // ===== Auth & Profile =====
    @POST("api/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @POST("api/register")
    suspend fun register(@Body request: RegisterRequest): Response<ApiResponse<Any>>

    @GET("api/profile")
    suspend fun getProfile(): Response<ApiResponse<UserDto>>

    // ===== Mosque & Settings =====
    @GET("api/my-mosque")
    suspend fun getMyMosque(): Response<ApiResponse<MosqueDto>>

    @GET("api/my-mosque/payment-settings")
    suspend fun getMosqueSettings(): Response<ApiResponse<MosqueDto>>

    @Multipart
    @POST("api/my-mosque/payment-settings")
    suspend fun updateMosqueSettings(
        @PartMap fields: Map<String, @JvmSuppressWildcards RequestBody>,
        @Part logo: MultipartBody.Part? = null,
        @Part qrisImage: MultipartBody.Part? = null
    ): Response<ApiResponse<MosqueDto>>

    // ===== Kas & Keuangan =====
    @GET("api/transactions")
    suspend fun getTransactions(): Response<ApiResponse<List<TransactionDto>>>

    @POST("api/transactions")
    suspend fun createTransaction(@Body request: TransactionRequest): Response<ApiResponse<TransactionDto>>

    @PUT("api/transactions/{id}")
    suspend fun updateTransaction(
        @Path("id") id: Int,
        @Body request: TransactionRequest
    ): Response<ApiResponse<TransactionDto>>

    @DELETE("api/transactions/{id}")
    suspend fun deleteTransaction(@Path("id") id: Int): Response<ApiResponse<Any>>

    @GET("api/transaction-categories")
    suspend fun getTransactionCategories(): Response<ApiResponse<List<TransactionCategoryDto>>>

    @POST("api/transaction-categories")
    suspend fun createTransactionCategory(
        @Body request: CreateCategoryRequest
    ): Response<ApiResponse<TransactionCategoryDto>>

    // ===== Donasi & Infaq =====
    @GET("api/donation-campaigns")
    suspend fun getDonationCampaigns(): Response<ApiResponse<List<DonationCampaignDto>>>

    @POST("api/donation-campaigns")
    suspend fun createDonationCampaign(
        @Body request: CreateCampaignRequest
    ): Response<ApiResponse<DonationCampaignDto>>

    @GET("api/donations")
    suspend fun getDonations(): Response<ApiResponse<List<DonationDto>>>

    @Multipart
    @POST("api/donations")
    suspend fun createDonation(
        @PartMap fields: Map<String, @JvmSuppressWildcards RequestBody>,
        @Part proof: MultipartBody.Part? = null
    ): Response<ApiResponse<DonationDto>>

    @PUT("api/donations/{id}")
    suspend fun updateDonation(
        @Path("id") id: Int,
        @Body request: UpdateDonationRequest
    ): Response<ApiResponse<DonationDto>>

    // ===== Agenda & Pengumuman =====
    @GET("api/activities")
    suspend fun getActivities(): Response<ApiResponse<List<ActivityDto>>>

    @POST("api/activities")
    suspend fun createActivity(@Body request: ActivityRequest): Response<ApiResponse<ActivityDto>>

    @PUT("api/activities/{id}")
    suspend fun updateActivity(
        @Path("id") id: Int,
        @Body request: ActivityRequest
    ): Response<ApiResponse<ActivityDto>>

    @DELETE("api/activities/{id}")
    suspend fun deleteActivity(@Path("id") id: Int): Response<ApiResponse<Any>>

    @GET("api/announcements")
    suspend fun getAnnouncements(): Response<ApiResponse<List<AnnouncementDto>>>

    @POST("api/announcements")
    suspend fun createAnnouncement(
        @Body request: AnnouncementRequest
    ): Response<ApiResponse<AnnouncementDto>>

    // ===== Jadwal Salat =====
    @GET("api/prayer-schedules/today")
    suspend fun getPrayerScheduleToday(): Response<ApiResponse<PrayerScheduleDto>>

    @POST("api/prayer-schedules/generate-today")
    suspend fun generatePrayerScheduleToday(): Response<ApiResponse<PrayerScheduleDto>>

    @POST("api/prayer-schedules/settings")
    suspend fun savePrayerSettings(
        @Body request: PrayerSettingsRequest
    ): Response<ApiResponse<PrayerScheduleDto>>

    @POST("api/prayer-schedules/friday-settings")
    suspend fun saveFridaySettings(
        @Body request: FridaySettingsRequest
    ): Response<ApiResponse<Any>>

    // ===== Digital Signage =====
    @GET("api/signage/status")
    suspend fun getSignageStatus(): Response<SignageStatusResponse>

    @GET("api/display-contents")
    suspend fun getDisplayContents(): Response<ApiResponse<List<DisplayContentDto>>>

    @Multipart
    @POST("api/display-contents")
    suspend fun createDisplayContent(
        @PartMap fields: Map<String, @JvmSuppressWildcards RequestBody>,
        @Part file: MultipartBody.Part? = null
    ): Response<ApiResponse<DisplayContentDto>>

    @PUT("api/display-contents/{id}")
    suspend fun updateDisplayContent(
        @Path("id") id: Int,
        @Body request: UpdateDisplayContentRequest
    ): Response<ApiResponse<DisplayContentDto>>

    @PUT("api/display-contents/reorder")
    suspend fun reorderDisplayContents(
        @Body request: ReorderDisplayRequest
    ): Response<ApiResponse<Any>>

    @DELETE("api/display-contents/{id}")
    suspend fun deleteDisplayContent(@Path("id") id: Int): Response<ApiResponse<Any>>

    @GET("api/tv/display")
    suspend fun getTvDisplay(): Response<TvDisplayResponse>
}
