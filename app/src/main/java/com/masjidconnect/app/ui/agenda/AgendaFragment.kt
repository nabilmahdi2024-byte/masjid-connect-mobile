package com.masjidconnect.app.ui.agenda

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.masjidconnect.app.R
import com.masjidconnect.app.data.model.ActivityDto
import com.masjidconnect.app.data.model.ActivityRequest
import com.masjidconnect.app.data.model.AnnouncementDto
import com.masjidconnect.app.data.model.AnnouncementRequest
import com.masjidconnect.app.data.remote.ApiClient
import com.masjidconnect.app.data.remote.ApiErrorParser
import com.masjidconnect.app.databinding.DialogActivityFormBinding
import com.masjidconnect.app.databinding.DialogAnnouncementFormBinding
import com.masjidconnect.app.databinding.FragmentAgendaBinding
import com.masjidconnect.app.ui.MainActivity
import com.masjidconnect.app.ui.common.UiDialogs
import com.masjidconnect.app.util.Formatters
import kotlinx.coroutines.async
import kotlinx.coroutines.launch

class AgendaFragment : Fragment() {

    private var _binding: FragmentAgendaBinding? = null
    private val binding get() = _binding!!
    private val mainActivity get() = requireActivity() as MainActivity

    private var isActivitiesTab = true
    private var statusFilter = "all"
    private var searchQuery = ""

    private var allActivities: List<ActivityDto> = emptyList()
    private var allAnnouncements: List<AnnouncementDto> = emptyList()

    private lateinit var activityAdapter: ActivityAdapter
    private lateinit var announcementAdapter: AnnouncementAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAgendaBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        activityAdapter = ActivityAdapter(
            onEdit = { showActivityDialog(it) },
            onDelete = { act ->
                UiDialogs.confirmDelete(
                    requireContext(),
                    "Hapus Agenda",
                    "Yakin menghapus agenda \"${act.title}\"?"
                ) { deleteActivity(act.id) }
            }
        )
        announcementAdapter = AnnouncementAdapter()

        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = activityAdapter

        binding.swipeRefresh.setOnRefreshListener { loadData() }

