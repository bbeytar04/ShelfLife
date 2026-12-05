
package com.berra.shelflife.ui.expiring

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.RadioGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.berra.shelflife.R
import com.berra.shelflife.adapter.ExpiringProductsAdapter
import com.berra.shelflife.model.ExpiringListItem
import com.berra.shelflife.model.Product
import com.berra.shelflife.repository.HouseholdRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.util.Calendar
import java.util.concurrent.TimeUnit

class ExpiringProductsFragment : Fragment() {

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()
    private val householdRepository = HouseholdRepository()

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

        // Yeni ekran açıldığında önceki ürünleri gösterme.
        allProducts = emptyList()
        updateExpiringList(recyclerView, "ALL")

        radioGroupFilter.setOnCheckedChangeListener { _, checkedId ->
            updateExpiringList(
                recyclerView,
                getSelectedFilter(checkedId)
            )
        }

        val uid = auth.currentUser?.uid ?: return

        householdRepository.getMemberHouseholdId(
            onSuccess = { householdId ->

                if (!isAdded ||
                    this.view !== view ||
                    auth.currentUser?.uid != uid
                ) {
                    return@getMemberHouseholdId
                }

                productsListener?.remove()
                productsListener = null

                // Ortak ev üyesiyse ortak ürünleri,
                // değilse kişisel ürünleri kullan.
                val productsCollection = if (householdId != null) {
                    firestore.collection("households")
                        .document(householdId)
                        .collection("products")
                } else {
                    firestore.collection("users")
                        .document(uid)
                        .collection("products")
                }

                productsListener =
                    productsCollection.addSnapshotListener {
                            querySnapshot, exception ->

                        if (!isAdded ||
                            this.view !== view ||
                            auth.currentUser?.uid != uid
                        ) {
                            return@addSnapshotListener
                        }

                        if (exception != null) {
                            allProducts = emptyList()

                            updateExpiringList(
                                recyclerView,
                                getSelectedFilter(
                                    radioGroupFilter.checkedRadioButtonId
                                )
                            )

                            Toast.makeText(
                                requireContext(),
                                "Ürünler yüklenemedi: ${exception.message}",
                                Toast.LENGTH_LONG
                            ).show()

                            return@addSnapshotListener
                        }

                        if (querySnapshot == null) {
                            return@addSnapshotListener
                        }

                        allProducts =
                            querySnapshot.documents.mapNotNull { document ->
                                document.toObject(Product::class.java)
                            }

                        // Kullanıcının seçtiği filtreyi koru.
                        updateExpiringList(
                            recyclerView,
                            getSelectedFilter(
                                radioGroupFilter.checkedRadioButtonId
                            )
                        )
                    }
            },
            onError = { message ->

                if (!isAdded ||
                    this.view !== view ||
                    auth.currentUser?.uid != uid
                ) {
                    return@getMemberHouseholdId
                }

                // Üyelik sorgusu başarısızsa
                // kişisel ürünlere geçiş yapma.
                productsListener?.remove()
                productsListener = null

                allProducts = emptyList()

                updateExpiringList(
                    recyclerView,
                    getSelectedFilter(
                        radioGroupFilter.checkedRadioButtonId
                    )
                )

                Toast.makeText(
                    requireContext(),
                    "Ortak ev kontrolü başarısız: $message",
                    Toast.LENGTH_LONG
                ).show()
            }
        )
    }

    private fun getSelectedFilter(checkedId: Int): String {
        return when (checkedId) {
            R.id.radioExpiring -> "EXPIRING"
            R.id.radioExpired -> "EXPIRED"
            else -> "ALL"
        }
    }

    private fun updateExpiringList(
        recyclerView: RecyclerView,
        filter: String
    ) {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val today = calendar.timeInMillis

        val expiredProducts = mutableListOf<Product>()
        val todayProducts = mutableListOf<Product>()
        val oneToThreeDaysProducts = mutableListOf<Product>()
        val fourToSevenDaysProducts = mutableListOf<Product>()
        val eightToThirtyDaysProducts = mutableListOf<Product>()

        for (product in allProducts) {

            // Tüketilmiş ve israf edilmiş ürünleri gösterme.
            if (product.consumedAt != null ||
                product.wastedAt != null
            ) {
                continue
            }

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
        productsListener?.remove()
        productsListener = null
        allProducts = emptyList()
        super.onDestroyView()
    }
}
