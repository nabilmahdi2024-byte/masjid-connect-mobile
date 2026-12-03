package com.masjidconnect.app.data.model

import com.google.gson.annotations.SerializedName

data class ActivityDto(
    val id: Int = 0,
    @SerializedName("mosque_id") val mosqueId: Int = 0,
    val title: String = "",
    val description: String? = null,
    val speaker: String? = null,
    val location: String? = null,
    @SerializedName("activity_date") val activityDate: String = "",
    @SerializedName("start_time") val startTime: String = "",
    @SerializedName("end_time") val endTime: String? = null,
    val image: String? = null,
    val status: String = "scheduled",
    @SerializedName("is_displayed_on_tv") val isDisplayedOnTv: Boolean = false
)

data class ActivityRequest(
    val title: String,
    val description: String? = null,
    val speaker: String? = null,
    val location: String? = null,
    @SerializedName("activity_date") val activityDate: String,
    @SerializedName("start_time") val startTime: String,
    @SerializedName("end_time") val endTime: String? = null,
    val status: String = "scheduled",
    @SerializedName("is_displayed_on_tv") val isDisplayedOnTv: Boolean = false
)

data class AnnouncementDto(
    val id: Int = 0,
    @SerializedName("mosque_id") val mosqueId: Int = 0,
    val title: String = "",
    val content: String = "",
    val image: String? = null,
    @SerializedName("start_date") val startDate: String = "",
    @SerializedName("end_date") val endDate: String = "",
    @SerializedName("is_published") val isPublished: Boolean = true
)

data class AnnouncementRequest(
    val title: String,
    val content: String,
    @SerializedName("start_date") val startDate: String,
    @SerializedName("end_date") val endDate: String,
    @SerializedName("is_published") val isPublished: Boolean = true
)

data class PrayerScheduleDto(
    val date: String = "",
    val timezone: String? = "WIB",
    val imsak: String = "--:--",
    val fajr: String = "--:--",
    val sunrise: String = "--:--",
    val dhuhr: String = "--:--",
    val asr: String = "--:--",
    val maghrib: String = "--:--",
    val isha: String = "--:--",
    val ihtiyat: Map<String, Int>? = emptyMap(),
    @SerializedName("iqamah_delay") val iqamahDelay: Map<String, Int>? = emptyMap(),
    @SerializedName("buzzer_settings") val buzzerSettings: Map<String, String>? = emptyMap(),
    @SerializedName("friday_khutbah_mode") val fridayKhutbahMode: Boolean = false,
    @SerializedName("friday_khatib") val fridayKhatib: String? = null,
    @SerializedName("friday_imam") val fridayImam: String? = null,
    @SerializedName("friday_auto_mode") val fridayAutoMode: Boolean = false
)

data class PrayerSettingsRequest(
    val ihtiyat: Map<String, Int>,
    @SerializedName("iqamah_delay") val iqamahDelay: Map<String, Int>,
    @SerializedName("buzzer_settings") val buzzerSettings: Map<String, String>
)

data class FridaySettingsRequest(
    @SerializedName("friday_khatib") val fridayKhatib: String?,
    @SerializedName("friday_imam") val fridayImam: String?,
    @SerializedName("friday_auto_mode") val fridayAutoMode: Boolean
)

data class DisplayContentDto(
    val id: Int = 0,
    @SerializedName("mosque_id") val mosqueId: Int = 0,
    val title: String = "",
    @SerializedName("content_type") val contentType: String = "poster",
    val content: String? = null,
    val image: String? = null,
    @SerializedName("media_source") val mediaSource: String? = "local",
    @SerializedName("media_url") val mediaUrl: String? = null,
    @SerializedName("local_file") val localFile: String? = null,
    val duration: Int = 10,
    @SerializedName("scroll_speed") val scrollSpeed: Int = 5,
    @SerializedName("order_number") val orderNumber: Int = 0,
    @SerializedName("is_active") val isActive: Boolean = true,
    @SerializedName("start_date") val startDate: String? = null,
    @SerializedName("end_date") val endDate: String? = null
)

data class UpdateDisplayContentRequest(
    val title: String? = null,
    @SerializedName("content_type") val contentType: String? = null,
    val content: String? = null,
    val duration: Int? = null,
    @SerializedName("scroll_speed") val scrollSpeed: Int? = null,
    @SerializedName("order_number") val orderNumber: Int? = null,
    @SerializedName("is_active") val isActive: Boolean? = null
)

data class ReorderDisplayRequest(
    val items: List<ReorderItemDto>
)

data class ReorderItemDto(
    val id: Int,
    @SerializedName("order_number") val orderNumber: Int
)

data class SignageStatusResponse(
    val success: Boolean = false,
    val connected: Boolean = false,
    @SerializedName("last_seen") val lastSeen: String? = null
)

data class TvDisplayResponse(
    val success: Boolean = false,
    val mosque: MosqueDto? = null,
    val data: List<DisplayContentDto>? = emptyList(),
    @SerializedName("running_texts") val runningTexts: List<DisplayContentDto>? = emptyList(),
    @SerializedName("prayer_schedule") val prayerSchedule: PrayerScheduleDto? = null,
    @SerializedName("iqamah_delay") val iqamahDelay: Map<String, Int>? = emptyMap(),
    @SerializedName("iqamah_times") val iqamahTimes: Map<String, String?>? = emptyMap(),
    @SerializedName("today_activities") val todayActivities: List<ActivityDto>? = emptyList(),
    @SerializedName("is_friday") val isFriday: Boolean = false,
    @SerializedName("total_income") val totalIncome: Double = 0.0,
    @SerializedName("total_expense") val totalExpense: Double = 0.0,
    val balance: Double = 0.0,
    val campaigns: List<DonationCampaignDto>? = emptyList(),
    @SerializedName("total_donation_verified") val totalDonationVerified: Double = 0.0
)
