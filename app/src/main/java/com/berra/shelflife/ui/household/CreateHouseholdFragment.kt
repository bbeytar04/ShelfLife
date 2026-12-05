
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
import com.berra.shelflife.R
import com.berra.shelflife.repository.HouseholdRepository

class CreateHouseholdFragment : Fragment() {

    private val householdRepository = HouseholdRepository()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(
            R.layout.fragment_create_household,
            container,
            false
        )
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val nameEditText =
            view.findViewById<EditText>(R.id.editTextHouseholdName)

        val createButton =
            view.findViewById<Button>(R.id.buttonCreateHousehold)

        val progressBar =
            view.findViewById<ProgressBar>(R.id.progressBarCreateHousehold)

        createButton.setOnClickListener {
            val name = nameEditText.text.toString().trim()

            if (name.length !in 2..50) {
                nameEditText.error = "Ev adı 2-50 karakter olmalıdır."
                return@setOnClickListener
            }

            createButton.isEnabled = false
            progressBar.visibility = View.VISIBLE

            householdRepository.createHousehold(
                name = name,
                onSuccess = { _, inviteCode ->
                    if (isAdded && viewLifecycleOwner.lifecycle.currentState
                            .isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)) {
                        progressBar.visibility = View.GONE
                        createButton.isEnabled = true

                        Toast.makeText(
                            requireContext(),
                            "Ev oluşturuldu! Davet kodu: $inviteCode",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                },
                onError = { message ->
                    if (isAdded && viewLifecycleOwner.lifecycle.currentState
                            .isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)) {
                        progressBar.visibility = View.GONE
                        createButton.isEnabled = true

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
