package com.masjidconnect.app.ui.keuangan

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.masjidconnect.app.R
import com.masjidconnect.app.data.model.CreateCampaignRequest
import com.masjidconnect.app.data.model.CreateCategoryRequest
import com.masjidconnect.app.data.model.DonationCampaignDto
import com.masjidconnect.app.data.model.DonationDto
import com.masjidconnect.app.data.model.TransactionCategoryDto
import com.masjidconnect.app.data.model.TransactionDto
import com.masjidconnect.app.data.model.TransactionRequest
import com.masjidconnect.app.data.model.UpdateDonationRequest
import com.masjidconnect.app.data.remote.ApiClient
import com.masjidconnect.app.data.remote.ApiErrorParser
import com.masjidconnect.app.databinding.DialogCampaignFormBinding
import com.masjidconnect.app.databinding.DialogCategoryFormBinding
import com.masjidconnect.app.databinding.DialogDonationFormBinding
import com.masjidconnect.app.databinding.DialogTransactionFormBinding
import com.masjidconnect.app.databinding.FragmentKeuanganBinding
import com.masjidconnect.app.ui.MainActivity
import com.masjidconnect.app.ui.common.UiDialogs
import com.masjidconnect.app.util.Formatters
import kotlinx.coroutines.async
import kotlinx.coroutines.launch

class KeuanganFragment : Fragment() {

    private var _binding: FragmentKeuanganBinding? = null
    private val binding get() = _binding!!
    private val mainActivity get() = requireActivity() as MainActivity

    private enum class Section { KAS, DONASI }
    private enum class KasFilter { ALL, INCOME, EXPENSE }
    private enum class DonasiFilter { DONATIONS, CAMPAIGNS }

    private var currentSection = Section.KAS
    private var kasFilter = KasFilter.ALL
    private var donasiFilter = DonasiFilter.DONATIONS

    private var allTransactions: List<TransactionDto> = emptyList()
    private var allCategories: List<TransactionCategoryDto> = emptyList()
    private var allDonations: List<DonationDto> = emptyList()
    private var allCampaigns: List<DonationCampaignDto> = emptyList()

    private lateinit var transactionAdapter: TransactionAdapter
    private lateinit var donationAdapter: DonationAdapter
    private lateinit var campaignAdapter: CampaignAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentKeuanganBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        transactionAdapter = TransactionAdapter(
            onEdit = { showTransactionDialog(it) },
            onDelete = { tx ->
                UiDialogs.confirmDelete(
                    requireContext(),
                    "Hapus Transaksi",
                    "Yakin menghapus transaksi ${tx.category?.name ?: ""} senilai ${Formatters.rupiah(tx.amount)}?"
                ) { deleteTransaction(tx.id) }
            }
        )
        donationAdapter = DonationAdapter { donation, newStatus ->
            verifyDonation(donation, newStatus)
        }
        campaignAdapter = CampaignAdapter()

        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = transactionAdapter

        binding.swipeRefresh.setOnRefreshListener { loadData() }

