package com.masjidconnect.app.ui.beranda

import android.graphics.Typeface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.masjidconnect.app.R
import com.masjidconnect.app.data.model.ActivityDto
import com.masjidconnect.app.data.model.PrayerScheduleDto
import com.masjidconnect.app.data.remote.ApiClient
import com.masjidconnect.app.databinding.FragmentBerandaBinding
import com.masjidconnect.app.ui.MainActivity
import com.masjidconnect.app.ui.kelola.JadwalSalatFragment
import com.masjidconnect.app.util.Formatters
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BerandaFragment : Fragment() {

    private var _binding: FragmentBerandaBinding? = null
    private val binding get() = _binding!!
    private val mainActivity get() = requireActivity() as MainActivity

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentBerandaBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val session = mainActivity.sessionManager
        binding.tvMosqueName.text = "• ${session.getMosqueName().uppercase()} •"
        binding.tvAvatarInitials.text = Formatters.initials(session.getUserName())
        binding.tvTodayDate.text = Formatters.todayIndonesianFull()

        binding.swipeRefresh.setOnRefreshListener { loadDashboard() }
        binding.btnHeaderAvatar.setOnClickListener { mainActivity.selectTab(3) }
        binding.cardTotalKas.setOnClickListener { mainActivity.selectTab(1) }
        binding.cardIncome.setOnClickListener { mainActivity.selectTab(1) }
        binding.cardExpense.setOnClickListener { mainActivity.selectTab(1) }
        binding.tvSeeAllAgenda.setOnClickListener { mainActivity.selectTab(2) }
        binding.btnOpenPrayerSchedule.setOnClickListener {
            mainActivity.openSubFragment(JadwalSalatFragment())
        }

        loadDashboard()
    }

    private fun loadDashboard() {
        binding.swipeRefresh.isRefreshing = true
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val api = ApiClient.getService(mainActivity.sessionManager)

                val mosqueDeferred = async { runCatching { api.getMyMosque() }.getOrNull() }
                val transactionsDeferred = async { runCatching { api.getTransactions() }.getOrNull() }
                val activitiesDeferred = async { runCatching { api.getActivities() }.getOrNull() }
                val signageDeferred = async { runCatching { api.getSignageStatus() }.getOrNull() }
                val prayerDeferred = async {
                    val today = runCatching { api.getPrayerScheduleToday() }.getOrNull()
                    if (today == null || !today.isSuccessful) {
                        runCatching { api.generatePrayerScheduleToday() }.getOrNull() ?: today
                    } else {
                        today
                    }
                }

                val mosqueRes = mosqueDeferred.await()
                if (mosqueRes?.code() == 401) {
                    mainActivity.logout("Sesi berakhir. Silakan login kembali.")
                    return@launch
                }

                if (_binding == null) return@launch

                mosqueRes?.body()?.data?.let { mosque ->
                    mainActivity.sessionManager.saveMosqueName(mosque.name)
                    binding.tvMosqueName.text = "• ${mosque.name.uppercase()} •"
                    val loc = listOfNotNull(mosque.city, mosque.address).firstOrNull { it.isNotBlank() } ?: "Indonesia"
                    binding.tvPrayerLocation.text = loc
                }

                val connected = signageDeferred.await()?.body()?.connected == true
                binding.tvSignageStatusBadge.text = if (connected) "TV: Online" else "TV: Offline"
                binding.tvSignageStatusBadge.setBackgroundColor(
                    ContextCompat.getColor(
                        requireContext(),
                        if (connected) R.color.green_text else R.color.green_secondary
                    )
                )

                val transactions = transactionsDeferred.await()?.body()?.data.orEmpty()
                val totalIncome = transactions.filter { it.type == "income" }.sumOf { it.amount }
                val totalExpense = transactions.filter { it.type == "expense" }.sumOf { it.amount }
                val balance = totalIncome - totalExpense

                val thisMonth = Formatters.currentYearMonth()
                val monthTx = transactions.filter { it.transactionDate.startsWith(thisMonth) }
                val monthIncome = monthTx.filter { it.type == "income" }.sumOf { it.amount }
                val monthExpense = monthTx.filter { it.type == "expense" }.sumOf { it.amount }

                binding.tvTotalBalance.text = Formatters.rupiah(balance)
                binding.tvMonthIncome.text = Formatters.rupiah(monthIncome)
                binding.tvMonthExpense.text = Formatters.rupiah(monthExpense)
                binding.cashFlowChart.setTransactions(transactions)

                prayerDeferred.await()?.body()?.data?.let { bindPrayerCards(it) }

                val activities = activitiesDeferred.await()?.body()?.data.orEmpty()
                val upcoming = activities.filter { it.status == "scheduled" || it.status == "ongoing" }.take(2)
                renderUpcomingAgenda(upcoming)
            } catch (e: Exception) {
                if (_binding != null) {
                    Toast.makeText(
                        requireContext(),
                        "Gagal memuat beranda: ${e.localizedMessage}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } finally {
                if (_binding != null) binding.swipeRefresh.isRefreshing = false
            }
        }
    }

    private fun bindPrayerCards(prayer: PrayerScheduleDto) {
        binding.tvPrayerTimezone.text = prayer.timezone ?: "WIB"
        val slots = listOf(
            PrayerSlot(Formatters.shortTime(prayer.fajr), binding.boxFajr, binding.lblFajr, binding.tvFajr, binding.actFajr),
            PrayerSlot(Formatters.shortTime(prayer.dhuhr), binding.boxDhuhr, binding.lblDhuhr, binding.tvDhuhr, binding.actDhuhr),
            PrayerSlot(Formatters.shortTime(prayer.asr), binding.boxAsr, binding.lblAsr, binding.tvAsr, binding.actAsr),
            PrayerSlot(Formatters.shortTime(prayer.maghrib), binding.boxMaghrib, binding.lblMaghrib, binding.tvMaghrib, binding.actMaghrib),
            PrayerSlot(Formatters.shortTime(prayer.isha), binding.boxIsha, binding.lblIsha, binding.tvIsha, binding.actIsha)
        )

        val nowHHmm = SimpleDateFormat("HH:mm", Locale.US).format(Date())
        var activeIdx = slots.indexOfFirst { it.time >= nowHHmm }
        if (activeIdx < 0) activeIdx = 0

        val greenPrimary = ContextCompat.getColor(requireContext(), R.color.green_primary)
        val textPrimary = ContextCompat.getColor(requireContext(), R.color.text_primary)
        val textSecondary = ContextCompat.getColor(requireContext(), R.color.text_secondary)

        slots.forEachIndexed { idx, slot ->
            val isActive = idx == activeIdx
            slot.tvTime.text = slot.time
            slot.container.setBackgroundResource(
                if (isActive) R.drawable.bg_prayer_chip_active else R.drawable.bg_prayer_chip
            )
            slot.lblName.setTextColor(if (isActive) greenPrimary else textSecondary)
            slot.lblName.setTypeface(null, if (isActive) Typeface.BOLD else Typeface.NORMAL)
            slot.tvTime.setTextColor(if (isActive) greenPrimary else textPrimary)
            slot.activeTag.visibility = if (isActive) View.VISIBLE else View.GONE
        }
    }

    private fun renderUpcomingAgenda(upcoming: List<ActivityDto>) {
        binding.agendaPreviewContainer.removeAllViews()
        if (upcoming.isEmpty()) {
            binding.tvNoUpcomingAgenda.visibility = View.VISIBLE
            return
        }
        binding.tvNoUpcomingAgenda.visibility = View.GONE
        val inflater = LayoutInflater.from(requireContext())
        upcoming.forEachIndexed { index, act ->
            val row = inflater.inflate(R.layout.item_agenda_preview_row, binding.agendaPreviewContainer, false)
            row.findViewById<TextView>(R.id.tvBadgeMonth).text = Formatters.monthShortBadge(act.activityDate)
            row.findViewById<TextView>(R.id.tvBadgeDay).text = Formatters.dayBadge(act.activityDate)
            row.findViewById<TextView>(R.id.tvTitle).text = act.title
            row.findViewById<TextView>(R.id.tvSpeaker).text = act.speaker?.takeIf { it.isNotBlank() } ?: "Kajian Umum"
            val loc = act.location?.takeIf { it.isNotBlank() } ?: "Masjid"
            row.findViewById<TextView>(R.id.tvTimeLocation).text = "${Formatters.shortTime(act.startTime)} • $loc"
            row.findViewById<View>(R.id.divider).visibility =
                if (index < upcoming.lastIndex) View.VISIBLE else View.GONE
            binding.agendaPreviewContainer.addView(row)
        }
    }

    private data class PrayerSlot(
        val time: String,
        val container: LinearLayout,
        val lblName: TextView,
        val tvTime: TextView,
        val activeTag: TextView
    )

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
