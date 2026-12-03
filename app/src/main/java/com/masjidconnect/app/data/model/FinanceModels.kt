package com.masjidconnect.app.data.model

import com.google.gson.annotations.SerializedName

data class TransactionCategoryDto(
    val id: Int = 0,
    @SerializedName("mosque_id") val mosqueId: Int = 0,
    val name: String = "",
    val type: String = "income"
)

data class CreateCategoryRequest(
    val name: String,
    val type: String
)

data class TransactionDto(
    val id: Int = 0,
    @SerializedName("mosque_id") val mosqueId: Int = 0,
    @SerializedName("category_id") val categoryId: Int = 0,
    @SerializedName("user_id") val userId: Int? = null,
    val type: String = "income",
    val amount: Double = 0.0,
    val description: String? = null,
    @SerializedName("transaction_date") val transactionDate: String = "",
    val proof: String? = null,
    val category: TransactionCategoryDto? = null,
    val user: UserDto? = null
)

data class TransactionRequest(
    @SerializedName("category_id") val categoryId: Int,
    val type: String,
    val amount: Double,
    val description: String? = null,
    @SerializedName("transaction_date") val transactionDate: String,
    val proof: String? = null
)

data class DonationCampaignDto(
    val id: Int = 0,
    @SerializedName("mosque_id") val mosqueId: Int = 0,
    val title: String = "",
    val description: String? = null,
    @SerializedName("target_amount") val targetAmount: Double = 0.0,
    @SerializedName("start_date") val startDate: String? = null,
    @SerializedName("end_date") val endDate: String? = null,
    val image: String? = null,
    val status: String = "active",
    @SerializedName("verified_donations") val verifiedDonations: Double? = null
)

data class CreateCampaignRequest(
    val title: String,
    val description: String? = null,
    @SerializedName("target_amount") val targetAmount: Double,
    @SerializedName("start_date") val startDate: String,
    @SerializedName("end_date") val endDate: String,
    val status: String = "active"
)

data class DonationDto(
    val id: Int = 0,
    @SerializedName("campaign_id") val campaignId: Int = 0,
    val amount: Double = 0.0,
    @SerializedName("donor_name") val donorName: String? = null,
    @SerializedName("is_anonymous") val isAnonymous: Boolean = false,
    @SerializedName("payment_method") val paymentMethod: String = "cash",
    val proof: String? = null,
    @SerializedName("proof_url") val proofUrl: String? = null,
    val status: String = "pending",
    @SerializedName("donated_at") val donatedAt: String? = null,
    val campaign: DonationCampaignDto? = null
)

data class UpdateDonationRequest(
    @SerializedName("campaign_id") val campaignId: Int,
    val amount: Double,
    @SerializedName("donor_name") val donorName: String,
    @SerializedName("is_anonymous") val isAnonymous: Boolean = false,
    val status: String
)
