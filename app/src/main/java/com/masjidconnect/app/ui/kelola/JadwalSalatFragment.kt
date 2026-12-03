package com.masjidconnect.app.ui.kelola

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Spinner
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.masjidconnect.app.data.model.FridaySettingsRequest
import com.masjidconnect.app.data.model.PrayerScheduleDto
import com.masjidconnect.app.data.model.PrayerSettingsRequest
import com.masjidconnect.app.data.remote.ApiClient
import com.masjidconnect.app.data.remote.ApiErrorParser
import com.masjidconnect.app.databinding.FragmentJadwalSalatBinding
import com.masjidconnect.app.ui.MainActivity
import com.masjidconnect.app.util.Formatters
import kotlinx.coroutines.launch

class JadwalSalatFragment : Fragment() {

    private var _binding: FragmentJadwalSalatBinding? = null
    private val binding get() = _binding!!
    private val mainActivity get() = requireActivity() as MainActivity

    private val buzzerOptions = listOf("beep", "chime", "adzan", "off")
    private val buzzerLabels = listOf("Beep", "Chime", "Adzan", "Mati")

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentJadwalSalatBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnBack.setOnClickListener { parentFragmentManager.popBackStack() }
        binding.swipeRefresh.setOnRefreshListener { loadTodaySchedule() }

        listOf(
            binding.spBuzzerFajr,
            binding.spBuzzerDhuhr,
            binding.spBuzzerAsr,
            binding.spBuzzerMaghrib,
            binding.spBuzzerIsha
        ).forEach { spinner ->
            spinner.adapter = ArrayAdapter(
                requireContext(),
                android.R.layout.simple_spinner_dropdown_item,
                buzzerLabels
            )
        }

        binding.btnSync.setOnClickListener { syncTodaySchedule() }
        binding.btnSavePrayerSettings.setOnClickListener { savePrayerSettings() }
        binding.btnSaveFridaySettings.setOnClickListener { saveFridaySettings() }

