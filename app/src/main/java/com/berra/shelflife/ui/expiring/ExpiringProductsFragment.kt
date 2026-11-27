package com.berra.shelflife.ui.expiring

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.berra.shelflife.R
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.util.Calendar
import java.util.concurrent.TimeUnit
import com.berra.shelflife.adapter.ExpiringProductsAdapter
import com.berra.shelflife.model.ExpiringListItem
import com.berra.shelflife.model.Product
import android.widget.RadioGroup

class ExpiringProductsFragment : Fragment() {

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private var productsListener: ListenerRegistration? = null
    private var allProducts = listOf<Product>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(
            R.layout.fragment_expiring_products,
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

        val recyclerView =
            view.findViewById<RecyclerView>(
                R.id.recyclerViewExpiringProducts
            )

        recyclerView.layoutManager =
            LinearLayoutManager(requireContext())
        val radioGroupFilter =
            view.findViewById<RadioGroup>(
                R.id.radioGroupFilter
            )

        radioGroupFilter.setOnCheckedChangeListener { _, checkedId ->

            when (checkedId) {

                R.id.radioAll -> {
                    updateExpiringList(recyclerView, "ALL")
                }

                R.id.radioExpiring -> {
                    updateExpiringList(recyclerView, "EXPIRING")
                }

                R.id.radioExpired -> {
                    updateExpiringList(recyclerView, "EXPIRED")
                }
            }
        }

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

                    allProducts = querySnapshot.documents.mapNotNull { document ->
                        document.toObject(Product::class.java)
                    }

                    updateExpiringList(recyclerView, "ALL")

                }
            }
    }

    private fun updateExpiringList(
        recyclerView: RecyclerView,
        filter: String
    ) {
        val calendar = Calendar.getInstance()

        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)

        val today = calendar.timeInMillis

        val expiredProducts = mutableListOf<Product>()
        val todayProducts = mutableListOf<Product>()
        val oneToThreeDaysProducts = mutableListOf<Product>()
        val fourToSevenDaysProducts = mutableListOf<Product>()
        val eightToThirtyDaysProducts = mutableListOf<Product>()

        for (product in allProducts) {
            if (product.consumedAt != null) continue

            val daysDifference = TimeUnit.MILLISECONDS.toDays(
                product.expiryDate - today
            )

            when {
                daysDifference < 0 -> {
                    expiredProducts.add(product)
                }

                daysDifference == 0L -> {
                    todayProducts.add(product)
                }

                daysDifference in 1..3 -> {
                    oneToThreeDaysProducts.add(product)
                }

                daysDifference in 4..7 -> {
                    fourToSevenDaysProducts.add(product)
                }

                daysDifference in 8..30 -> {
                    eightToThirtyDaysProducts.add(product)
                }
            }
        }

        val listItems = mutableListOf<ExpiringListItem>()

        if (
            (filter == "ALL" || filter == "EXPIRED") &&
            expiredProducts.isNotEmpty()
        ) {

            listItems.add(
                ExpiringListItem.Header("Süresi Geçen")
            )

            for (product in expiredProducts) {
                listItems.add(
                    ExpiringListItem.ProductItem(product)
                )
            }
        }

        if (
            (filter == "ALL" || filter == "EXPIRING") &&
            todayProducts.isNotEmpty()
        ) {

            listItems.add(
                ExpiringListItem.Header("Bugün")
            )

            for (product in todayProducts) {
                listItems.add(
                    ExpiringListItem.ProductItem(product)
                )
            }
        }

        if (
            (filter == "ALL" || filter == "EXPIRING") &&
            oneToThreeDaysProducts.isNotEmpty()
        ) {

            listItems.add(
                ExpiringListItem.Header("1–3 Gün")
            )

            for (product in oneToThreeDaysProducts) {
                listItems.add(
                    ExpiringListItem.ProductItem(product)
                )
            }
        }

        if (
            (filter == "ALL" || filter == "EXPIRING") &&
            fourToSevenDaysProducts.isNotEmpty()
        ) {

            listItems.add(
                ExpiringListItem.Header("4–7 Gün")
            )

            for (product in fourToSevenDaysProducts) {
                listItems.add(
                    ExpiringListItem.ProductItem(product)
                )
            }
        }

        if (
            (filter == "ALL" || filter == "EXPIRING") &&
            eightToThirtyDaysProducts.isNotEmpty()
        ) {

            listItems.add(
                ExpiringListItem.Header("8–30 Gün")
            )

            for (product in eightToThirtyDaysProducts) {
                listItems.add(
                    ExpiringListItem.ProductItem(product)
                )
            }
        }

        recyclerView.adapter =
            ExpiringProductsAdapter(listItems)

    }

    override fun onDestroyView() {
        super.onDestroyView()

        productsListener?.remove()
        productsListener = null
    }
}