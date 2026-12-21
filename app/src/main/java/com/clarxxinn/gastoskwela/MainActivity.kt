package com.clarxxinn.gastoskwela

import android.content.Intent
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.Fragment
import com.clarxxinn.gastoskwela.fragments.AllowanceFragment
import com.clarxxinn.gastoskwela.fragments.ExpensesFragment
import com.clarxxinn.gastoskwela.fragments.HomeFragment
import com.clarxxinn.gastoskwela.fragments.ReportsFragment
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : AppCompatActivity() {

    private lateinit var bottomNavigation: BottomNavigationView

    private var currentTabId = R.id.nav_home
    internal var amountsHidden = false

    companion object {
        private const val KEY_SELECTED_TAB = "selected_tab"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)

        if (savedInstanceState == null && intent.action == Intent.ACTION_MAIN) {
            val preferences = getSharedPreferences("gastoskwela_preferences", MODE_PRIVATE)
            val setup = when {
                !preferences.getBoolean("onboarding_completed", false) -> OnboardingActivity::class.java
                !preferences.getBoolean("allowance_setup_completed", false) -> AllowanceSetupActivity::class.java
                else -> null
            }
            if (setup != null) {
                splash.setKeepOnScreenCondition { true }
                startActivity(Intent(this, setup))
                finish()
                return
            }
        }

        setScreen(R.layout.activity_main)
        amountsHidden = savedInstanceState?.getBoolean("hidden") ?: false

        bottomNavigation = findViewById(
            R.id.bottomNavigation
        )

        currentTabId = savedInstanceState?.getInt(KEY_SELECTED_TAB)
            ?.takeIf { bottomNavigation.menu.findItem(it) != null } ?: R.id.nav_home
        bottomNavigation.selectedItemId = currentTabId
        if (supportFragmentManager.findFragmentById(R.id.fragmentContainer) == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, createFragment(currentTabId) ?: HomeFragment())
                .commit()
        }

        bottomNavigation.setOnItemSelectedListener { item ->

            if (
                item.itemId == currentTabId &&
                supportFragmentManager.findFragmentById(
                    R.id.fragmentContainer
                ) != null
            ) {
                return@setOnItemSelectedListener true
            }

            val fragment = createFragment(item.itemId)
                ?: return@setOnItemSelectedListener false

            currentTabId = item.itemId

            supportFragmentManager.beginTransaction()
                .setReorderingAllowed(true)
                .replace(
                    R.id.fragmentContainer,
                    fragment
                )
                .commit()

            true
        }

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {

                override fun handleOnBackPressed() {
                    if (currentTabId != R.id.nav_home) {
                        selectTab(R.id.nav_home)
                    } else {
                        showExitConfirmation()
                    }
                }
            }
        )
    }

    private var expenseFilter: String? = null

    fun openExpenses(key: String) {
        expenseFilter = key
        selectTab(R.id.nav_expenses)
        expenseFilter = null
    }

    private fun createFragment(itemId: Int): Fragment? {
        return when (itemId) {
            R.id.nav_home -> HomeFragment()
            R.id.nav_expenses -> ExpensesFragment().apply {
                arguments = Bundle().apply { putString("category", expenseFilter) }
            }
            R.id.nav_allowance -> AllowanceFragment()
            R.id.nav_reports -> ReportsFragment()
            else -> null
        }
    }

    fun selectTab(itemId: Int) {
        if (bottomNavigation.menu.findItem(itemId) == null) {
            return
        }

        bottomNavigation.selectedItemId = itemId
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("hidden", amountsHidden)
        outState.putInt(
            KEY_SELECTED_TAB,
            currentTabId
        )

        super.onSaveInstanceState(outState)
    }

    private fun showExitConfirmation() {
        AlertDialog.Builder(this)
            .setTitle("Exit Gastoskwela?")
            .setMessage(
                "Are you sure you want to exit Gastoskwela?"
            )
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Exit") { _, _ ->
                finish()
            }
            .show()
    }
}
