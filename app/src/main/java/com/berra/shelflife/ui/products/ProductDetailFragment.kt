
package com.berra.shelflife.ui.products

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.berra.shelflife.R
import com.berra.shelflife.model.Product
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.appcompat.app.AlertDialog

import android.widget.ImageView
import androidx.lifecycle.lifecycleScope
import coil.load
import com.berra.shelflife.network.SupabaseImageService
import kotlinx.coroutines.launch

import kotlinx.coroutines.tasks.await
import com.berra.shelflife.repository.HouseholdRepository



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
            view.findViewById<TextView>(R.id.buttonBackProductDetail)

        backButton.setOnClickListener {
            findNavController().navigateUp()
        }


        val productImageView =
            view.findViewById<ImageView>(R.id.imageViewDetailProduct)

        val productNameTextView =
            view.findViewById<TextView>(R.id.textViewDetailProductName)

        val barcodeTextView =
            view.findViewById<TextView>(R.id.textViewDetailBarcode)

        val categoryTextView =
            view.findViewById<TextView>(R.id.textViewDetailCategory)

        val locationTextView =
            view.findViewById<TextView>(R.id.textViewDetailLocation)

        val quantityTextView =
            view.findViewById<TextView>(R.id.textViewDetailQuantity)

        val purchaseDateTextView =
            view.findViewById<TextView>(R.id.textViewDetailPurchaseDate)

        val expiryDateTextView =
            view.findViewById<TextView>(R.id.textViewDetailExpiryDate)

        val notesTextView =
            view.findViewById<TextView>(R.id.textViewDetailNotes)

        val consumedButton =
            view.findViewById<Button>(R.id.buttonMarkConsumed)

        val wastedButton =
            view.findViewById<Button>(R.id.buttonMarkWasted)

        val wasteStatusText = view.findViewById<TextView>(R.id.textViewWasteStatus)
        val wasteReasonText = view.findViewById<TextView>(R.id.textViewWasteReason)
        val wasteDateText = view.findViewById<TextView>(R.id.textViewWasteDate)

        val deleteButton =
            view.findViewById<Button>(R.id.buttonDeleteProduct)

        val editButton =
            view.findViewById<Button>(R.id.buttonEditProduct)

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
            Toast.makeText(
                requireContext(),
                "Ürün bilgisi bulunamadı",
                Toast.LENGTH_SHORT
            ).show()
            return
        }


        consumedButton.isEnabled = false
        wastedButton.isEnabled = false
        editButton.isEnabled = false
        deleteButton.isEnabled = false

        householdRepository.getMemberHouseholdId(
            onSuccess = { householdId ->
                if (!isAdded || this.view == null ||
                    auth.currentUser?.uid != uid
                ) {
                    return@getMemberHouseholdId
                }

                val productsCollection = if (householdId != null) {
                    firestore.collection("households")
                        .document(householdId)
                        .collection("products")
                } else {
                    firestore.collection("users")
                        .document(uid)
                        .collection("products")
                }

                val productDocument = productsCollection.document(id)



                consumedButton.isEnabled = false
        wastedButton.isEnabled = false

        productDocument.get()
            .addOnSuccessListener { document ->

                if (viewLifecycleOwner.lifecycle.currentState ==
                    androidx.lifecycle.Lifecycle.State.DESTROYED
                ) {
                    return@addOnSuccessListener
                }

                val product = document.toObject(Product::class.java)

                if (product == null) {
                    Toast.makeText(
                        requireContext(),
                        "Ürün bulunamadı",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@addOnSuccessListener
                }

                editButton.isEnabled = true
                deleteButton.isEnabled = true


                productImageView.visibility = View.GONE
                productImageView.setImageDrawable(null)

                val imagePath = product.imagePath
                    ?.takeIf { it.isNotBlank() }

                if (imagePath != null) {
                    viewLifecycleOwner.lifecycleScope.launch {
                        try {
                            val imageUrl =
                                SupabaseImageService.getImageUrl(imagePath)

                            productImageView.visibility = View.VISIBLE

                            productImageView.load(imageUrl) {
                                crossfade(true)
                            }

                        } catch (e: Exception) {
                            android.util.Log.e(
                                "ProductDetailFragment",
                                "Ürün fotoğrafı yüklenemedi",
                                e
                            )
                            productImageView.visibility = View.GONE
                        }
                    }
                }


                productNameTextView.text = "Ürün Adı: ${product.name}"

                barcodeTextView.text = "Barkod: ${product.barcode ?: "Belirtilmedi"}"

                categoryTextView.text = "Kategori: ${product.category}"

                locationTextView.text = "Bulunduğu Yer: ${product.location}"

                quantityTextView.text =
                    "Miktar: ${product.quantity} ${product.unit}"

                purchaseDateTextView.text =
                    "Satın Alma Tarihi: ${formatDate(product.purchaseDate)}"

                expiryDateTextView.text =
                    "Son Kullanma Tarihi: ${formatDate(product.expiryDate)}"

                notesTextView.text =
                    "Notlar: ${product.notes.ifEmpty { "Belirtilmedi" }}"


                if (product.wastedAt != null) {
                    wasteStatusText.visibility = View.VISIBLE
                    wasteReasonText.visibility = View.VISIBLE
                    wasteDateText.visibility = View.VISIBLE

                    wasteStatusText.text = "Durum: İsraf Edildi"
                    wasteReasonText.text = "İsraf Nedeni: ${product.wasteReason ?: "Belirtilmedi"}"
                    wasteDateText.text = "İsraf Tarihi: ${formatDate(product.wastedAt)}"
                } else {
                    wasteStatusText.visibility = View.GONE
                    wasteReasonText.visibility = View.GONE
                    wasteDateText.visibility = View.GONE
                }



                if (product.consumedAt != null) {
                    consumedButton.text = "Tüketildi"
                    consumedButton.isEnabled = false
                    wastedButton.isEnabled = false

                } else if (product.wastedAt != null) {
                    consumedButton.isEnabled = false
                    wastedButton.text = "İsraf Edildi"
                    wastedButton.isEnabled = false

                } else {
                    consumedButton.isEnabled = true
                    wastedButton.isEnabled = true
                }

            }
            .addOnFailureListener { exception ->
                if (!isAdded) return@addOnFailureListener

                Toast.makeText(
                    requireContext(),
                    "Ürün yüklenemedi: ${exception.message}",
                    Toast.LENGTH_LONG
                ).show()
            }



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
                            // 1. Ürünün güncel bilgilerini al.
                            val document = productDocument.get().await()

                            if (!document.exists()) {
                                throw IllegalStateException(
                                    "Ürün kaydı bulunamadı"
                                )
                            }

                            val imagePath = document
                                .getString("imagePath")
                                ?.takeIf { it.isNotBlank() }

                            // 2. Fotoğraf varsa önce Supabase'den sil.
                            if (imagePath != null) {
                                SupabaseImageService.deleteImage(imagePath)
                            }

                            // 3. Ardından Firestore kaydını sil.
                            productDocument.delete().await()

                            Toast.makeText(
                                requireContext(),
                                "Ürün başarıyla silindi",
                                Toast.LENGTH_SHORT
                            ).show()

                            findNavController().popBackStack()

                        } catch (exception: Exception) {

                            deleteButton.isEnabled = true

                            Toast.makeText(
                                requireContext(),
                                "Ürün silinemedi: ${exception.message}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
                .show()
        }


        wastedButton.setOnClickListener {

                val reasons = arrayOf(
                    "Süresi geçti",
                    "Bozuldu",
                    "Kullanmadım"
                )

                var selectedReason = -1

                val dialog = AlertDialog.Builder(requireContext())
                    .setTitle("İsraf Nedeni")
                    .setSingleChoiceItems(reasons, -1) { _, which ->
                        selectedReason = which
                    }
                    .setNegativeButton("İptal", null)
                    .setPositiveButton("Kaydet", null)
                    .create()

                dialog.setOnShowListener {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                        .setOnClickListener {

                            if (selectedReason == -1) {
                                Toast.makeText(
                                    requireContext(),
                                    "Lütfen bir neden seçin",
                                    Toast.LENGTH_SHORT
                                ).show()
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
                                    if (!isAdded) return@addOnSuccessListener

                                    Toast.makeText(
                                        requireContext(),
                                        "Ürün israf geçmişine kaydedildi",
                                        Toast.LENGTH_SHORT
                                    ).show()

                                    dialog.dismiss()
                                    findNavController().popBackStack()
                                }
                                .addOnFailureListener { exception ->
                                    if (!isAdded) return@addOnFailureListener

                                    wastedButton.isEnabled = true
                                    consumedButton.isEnabled = true

                                    Toast.makeText(
                                        requireContext(),
                                        "İşlem başarısız: ${exception.message}",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                        }
                }

                dialog.show()
            }
        consumedButton.setOnClickListener {

            consumedButton.isEnabled = false

            productDocument.update(
                "consumedAt",
                System.currentTimeMillis()
            )
                .addOnSuccessListener {
                    if (!isAdded) return@addOnSuccessListener

                    Toast.makeText(
                        requireContext(),
                        "Ürün tüketildi olarak işaretlendi",
                        Toast.LENGTH_SHORT
                    ).show()

                    findNavController().popBackStack()
                }
                .addOnFailureListener { exception ->
                    if (!isAdded) return@addOnFailureListener

                    consumedButton.isEnabled = true

                    Toast.makeText(
                        requireContext(),
                        "İşlem başarısız: ${exception.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }

        }
    },
    onError = { message ->
        if (isAdded && this.view != null) {
            Toast.makeText(
                requireContext(),
                "Üyelik kontrolü başarısız: $message",
                Toast.LENGTH_LONG
            ).show()
        }
    }
    )
}

private fun formatDate(time: Long?): String {

        if (time == null) return "Belirtilmedi"

        val formatter =
            SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

        return formatter.format(Date(time))
    }
}
