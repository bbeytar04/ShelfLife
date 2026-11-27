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

        val textOpenedProducts =
            view.findViewById<TextView>(R.id.textOpenedProducts)

        val textMonthlyWaste =
            view.findViewById<TextView>(R.id.textMonthlyWaste)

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


                    val allProducts = querySnapshot.documents.mapNotNull { document ->
                        document.toObject(com.berra.shelflife.model.Product::class.java)
                    }

                    val monthStart = Calendar.getInstance().apply {
                        set(Calendar.DAY_OF_MONTH, 1)
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }.timeInMillis

                    val nextMonthStart = Calendar.getInstance().apply {
                        set(Calendar.DAY_OF_MONTH, 1)
                        add(Calendar.MONTH, 1)
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }.timeInMillis

                    val monthlyWasteCount = allProducts.count { product ->
                        val wastedAt = product.wastedAt
                        wastedAt != null &&
                                wastedAt >= monthStart &&
                                wastedAt < nextMonthStart
                    }

                    textMonthlyWaste.text = "Bu ay $monthlyWasteCount ürün israf edildi"



                    val activeProducts = querySnapshot.documents.mapNotNull { document ->
                        document.toObject(com.berra.shelflife.model.Product::class.java)
                    }.filter { product ->
                        product.consumedAt == null && product.wastedAt == null
                    }

                    val totalProducts = activeProducts.size

                    val openedProductsCount = activeProducts.count { product ->
                        product.openedDate != null
                    }

                    textTotalProducts.text = totalProducts.toString()
                    textOpenedProducts.text = openedProductsCount.toString()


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


                    for (product in activeProducts) {

                        if (product.expiryDate < today) {
                            expiredCount++
                        } else if (product.expiryDate <= sevenDaysLater) {
                            expiringSoonCount++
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