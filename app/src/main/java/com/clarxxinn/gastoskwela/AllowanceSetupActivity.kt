package com.clarxxinn.gastoskwela

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityOptionsCompat
import androidx.core.content.edit
import androidx.lifecycle.lifecycleScope
import com.clarxxinn.gastoskwela.data.Allowance
import com.clarxxinn.gastoskwela.data.GastoskwelaDatabase
import com.clarxxinn.gastoskwela.utils.MoneyUtils
import com.clarxxinn.gastoskwela.views.badgeTone
import com.google.android.material.button.MaterialButton
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class AllowanceSetupActivity : AppCompatActivity() {

    private var selectedFrequency = "Weekly"
    private var selectedDate = LocalDate.now()
    private var currentStep = 1
    private var isSaving = false
    private var isAnimating = false

    private lateinit var frequencySection: LinearLayout
    private lateinit var detailsSection: LinearLayout
    private lateinit var nextButton: MaterialButton
    private lateinit var setupScroll: ScrollView

    private lateinit var amountInput: EditText
    private lateinit var sourceInput: EditText

    private lateinit var cards: Map<String, LinearLayout>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setScreen(R.layout.activity_allowance_setup)

        selectedFrequency = savedInstanceState
            ?.getString("selectedFrequency") ?: "Weekly"

        currentStep = savedInstanceState
            ?.getInt("currentStep") ?: 1

        frequencySection = findViewById(R.id.setupFrequencySection)
        detailsSection = findViewById(R.id.setupDetailsSection)
        nextButton = findViewById(R.id.btnSetupNext)
        setupScroll = findViewById(R.id.setupScroll)

        amountInput = findViewById(R.id.etSetupAmount)
        sourceInput = findViewById(R.id.etSetupSource)

        cards = mapOf(
            "Daily" to findViewById(R.id.cardDaily),
            "Weekly" to findViewById(R.id.cardWeekly),
            "Monthly" to findViewById(R.id.cardMonthly),
            "Custom" to findViewById(R.id.cardCustom)
        )

        selectedDate = savedInstanceState?.getString("date")?.let(LocalDate::parse) ?: LocalDate.now()
        findViewById<TextView>(R.id.btnSetupDate).bindDate(selectedDate) { selectedDate = it }
        findViewById<View>(R.id.skipSetup).setOnClickListener {
            if (!isSaving && !isAnimating) openDashboard("Skipped")
        }
        val tones = intArrayOf(R.color.orange, R.color.purple_light, R.color.teal, R.color.blue)
        cards.entries.forEachIndexed { index, (frequency, card) ->
            (card.getChildAt(0) as ImageView).badgeTone(getColor(tones[index]))
            card.setOnClickListener {
                if (!isSaving && !isAnimating && currentStep == 1) {
                    selectedFrequency = frequency
                    updateSelection()

                    card.animate()
                        .scaleX(0.98f)
                        .scaleY(0.98f)
                        .setDuration(90)
                        .withEndAction {
                            card.animate()
                                .scaleX(1f)
                                .scaleY(1f)
                                .setDuration(120)
                                .start()
                        }
                        .start()
                }
            }
        }

        findViewById<ImageButton>(R.id.btnSetupBack)
            .setOnClickListener { handleBack() }

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    handleBack()
                }
            }
        )

        nextButton.setOnClickListener {
            if (isSaving || isAnimating) return@setOnClickListener

            if (currentStep == 1) {
                if (selectedFrequency == "Custom") {
                    animateToStep(2)
                } else {
                    savePresetAllowance()
                }
            } else {
                saveCustomAllowance()
            }
        }

        showStep()

        // A committed setup can outlive the activity or its preferences.
        lifecycleScope.launch {
            val frequency = GastoskwelaDatabase.getDatabase(this@AllowanceSetupActivity)
                .allowanceDao().setupFrequency()
            if (frequency != null && !isSaving && !isFinishing) openDashboard(frequency)
        }
    }

    private fun updateSelection() {
        cards.forEach { (frequency, card) ->
            val selected = frequency == selectedFrequency

            card.isSelected = selected
            (card.getChildAt(2) as ImageView).setImageResource(
                if (selected) R.drawable.ic_circle_check else R.drawable.ic_circle
            )
        }
        nextButton.setText(when {
            currentStep == 2 -> R.string.save_continue
            selectedFrequency == "Custom" -> R.string.enter_amount
            else -> R.string.save_allowance
        })
    }

    private fun showStep() {
        frequencySection.visibility = if (currentStep == 1) View.VISIBLE else View.GONE
        detailsSection.visibility = if (currentStep == 2) View.VISIBLE else View.GONE
        findViewById<View>(R.id.skipSetup).visibility = frequencySection.visibility
        nextButton.setIconResource(if (currentStep == 2) R.drawable.ic_check else 0)
        updateSelection()
        setupScroll.scrollTo(0, 0)
    }

    private fun animateToStep(targetStep: Int) {
        if (isAnimating || isSaving) return

        isAnimating = true
        nextButton.isEnabled = false

        val currentSection =
            if (currentStep == 1) frequencySection else detailsSection

        val direction = if (targetStep == 2) -1f else 1f

        currentSection.animate()
            .alpha(0f)
            .translationX(35f * direction)
            .setDuration(180)
            .withEndAction {
                currentSection.alpha = 1f
                currentSection.translationX = 0f

                currentStep = targetStep
                showStep()

                val newSection =
                    if (currentStep == 1) frequencySection
                    else detailsSection

                newSection.alpha = 0f
                newSection.translationX = -35f * direction

                newSection.animate()
                    .alpha(1f)
                    .translationX(0f)
                    .setDuration(250)
                    .withEndAction {
                        isAnimating = false
                        nextButton.isEnabled = true
                    }
                    .start()
            }
            .start()
    }

    private fun handleBack() {
        if (isSaving || isAnimating) return

        if (currentStep == 2) {
            animateToStep(1)
        } else {
            startActivity(Intent(this, OnboardingActivity::class.java), fadeOptions())
            finish()
        }
    }

    private fun savePresetAllowance() {
        val amountCentavos = when (selectedFrequency) {
            "Daily" -> 20_000L
            "Weekly" -> 100_000L
            "Monthly" -> 400_000L
            else -> return
        }

        saveAllowance(
            amountCentavos = amountCentavos,
            source = "Allowance"
        )
    }

    private fun saveCustomAllowance() {
        amountInput.error = null
        sourceInput.error = null

        val amount = MoneyUtils.parseCentavos(
            amountInput.text?.toString().orEmpty()
        )

        val source = sourceInput.text
            ?.toString()
            ?.trim()
            .orEmpty()

        if (amount == null || amount <= 0L) {
            amountInput.error = "Enter a valid positive amount"
        }

        if (source.isBlank()) {
            sourceInput.error = "Allowance source is required"
        }

        if (amount == null || amount <= 0L || source.isBlank()) {
            return
        }

        saveAllowance(amount, source)
    }

    private fun saveAllowance(
        amountCentavos: Long,
        source: String
    ) {
        if (isSaving) return

        isSaving = true
        nextButton.isEnabled = false

        lifecycleScope.launch {
            try {
                val database = GastoskwelaDatabase.getDatabase(
                    this@AllowanceSetupActivity
                )

                val frequency = database.allowanceDao().completeSetup(
                    Allowance(
                        amountCentavos = amountCentavos,
                        source = source,
                        date = (if (currentStep == 2) selectedDate else LocalDate.now()).toString(),
                        notes = "Initial $selectedFrequency allowance"
                    ),
                    selectedFrequency
                )
                openDashboard(frequency)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                isSaving = false
                nextButton.isEnabled = true

                Toast.makeText(
                    this@AllowanceSetupActivity,
                    "Unable to save allowance. Please try again.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun fadeOptions() = ActivityOptionsCompat.makeCustomAnimation(
        this, android.R.anim.fade_in, android.R.anim.fade_out
    ).toBundle()

    private fun openDashboard(frequency: String) {
        // Preserve the legacy launcher shortcut while Room handles retries.
        getSharedPreferences("gastoskwela_preferences", MODE_PRIVATE).edit {
            putBoolean("allowance_setup_completed", true)
            putString("allowance_frequency", frequency)
        }
        startActivity(Intent(this, MainActivity::class.java), fadeOptions())
        finish()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("date", selectedDate.toString())
        outState.putString("selectedFrequency", selectedFrequency)
        outState.putInt("currentStep", currentStep)
        super.onSaveInstanceState(outState)
    }
}
