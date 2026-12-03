package com.masjidconnect.app.ui.kelola

import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.masjidconnect.app.R
import com.masjidconnect.app.data.model.DisplayContentDto
import com.masjidconnect.app.data.model.ReorderDisplayRequest
import com.masjidconnect.app.data.model.ReorderItemDto
import com.masjidconnect.app.data.model.UpdateDisplayContentRequest
import com.masjidconnect.app.data.remote.ApiClient
import com.masjidconnect.app.data.remote.ApiErrorParser
import com.masjidconnect.app.databinding.DialogSignageUploadBinding
import com.masjidconnect.app.databinding.FragmentDigitalSignageBinding
import com.masjidconnect.app.ui.MainActivity
import com.masjidconnect.app.ui.common.UiDialogs
import com.masjidconnect.app.util.Formatters
import kotlinx.coroutines.async
import kotlinx.coroutines.launch

class DigitalSignageFragment : Fragment() {

    private var _binding: FragmentDigitalSignageBinding? = null
    private val binding get() = _binding!!
    private val mainActivity get() = requireActivity() as MainActivity

    private lateinit var adapter: SignageAdapter
    private var runningTextItem: DisplayContentDto? = null
    private var pendingPickedUri: Uri? = null
    private var onFilePickedCallback: ((Uri) -> Unit)? = null

    private val filePicker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            pendingPickedUri = uri
            onFilePickedCallback?.invoke(uri)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDigitalSignageBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnBack.setOnClickListener { parentFragmentManager.popBackStack() }
        binding.swipeRefresh.setOnRefreshListener { loadData() }

        adapter = SignageAdapter(
            sessionManager = mainActivity.sessionManager,
            onMoveUp = { pos -> if (pos > 0) adapter.swap(pos, pos - 1) },
            onMoveDown = { pos -> if (pos < adapter.itemCount - 1) adapter.swap(pos, pos + 1) },
            onEdit = { showEditItemDialog(it) },
            onDelete = { item ->
                UiDialogs.confirmDelete(
                    requireContext(),
                    "Hapus Konten Signage",
                    "Yakin menghapus \"${item.title}\"?"
                ) { deleteContent(item.id) }
            }
        )
        binding.recyclerPlaylist.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerPlaylist.adapter = adapter

        binding.seekScrollSpeed.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                binding.tvScrollSpeedLabel.text = "Kecepatan: ${progress + 1}"
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        binding.btnSaveRunningText.setOnClickListener { saveRunningText() }
        binding.btnSaveOrder.setOnClickListener { savePlaylistOrder() }
        binding.fabUploadMedia.setOnClickListener { showUploadMediaDialog() }

