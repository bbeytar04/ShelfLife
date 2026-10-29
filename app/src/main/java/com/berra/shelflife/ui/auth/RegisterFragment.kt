package com.berra.shelflife.ui.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.berra.shelflife.R
import android.widget.Button
import android.widget.EditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import android.widget.Toast
import androidx.navigation.fragment.findNavController

class RegisterFragment : Fragment() {

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {

        return inflater.inflate(
            R.layout.fragment_register,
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
        firestore = FirebaseFirestore.getInstance()

        val nameEditText =
            view.findViewById<EditText>(R.id.editTextRegisterName)

        val emailEditText =
            view.findViewById<EditText>(R.id.editTextRegisterEmail)

        val passwordEditText =
            view.findViewById<EditText>(R.id.editTextRegisterPassword)

        val registerButton =
            view.findViewById<Button>(R.id.buttonRegister)

        registerButton.setOnClickListener {

            val name =
                nameEditText.text.toString().trim()

            val email =
                emailEditText.text.toString().trim()

            val password =
                passwordEditText.text.toString()

            if (name.isEmpty()) {
                nameEditText.error = "Ad Soyad boş bırakılamaz"
                return@setOnClickListener
            }

            if (email.isEmpty()) {
                emailEditText.error = "E-mail boş bırakılamaz"
                return@setOnClickListener
            }

            if (password.isEmpty()) {
                passwordEditText.error = "Şifre boş bırakılamaz"
                return@setOnClickListener
            }

            auth.createUserWithEmailAndPassword(email,password)
                .addOnSuccessListener { authResult ->

                    val uid = authResult.user?.uid
                        ?: return@addOnSuccessListener
                    val userData = hashMapOf(
                        "name" to name,
                        "email" to email,
                        "createdAt" to FieldValue.serverTimestamp()
                    )

                    firestore.collection("users")
                        .document(uid)
                        .set(userData)
                        .addOnSuccessListener {

                            Toast.makeText(
                                requireContext(),
                                "Kayıt başarılı",
                                Toast.LENGTH_SHORT
                            ).show()

                            findNavController().navigate(
                                R.id.action_registerFragment_to_homeFragment
                            )

                        }
                        .addOnFailureListener { exception ->

                            Toast.makeText(
                                requireContext(),
                                "Kullanıcı bilgileri kaydedilemedi: ${exception.message}",
                                Toast.LENGTH_LONG
                            ).show()

                        }
                }
                .addOnFailureListener { exception ->

                    Toast.makeText(
                        requireContext(),
                        "Kayıt başarısız: ${exception.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }

        }
    }
}