
package com.berra.shelflife.ui.splash

import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.berra.shelflife.R
import com.google.firebase.auth.FirebaseAuth

class SplashFragment : Fragment() {

    private lateinit var auth: FirebaseAuth

    private val handler = Handler(Looper.getMainLooper())

    private val splashDelay = 1500L

    private val navigateRunnable = Runnable {
        if (isAdded && view != null) {
            navigateToNextScreen()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(
            R.layout.fragment_splash,
            container,
            false
        )
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        auth = FirebaseAuth.getInstance()

        // ShelfLife açılış ekranını 1,5 saniye göster.
        handler.postDelayed(
            navigateRunnable,
            splashDelay
        )
    }

    private fun navigateToNextScreen() {

        val preferences = requireContext()
            .getSharedPreferences(
                "shelflife_preferences",
                Context.MODE_PRIVATE
            )

        val onboardingCompleted =
            preferences.getBoolean(
                "onboarding_completed",
                false
            )

        val destination = when {
            !onboardingCompleted ->
                R.id.action_splashFragment_to_onboardingFragment

            auth.currentUser != null ->
                R.id.action_splashFragment_to_homeFragment

            else ->
                R.id.action_splashFragment_to_loginFragment
        }

        val navController = findNavController()

        // Yalnızca SplashFragment hâlâ açıksa yönlendir.
        if (
            navController.currentDestination?.id ==
            R.id.splashFragment
        ) {
            navController.navigate(destination)
        }
    }

    override fun onDestroyView() {
        handler.removeCallbacks(navigateRunnable)
        super.onDestroyView()
    }
}
