
package com.berra.shelflife.ui.profile

import android.app.AlertDialog
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.RadioGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.berra.shelflife.R
import com.berra.shelflife.repository.HouseholdRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class ProfileFragment : Fragment() {

    private val householdRepository = HouseholdRepository()
    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(
            R.layout.fragment_profile,
            container,
            false
        )
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        val createHouseholdButton =
            view.findViewById<Button>(
                R.id.buttonGoToCreateHousehold
            )

        createHouseholdButton.setOnClickListener {
            findNavController().navigate(
                R.id.action_profileFragment_to_createHouseholdFragment
            )
        }

        val joinHouseholdButton =
            view.findViewById<Button>(
                R.id.buttonGoToJoinHousehold
            )

        joinHouseholdButton.setOnClickListener {
            findNavController().navigate(
                R.id.action_profileFragment_to_joinHouseholdFragment
            )
        }

        val pendingRequestsButton =
            view.findViewById<Button>(
                R.id.buttonPendingJoinRequests
            )

        pendingRequestsButton.setOnClickListener {
            findNavController().navigate(
                R.id.action_profileFragment_to_pendingJoinRequestsFragment
            )
        }

        val currentEmail = auth.currentUser?.email

        Toast.makeText(
            requireContext(),
            "Giriş yapılan hesap: $currentEmail",
            Toast.LENGTH_LONG
        ).show()

        val logoutButton =
            view.findViewById<Button>(R.id.buttonLogout)

        logoutButton.setOnClickListener {
            auth.signOut()

            findNavController().navigate(
                R.id.action_profileFragment_to_loginFragment
            )
        }

        // ORTAK EVDEN AYRILMA

        val leaveHouseholdButton =
            view.findViewById<Button>(
                R.id.buttonLeaveHousehold
            )

        leaveHouseholdButton.visibility = View.GONE

        val uid = auth.currentUser?.uid ?: return

        householdRepository.getMemberHouseholdId(
            onSuccess = { householdId ->

                if (!isAdded || viewLifecycleOwner.lifecycle.currentState
                    == androidx.lifecycle.Lifecycle.State.DESTROYED
                ) {
                    return@getMemberHouseholdId
                }

                if (householdId == null) {
                    leaveHouseholdButton.visibility = View.GONE
                } else {
                    firestore.collection("households")
                        .document(householdId)
                        .get()
                        .addOnSuccessListener { household ->

                            if (!isAdded) {
                                return@addOnSuccessListener
                            }

                            val ownerId =
                                household.getString("ownerId")

                            val memberIds =
                                household.get("memberIds") as? List<*>

                            leaveHouseholdButton.visibility =
                                if (
                                    ownerId != uid &&
                                    memberIds?.contains(uid) == true
                                ) {
                                    View.VISIBLE
                                } else {
                                    View.GONE
                                }
                        }
                        .addOnFailureListener {
                            if (isAdded) {
                                leaveHouseholdButton.visibility = View.GONE
                            }
                        }
                }
            },
            onError = {
                if (isAdded) {
                    leaveHouseholdButton.visibility = View.GONE
                }
            }
        )

        leaveHouseholdButton.setOnClickListener {

            AlertDialog.Builder(requireContext())
                .setTitle("Ortak Evden Ayrıl")
                .setMessage(
                    "Ortak evden ayrılmak istediğinize emin misiniz? " +
                            "Ayrıldıktan sonra ortak evin ürünlerine " +
                            "erişemeyeceksiniz."
                )
                .setNegativeButton("İptal", null)
                .setPositiveButton("Ayrıl") { _, _ ->

                    leaveHouseholdButton.isEnabled = false

                    householdRepository.leaveHousehold(
                        onSuccess = {
                            if (isAdded) {
                                leaveHouseholdButton.visibility = View.GONE

                                Toast.makeText(
                                    requireContext(),
                                    "Ortak evden başarıyla ayrıldınız.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        },
                        onError = { error ->
                            if (isAdded) {
                                leaveHouseholdButton.isEnabled = true

                                Toast.makeText(
                                    requireContext(),
                                    error,
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    )
                }
                .show()
        }

        // BİLDİRİM AYARLARI

        val preferences = requireContext().getSharedPreferences(
            "ShelfLifePreferences_$uid",
            Context.MODE_PRIVATE
        )

        val radioGroup =
            view.findViewById<RadioGroup>(
                R.id.radioGroupNotificationDays
            )

        val savedDays =
            preferences.getInt("notificationDays", 3)

        val selectedRadioId = when (savedDays) {
            1 -> R.id.radio1Day
            7 -> R.id.radio7Days
            else -> R.id.radio3Days
        }

        radioGroup.check(selectedRadioId)

        radioGroup.setOnCheckedChangeListener { _, checkedId ->

            val days = when (checkedId) {
                R.id.radio1Day -> 1
                R.id.radio7Days -> 7
                else -> 3
            }

            preferences.edit()
                .putInt("notificationDays", days)
                .apply()
        }
    }
}
