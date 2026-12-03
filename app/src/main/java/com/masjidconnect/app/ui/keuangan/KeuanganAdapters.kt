package com.masjidconnect.app.ui.keuangan

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.masjidconnect.app.R
import com.masjidconnect.app.data.model.DonationCampaignDto
import com.masjidconnect.app.data.model.DonationDto
import com.masjidconnect.app.data.model.TransactionDto
import com.masjidconnect.app.databinding.ItemDonationBinding
import com.masjidconnect.app.databinding.ItemDonationCampaignBinding
import com.masjidconnect.app.databinding.ItemTransactionBinding
import com.masjidconnect.app.util.Formatters

class TransactionAdapter(
    private val onEdit: (TransactionDto) -> Unit,
    private val onDelete: (TransactionDto) -> Unit
) : RecyclerView.Adapter<TransactionAdapter.ViewHolder>() {

    private var items: List<TransactionDto> = emptyList()

    fun submitList(data: List<TransactionDto>) {
        items = data
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemTransactionBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class ViewHolder(private val binding: ItemTransactionBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: TransactionDto) {
            val ctx = binding.root.context
            val isIncome = item.type == "income"

            binding.iconBox.setBackgroundResource(
                if (isIncome) R.drawable.bg_mint_badge else R.drawable.bg_red_badge
            )
            binding.ivDirection.setImageResource(
                if (isIncome) R.drawable.ic_arrow_downward else R.drawable.ic_arrow_upward
            )
            binding.ivDirection.setColorFilter(
                ContextCompat.getColor(ctx, if (isIncome) R.color.green_text else R.color.red_expense_text)
            )

            val catName = item.category?.name ?: "Kategori #${item.categoryId}"
            binding.tvDescription.text = item.description?.takeIf { it.isNotBlank() } ?: catName
            binding.tvDate.text = Formatters.shortDate(item.transactionDate)
            binding.tvCategory.text = catName
            binding.tvCategory.setBackgroundColor(
                ContextCompat.getColor(ctx, if (isIncome) R.color.green_light else R.color.amber_light)
            )
            binding.tvCategory.setTextColor(
                ContextCompat.getColor(ctx, if (isIncome) R.color.green_text else R.color.amber_dark)
            )

            binding.tvAmount.text = (if (isIncome) "+" else "-") + Formatters.rupiah(item.amount)
            binding.tvAmount.setTextColor(
                ContextCompat.getColor(ctx, if (isIncome) R.color.green_text else R.color.red_expense_text)
            )

            binding.btnEdit.setOnClickListener { onEdit(item) }
            binding.btnDelete.setOnClickListener { onDelete(item) }
        }
    }
}

class DonationAdapter(
    private val onUpdateStatus: (DonationDto, String) -> Unit
) : RecyclerView.Adapter<DonationAdapter.ViewHolder>() {

    private var items: List<DonationDto> = emptyList()

    fun submitList(data: List<DonationDto>) {
        items = data
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemDonationBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class ViewHolder(private val binding: ItemDonationBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: DonationDto) {
            val ctx = binding.root.context
            binding.tvDonorName.text = if (item.isAnonymous || item.donorName.isNullOrBlank()) {
                "Hamba Allah"
            } else {
                item.donorName
            }
            binding.tvCampaignName.text = item.campaign?.title ?: "Program #${item.campaignId}"
            binding.tvAmount.text = Formatters.rupiah(item.amount)
            binding.tvMethod.text = "${Formatters.paymentMethodLabel(item.paymentMethod)} • ${Formatters.shortDate(item.donatedAt)}"
            binding.tvStatus.text = Formatters.donationStatusLabel(item.status)

            val (bg, fg) = when (item.status) {
                "verified" -> R.color.green_light to R.color.green_text
                "rejected" -> R.color.red_expense to R.color.red_expense_text
                else -> R.color.amber_light to R.color.amber_dark
            }
            binding.tvStatus.setBackgroundColor(ContextCompat.getColor(ctx, bg))
            binding.tvStatus.setTextColor(ContextCompat.getColor(ctx, fg))

            binding.layoutVerifyActions.visibility =
                if (item.status == "pending") View.VISIBLE else View.GONE
            binding.btnVerify.setOnClickListener { onUpdateStatus(item, "verified") }
            binding.btnReject.setOnClickListener { onUpdateStatus(item, "rejected") }
        }
    }
}

class CampaignAdapter : RecyclerView.Adapter<CampaignAdapter.ViewHolder>() {

    private var items: List<DonationCampaignDto> = emptyList()

    fun submitList(data: List<DonationCampaignDto>) {
        items = data
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemDonationCampaignBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class ViewHolder(private val binding: ItemDonationCampaignBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: DonationCampaignDto) {
            binding.tvTitle.text = item.title
            binding.tvTarget.text = "Target: ${Formatters.rupiah(item.targetAmount)}"
            binding.tvDates.text = "${Formatters.shortDate(item.startDate)} s/d ${Formatters.shortDate(item.endDate)}"
            binding.tvStatus.text = item.status.uppercase()
        }
    }
}
