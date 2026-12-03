package com.masjidconnect.app.ui.common

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.widget.EditText
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.masjidconnect.app.data.local.SessionManager
import com.masjidconnect.app.data.remote.ApiClient
import java.util.Calendar
import java.util.Locale

object UiDialogs {

    fun attachDatePicker(context: Context, target: EditText) {
        target.setOnClickListener {
            val cal = Calendar.getInstance()
            val current = target.text?.toString()?.trim().orEmpty()
            val parts = current.split("-")
            if (parts.size == 3) {
                parts[0].toIntOrNull()?.let { cal.set(Calendar.YEAR, it) }
                parts[1].toIntOrNull()?.let { cal.set(Calendar.MONTH, it - 1) }
                parts[2].toIntOrNull()?.let { cal.set(Calendar.DAY_OF_MONTH, it) }
            }
            DatePickerDialog(
                context,
                { _, year, month, day ->
                    val formatted = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day)
                    target.setText(formatted)
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
            ).show()
        }
    }

    fun attachTimePicker(context: Context, target: EditText) {
        target.setOnClickListener {
            val cal = Calendar.getInstance()
            val current = target.text?.toString()?.trim().orEmpty()
            val parts = current.split(":")
            val hour = parts.getOrNull(0)?.toIntOrNull() ?: cal.get(Calendar.HOUR_OF_DAY)
            val minute = parts.getOrNull(1)?.toIntOrNull() ?: cal.get(Calendar.MINUTE)
            TimePickerDialog(
                context,
                { _, h, m ->
                    target.setText(String.format(Locale.US, "%02d:%02d", h, m))
                },
                hour,
                minute,
                true
            ).show()
        }
    }

    fun confirmDelete(
        context: Context,
        title: String,
        message: String,
        onConfirm: () -> Unit
    ) {
        MaterialAlertDialogBuilder(context)
            .setTitle(title)
            .setMessage(message)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Hapus") { _, _ -> onConfirm() }
            .show()
    }

    fun showServerUrlDialog(
        context: Context,
        sessionManager: SessionManager,
        onSaved: (String) -> Unit
    ) {
        val layout = TextInputLayout(context).apply {
            hint = "URL Backend Laravel (mis. http://10.0.2.2:8000/)"
            setPadding(48, 24, 48, 8)
        }
        val input = TextInputEditText(context).apply {
            setText(sessionManager.getBaseUrl())
        }
        layout.addView(input)

        MaterialAlertDialogBuilder(context)
            .setTitle("Alamat Server API")
            .setMessage("Gunakan http://10.0.2.2:8000/ untuk Emulator, atau IP LAN komputer Anda (mis. http://192.168.1.10:8000/) untuk HP fisik.")
            .setView(layout)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Simpan") { _, _ ->
                val raw = input.text?.toString().orEmpty()
                if (raw.isNotBlank()) {
                    sessionManager.setBaseUrl(raw)
                    ApiClient.invalidate()
                    onSaved(sessionManager.getBaseUrl())
                }
            }
            .show()
    }
}
