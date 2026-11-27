package com.berra.shelflife.ui.profile

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.RadioGroup
import androidx.fragment.app.Fragment
import com.berra.shelflife.R
import com.google.firebase.auth.FirebaseAuth

class ProfileFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_profile, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val uid = FirebaseAuth.getInstance().currentUser?.uid
            ?: return

        val preferences = requireContext().getSharedPreferences(
            "ShelfLifePreferences_$uid",
            Context.MODE_PRIVATE
        )

        val radioGroup = view.findViewById<RadioGroup>(
            R.id.radioGroupNotificationDays
        )

        val savedDays = preferences.getInt("notificationDays", 3)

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