        loadTodaySchedule()
    }

    private fun loadTodaySchedule() {
        binding.swipeRefresh.isRefreshing = true
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = ApiClient.getService(mainActivity.sessionManager).getPrayerScheduleToday()
                if (res.code() == 401) {
                    mainActivity.logout("Sesi berakhir.")
                    return@launch
                }
                if (_binding == null) return@launch
                val data = res.body()?.data
                if (res.isSuccessful && data != null) {
                    bindSchedule(data)
                } else {
                    binding.tvPrayerSummary.text = "Jadwal hari ini belum tersedia. Tekan tombol 'Sinkron' di kanan atas untuk mengambil jadwal dari API."
                }
            } catch (e: Exception) {
                if (_binding != null) {
                    Toast.makeText(requireContext(), "Gagal: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                }
            } finally {
                if (_binding != null) binding.swipeRefresh.isRefreshing = false
            }
        }
    }

    private fun syncTodaySchedule() {
        binding.swipeRefresh.isRefreshing = true
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = ApiClient.getService(mainActivity.sessionManager).generatePrayerScheduleToday()
                if (_binding == null) return@launch
                val data = res.body()?.data
                if (res.isSuccessful && data != null) {
                    bindSchedule(data)
                    Toast.makeText(requireContext(), "Jadwal salat hari ini disinkronisasi.", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(requireContext(), ApiErrorParser.parse(res), Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Gagal sinkronisasi: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            } finally {
                if (_binding != null) binding.swipeRefresh.isRefreshing = false
            }
        }
    }

    private fun bindSchedule(data: PrayerScheduleDto) {
        val tz = data.timezone ?: "WIB"
        binding.tvScheduleHeader.text = "Jadwal ${Formatters.shortDate(data.date)} ($tz)"
        binding.tvPrayerSummary.text = buildString {
            appendLine("• Imsak   : ${Formatters.shortTime(data.imsak)} $tz")
            appendLine("• Subuh   : ${Formatters.shortTime(data.fajr)} $tz")
            appendLine("• Terbit  : ${Formatters.shortTime(data.sunrise)} $tz")
            appendLine("• Dzuhur  : ${Formatters.shortTime(data.dhuhr)} $tz")
            appendLine("• Ashar   : ${Formatters.shortTime(data.asr)} $tz")
            appendLine("• Maghrib : ${Formatters.shortTime(data.maghrib)} $tz")
            append("• Isya    : ${Formatters.shortTime(data.isha)} $tz")
        }

        val ihtiyat = data.ihtiyat.orEmpty()
        val iqamah = data.iqamahDelay.orEmpty()
        val buzzer = data.buzzerSettings.orEmpty()

        bindPrayerRow("fajr", 0, 15, binding.etIhtiyatFajr, binding.etIqamahFajr, binding.spBuzzerFajr, ihtiyat, iqamah, buzzer)
        bindPrayerRow("dhuhr", 0, 10, binding.etIhtiyatDhuhr, binding.etIqamahDhuhr, binding.spBuzzerDhuhr, ihtiyat, iqamah, buzzer)
        bindPrayerRow("asr", 0, 10, binding.etIhtiyatAsr, binding.etIqamahAsr, binding.spBuzzerAsr, ihtiyat, iqamah, buzzer)
        bindPrayerRow("maghrib", 0, 5, binding.etIhtiyatMaghrib, binding.etIqamahMaghrib, binding.spBuzzerMaghrib, ihtiyat, iqamah, buzzer)
        bindPrayerRow("isha", 0, 10, binding.etIhtiyatIsha, binding.etIqamahIsha, binding.spBuzzerIsha, ihtiyat, iqamah, buzzer)

        binding.etFridayKhatib.setText(data.fridayKhatib.orEmpty())
        binding.etFridayImam.setText(data.fridayImam.orEmpty())
        binding.switchFridayAuto.isChecked = data.fridayAutoMode
    }

    private fun bindPrayerRow(
        key: String,
        defaultIhtiyat: Int,
        defaultIqamah: Int,
        etIhtiyat: EditText,
        etIqamah: EditText,
        spBuzzer: Spinner,
        ihtiyatMap: Map<String, Int>,
        iqamahMap: Map<String, Int>,
        buzzerMap: Map<String, String>
    ) {
        etIhtiyat.setText((ihtiyatMap[key] ?: defaultIhtiyat).toString())
        etIqamah.setText((iqamahMap[key] ?: defaultIqamah).toString())
        val idx = buzzerOptions.indexOf(buzzerMap[key] ?: "beep")
        if (idx >= 0) spBuzzer.setSelection(idx)
    }

    private fun savePrayerSettings() {
        val ihtiyat = mapOf(
            "fajr" to (binding.etIhtiyatFajr.text.toString().toIntOrNull() ?: 0).coerceIn(-30, 30),
            "dhuhr" to (binding.etIhtiyatDhuhr.text.toString().toIntOrNull() ?: 0).coerceIn(-30, 30),
            "asr" to (binding.etIhtiyatAsr.text.toString().toIntOrNull() ?: 0).coerceIn(-30, 30),
            "maghrib" to (binding.etIhtiyatMaghrib.text.toString().toIntOrNull() ?: 0).coerceIn(-30, 30),
            "isha" to (binding.etIhtiyatIsha.text.toString().toIntOrNull() ?: 0).coerceIn(-30, 30)
        )
        val iqamah = mapOf(
            "fajr" to (binding.etIqamahFajr.text.toString().toIntOrNull() ?: 15).coerceIn(0, 120),
            "dhuhr" to (binding.etIqamahDhuhr.text.toString().toIntOrNull() ?: 10).coerceIn(0, 120),
            "asr" to (binding.etIqamahAsr.text.toString().toIntOrNull() ?: 10).coerceIn(0, 120),
            "maghrib" to (binding.etIqamahMaghrib.text.toString().toIntOrNull() ?: 5).coerceIn(0, 120),
            "isha" to (binding.etIqamahIsha.text.toString().toIntOrNull() ?: 10).coerceIn(0, 120)
        )
        val buzzer = mapOf(
            "fajr" to buzzerOptions[binding.spBuzzerFajr.selectedItemPosition],
            "dhuhr" to buzzerOptions[binding.spBuzzerDhuhr.selectedItemPosition],
            "asr" to buzzerOptions[binding.spBuzzerAsr.selectedItemPosition],
            "maghrib" to buzzerOptions[binding.spBuzzerMaghrib.selectedItemPosition],
            "isha" to buzzerOptions[binding.spBuzzerIsha.selectedItemPosition]
        )

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = ApiClient.getService(mainActivity.sessionManager)
                    .savePrayerSettings(PrayerSettingsRequest(ihtiyat, iqamah, buzzer))
                if (res.isSuccessful) {
                    Toast.makeText(requireContext(), "Pengaturan jadwal tersimpan.", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(requireContext(), ApiErrorParser.parse(res), Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Gagal: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun saveFridaySettings() {
        val request = FridaySettingsRequest(
            fridayKhatib = binding.etFridayKhatib.text?.toString()?.trim()?.takeIf { it.isNotBlank() },
            fridayImam = binding.etFridayImam.text?.toString()?.trim()?.takeIf { it.isNotBlank() },
            fridayAutoMode = binding.switchFridayAuto.isChecked
        )
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = ApiClient.getService(mainActivity.sessionManager).saveFridaySettings(request)
                if (res.isSuccessful) {
                    Toast.makeText(requireContext(), "Pengaturan Salat Jumat tersimpan.", Toast.LENGTH_SHORT).show()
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
