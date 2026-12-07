
package com.berra.shelflife.ui.products

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import coil.load
import com.berra.shelflife.R
import com.berra.shelflife.model.Product
import com.berra.shelflife.network.SupabaseImageService
import com.berra.shelflife.repository.HouseholdRepository
import com.google.android.material.card.MaterialCardView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Date
import java.util.Locale

class ProductDetailFragment : Fragment() {

    private var productId: String? = null

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()
    private val householdRepository = HouseholdRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        productId = arguments?.getString("productId")
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(
            R.layout.fragment_product_detail,
            container,
            false
        )
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        val backButton =
            view.findViewById<TextView>(
                R.id.buttonBackProductDetail
            )

        backButton.setOnClickListener {
            findNavController().navigateUp()
        }

        val productImageView =
            view.findViewById<ImageView>(
                R.id.imageViewDetailProduct
            )

        val productNameTextView =
            view.findViewById<TextView>(
                R.id.textViewDetailProductName
            )

        val barcodeTextView =
            view.findViewById<TextView>(
                R.id.textViewDetailBarcode
            )

        val categoryTextView =
            view.findViewById<TextView>(
                R.id.textViewDetailCategory
            )

        val locationTextView =
            view.findViewById<TextView>(
                R.id.textViewDetailLocation
            )

        val quantityTextView =
            view.findViewById<TextView>(
                R.id.textViewDetailQuantity
            )

        val purchaseDateTextView =
            view.findViewById<TextView>(
                R.id.textViewDetailPurchaseDate
            )

        val expiryDateTextView =
            view.findViewById<TextView>(
                R.id.textViewDetailExpiryDate
            )

        val notesTextView =
            view.findViewById<TextView>(
                R.id.textViewDetailNotes
            )

        val statusTextView =
            view.findViewById<TextView>(
                R.id.textViewDetailStatus
            )

        val wasteCard =
            view.findViewById<MaterialCardView>(
                R.id.cardWasteDetails
            )

        val wasteStatusText =
            view.findViewById<TextView>(
                R.id.textViewWasteStatus
            )

        val wasteReasonText =
            view.findViewById<TextView>(
                R.id.textViewWasteReason
            )

        val wasteDateText =
            view.findViewById<TextView>(
                R.id.textViewWasteDate
            )

        val consumedButton =
            view.findViewById<Button>(
                R.id.buttonMarkConsumed
            )

        val wastedButton =
            view.findViewById<Button>(
                R.id.buttonMarkWasted
            )

        val deleteButton =
            view.findViewById<Button>(
                R.id.buttonDeleteProduct
            )

        val editButton =
            view.findViewById<Button>(
                R.id.buttonEditProduct
            )

        editButton.setOnClickListener {
            val id = productId

            if (!id.isNullOrBlank()) {
                val bundle = Bundle().apply {
                    putString("productId", id)
                }

                findNavController().navigate(
                    R.id.action_productDetailFragment_to_addProductFragment,
                    bundle
                )
            }
        }

        val uid = auth.currentUser?.uid
        val id = productId

        if (uid == null || id.isNullOrBlank()) {
            showMessage("Ürün bilgisi bulunamadı")
            return
        }

        consumedButton.isEnabled = false
        wastedButton.isEnabled = false
        editButton.isEnabled = false
        deleteButton.isEnabled = false

