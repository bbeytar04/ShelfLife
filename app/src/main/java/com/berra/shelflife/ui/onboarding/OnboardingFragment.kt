
package com.berra.shelflife.ui.onboarding

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.berra.shelflife.R
import com.google.firebase.auth.FirebaseAuth

class OnboardingFragment : Fragment() {

    private var currentPage = 0

    private lateinit var textStep: TextView
    private lateinit var textIllustration: TextView
    private lateinit var textTitle: TextView
    private lateinit var textDescription: TextView
    private lateinit var textPageIndicator: TextView
    private lateinit var buttonNext: Button
    private lateinit var buttonSkip: TextView

    private val titles = listOf(
        "Ürünlerini Kaydet",
        "Tarihlerini Takip Et",
        "İsrafı Azalt"
    )

    private val descriptions = listOf(
        "Evindeki gıda, kozmetik ve temizlik ürünlerini kolayca kaydet ve düzenle.",
        "Son kullanma tarihlerini takip et, yaklaşan ürünlerden zamanında haberdar ol.",
        "Ürünlerini zamanında tüket, tüketim ve israf geçmişini takip et."
    )

    private val illustrations = listOf(
        "📦",
        "📅",
        "🌱"
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(
            R.layout.fragment_onboarding,
            container,
            false
        )
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        currentPage = savedInstanceState?.getInt(
            "current_page",
            0
        ) ?: 0

        textStep = view.findViewById(R.id.textOnboardingStep)
        textIllustration =
            view.findViewById(R.id.textOnboardingIllustration)
        textTitle = view.findViewById(R.id.textOnboardingTitle)
        textDescription =
            view.findViewById(R.id.textOnboardingDescription)
        textPageIndicator =
            view.findViewById(R.id.textOnboardingPageIndicator)
        buttonNext = view.findViewById(R.id.buttonOnboardingNext)
        buttonSkip = view.findViewById(R.id.buttonOnboardingSkip)

        buttonNext.setOnClickListener {
            if (currentPage < titles.lastIndex) {
                currentPage++
                updatePage()
            } else {
                completeOnboarding()
            }
        }

        buttonSkip.setOnClickListener {
            completeOnboarding()
        }

        updatePage()
    }

    private fun updatePage() {

        textStep.text = "ADIM ${currentPage + 1} / 3"
        textIllustration.text = illustrations[currentPage]
        textTitle.text = titles[currentPage]
        textDescription.text = descriptions[currentPage]

        textPageIndicator.text = when (currentPage) {
            0 -> "●  ○  ○"
            1 -> "○  ●  ○"
            else -> "○  ○  ●"
        }

        buttonNext.text =
            if (currentPage == titles.lastIndex) {
                "Başla"
            } else {
                "İleri"
            }

        buttonSkip.visibility =
            if (currentPage == titles.lastIndex) {
                View.INVISIBLE
            } else {
                View.VISIBLE
            }
    }

    private fun completeOnboarding() {

        requireContext()
            .getSharedPreferences(
                "shelflife_preferences",
                Context.MODE_PRIVATE
            )
            .edit()
            .putBoolean("onboarding_completed", true)
            .apply()

        val navController = findNavController()

        val destination =
            if (FirebaseAuth.getInstance().currentUser != null) {
                R.id.homeFragment
            } else {
                R.id.loginFragment
            }

        navController.navigate(
            destination,
            null,
            androidx.navigation.navOptions {
                popUpTo(R.id.onboardingFragment) {
                    inclusive = true
                }
                launchSingleTop = true
            }
        )
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("current_page", currentPage)
    }
}
