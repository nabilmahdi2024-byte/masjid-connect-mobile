package com.masjidconnect.app.ui

import android.graphics.Typeface
import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import com.masjidconnect.app.R
import com.masjidconnect.app.data.local.SessionManager
import com.masjidconnect.app.data.remote.ApiClient
import com.masjidconnect.app.databinding.ActivityMainBinding
import com.masjidconnect.app.ui.agenda.AgendaFragment
import com.masjidconnect.app.ui.auth.LoginFragment
import com.masjidconnect.app.ui.beranda.BerandaFragment
import com.masjidconnect.app.ui.kelola.KelolaFragment
import com.masjidconnect.app.ui.keuangan.KeuanganFragment

/**
 * Single Activity host for Masjid Connect mobile app.
 * Uses floating rounded bottom navigation for the 4 top-level Fragments
 * and manages nested operational Fragments on the back stack.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    lateinit var sessionManager: SessionManager
        private set

    private var currentTabIndex = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager(this)
        setupFloatingBottomBar()
        setupBackStackListener()

        if (savedInstanceState == null) {
            if (sessionManager.isLoggedIn()) {
                showMainTabs()
            } else {
                showLoginScreen()
            }
        } else {
            currentTabIndex = savedInstanceState.getInt("tab_idx", 0)
            updateTabVisuals(currentTabIndex)
            syncBottomNavVisibility()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("tab_idx", currentTabIndex)
    }

    private fun setupFloatingBottomBar() {
        binding.navTabBeranda.setOnClickListener { selectTab(0) }
        binding.navTabKeuangan.setOnClickListener { selectTab(1) }
        binding.navTabAgenda.setOnClickListener { selectTab(2) }
        binding.navTabKelola.setOnClickListener { selectTab(3) }
    }

    fun selectTab(index: Int) {
        currentTabIndex = index
        updateTabVisuals(index)
        supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
        val fragment: Fragment = when (index) {
            0 -> BerandaFragment()
            1 -> KeuanganFragment()
            2 -> AgendaFragment()
            3 -> KelolaFragment()
            else -> BerandaFragment()
        }
        binding.floatingBottomBar.visibility = View.VISIBLE
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }

    private fun updateTabVisuals(selectedIndex: Int) {
        val tabs = listOf(
            Triple(binding.navIconBgBeranda, binding.navIconBeranda, binding.navLabelBeranda),
            Triple(binding.navIconBgKeuangan, binding.navIconKeuangan, binding.navLabelKeuangan),
            Triple(binding.navIconBgAgenda, binding.navIconAgenda, binding.navLabelAgenda),
            Triple(binding.navIconBgKelola, binding.navIconKelola, binding.navLabelKelola)
        )
        val amber = ContextCompat.getColor(this, R.color.amber_primary)
        val greenDark = ContextCompat.getColor(this, R.color.green_primary)
        val inactiveWhite = ContextCompat.getColor(this, R.color.white_alpha_65)

        tabs.forEachIndexed { idx, (bg: FrameLayout, icon: ImageView, label: TextView) ->
            val selected = idx == selectedIndex
            if (selected) {
                bg.setBackgroundResource(R.drawable.bg_nav_active_icon)
                icon.setColorFilter(greenDark)
                label.setTextColor(amber)
                label.setTypeface(null, Typeface.BOLD)
            } else {
                bg.background = null
                icon.setColorFilter(inactiveWhite)
                label.setTextColor(inactiveWhite)
                label.setTypeface(null, Typeface.NORMAL)
            }
        }
    }

    private fun setupBackStackListener() {
        supportFragmentManager.addOnBackStackChangedListener {
            syncBottomNavVisibility()
        }
    }

    private fun syncBottomNavVisibility() {
        val current = supportFragmentManager.findFragmentById(R.id.fragmentContainer)
        val isTopLevelTab = current is BerandaFragment ||
            current is KeuanganFragment ||
            current is AgendaFragment ||
            current is KelolaFragment
        binding.floatingBottomBar.visibility =
            if (sessionManager.isLoggedIn() && isTopLevelTab) View.VISIBLE else View.GONE
        when (current) {
            is BerandaFragment -> updateTabVisuals(0)
            is KeuanganFragment -> updateTabVisuals(1)
            is AgendaFragment -> updateTabVisuals(2)
            is KelolaFragment -> updateTabVisuals(3)
        }
    }

    fun showLoginScreen() {
        supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
        binding.floatingBottomBar.visibility = View.GONE
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, LoginFragment())
            .commit()
    }

    fun showMainTabs() {
        selectTab(0)
    }

    fun openSubFragment(fragment: Fragment) {
        binding.floatingBottomBar.visibility = View.GONE
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .addToBackStack(fragment::class.java.simpleName)
            .commit()
    }

    fun logout(message: String? = null) {
        sessionManager.clearSession()
        ApiClient.invalidate()
        if (!message.isNullOrBlank()) {
            Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        }
        showLoginScreen()
    }
}