        householdRepository.getMemberHouseholdId(
            onSuccess = { householdId ->

                if (
                    !isAdded ||
                    this.view !== view ||
                    auth.currentUser?.uid != uid
                ) {
                    return@getMemberHouseholdId
                }

                val productsCollection =
                    if (householdId != null) {
                        firestore.collection("households")
                            .document(householdId)
                            .collection("products")
                    } else {
                        firestore.collection("users")
                            .document(uid)
                            .collection("products")
                    }

                val productDocument =
                    productsCollection.document(id)

                productDocument.get()
                    .addOnSuccessListener { document ->

                        if (!isAdded || this.view !== view) {
                            return@addOnSuccessListener
                        }

                        val product =
                            document.toObject(Product::class.java)

                        if (product == null) {
                            showMessage("Ürün bulunamadı")
                            return@addOnSuccessListener
                        }

                        editButton.isEnabled = true
                        deleteButton.isEnabled = true

                        // Fotoğraf
                        productImageView.visibility = View.GONE
                        productImageView.setImageDrawable(null)

                        val imagePath = product.imagePath
                            ?.takeIf { it.isNotBlank() }

                        if (imagePath != null) {
                            viewLifecycleOwner.lifecycleScope.launch {
                                try {
                                    val imageUrl =
                                        SupabaseImageService.getImageUrl(
                                            imagePath
                                        )

                                    if (this@ProductDetailFragment.view === view) {
                                        productImageView.visibility =
                                            View.VISIBLE

                                        productImageView.load(imageUrl) {
                                            crossfade(true)
                                        }
                                    }
                                } catch (exception: Exception) {
                                    android.util.Log.e(
                                        "ProductDetailFragment",
                                        "Ürün fotoğrafı yüklenemedi",
                                        exception
                                    )

                                    if (this@ProductDetailFragment.view === view) {
                                        productImageView.visibility =
                                            View.GONE
                                    }
                                }
                            }
                        }

                        // Temel bilgiler
                        productNameTextView.text = product.name

                        barcodeTextView.text =
                            product.barcode
                                ?.takeIf { it.isNotBlank() }
                                ?: "Belirtilmedi"

                        categoryTextView.text =
                            categoryDisplayName(
                                product.category.name
                            )

                        locationTextView.text =
                            locationDisplayName(
                                product.location.name
                            )

                        val quantityText =
                            if (product.quantity % 1.0 == 0.0) {
                                product.quantity.toLong().toString()
                            } else {
                                product.quantity.toString()
                            }

                        quantityTextView.text =
                            "$quantityText ${product.unit}".trim()

                        purchaseDateTextView.text =
                            formatDate(product.purchaseDate)

                        expiryDateTextView.text =
                            formatDate(product.expiryDate)

                        notesTextView.text =
                            product.notes.ifBlank {
                                "Belirtilmedi"
                            }

                        // Durum etiketi
                        val statusLabel: String
                        val statusForeground: Int
                        val statusBackground: Int

                        when {
                            product.wastedAt != null -> {
                                statusLabel = "İsraf Edildi"
                                statusForeground =
                                    Color.rgb(180, 63, 71)
                                statusBackground =
                                    Color.rgb(251, 226, 227)
                            }

                            product.consumedAt != null -> {
                                statusLabel = "Tüketildi"
                                statusForeground =
                                    Color.rgb(37, 118, 77)
                                statusBackground =
                                    Color.rgb(221, 244, 231)
                            }

                            else -> {
                                val today = LocalDate.now(
                                    ZoneId.systemDefault()
                                )

                                val expiry =
                                    Instant.ofEpochMilli(
                                        product.expiryDate
                                    )
                                        .atZone(ZoneId.systemDefault())
                                        .toLocalDate()

                                val days = ChronoUnit.DAYS.between(
                                    today,
                                    expiry
                                )

                                statusLabel = when {
                                    days < 0 -> "Süresi Geçti"
                                    days == 0L -> "Bugün Bitiyor"
                                    days <= 7 -> "$days Gün Kaldı"
                                    else -> "Aktif Ürün"
                                }

                                when {
                                    days < 0 -> {
                                        statusForeground =
                                            Color.rgb(180, 63, 71)
                                        statusBackground =
                                            Color.rgb(251, 226, 227)
                                    }

                                    days <= 7 -> {
                                        statusForeground =
                                            Color.rgb(154, 101, 0)
                                        statusBackground =
                                            Color.rgb(255, 240, 206)
                                    }

                                    else -> {
                                        statusForeground =
                                            Color.rgb(37, 118, 77)
                                        statusBackground =
                                            Color.rgb(221, 244, 231)
                                    }
                                }
                            }
                        }

                        statusTextView.text = statusLabel
                        statusTextView.setTextColor(statusForeground)

                        statusTextView.background =
                            GradientDrawable().apply {
                                shape = GradientDrawable.RECTANGLE
                                cornerRadius =
                                    12f * resources.displayMetrics.density
                                setColor(statusBackground)
                            }

                        // İsraf bilgileri
                        if (product.wastedAt != null) {
                            wasteCard.visibility = View.VISIBLE

                            wasteStatusText.visibility = View.VISIBLE
                            wasteReasonText.visibility = View.VISIBLE
                            wasteDateText.visibility = View.VISIBLE

                            wasteStatusText.text = "İsraf Edildi"

                            wasteReasonText.text =
                                "İsraf Nedeni: ${
                                    product.wasteReason
                                        ?.takeIf { it.isNotBlank() }
                                        ?: "Belirtilmedi"
                                }"

                            wasteDateText.text =
                                "İsraf Tarihi: ${
                                    formatDate(product.wastedAt)
                                }"
                        } else {
                            wasteCard.visibility = View.GONE
                            wasteStatusText.visibility = View.GONE
                            wasteReasonText.visibility = View.GONE
                            wasteDateText.visibility = View.GONE
                        }

                        // İşlem butonları
                        when {
                            product.consumedAt != null -> {
                                consumedButton.text = "Tüketildi"
                                consumedButton.isEnabled = false
                                wastedButton.isEnabled = false
                            }

                            product.wastedAt != null -> {
                                wastedButton.text = "İsraf Edildi"
                                consumedButton.isEnabled = false
                                wastedButton.isEnabled = false
                            }

                            else -> {
                                consumedButton.text = "Tükettim"
                                wastedButton.text = "İsraf Ettim"
                                consumedButton.isEnabled = true
                                wastedButton.isEnabled = true
                            }
                        }
                    }
                    .addOnFailureListener { exception ->
                        if (!isAdded || this.view !== view) {
                            return@addOnFailureListener
                        }

                        showMessage(
                            "Ürün yüklenemedi: ${exception.message}"
                        )
                    }

