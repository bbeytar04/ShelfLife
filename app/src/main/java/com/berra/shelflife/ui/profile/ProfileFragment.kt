
package com.berra.shelflife.ui.profile

import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.navigation.fragment.findNavController
import com.berra.shelflife.R
import com.berra.shelflife.repository.HouseholdRepository
import com.google.android.material.card.MaterialCardView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class ProfileFragment : Fragment() {

    private val householdRepository = HouseholdRepository()
    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    private var householdLoadVersion = 0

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

        val joinHouseholdButton =
            view.findViewById<Button>(
                R.id.buttonGoToJoinHousehold
            )

        val pendingRequestsButton =
            view.findViewById<Button>(
                R.id.buttonPendingJoinRequests
            )

        val leaveHouseholdButton =
            view.findViewById<Button>(
                R.id.buttonLeaveHousehold
            )

        val logoutButton =
            view.findViewById<Button>(R.id.buttonLogout)

        val householdCard =
            view.findViewById<MaterialCardView>(
                R.id.cardHouseholdInfo
            )

        val householdNameText =
            view.findViewById<TextView>(
                R.id.textHouseholdName
            )

        val householdRoleText =
            view.findViewById<TextView>(
                R.id.textHouseholdRole
            )

        val householdMemberCountText =
            view.findViewById<TextView>(
                R.id.textHouseholdMemberCount
            )

        val inviteCodeLayout =
            view.findViewById<LinearLayout>(
                R.id.layoutHouseholdInviteCode
            )

        val inviteCodeText =
            view.findViewById<TextView>(
                R.id.textHouseholdInviteCode
            )

        val copyInviteCodeButton =
            view.findViewById<Button>(
                R.id.buttonCopyHouseholdInviteCode
            )

        createHouseholdButton.setOnClickListener {
            findNavController().navigate(
                R.id.action_profileFragment_to_createHouseholdFragment
            )
        }

        joinHouseholdButton.setOnClickListener {
            findNavController().navigate(
                R.id.action_profileFragment_to_joinHouseholdFragment
            )
        }

        pendingRequestsButton.setOnClickListener {
            findNavController().navigate(
                R.id.action_profileFragment_to_pendingJoinRequestsFragment
            )
        }

        logoutButton.setOnClickListener {
            householdLoadVersion++
            auth.signOut()

            findNavController().navigate(
                R.id.action_profileFragment_to_loginFragment
            )
        }

        val uid = auth.currentUser?.uid ?: return

        val preferences = requireContext().getSharedPreferences(
            "ShelfLifePreferences_$uid",
            Context.MODE_PRIVATE
        )

        val radioGroup =
            view.findViewById<RadioGroup>(
                R.id.radioGroupNotificationDays
            )

        val savedDays = preferences.getInt(
            "notificationDays",
            3
        )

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

        fun resetHouseholdUI() {
            householdCard.visibility = View.GONE
            inviteCodeLayout.visibility = View.GONE
            inviteCodeText.text = ""

            createHouseholdButton.visibility = View.GONE
            joinHouseholdButton.visibility = View.GONE
            pendingRequestsButton.visibility = View.GONE
            leaveHouseholdButton.visibility = View.GONE
            leaveHouseholdButton.isEnabled = true
        }

        fun showNoHouseholdUI() {
            resetHouseholdUI()
            createHouseholdButton.visibility = View.VISIBLE
            joinHouseholdButton.visibility = View.VISIBLE
        }

        fun showHousehold(
            householdId: String,
            requestVersion: Int
        ) {
            firestore.collection("households")
                .document(householdId)
                .get()
                .addOnSuccessListener { household ->

                    if (
                        !isAdded ||
                        viewLifecycleOwner.lifecycle.currentState ==
                        Lifecycle.State.DESTROYED ||
                        requestVersion != householdLoadVersion ||
                        auth.currentUser?.uid != uid
                    ) {
                        return@addOnSuccessListener
                    }

                    if (!household.exists()) {
                        showNoHouseholdUI()
                        return@addOnSuccessListener
                    }

                    val ownerId =
                        household.getString("ownerId")

                    val memberIds =
                        household.get("memberIds") as? List<*>
                            ?: emptyList<Any>()

                    if (!memberIds.contains(uid) && ownerId != uid) {
                        showNoHouseholdUI()
                        return@addOnSuccessListener
                    }

                    val isOwner = ownerId == uid

                    val householdName =
                        household.getString("name")
                            ?.takeIf { it.isNotBlank() }
                            ?: "Ortak Ev"

                    val inviteCode =
                        household.getString("inviteCode")
                            ?.takeIf { it.isNotBlank() }

                    resetHouseholdUI()

                    householdCard.visibility = View.VISIBLE

                    householdNameText.text = householdName

                    householdRoleText.text =
                        if (isOwner) {
                            "Rolünüz: Ev Sahibi"
                        } else {
                            "Rolünüz: Üye"
                        }

                    householdMemberCountText.text =
                        "Üye sayısı: ${memberIds.size}"

                    if (isOwner) {
                        pendingRequestsButton.visibility = View.VISIBLE

                        if (inviteCode != null) {
                            inviteCodeLayout.visibility = View.VISIBLE
                            inviteCodeText.text = inviteCode

                            copyInviteCodeButton.setOnClickListener {
                                val clipboard =
                                    requireContext().getSystemService(
                                        Context.CLIPBOARD_SERVICE
                                    ) as ClipboardManager

                                clipboard.setPrimaryClip(
                                    ClipData.newPlainText(
                                        "ShelfLife Davet Kodu",
                                        inviteCode
                                    )
                                )

                                Toast.makeText(
                                    requireContext(),
                                    "Davet kodu kopyalandı.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    } else {
                        leaveHouseholdButton.visibility = View.VISIBLE
                    }
                }
                .addOnFailureListener {
                    if (
                        isAdded &&
                        requestVersion == householdLoadVersion
                    ) {
                        resetHouseholdUI()

                        Toast.makeText(
                            requireContext(),
                            "Ortak ev bilgileri yüklenemedi.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
        }

        fun loadHousehold() {
            val requestVersion = ++householdLoadVersion

            resetHouseholdUI()

            householdRepository.getMemberHouseholdId(
                onSuccess = { householdId ->

                    if (
                        !isAdded ||
                        viewLifecycleOwner.lifecycle.currentState ==
                        Lifecycle.State.DESTROYED ||
                        requestVersion != householdLoadVersion ||
                        auth.currentUser?.uid != uid
                    ) {
                        return@getMemberHouseholdId
                    }

                    if (householdId != null) {
                        showHousehold(
                            householdId,
                            requestVersion
                        )
                    } else {
                        // Ev sahibi üyelik sorgusundan dönmezse
                        // sahiplik sorgusuyla da kontrol et.
                        householdRepository.getOwnedHouseholdId(
                            onSuccess = { ownedHouseholdId ->

                                if (
                                    !isAdded ||
                                    requestVersion != householdLoadVersion ||
                                    auth.currentUser?.uid != uid
                                ) {
                                    return@getOwnedHouseholdId
                                }

                                if (ownedHouseholdId != null) {
                                    showHousehold(
                                        ownedHouseholdId,
                                        requestVersion
                                    )
                                } else {
                                    showNoHouseholdUI()
                                }
                            },
                            onError = {
                                if (
                                    isAdded &&
                                    requestVersion == householdLoadVersion
                                ) {
                                    resetHouseholdUI()

                                    Toast.makeText(
                                        requireContext(),
                                        "Ortak ev durumu kontrol edilemedi.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        )
                    }
                },
                onError = {
                    if (
                        isAdded &&
                        requestVersion == householdLoadVersion
                    ) {
                        resetHouseholdUI()

                        Toast.makeText(
                            requireContext(),
                            "Ortak ev durumu kontrol edilemedi.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            )
        }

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
                                Toast.makeText(
                                    requireContext(),
                                    "Ortak evden başarıyla ayrıldınız.",
                                    Toast.LENGTH_LONG
                                ).show()

                                loadHousehold()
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

        loadHousehold()
    }

    override fun onDestroyView() {
        householdLoadVersion++
        super.onDestroyView()
    }
}
