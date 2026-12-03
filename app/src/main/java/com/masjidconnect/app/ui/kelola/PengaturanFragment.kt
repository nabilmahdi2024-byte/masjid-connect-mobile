package com.masjidconnect.app.ui.kelola

import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.masjidconnect.app.R
import com.masjidconnect.app.data.model.MosqueDto
import com.masjidconnect.app.data.remote.ApiClient
import com.masjidconnect.app.data.remote.ApiErrorParser
import com.masjidconnect.app.databinding.FragmentPengaturanBinding
import com.masjidconnect.app.ui.MainActivity
import com.masjidconnect.app.util.Formatters
import kotlinx.coroutines.launch

class PengaturanFragment : Fragment() {

    private var _binding: FragmentPengaturanBinding? = null
    private val binding get() = _binding!!
    private val mainActivity get() = requireActivity() as MainActivity

    private val timezones = listOf("Asia/Jakarta", "Asia/Makassar", "Asia/Jayapura")
    private val timezoneLabels = listOf("WIB (Asia/Jakarta)", "WITA (Asia/Makassar)", "WIT (Asia/Jayapura)")

    private var logoUri: Uri? = null
    private var qrisUri: Uri? = null

    private val logoPicker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            logoUri = uri
            binding.ivLogoPreview.setImageURI(uri)
        }
    }

    private val qrisPicker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            qrisUri = uri
            binding.ivQrisPreview.setImageURI(uri)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPengaturanBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnBack.setOnClickListener { parentFragmentManager.popBackStack() }
        binding.spTimezone.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            timezoneLabels
        )

        binding.btnPickLogo.setOnClickListener { logoPicker.launch("image/*") }
        binding.btnPickQris.setOnClickListener { qrisPicker.launch("image/*") }
        binding.btnSaveSettings.setOnClickListener { saveSettings() }

        loadSettings()
    }

    private fun loadSettings() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = ApiClient.getService(mainActivity.sessionManager).getMosqueSettings()
                if (res.code() == 401) {
                    mainActivity.logout("Sesi berakhir.")
                    return@launch
                }
                if (_binding == null) return@launch
                val data = res.body()?.data
                if (res.isSuccessful && data != null) {
                    bindData(data)
                } else {
                    Toast.makeText(requireContext(), ApiErrorParser.parse(res), Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                if (_binding != null) {
                    Toast.makeText(requireContext(), "Gagal memuat: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun bindData(data: MosqueDto) {
        binding.etName.setText(data.name)
        binding.etAddress.setText(data.address.orEmpty())
        binding.etCity.setText(data.city.orEmpty())
        binding.etPhone.setText(data.phone.orEmpty())
        binding.etEmail.setText(data.email.orEmpty())
        binding.etLatitude.setText(data.latitude?.toString().orEmpty())
        binding.etLongitude.setText(data.longitude?.toString().orEmpty())

        val tzIdx = timezones.indexOf(data.timezone ?: "Asia/Jakarta")
        if (tzIdx >= 0) binding.spTimezone.setSelection(tzIdx)

        binding.etBankName.setText(data.bankName.orEmpty())
        binding.etBankNumber.setText(data.bankAccountNumber.orEmpty())
        binding.etBankAccountName.setText(data.bankAccountName.orEmpty())

        val logoUrl = mainActivity.sessionManager.resolveStorageUrl(data.logoUrl ?: data.logo)
        if (!logoUrl.isNullOrBlank()) {
            Glide.with(this).load(logoUrl).placeholder(R.drawable.ic_mosque).into(binding.ivLogoPreview)
        }
        val qrisUrl = mainActivity.sessionManager.resolveStorageUrl(data.qrisImageUrl ?: data.qrisImage)
        if (!qrisUrl.isNullOrBlank()) {
            Glide.with(this).load(qrisUrl).into(binding.ivQrisPreview)
        }
    }

    private fun saveSettings() {
        val name = binding.etName.text?.toString()?.trim().orEmpty()
        val address = binding.etAddress.text?.toString()?.trim().orEmpty()
        if (name.isBlank() || address.isBlank()) {
            Toast.makeText(requireContext(), "Nama dan alamat masjid wajib diisi.", Toast.LENGTH_SHORT).show()
            return
        }

        val fields = hashMapOf(
            "name" to Formatters.textPart(name),
            "address" to Formatters.textPart(address),
            "city" to Formatters.textPart(binding.etCity.text?.toString()?.trim().orEmpty()),
            "phone" to Formatters.textPart(binding.etPhone.text?.toString()?.trim().orEmpty()),
            "email" to Formatters.textPart(binding.etEmail.text?.toString()?.trim().orEmpty()),
            "timezone" to Formatters.textPart(timezones[binding.spTimezone.selectedItemPosition]),
            "bank_name" to Formatters.textPart(binding.etBankName.text?.toString()?.trim().orEmpty()),
            "bank_account_number" to Formatters.textPart(binding.etBankNumber.text?.toString()?.trim().orEmpty()),
            "bank_account_name" to Formatters.textPart(binding.etBankAccountName.text?.toString()?.trim().orEmpty())
        )

        binding.etLatitude.text?.toString()?.trim()?.takeIf { it.isNotBlank() }?.let {
            fields["latitude"] = Formatters.textPart(it)
        }
        binding.etLongitude.text?.toString()?.trim()?.takeIf { it.isNotBlank() }?.let {
            fields["longitude"] = Formatters.textPart(it)
        }

        val logoPart = logoUri?.let { Formatters.uriToMultipart(requireContext(), it, "logo") }
        val qrisPart = qrisUri?.let { Formatters.uriToMultipart(requireContext(), it, "qris_image") }

        binding.btnSaveSettings.isEnabled = false
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = ApiClient.getService(mainActivity.sessionManager)
                    .updateMosqueSettings(fields, logoPart, qrisPart)
                if (res.isSuccessful) {
                    res.body()?.data?.let { mainActivity.sessionManager.saveMosqueName(it.name) }
                    Toast.makeText(requireContext(), "Pengaturan masjid berhasil disimpan.", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(requireContext(), ApiErrorParser.parse(res), Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Gagal: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            } finally {
                if (_binding != null) binding.btnSaveSettings.isEnabled = true
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