                // Ürün silme
                deleteButton.setOnClickListener {
                    AlertDialog.Builder(requireContext())
                        .setTitle("Ürünü Sil")
                        .setMessage(
                            "Bu ürünü kalıcı olarak silmek istediğinize emin misiniz?"
                        )
                        .setNegativeButton("İptal", null)
                        .setPositiveButton("Sil") { _, _ ->

                            deleteButton.isEnabled = false

                            viewLifecycleOwner.lifecycleScope.launch {
                                try {
                                    val document =
                                        productDocument.get().await()

                                    if (!document.exists()) {
                                        throw IllegalStateException(
                                            "Ürün kaydı bulunamadı"
                                        )
                                    }

                                    val imagePathToDelete =
                                        document.getString("imagePath")
                                            ?.takeIf { it.isNotBlank() }

                                    // Mevcut silme sırası korunuyor.
                                    if (imagePathToDelete != null) {
                                        SupabaseImageService.deleteImage(
                                            imagePathToDelete
                                        )
                                    }

                                    productDocument.delete().await()

                                    if (isAdded) {
                                        showMessage(
                                            "Ürün başarıyla silindi"
                                        )
                                        findNavController().popBackStack()
                                    }

                                } catch (exception: Exception) {
                                    if (this@ProductDetailFragment.view === view) {
                                        deleteButton.isEnabled = true
                                        showMessage(
                                            "Ürün silinemedi: ${exception.message}"
                                        )
                                    }
                                }
                            }
                        }
                        .show()
                }

                // İsraf olarak işaretleme
                wastedButton.setOnClickListener {

                    val reasons = arrayOf(
                        "Süresi geçti",
                        "Bozuldu",
                        "Kullanmadım"
                    )

                    var selectedReason = -1

                    val dialog =
                        AlertDialog.Builder(requireContext())
                            .setTitle("İsraf Nedeni")
                            .setSingleChoiceItems(
                                reasons,
                                -1
                            ) { _, which ->
                                selectedReason = which
                            }
                            .setNegativeButton("İptal", null)
                            .setPositiveButton("Kaydet", null)
                            .create()

                    dialog.setOnShowListener {
                        dialog.getButton(
                            AlertDialog.BUTTON_POSITIVE
                        ).setOnClickListener {

                            if (selectedReason == -1) {
                                showMessage(
                                    "Lütfen bir neden seçin"
                                )
                                return@setOnClickListener
                            }

                            wastedButton.isEnabled = false
                            consumedButton.isEnabled = false

                            productDocument.update(
                                mapOf(
                                    "wastedAt" to System.currentTimeMillis(),
                                    "wasteReason" to reasons[selectedReason]
                                )
                            )
                                .addOnSuccessListener {
                                    if (!isAdded || this.view !== view) {
                                        return@addOnSuccessListener
                                    }

                                    showMessage(
                                        "Ürün israf geçmişine kaydedildi"
                                    )

                                    dialog.dismiss()
                                    findNavController().popBackStack()
                                }
                                .addOnFailureListener { exception ->
                                    if (!isAdded || this.view !== view) {
                                        return@addOnFailureListener
                                    }

                                    wastedButton.isEnabled = true
                                    consumedButton.isEnabled = true

                                    showMessage(
                                        "İşlem başarısız: ${exception.message}"
                                    )
                                }
                        }
                    }

                    dialog.show()
                }

                // Tüketildi olarak işaretleme
                consumedButton.setOnClickListener {

                    consumedButton.isEnabled = false

                    productDocument.update(
                        "consumedAt",
                        System.currentTimeMillis()
                    )
                        .addOnSuccessListener {
                            if (!isAdded || this.view !== view) {
                                return@addOnSuccessListener
                            }

                            showMessage(
                                "Ürün tüketildi olarak işaretlendi"
                            )

                            findNavController().popBackStack()
                        }
                        .addOnFailureListener { exception ->
                            if (!isAdded || this.view !== view) {
                                return@addOnFailureListener
                            }

                            consumedButton.isEnabled = true

                            showMessage(
                                "İşlem başarısız: ${exception.message}"
                            )
                        }
                }
            },
            onError = { message ->
                if (isAdded && this.view === view) {
                    showMessage(
                        "Üyelik kontrolü başarısız: $message"
                    )
                }
            }
        )
    }

    private fun categoryDisplayName(value: String): String {
        return when (value.uppercase(Locale.ROOT)) {
            "FOOD" -> "Gıda"
            "COSMETIC", "COSMETICS" -> "Kozmetik"
            "CLEANING" -> "Temizlik"
            else -> value
        }
    }

    private fun locationDisplayName(value: String): String {
        return when (value.uppercase(Locale.ROOT)) {
            "FRIDGE" -> "Buzdolabı"
            "FREEZER" -> "Dondurucu"
            "PANTRY" -> "Kiler"
            "BATHROOM" -> "Banyo"
            else -> value
        }
    }

    private fun formatDate(time: Long?): String {
        if (time == null) {
            return "Belirtilmedi"
        }

        return SimpleDateFormat(
            "dd/MM/yyyy",
            Locale.getDefault()
        ).format(Date(time))
    }

    private fun showMessage(message: String) {
        if (!isAdded) return

        Toast.makeText(
            requireContext(),
            message,
            Toast.LENGTH_SHORT
        ).show()
    }
}
