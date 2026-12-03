package com.masjidconnect.app.ui.agenda

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.masjidconnect.app.R
import com.masjidconnect.app.data.model.ActivityDto
import com.masjidconnect.app.data.model.AnnouncementDto
import com.masjidconnect.app.databinding.ItemActivityBinding
import com.masjidconnect.app.databinding.ItemAnnouncementBinding
import com.masjidconnect.app.util.Formatters

class ActivityAdapter(
    private val onEdit: (ActivityDto) -> Unit,
    private val onDelete: (ActivityDto) -> Unit
) : RecyclerView.Adapter<ActivityAdapter.ViewHolder>() {

    private var items: List<ActivityDto> = emptyList()

    fun submitList(data: List<ActivityDto>) {
        items = data
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemActivityBinding.inflate(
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

    inner class ViewHolder(private val binding: ItemActivityBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: ActivityDto) {
            val ctx = binding.root.context
            binding.tvTitle.text = item.title
            binding.tvStatus.text = Formatters.activityStatusLabel(item.status)
            val (bg, fg) = when (item.status) {
                "ongoing" -> R.color.income_bg to R.color.income_green
                "completed" -> R.color.surface_variant to R.color.text_secondary
                "cancelled" -> R.color.expense_bg to R.color.expense_red
                else -> R.color.info_bg to R.color.info_blue
            }
            binding.tvStatus.setBackgroundColor(ContextCompat.getColor(ctx, bg))
            binding.tvStatus.setTextColor(ContextCompat.getColor(ctx, fg))

            binding.tvTvBadge.visibility = if (item.isDisplayedOnTv) View.VISIBLE else View.GONE

            val end = item.endTime?.takeIf { it.isNotBlank() }?.let { " - ${Formatters.shortTime(it)}" } ?: ""
            binding.tvSchedule.text = "${Formatters.shortDate(item.activityDate)} • ${Formatters.shortTime(item.startTime)}$end"

            val speaker = item.speaker?.takeIf { it.isNotBlank() } ?: "Umum"
            val loc = item.location?.takeIf { it.isNotBlank() } ?: "Masjid"
            binding.tvSpeakerLocation.text = "Pemateri: $speaker • $loc"
            binding.tvDescription.text = item.description?.takeIf { it.isNotBlank() } ?: "-"

            binding.btnEdit.setOnClickListener { onEdit(item) }
            binding.btnDelete.setOnClickListener { onDelete(item) }
        }
    }
}

class AnnouncementAdapter : RecyclerView.Adapter<AnnouncementAdapter.ViewHolder>() {

    private var items: List<AnnouncementDto> = emptyList()

    fun submitList(data: List<AnnouncementDto>) {
        items = data
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAnnouncementBinding.inflate(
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

    inner class ViewHolder(private val binding: ItemAnnouncementBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: AnnouncementDto) {
            binding.tvTitle.text = item.title
            binding.tvContent.text = item.content
            binding.tvDates.text = "${Formatters.shortDate(item.startDate)} s/d ${Formatters.shortDate(item.endDate)}"
            binding.tvPublished.text = if (item.isPublished) "Terbit" else "Draf"
        }
    }
}
