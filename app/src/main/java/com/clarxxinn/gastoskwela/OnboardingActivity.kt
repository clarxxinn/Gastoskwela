package com.clarxxinn.gastoskwela

import android.content.Intent
import android.graphics.drawable.InsetDrawable
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.content.edit
import com.clarxxinn.gastoskwela.views.PosterView
import com.clarxxinn.gastoskwela.views.dp

class OnboardingActivity : AppCompatActivity() {

    private lateinit var illustration: PosterView
    private lateinit var titleText: TextView
    private lateinit var descriptionText: TextView
    private lateinit var nextButton: Button
    private lateinit var skipButton: TextView
    private lateinit var indicators: List<View>

    private var currentPage = 0

    private val titles = listOf(
        R.string.onboarding_expenses_title,
        R.string.onboarding_reports_title,
        R.string.onboarding_goals_title
    )

    private val descriptions = listOf(
        R.string.onboarding_expenses_body,
        R.string.onboarding_reports_body,
        R.string.onboarding_goals_body
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setScreen(R.layout.activity_onboarding)

        illustration = findViewById(R.id.imgOnboarding)
        titleText = findViewById(R.id.tvOnboardingTitle)
        descriptionText = findViewById(R.id.tvOnboardingDescription)
        nextButton = findViewById(R.id.btnOnboardingNext)
        skipButton = findViewById(R.id.btnOnboardingSkip)

        indicators = listOf(
            findViewById(R.id.indicator1),
            findViewById(R.id.indicator2),
            findViewById(R.id.indicator3)
        )

        currentPage = (
                savedInstanceState?.getInt("currentPage") ?: 0
                ).coerceIn(0, 2)

        showPage()

        nextButton.setOnClickListener {
            if (currentPage < 2) {
                currentPage++
                showPage()
            } else {
                finishOnboarding()
            }
        }

        skipButton.setOnClickListener {
            finishOnboarding()
        }
    }

    private fun showPage() {
        titleText.setText(titles[currentPage])
        descriptionText.setText(descriptions[currentPage])

        illustration.page = currentPage
        indicators.forEachIndexed { index, indicator ->
            val active = index == currentPage
            val drawable = if (active) R.drawable.bg_onboarding_indicator_active
                else R.drawable.bg_onboarding_indicator_inactive
            val side = indicator.dp(if (active) 3 else 10)
            val vertical = indicator.dp(18)
            indicator.background = InsetDrawable(AppCompatResources.getDrawable(this, drawable), side, vertical, side, vertical)
            indicator.isSelected = active
            indicator.setOnClickListener {
                currentPage = index
                showPage()
            }
        }
        nextButton.setText(if (currentPage == 2) R.string.get_started else R.string.next)
    }

    private fun finishOnboarding() {
        getSharedPreferences(
            "gastoskwela_preferences",
            MODE_PRIVATE
        ).edit {
            putBoolean("onboarding_completed", true)
        }

        startActivity(
            Intent(
                this,
                AllowanceSetupActivity::class.java
            )
        )

        finish()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("currentPage", currentPage)
        super.onSaveInstanceState(outState)
    }
}
