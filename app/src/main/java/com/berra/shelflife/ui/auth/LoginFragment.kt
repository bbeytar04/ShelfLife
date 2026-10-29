package com.berra.shelflife.ui.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.berra.shelflife.R
import com.google.firebase.auth.FirebaseAuth

class LoginFragment : Fragment() {

    private lateinit var auth: FirebaseAuth

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(
            R.layout.fragment_login,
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

        val emailEditText =
            view.findViewById<EditText>(R.id.editTextLoginEmail)

        val passwordEditText =
            view.findViewById<EditText>(R.id.editTextLoginPassword)

        val loginButton =
            view.findViewById<Button>(R.id.buttonLogin)

        val goToRegisterButton =
            view.findViewById<Button>(R.id.buttonGoToRegister)

        loginButton.setOnClickListener {

            val email = emailEditText.text.toString().trim()
            val password = passwordEditText.text.toString()

            if (email.isEmpty()) {
                emailEditText.error = "E-mail boş bırakılamaz"
                return@setOnClickListener
            }

            if (password.isEmpty()) {
                passwordEditText.error = "Şifre boş bırakılamaz"
                return@setOnClickListener
            }

            auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener {

                    Toast.makeText(
                        requireContext(),
                        "Giriş başarılı",
                        Toast.LENGTH_SHORT
                    ).show()

                    findNavController().navigate(
                        R.id.action_loginFragment_to_homeFragment
                    )
                }
                .addOnFailureListener { exception ->

                    Toast.makeText(
                        requireContext(),
                        "Giriş başarısız: ${exception.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
        }

        goToRegisterButton.setOnClickListener {

            findNavController().navigate(
                R.id.action_loginFragment_to_registerFragment
            )
        }
    }
}