        binding.toggleSection.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            isActivitiesTab = checkedId == R.id.btnTabActivities
            binding.statusFilterScroll.visibility = if (isActivitiesTab) View.VISIBLE else View.GONE
            val btnText = if (isActivitiesTab) "Tambah Agenda" else "Buat Pengumuman"
            binding.fabAdd.text = btnText
            binding.btnAddAgendaHeader.text = if (isActivitiesTab) "+ Tambah Agenda" else "+ Buat Pengumuman"
            renderList()
        }

        binding.chipGroupStatus.setOnCheckedStateChangeListener { _, checkedIds ->
            statusFilter = when (checkedIds.firstOrNull()) {
                R.id.chipScheduled -> "scheduled"
                R.id.chipOngoing -> "ongoing"
                R.id.chipCompleted -> "completed"
                else -> "all"
            }
            renderList()
        }

        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                searchQuery = s?.toString()?.trim().orEmpty()
                renderList()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        binding.fabAdd.setOnClickListener {
            if (isActivitiesTab) showActivityDialog(null) else showAnnouncementDialog()
        }

        binding.btnAddAgendaHeader.setOnClickListener {
            if (isActivitiesTab) showActivityDialog(null) else showAnnouncementDialog()
        }

        loadData()
    }

    private fun loadData() {
        binding.swipeRefresh.isRefreshing = true
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val api = ApiClient.getService(mainActivity.sessionManager)
                val actDef = async { runCatching { api.getActivities() }.getOrNull() }
                val annDef = async { runCatching { api.getAnnouncements() }.getOrNull() }

                val actRes = actDef.await()
                if (actRes?.code() == 401) {
                    mainActivity.logout("Sesi berakhir. Silakan login kembali.")
                    return@launch
                }

                if (_binding == null) return@launch
                allActivities = actRes?.body()?.data.orEmpty()
                allAnnouncements = annDef.await()?.body()?.data.orEmpty()
                renderList()
            } catch (e: Exception) {
                if (_binding != null) {
                    Toast.makeText(requireContext(), "Gagal memuat agenda: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                }
            } finally {
                if (_binding != null) binding.swipeRefresh.isRefreshing = false
            }
        }
    }

    private fun renderList() {
        val q = searchQuery.lowercase()
        if (isActivitiesTab) {
            if (binding.recyclerView.adapter !== activityAdapter) {
                binding.recyclerView.adapter = activityAdapter
            }
            val filtered = allActivities.filter { act ->
                val matchesStatus = statusFilter == "all" || act.status == statusFilter
                val matchesSearch = q.isBlank() ||
                    act.title.lowercase().contains(q) ||
                    (act.speaker?.lowercase()?.contains(q) == true) ||
                    (act.location?.lowercase()?.contains(q) == true)
                matchesStatus && matchesSearch
            }
            activityAdapter.submitList(filtered)
            binding.tvEmpty.text = "Belum ada agenda kegiatan"
            binding.tvEmpty.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        } else {
            if (binding.recyclerView.adapter !== announcementAdapter) {
                binding.recyclerView.adapter = announcementAdapter
            }
            val filtered = allAnnouncements.filter { ann ->
                q.isBlank() || ann.title.lowercase().contains(q) || ann.content.lowercase().contains(q)
            }
            announcementAdapter.submitList(filtered)
            binding.tvEmpty.text = "Belum ada pengumuman"
            binding.tvEmpty.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    private fun showActivityDialog(existing: ActivityDto?) {
        val dialogBinding = DialogActivityFormBinding.inflate(layoutInflater)
        UiDialogs.attachDatePicker(requireContext(), dialogBinding.etDate)
        UiDialogs.attachTimePicker(requireContext(), dialogBinding.etStartTime)
        UiDialogs.attachTimePicker(requireContext(), dialogBinding.etEndTime)

        val statuses = listOf("scheduled", "ongoing", "completed", "cancelled")
        val statusLabels = listOf("Terjadwal", "Berlangsung", "Selesai", "Dibatalkan")
        dialogBinding.spStatus.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            statusLabels
        )

        if (existing != null) {
            dialogBinding.etTitle.setText(existing.title)
            dialogBinding.etSpeaker.setText(existing.speaker.orEmpty())
            dialogBinding.etLocation.setText(existing.location.orEmpty())
            dialogBinding.etDate.setText(Formatters.isoDateOnly(existing.activityDate))
            dialogBinding.etStartTime.setText(Formatters.shortTime(existing.startTime))
            dialogBinding.etEndTime.setText(existing.endTime?.let { Formatters.shortTime(it) }.orEmpty())
            dialogBinding.etDescription.setText(existing.description.orEmpty())
            dialogBinding.switchShowOnTv.isChecked = existing.isDisplayedOnTv
            val idx = statuses.indexOf(existing.status)
            if (idx >= 0) dialogBinding.spStatus.setSelection(idx)
        } else {
            dialogBinding.etDate.setText(Formatters.todayIso())
            dialogBinding.etStartTime.setText("18:30")
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(if (existing == null) "Tambah Agenda / Kajian" else "Edit Agenda")
            .setView(dialogBinding.root)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Simpan") { _, _ ->
                val title = dialogBinding.etTitle.text?.toString()?.trim().orEmpty()
                val date = dialogBinding.etDate.text?.toString()?.trim().orEmpty()
                val startTime = dialogBinding.etStartTime.text?.toString()?.trim().orEmpty()
                val endTime = dialogBinding.etEndTime.text?.toString()?.trim()?.takeIf { it.isNotBlank() }

                if (title.isBlank() || date.isBlank() || startTime.isBlank()) {
                    Toast.makeText(requireContext(), "Judul, tanggal, dan jam mulai wajib diisi.", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val request = ActivityRequest(
                    title = title,
                    speaker = dialogBinding.etSpeaker.text?.toString()?.trim()?.takeIf { it.isNotBlank() },
                    location = dialogBinding.etLocation.text?.toString()?.trim()?.takeIf { it.isNotBlank() },
                    activityDate = date,
                    startTime = startTime,
                    endTime = endTime,
                    status = statuses[dialogBinding.spStatus.selectedItemPosition],
                    isDisplayedOnTv = dialogBinding.switchShowOnTv.isChecked,
                    description = dialogBinding.etDescription.text?.toString()?.trim()?.takeIf { it.isNotBlank() }
                )
                saveActivity(existing?.id, request)
            }
            .show()
    }

    private fun saveActivity(editId: Int?, request: ActivityRequest) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val api = ApiClient.getService(mainActivity.sessionManager)
                val res = if (editId == null) api.createActivity(request) else api.updateActivity(editId, request)
                if (res.isSuccessful) {
                    Toast.makeText(requireContext(), res.body()?.message ?: "Agenda disimpan.", Toast.LENGTH_SHORT).show()
                    loadData()
                } else {
                    Toast.makeText(requireContext(), ApiErrorParser.parse(res), Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Gagal: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun deleteActivity(id: Int) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = ApiClient.getService(mainActivity.sessionManager).deleteActivity(id)
                if (res.isSuccessful) {
                    Toast.makeText(requireContext(), "Agenda dihapus.", Toast.LENGTH_SHORT).show()
                    loadData()
                } else {
                    Toast.makeText(requireContext(), ApiErrorParser.parse(res), Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Gagal: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showAnnouncementDialog() {
        val dialogBinding = DialogAnnouncementFormBinding.inflate(layoutInflater)
        dialogBinding.etStartDate.setText(Formatters.todayIso())
        dialogBinding.etEndDate.setText(Formatters.todayIso())
        UiDialogs.attachDatePicker(requireContext(), dialogBinding.etStartDate)
        UiDialogs.attachDatePicker(requireContext(), dialogBinding.etEndDate)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Buat Pengumuman")
            .setView(dialogBinding.root)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Terbitkan") { _, _ ->
                val title = dialogBinding.etTitle.text?.toString()?.trim().orEmpty()
                val content = dialogBinding.etContent.text?.toString()?.trim().orEmpty()
                val startDate = dialogBinding.etStartDate.text?.toString()?.trim().orEmpty()
                val endDate = dialogBinding.etEndDate.text?.toString()?.trim().orEmpty()
                if (title.isBlank() || content.isBlank()) {
                    Toast.makeText(requireContext(), "Judul dan isi pengumuman wajib diisi.", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        val res = ApiClient.getService(mainActivity.sessionManager).createAnnouncement(
                            AnnouncementRequest(
                                title = title,
                                content = content,
                                startDate = startDate,
                                endDate = endDate,
                                isPublished = dialogBinding.switchPublished.isChecked
                            )
                        )
                        if (res.isSuccessful) {
                            Toast.makeText(requireContext(), "Pengumuman ditambahkan.", Toast.LENGTH_SHORT).show()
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

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