        loadData()
    }

    private fun loadData() {
        binding.swipeRefresh.isRefreshing = true
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val api = ApiClient.getService(mainActivity.sessionManager)
                val statusDef = async { runCatching { api.getSignageStatus() }.getOrNull() }
                val contentDef = async { runCatching { api.getDisplayContents() }.getOrNull() }

                val contentRes = contentDef.await()
                if (contentRes?.code() == 401) {
                    mainActivity.logout("Sesi berakhir.")
                    return@launch
                }

                if (_binding == null) return@launch

                val connected = statusDef.await()?.body()?.connected == true
                binding.tvTvStatus.text = if (connected) "TV Online" else "TV Offline"
                binding.tvTvStatus.setBackgroundColor(
                    ContextCompat.getColor(
                        requireContext(),
                        if (connected) R.color.income_green else R.color.emerald_800
                    )
                )

                val allContents = contentRes?.body()?.data.orEmpty()
                runningTextItem = allContents.firstOrNull { it.contentType == "running_text" }
                if (runningTextItem != null) {
                    binding.etRunningText.setText(runningTextItem?.content.orEmpty())
                    val speed = (runningTextItem?.scrollSpeed ?: 5).coerceIn(1, 10)
                    binding.seekScrollSpeed.progress = speed - 1
                    binding.tvScrollSpeedLabel.text = "Kecepatan: $speed"
                }

                val playlist = allContents.filter { it.contentType == "poster" || it.contentType == "video" }
                adapter.submitList(playlist)
                binding.tvEmptyPlaylist.visibility = if (playlist.isEmpty()) View.VISIBLE else View.GONE
            } catch (e: Exception) {
                if (_binding != null) {
                    Toast.makeText(requireContext(), "Gagal: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                }
            } finally {
                if (_binding != null) binding.swipeRefresh.isRefreshing = false
            }
        }
    }

    private fun saveRunningText() {
        val text = binding.etRunningText.text?.toString()?.trim().orEmpty()
        val speed = binding.seekScrollSpeed.progress + 1
        if (text.isBlank()) {
            Toast.makeText(requireContext(), "Isi running text tidak boleh kosong.", Toast.LENGTH_SHORT).show()
            return
        }

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val api = ApiClient.getService(mainActivity.sessionManager)
                val existing = runningTextItem
                val res = if (existing != null) {
                    api.updateDisplayContent(
                        existing.id,
                        UpdateDisplayContentRequest(content = text, scrollSpeed = speed)
                    )
                } else {
                    val fields = hashMapOf(
                        "title" to Formatters.textPart("Running Text Utama"),
                        "content_type" to Formatters.textPart("running_text"),
                        "content" to Formatters.textPart(text),
                        "scroll_speed" to Formatters.textPart(speed.toString()),
                        "is_active" to Formatters.textPart("1")
                    )
                    api.createDisplayContent(fields, null)
                }

                if (res.isSuccessful) {
                    Toast.makeText(requireContext(), "Running text disimpan.", Toast.LENGTH_SHORT).show()
                    loadData()
                } else {
                    Toast.makeText(requireContext(), ApiErrorParser.parse(res), Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Gagal: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun savePlaylistOrder() {
        val current = adapter.currentItems()
        if (current.isEmpty()) return
        val items = current.mapIndexed { index, item ->
            ReorderItemDto(id = item.id, orderNumber = index)
        }
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = ApiClient.getService(mainActivity.sessionManager)
                    .reorderDisplayContents(ReorderDisplayRequest(items))
                if (res.isSuccessful) {
                    Toast.makeText(requireContext(), "Urutan playlist disimpan.", Toast.LENGTH_SHORT).show()
                    loadData()
                } else {
                    Toast.makeText(requireContext(), ApiErrorParser.parse(res), Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Gagal: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showUploadMediaDialog() {
        pendingPickedUri = null
        val dialogBinding = DialogSignageUploadBinding.inflate(layoutInflater)
        onFilePickedCallback = { uri ->
            dialogBinding.tvSelectedFile.text = "File dipilih: ${uri.lastPathSegment ?: uri.toString()}"
        }
        dialogBinding.btnPickFile.setOnClickListener {
            val mime = if (dialogBinding.rbVideo.isChecked) "video/mp4" else "image/*"
            filePicker.launch(mime)
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Unggah Media Signage")
            .setView(dialogBinding.root)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Unggah") { _, _ ->
                val title = dialogBinding.etTitle.text?.toString()?.trim().orEmpty()
                val duration = dialogBinding.etDuration.text?.toString()?.toIntOrNull() ?: 10
                val contentType = if (dialogBinding.rbVideo.isChecked) "video" else "poster"
                val uri = pendingPickedUri
                if (title.isBlank() || uri == null) {
                    Toast.makeText(requireContext(), "Judul dan file media wajib diisi.", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val filePart = Formatters.uriToMultipart(requireContext(), uri, "file")
                if (filePart == null) {
                    Toast.makeText(requireContext(), "Gagal membaca file terpilih.", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val fields = hashMapOf(
                    "title" to Formatters.textPart(title),
                    "content_type" to Formatters.textPart(contentType),
                    "content" to Formatters.textPart(title),
                    "media_source" to Formatters.textPart("local"),
                    "duration" to Formatters.textPart(duration.toString()),
                    "order_number" to Formatters.textPart(adapter.itemCount.toString()),
                    "is_active" to Formatters.textPart("1")
                )

                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        val res = ApiClient.getService(mainActivity.sessionManager)
                            .createDisplayContent(fields, filePart)
                        if (res.isSuccessful) {
                            Toast.makeText(requireContext(), "Media berhasil diunggah.", Toast.LENGTH_SHORT).show()
                            loadData()
                        } else {
                            Toast.makeText(requireContext(), ApiErrorParser.parse(res), Toast.LENGTH_LONG).show()
                        }
                    } catch (e: Exception) {
                        Toast.makeText(requireContext(), "Gagal unggah: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .show()
    }

    private fun showEditItemDialog(item: DisplayContentDto) {
        val container = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 8)
        }
        val tilTitle = TextInputLayout(requireContext()).apply { hint = "Judul Konten" }
        val etTitle = TextInputEditText(requireContext()).apply { setText(item.title) }
        tilTitle.addView(etTitle)

        val tilDuration = TextInputLayout(requireContext()).apply { hint = "Durasi (detik)" }
        val etDuration = TextInputEditText(requireContext()).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(item.duration.toString())
        }
        tilDuration.addView(etDuration)

        val switchActive = MaterialSwitch(requireContext()).apply {
            text = "Aktif di Layar TV"
            isChecked = item.isActive
        }

        container.addView(tilTitle)
        container.addView(tilDuration)
        container.addView(switchActive)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Edit Konten Playlist")
            .setView(container)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Simpan") { _, _ ->
                val newTitle = etTitle.text?.toString()?.trim().orEmpty()
                val newDur = etDuration.text?.toString()?.toIntOrNull() ?: 10
                if (newTitle.isBlank()) return@setPositiveButton
                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        val res = ApiClient.getService(mainActivity.sessionManager).updateDisplayContent(
                            item.id,
                            UpdateDisplayContentRequest(
                                title = newTitle,
                                content = newTitle,
                                duration = newDur,
                                isActive = switchActive.isChecked
                            )
                        )
                        if (res.isSuccessful) {
                            Toast.makeText(requireContext(), "Konten diperbarui.", Toast.LENGTH_SHORT).show()
                            loadData()
                        } else {
                            Toast.makeText(requireContext(), ApiErrorParser.parse(res), Toast.LENGTH_LONG).show()
                        }
                    } catch (e: Exception) {
                        Toast.makeText(requireContext(), "Gagal: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .show()
    }

    private fun deleteContent(id: Int) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = ApiClient.getService(mainActivity.sessionManager).deleteDisplayContent(id)
                if (res.isSuccessful) {
                    Toast.makeText(requireContext(), "Konten dihapus.", Toast.LENGTH_SHORT).show()
                    loadData()
                } else {
                    Toast.makeText(requireContext(), ApiErrorParser.parse(res), Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Gagal: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
