package com.berra.shelflife.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.berra.shelflife.R
import android.widget.TextView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.util.Calendar

class HomeFragment : Fragment() {

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private var productsListener: ListenerRegistration? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(
            R.layout.fragment_home,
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

        val textTotalProducts =
            view.findViewById<TextView>(R.id.textTotalProducts)

        val textExpiringSoon =
            view.findViewById<TextView>(R.id.textExpiringSoon)

        val textExpired =
            view.findViewById<TextView>(R.id.textExpired)

        val currentUser = auth.currentUser

        if (currentUser == null) {
            return
        }

        val uid = currentUser.uid

        productsListener = firestore
            .collection("users")
            .document(uid)
            .collection("products")
            .addSnapshotListener { querySnapshot, exception ->

                if (exception != null) {
                    return@addSnapshotListener
                }

                if (querySnapshot != null) {

                    val totalProducts = querySnapshot.size()

                    textTotalProducts.text = totalProducts.toString()

                    val calendar = Calendar.getInstance()

                    calendar.set(Calendar.HOUR_OF_DAY, 0)
                    calendar.set(Calendar.MINUTE, 0)
                    calendar.set(Calendar.SECOND, 0)
                    calendar.set(Calendar.MILLISECOND, 0)

                    val today = calendar.timeInMillis

                    calendar.add(Calendar.DAY_OF_YEAR, 7)
                    val sevenDaysLater = calendar.timeInMillis

                    var expiringSoonCount = 0
                    var expiredCount = 0

                    for (document in querySnapshot.documents) {

                        val product = document.toObject(
                            com.berra.shelflife.model.Product::class.java
                        )

                        if (product != null) {

                            if (product.expiryDate < today) {
                                expiredCount++
                            } else if (product.expiryDate <= sevenDaysLater) {
                                expiringSoonCount++
                            }
                        }
                    }

                    textExpiringSoon.text = expiringSoonCount.toString()
                    textExpired.text = expiredCount.toString()

                }
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()

        productsListener?.remove()
        productsListener = null
    }
}