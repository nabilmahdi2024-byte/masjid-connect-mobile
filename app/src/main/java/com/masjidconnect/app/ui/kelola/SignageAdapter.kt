package com.masjidconnect.app.ui.kelola

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.masjidconnect.app.R
import com.masjidconnect.app.data.local.SessionManager
import com.masjidconnect.app.data.model.DisplayContentDto
import com.masjidconnect.app.databinding.ItemDisplayContentBinding

class SignageAdapter(
    private val sessionManager: SessionManager,
    private val onMoveUp: (Int) -> Unit,
    private val onMoveDown: (Int) -> Unit,
    private val onEdit: (DisplayContentDto) -> Unit,
    private val onDelete: (DisplayContentDto) -> Unit
) : RecyclerView.Adapter<SignageAdapter.ViewHolder>() {

    private val items = mutableListOf<DisplayContentDto>()

    fun submitList(data: List<DisplayContentDto>) {
        items.clear()
        items.addAll(data)
        notifyDataSetChanged()
    }

    fun currentItems(): List<DisplayContentDto> = items.toList()

    fun swap(from: Int, to: Int) {
        if (from !in items.indices || to !in items.indices) return
        val item = items.removeAt(from)
        items.add(to, item)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemDisplayContentBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position], position)
    }

    override fun getItemCount(): Int = items.size

    inner class ViewHolder(private val binding: ItemDisplayContentBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: DisplayContentDto, position: Int) {
            binding.tvTitle.text = item.title
            val statusLabel = if (item.isActive) "Aktif" else "Nonaktif"
            binding.tvMeta.text = "${item.contentType.uppercase()} • ${item.duration} dtk • $statusLabel"

            val thumbUrl = sessionManager.resolveStorageUrl(item.image ?: item.localFile)
            if (!thumbUrl.isNullOrBlank() && item.contentType == "poster") {
                Glide.with(binding.ivThumbnail)
                    .load(thumbUrl)
                    .placeholder(R.drawable.ic_tv)
                    .error(R.drawable.ic_tv)
                    .into(binding.ivThumbnail)
            } else {
                binding.ivThumbnail.setImageResource(R.drawable.ic_tv)
            }

            binding.btnMoveUp.setOnClickListener { onMoveUp(position) }
            binding.btnMoveDown.setOnClickListener { onMoveDown(position) }
            binding.btnEdit.setOnClickListener { onEdit(item) }
            binding.btnDelete.setOnClickListener { onDelete(item) }
        }
    }
}
