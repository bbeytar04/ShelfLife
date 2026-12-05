package com.berra.shelflife.ui.household

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import com.berra.shelflife.R
import com.berra.shelflife.repository.HouseholdRepository

class JoinHouseholdFragment : Fragment() {

    private val householdRepository = HouseholdRepository()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(
            R.layout.fragment_join_household,
            container,
            false
        )
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val inviteCodeEditText =
            view.findViewById<EditText>(R.id.editTextInviteCode)

        val requestButton =
            view.findViewById<Button>(R.id.buttonRequestJoin)

        val progressBar =
            view.findViewById<ProgressBar>(R.id.progressBarJoinHousehold)

        requestButton.setOnClickListener {
            val inviteCode = inviteCodeEditText.text.toString()
                .trim()
                .uppercase()

            if (!inviteCode.matches(Regex("^[A-HJ-NP-Z2-9]{6}$"))) {
                inviteCodeEditText.error = "Geçerli bir davet kodu girin."
                return@setOnClickListener
            }

            requestButton.isEnabled = false
            progressBar.visibility = View.VISIBLE

            householdRepository.requestToJoinHousehold(
                inviteCode = inviteCode,
                onSuccess = {
                    if (isAdded &&
                        viewLifecycleOwner.lifecycle.currentState
                            .isAtLeast(Lifecycle.State.STARTED)
                    ) {
                        progressBar.visibility = View.GONE
                        requestButton.isEnabled = true

                        Toast.makeText(
                            requireContext(),
                            "Katılma isteğiniz gönderildi. Ev sahibinin onayı bekleniyor.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                },
                onError = { message ->
                    if (isAdded &&
                        viewLifecycleOwner.lifecycle.currentState
                            .isAtLeast(Lifecycle.State.STARTED)
                    ) {
                        progressBar.visibility = View.GONE
                        requestButton.isEnabled = true

                        Toast.makeText(
                            requireContext(),
                            message,
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            )
        }
    }
}