        binding.toggleSection.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            currentSection = if (checkedId == R.id.btnTabDonasi) Section.DONASI else Section.KAS
            configureSectionUi()
        }

        binding.chipGroupFilter.setOnCheckedStateChangeListener { _, checkedIds ->
            val id = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            if (currentSection == Section.KAS) {
                kasFilter = when (id) {
                    R.id.chipFilter2 -> KasFilter.INCOME
                    R.id.chipFilter3 -> KasFilter.EXPENSE
                    else -> KasFilter.ALL
                }
            } else {
                donasiFilter = if (id == R.id.chipFilter2) DonasiFilter.CAMPAIGNS else DonasiFilter.DONATIONS
            }
            renderList()
        }

        binding.chipAddCategory.setOnClickListener {
            if (currentSection == Section.KAS) showCategoryDialog() else showCampaignDialog()
        }

        binding.fabAdd.setOnClickListener {
            if (currentSection == Section.KAS) {
                showTransactionDialog(null)
            } else {
                showDonationDialog()
            }
        }

        configureSectionUi()
        loadData()
    }

    private fun configureSectionUi() {
        if (currentSection == Section.KAS) {
            binding.chipFilter1.text = "Semua"
            binding.chipFilter2.text = "Pemasukan"
            binding.chipFilter3.text = "Pengeluaran"
            binding.chipFilter3.visibility = View.VISIBLE
            binding.chipAddCategory.text = "+ Kategori"
            binding.fabAdd.text = "Catat Kas"
            binding.chipFilter1.isChecked = true
            kasFilter = KasFilter.ALL
            binding.recyclerView.adapter = transactionAdapter
        } else {
            binding.chipFilter1.text = "Daftar Donasi"
            binding.chipFilter2.text = "Program Donasi"
            binding.chipFilter3.visibility = View.GONE
            binding.chipAddCategory.text = "+ Program"
            binding.fabAdd.text = "Catat Infaq"
            binding.chipFilter1.isChecked = true
            donasiFilter = DonasiFilter.DONATIONS
            binding.recyclerView.adapter = donationAdapter
        }
        renderSummary()
        renderList()
    }

    private fun loadData() {
        binding.swipeRefresh.isRefreshing = true
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val api = ApiClient.getService(mainActivity.sessionManager)
                val txDef = async { runCatching { api.getTransactions() }.getOrNull() }
                val catDef = async { runCatching { api.getTransactionCategories() }.getOrNull() }
                val donDef = async { runCatching { api.getDonations() }.getOrNull() }
                val campDef = async { runCatching { api.getDonationCampaigns() }.getOrNull() }

                val txRes = txDef.await()
                if (txRes?.code() == 401) {
                    mainActivity.logout("Sesi berakhir. Silakan login kembali.")
                    return@launch
                }

                if (_binding == null) return@launch
                allTransactions = txRes?.body()?.data.orEmpty()
                allCategories = catDef.await()?.body()?.data.orEmpty()
                allDonations = donDef.await()?.body()?.data.orEmpty()
                allCampaigns = campDef.await()?.body()?.data.orEmpty()

                renderSummary()
                renderList()
            } catch (e: Exception) {
                if (_binding != null) {
                    Toast.makeText(requireContext(), "Gagal memuat keuangan: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                }
            } finally {
                if (_binding != null) binding.swipeRefresh.isRefreshing = false
            }
        }
    }

    private fun renderSummary() {
        if (currentSection == Section.KAS) {
            val income = allTransactions.filter { it.type == "income" }.sumOf { it.amount }
            val expense = allTransactions.filter { it.type == "expense" }.sumOf { it.amount }
            val balance = income - expense
            binding.tvSummaryLabel1.text = "Pemasukan"
            binding.tvSummaryValue1.text = Formatters.rupiah(income)
            binding.tvSummaryValue1.setTextColor(ContextCompat.getColor(requireContext(), R.color.income_green))

            binding.tvSummaryLabel2.text = "Pengeluaran"
            binding.tvSummaryValue2.text = Formatters.rupiah(expense)
            binding.tvSummaryValue2.setTextColor(ContextCompat.getColor(requireContext(), R.color.expense_red))

            binding.tvSummaryLabel3.text = "Saldo Kas"
            binding.tvSummaryValue3.text = Formatters.rupiah(balance)
        } else {
            val verified = allDonations.filter { it.status == "verified" }.sumOf { it.amount }
            val pendingCount = allDonations.count { it.status == "pending" }
            val activeCampaigns = allCampaigns.count { it.status == "active" }

            binding.tvSummaryLabel1.text = "Terverifikasi"
            binding.tvSummaryValue1.text = Formatters.rupiah(verified)
            binding.tvSummaryValue1.setTextColor(ContextCompat.getColor(requireContext(), R.color.income_green))

            binding.tvSummaryLabel2.text = "Menunggu"
            binding.tvSummaryValue2.text = "$pendingCount donasi"
            binding.tvSummaryValue2.setTextColor(ContextCompat.getColor(requireContext(), R.color.warning_orange))

            binding.tvSummaryLabel3.text = "Program Aktif"
            binding.tvSummaryValue3.text = "$activeCampaigns"
        }
    }

    private fun renderList() {
        if (currentSection == Section.KAS) {
            val filtered = when (kasFilter) {
                KasFilter.ALL -> allTransactions
                KasFilter.INCOME -> allTransactions.filter { it.type == "income" }
                KasFilter.EXPENSE -> allTransactions.filter { it.type == "expense" }
            }
            if (binding.recyclerView.adapter !== transactionAdapter) {
                binding.recyclerView.adapter = transactionAdapter
            }
            transactionAdapter.submitList(filtered)
            binding.tvEmpty.text = "Belum ada data transaksi"
            binding.tvEmpty.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        } else {
            if (donasiFilter == DonasiFilter.DONATIONS) {
                if (binding.recyclerView.adapter !== donationAdapter) {
                    binding.recyclerView.adapter = donationAdapter
                }
                donationAdapter.submitList(allDonations)
                binding.tvEmpty.text = "Belum ada donasi tercatat"
                binding.tvEmpty.visibility = if (allDonations.isEmpty()) View.VISIBLE else View.GONE
            } else {
                if (binding.recyclerView.adapter !== campaignAdapter) {
                    binding.recyclerView.adapter = campaignAdapter
                }
                campaignAdapter.submitList(allCampaigns)
                binding.tvEmpty.text = "Belum ada program donasi"
                binding.tvEmpty.visibility = if (allCampaigns.isEmpty()) View.VISIBLE else View.GONE
            }
        }
    }

    private fun showTransactionDialog(existing: TransactionDto?) {
        val dialogBinding = DialogTransactionFormBinding.inflate(layoutInflater)
        UiDialogs.attachDatePicker(requireContext(), dialogBinding.etDate)

        var selectedType = existing?.type ?: "expense"
        if (selectedType == "expense") {
            dialogBinding.rbExpense.isChecked = true
        } else {
            dialogBinding.rbIncome.isChecked = true
        }

        if (existing != null) {
            dialogBinding.etAmount.setText(existing.amount.toLong().toString())
            dialogBinding.etDate.setText(Formatters.isoDateOnly(existing.transactionDate))
            dialogBinding.etDescription.setText(existing.description.orEmpty())
        } else {
            dialogBinding.etDate.setText(Formatters.todayIso())
        }

        var categoriesList: List<TransactionCategoryDto> = emptyList()
        var filteredCategories: List<TransactionCategoryDto> = emptyList()

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(if (existing == null) "Catat Transaksi" else "Edit Transaksi")
            .setView(dialogBinding.root)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Simpan", null)
            .create()

        fun updateCategoryUi() {
            filteredCategories = categoriesList.filter { it.type == selectedType }
            val hasCategories = filteredCategories.isNotEmpty()

            dialogBinding.progressCategory.visibility = View.GONE
            if (hasCategories) {
                dialogBinding.layoutCategorySpinner.visibility = View.VISIBLE
                dialogBinding.layoutCategoryError.visibility = View.GONE
                dialogBinding.layoutCategoryEmpty.visibility = View.GONE
                val labels = filteredCategories.map { it.name }
                dialogBinding.spCategory.adapter = ArrayAdapter(
                    requireContext(),
                    android.R.layout.simple_spinner_dropdown_item,
                    labels
                )
                if (existing != null && existing.type == selectedType) {
                    val idx = filteredCategories.indexOfFirst { it.id == existing.categoryId }
                    if (idx >= 0) dialogBinding.spCategory.setSelection(idx)
                }
                dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE)?.isEnabled = true
            } else {
                dialogBinding.layoutCategorySpinner.visibility = View.GONE
                dialogBinding.layoutCategoryError.visibility = View.GONE
                dialogBinding.layoutCategoryEmpty.visibility = View.VISIBLE
                dialogBinding.tvCategoryEmpty.text = if (selectedType == "expense")
                    "Belum ada kategori pengeluaran." else "Belum ada kategori pemasukan."
                dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE)?.isEnabled = false
            }
        }

        fun loadCategoriesForDialog() {
            dialogBinding.progressCategory.visibility = View.VISIBLE
            dialogBinding.layoutCategorySpinner.visibility = View.GONE
            dialogBinding.layoutCategoryError.visibility = View.GONE
            dialogBinding.layoutCategoryEmpty.visibility = View.GONE
            dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE)?.isEnabled = false

            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    val api = ApiClient.getService(mainActivity.sessionManager)
                    val res = api.getTransactionCategories()
                    if (_binding == null) return@launch
                    if (res.isSuccessful && res.body()?.success == true) {
                        categoriesList = res.body()?.data.orEmpty()
                        allCategories = categoriesList
                        updateCategoryUi()
                    } else {
                        val errMsg = ApiErrorParser.parse(res, "Gagal memuat kategori.")
                        dialogBinding.progressCategory.visibility = View.GONE
                        dialogBinding.layoutCategoryError.visibility = View.VISIBLE
                        dialogBinding.tvCategoryError.text = errMsg
                        dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE)?.isEnabled = false
                    }
                } catch (e: Exception) {
                    if (_binding == null) return@launch
                    dialogBinding.progressCategory.visibility = View.GONE
                    dialogBinding.layoutCategoryError.visibility = View.VISIBLE
                    dialogBinding.tvCategoryError.text = "Gagal memuat kategori: ${e.localizedMessage}"
                    dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE)?.isEnabled = false
                }
            }
        }

        dialogBinding.btnRetryCategory.setOnClickListener {
            loadCategoriesForDialog()
        }

        dialogBinding.btnAddCategoryInDialog.setOnClickListener {
            dialog.dismiss()
            showCategoryDialogWithCallback {
                showTransactionDialog(existing)
            }
        }

        dialogBinding.rgType.setOnCheckedChangeListener { _, checkedId ->
            selectedType = if (checkedId == R.id.rbExpense) "expense" else "income"
            updateCategoryUi()
        }

        if (allCategories.isNotEmpty()) {
            categoriesList = allCategories
            updateCategoryUi()
        } else {
            loadCategoriesForDialog()
        }

        dialog.setOnShowListener {
            val positiveButton = dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE)
            positiveButton.setOnClickListener {
                if (filteredCategories.isEmpty()) {
                    Toast.makeText(requireContext(), "Pilih atau buat kategori yang valid terlebih dahulu.", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                val selectedPos = dialogBinding.spCategory.selectedItemPosition
                if (selectedPos < 0 || selectedPos >= filteredCategories.size) {
                    Toast.makeText(requireContext(), "Kategori tidak valid.", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                val cat = filteredCategories[selectedPos]
                val amount = dialogBinding.etAmount.text?.toString()?.toDoubleOrNull() ?: 0.0
                val date = dialogBinding.etDate.text?.toString()?.trim().orEmpty()
                val desc = dialogBinding.etDescription.text?.toString()?.trim()

                if (amount < 1 || date.isBlank()) {
                    Toast.makeText(requireContext(), "Nominal dan tanggal wajib diisi dengan benar.", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                positiveButton.isEnabled = false
                positiveButton.text = "Menyimpan..."

                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        val api = ApiClient.getService(mainActivity.sessionManager)
                        val request = TransactionRequest(
                            categoryId = cat.id,
                            type = selectedType,
                            amount = amount,
                            description = desc,
                            transactionDate = date
                        )
                        val res = if (existing == null) {
                            api.createTransaction(request)
                        } else {
                            api.updateTransaction(existing.id, request)
                        }
                        if (_binding == null) return@launch
                        if (res.isSuccessful && res.body()?.success == true) {
                            Toast.makeText(requireContext(), res.body()?.message ?: "Transaksi berhasil disimpan.", Toast.LENGTH_SHORT).show()
                            loadData()
                            dialog.dismiss()
                        } else {
                            val errorMsg = ApiErrorParser.parse(res, "Gagal menyimpan transaksi.")
                            Toast.makeText(requireContext(), errorMsg, Toast.LENGTH_LONG).show()
                            positiveButton.isEnabled = true
                            positiveButton.text = "Simpan"
                        }
                    } catch (e: Exception) {
                        if (_binding == null) return@launch
                        Toast.makeText(requireContext(), "Gagal: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                        positiveButton.isEnabled = true
                        positiveButton.text = "Simpan"
                    }
                }
            }
        }

        dialog.show()
    }

    private fun deleteTransaction(id: Int) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = ApiClient.getService(mainActivity.sessionManager).deleteTransaction(id)
                if (res.isSuccessful) {
                    Toast.makeText(requireContext(), "Transaksi dihapus.", Toast.LENGTH_SHORT).show()
                    loadData()
                } else {
                    Toast.makeText(requireContext(), ApiErrorParser.parse(res), Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Gagal: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showCategoryDialog() {
        showCategoryDialogWithCallback {}
    }

    private fun showCategoryDialogWithCallback(onCreated: () -> Unit) {
        val dialogBinding = DialogCategoryFormBinding.inflate(layoutInflater)
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Tambah Kategori Transaksi")
            .setView(dialogBinding.root)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Simpan") { _, _ ->
                val name = dialogBinding.etName.text?.toString()?.trim().orEmpty()
                val type = if (dialogBinding.rbExpense.isChecked) "expense" else "income"
                if (name.isBlank()) {
                    Toast.makeText(requireContext(), "Nama kategori wajib diisi.", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        val res = ApiClient.getService(mainActivity.sessionManager)
                            .createTransactionCategory(CreateCategoryRequest(name = name, type = type))
                        if (res.isSuccessful) {
                            Toast.makeText(requireContext(), "Kategori ditambahkan.", Toast.LENGTH_SHORT).show()
                            loadData()
                            onCreated()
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

    private fun showCampaignDialog() {
        val dialogBinding = DialogCampaignFormBinding.inflate(layoutInflater)
        dialogBinding.etStartDate.setText(Formatters.todayIso())
        dialogBinding.etEndDate.setText(Formatters.todayIso())
        UiDialogs.attachDatePicker(requireContext(), dialogBinding.etStartDate)
        UiDialogs.attachDatePicker(requireContext(), dialogBinding.etEndDate)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Buat Program Donasi")
            .setView(dialogBinding.root)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Simpan") { _, _ ->
                val title = dialogBinding.etTitle.text?.toString()?.trim().orEmpty()
                val target = dialogBinding.etTarget.text?.toString()?.toDoubleOrNull() ?: 0.0
                val start = dialogBinding.etStartDate.text?.toString()?.trim().orEmpty()
                val end = dialogBinding.etEndDate.text?.toString()?.trim().orEmpty()
                val desc = dialogBinding.etDescription.text?.toString()?.trim()
                if (title.isBlank() || target <= 0) {
                    Toast.makeText(requireContext(), "Judul dan target dana wajib diisi.", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        val res = ApiClient.getService(mainActivity.sessionManager)
                            .createDonationCampaign(
                                CreateCampaignRequest(
                                    title = title,
                                    description = desc,
                                    targetAmount = target,
                                    startDate = start,
                                    endDate = end
                                )
                            )
                        if (res.isSuccessful) {
                            Toast.makeText(requireContext(), "Program donasi dibuat.", Toast.LENGTH_SHORT).show()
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

    private fun showDonationDialog() {
        val activeCampaigns = allCampaigns.filter { it.status == "active" }
        if (activeCampaigns.isEmpty()) {
            Toast.makeText(requireContext(), "Buat program donasi aktif terlebih dahulu (+ Program).", Toast.LENGTH_LONG).show()
            return
        }
        val dialogBinding = DialogDonationFormBinding.inflate(layoutInflater)
        dialogBinding.spCampaign.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            activeCampaigns.map { it.title }
        )
        val methods = listOf("cash", "qris", "transfer")
        dialogBinding.spMethod.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            listOf("Tunai (Cash)", "QRIS", "Transfer Bank")
        )

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Catat Donasi / Infaq")
            .setView(dialogBinding.root)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Simpan") { _, _ ->
                val campaign = activeCampaigns[dialogBinding.spCampaign.selectedItemPosition]
                val donorName = dialogBinding.etDonorName.text?.toString()?.trim().orEmpty()
                val isAnon = dialogBinding.cbAnonymous.isChecked
                val amount = dialogBinding.etAmount.text?.toString()?.toDoubleOrNull() ?: 0.0
                val method = methods[dialogBinding.spMethod.selectedItemPosition]

                if (amount < 1) {
                    Toast.makeText(requireContext(), "Nominal donasi harus lebih dari 0.", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val fields = hashMapOf(
                    "campaign_id" to Formatters.textPart(campaign.id.toString()),
                    "amount" to Formatters.textPart(amount.toLong().toString()),
                    "donor_name" to Formatters.textPart(if (donorName.isBlank()) "Hamba Allah" else donorName),
                    "is_anonymous" to Formatters.textPart(if (isAnon) "1" else "0"),
                    "payment_method" to Formatters.textPart(method),
                    "status" to Formatters.textPart("verified")
                )

                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        val res = ApiClient.getService(mainActivity.sessionManager).createDonation(fields, null)
                        if (res.isSuccessful) {
                            Toast.makeText(requireContext(), "Donasi dicatat.", Toast.LENGTH_SHORT).show()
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

    private fun verifyDonation(donation: DonationDto, status: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val res = ApiClient.getService(mainActivity.sessionManager).updateDonation(
                    donation.id,
                    UpdateDonationRequest(
                        campaignId = donation.campaignId,
                        amount = donation.amount,
                        donorName = donation.donorName?.takeIf { it.isNotBlank() } ?: "Hamba Allah",
                        isAnonymous = donation.isAnonymous,
                        status = status
                    )
                )
                if (res.isSuccessful) {
                    Toast.makeText(requireContext(), "Status donasi diperbarui.", Toast.LENGTH_SHORT).show()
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
