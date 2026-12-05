
package com.berra.shelflife.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.berra.shelflife.R
import com.berra.shelflife.model.Product
import com.berra.shelflife.repository.HouseholdRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.util.Calendar

class HomeFragment : Fragment() {

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()
    private val householdRepository = HouseholdRepository()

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

        val uid = auth.currentUser?.uid ?: return

        // Üyelik kontrolü bitmeden eski ürün sayılarını gösterme.
        textTotalProducts.text = "-"
        textExpiringSoon.text = "-"
        textExpired.text = "-"
        textOpenedProducts.text = "-"
        textMonthlyWaste.text = "İsraf bilgisi yükleniyor..."

        householdRepository.getMemberHouseholdId(
            onSuccess = { householdId ->

                if (!isAdded ||
                    this.view !== view ||
                    auth.currentUser?.uid != uid
                ) {
                    return@getMemberHouseholdId
                }

                // Önceki dinleyici varsa kapat.
                productsListener?.remove()
                productsListener = null

                // Ortak ev varsa ortak ürünler,
                // yoksa kişisel ürünler kullanılır.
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

                        val allProducts =
                            querySnapshot.documents.mapNotNull { document ->
                                document.toObject(Product::class.java)
                            }

                        // Bu ay israf edilen ürünler.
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

                        textMonthlyWaste.text =
                            "Bu ay $monthlyWasteCount ürün israf edildi"

                        // Tüketilmiş veya israf edilmiş ürünleri
                        // aktif ürün sayılarına dahil etme.
                        val activeProducts = allProducts.filter { product ->
                            product.consumedAt == null &&
                                    product.wastedAt == null
                        }

                        val totalProducts = activeProducts.size

                        val openedProductsCount =
                            activeProducts.count { product ->
                                product.openedDate != null
                            }

                        textTotalProducts.text =
                            totalProducts.toString()

                        textOpenedProducts.text =
                            openedProductsCount.toString()

                        // Bugünün başlangıcı ve 7 gün sonrası.
                        val calendar = Calendar.getInstance().apply {
                            set(Calendar.HOUR_OF_DAY, 0)
                            set(Calendar.MINUTE, 0)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }

                        val today = calendar.timeInMillis

                        calendar.add(Calendar.DAY_OF_YEAR, 7)
                        val sevenDaysLater = calendar.timeInMillis

                        var expiringSoonCount = 0
                        var expiredCount = 0

                        for (product in activeProducts) {
                            if (product.expiryDate < today) {
                                expiredCount++
                            } else if (
                                product.expiryDate <= sevenDaysLater
                            ) {
                                expiringSoonCount++
                            }
                        }

                        textExpiringSoon.text =
                            expiringSoonCount.toString()

                        textExpired.text =
                            expiredCount.toString()
                    }
            },
            onError = { message ->

                if (!isAdded ||
                    this.view !== view ||
                    auth.currentUser?.uid != uid
                ) {
                    return@getMemberHouseholdId
                }

                // Üyelik sorgusu başarısızsa kişisel
                // ürünlere sessizce geçiş yapma.
                productsListener?.remove()
                productsListener = null

                Toast.makeText(
                    requireContext(),
                    "Ortak ev kontrolü başarısız: $message",
                    Toast.LENGTH_LONG
                ).show()

                textMonthlyWaste.text =
                    "İsraf bilgisi yüklenemedi"
            }
        )
    }

    override fun onDestroyView() {
        productsListener?.remove()
        productsListener = null
        super.onDestroyView()
    }
}
