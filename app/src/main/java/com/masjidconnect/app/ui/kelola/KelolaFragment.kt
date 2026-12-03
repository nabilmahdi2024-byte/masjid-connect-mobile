package com.masjidconnect.app.ui.kelola

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.masjidconnect.app.databinding.FragmentKelolaBinding
import com.masjidconnect.app.ui.MainActivity
import com.masjidconnect.app.ui.common.UiDialogs

class KelolaFragment : Fragment() {

    private var _binding: FragmentKelolaBinding? = null
    private val binding get() = _binding!!
    private val mainActivity get() = requireActivity() as MainActivity

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentKelolaBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val session = mainActivity.sessionManager
        binding.tvAdminInfo.text = "${session.getMosqueName()} • ${session.getUserName()}"
        binding.tvServerInfo.text = "Server API: ${session.getBaseUrl()}"

        binding.cardJadwalSalat.setOnClickListener {
            mainActivity.openSubFragment(JadwalSalatFragment())
        }
        binding.cardDigitalSignage.setOnClickListener {
            mainActivity.openSubFragment(DigitalSignageFragment())
        }
        binding.cardPengaturan.setOnClickListener {
            mainActivity.openSubFragment(PengaturanFragment())
        }

        binding.btnServerConfig.setOnClickListener {
            UiDialogs.showServerUrlDialog(requireContext(), session) { updated ->
                binding.tvServerInfo.text = "Server API: $updated"
                Toast.makeText(requireContext(), "Server diubah ke $updated", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnLogout.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Keluar dari Akun")
                .setMessage("Anda yakin ingin keluar dari sesi pengurus masjid?")
                .setNegativeButton("Batal", null)
                .setPositiveButton("Keluar") { _, _ ->
                    mainActivity.logout("Berhasil keluar.")
                }
                .show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
