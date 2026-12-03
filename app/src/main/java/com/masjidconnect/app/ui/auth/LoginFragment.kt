package com.masjidconnect.app.ui.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.masjidconnect.app.data.model.LoginRequest
import com.masjidconnect.app.data.model.RegisterRequest
import com.masjidconnect.app.data.remote.ApiClient
import com.masjidconnect.app.data.remote.ApiErrorParser
import com.masjidconnect.app.databinding.DialogRegisterMosqueBinding
import com.masjidconnect.app.databinding.FragmentLoginBinding
import com.masjidconnect.app.ui.MainActivity
import com.masjidconnect.app.ui.common.UiDialogs
import kotlinx.coroutines.launch

class LoginFragment : Fragment() {

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!

    private val mainActivity get() = requireActivity() as MainActivity

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        updateServerLabel()

        binding.btnLogin.setOnClickListener { attemptLogin() }

        binding.btnRegisterMosque.setOnClickListener { showRegisterDialog() }

        binding.btnChangeServer.setOnClickListener {
            UiDialogs.showServerUrlDialog(requireContext(), mainActivity.sessionManager) {
                updateServerLabel()
                Toast.makeText(requireContext(), "Server diubah ke $it", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun updateServerLabel() {
        binding.tvServerUrl.text = "Server: ${mainActivity.sessionManager.getBaseUrl()}"
    }

    private fun attemptLogin() {
        val email = binding.etEmail.text?.toString()?.trim().orEmpty()
        val password = binding.etPassword.text?.toString().orEmpty()

        if (email.isEmpty() || password.isEmpty()) {
            showError("Email dan kata sandi wajib diisi.")
            return
        }

        setLoading(true)
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val api = ApiClient.getService(mainActivity.sessionManager)
                val response = api.login(LoginRequest(email = email, password = password))

                if (response.isSuccessful) {
                    val body = response.body()
                    val user = body?.data
                    val token = body?.token

                    if (body?.success == true && user != null && !token.isNullOrBlank()) {
                        if (user.role != "admin") {
                            showError("Aplikasi mobile khusus untuk Admin (Pengurus Masjid). Akun Super Admin dikelola melalui web.")
                            return@launch
                        }
                        mainActivity.sessionManager.saveSession(
                            token = token,
                            userId = user.id,
                            name = user.name,
                            email = user.email,
                            role = user.role,
                            mosqueId = user.mosqueId
                        )
                        ApiClient.invalidate()
                        mainActivity.showMainTabs()
                    } else {
                        showError(body?.message ?: "Login gagal. Periksa data Anda.")
                    }
                } else {
                    showError(ApiErrorParser.parse(response, "Email atau kata sandi salah."))
                }
            } catch (e: Exception) {
                showError("Tidak dapat terhubung ke server (${e.localizedMessage ?: "cek koneksi/URL"}).")
            } finally {
                if (_binding != null) setLoading(false)
            }
        }
    }

    private fun showRegisterDialog() {
        val dialogBinding = DialogRegisterMosqueBinding.inflate(layoutInflater)
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Daftarkan Masjid Baru")
            .setView(dialogBinding.root)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Daftar") { _, _ ->
                val mosqueName = dialogBinding.etMosqueName.text?.toString()?.trim().orEmpty()
                val address = dialogBinding.etAddress.text?.toString()?.trim().orEmpty()
                val city = dialogBinding.etCity.text?.toString()?.trim().orEmpty()
                val adminName = dialogBinding.etAdminName.text?.toString()?.trim().orEmpty()
                val adminEmail = dialogBinding.etAdminEmail.text?.toString()?.trim().orEmpty()
                val adminPassword = dialogBinding.etAdminPassword.text?.toString().orEmpty()

                if (mosqueName.isBlank() || address.isBlank() || city.isBlank() ||
                    adminName.isBlank() || adminEmail.isBlank() || adminPassword.length < 6
                ) {
                    Toast.makeText(
                        requireContext(),
                        "Lengkapi semua data (password minimal 6 karakter).",
                        Toast.LENGTH_LONG
                    ).show()
                    return@setPositiveButton
                }

                submitRegister(
                    RegisterRequest(
                        mosqueName = mosqueName,
                        address = address,
                        city = city,
                        name = adminName,
                        email = adminEmail,
                        password = adminPassword
                    )
                )
            }
            .show()
    }

    private fun submitRegister(request: RegisterRequest) {
        setLoading(true)
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val api = ApiClient.getService(mainActivity.sessionManager)
                val response = api.register(request)
                if (response.isSuccessful && response.body()?.success == true) {
                    binding.etEmail.setText(request.email)
                    binding.etPassword.setText(request.password)
                    Toast.makeText(
                        requireContext(),
                        "Masjid berhasil didaftarkan! Silakan klik Masuk.",
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    showError(ApiErrorParser.parse(response, "Gagal mendaftarkan masjid."))
                }
            } catch (e: Exception) {
                showError("Gagal terhubung ke server: ${e.localizedMessage}")
            } finally {
                if (_binding != null) setLoading(false)
            }
        }
    }

    private fun setLoading(loading: Boolean) {
        binding.btnLogin.isEnabled = !loading
        binding.btnRegisterMosque.isEnabled = !loading
        binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        if (loading) binding.tvError.visibility = View.GONE
    }

    private fun showError(msg: String) {
        binding.tvError.text = msg
        binding.tvError.visibility = View.VISIBLE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
