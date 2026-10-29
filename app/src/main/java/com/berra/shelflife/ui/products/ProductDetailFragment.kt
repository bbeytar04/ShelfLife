package com.berra.shelflife.ui.products

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.berra.shelflife.R
import android.widget.TextView
import com.berra.shelflife.model.Product
import com.berra.shelflife.model.ProductCategory
import com.berra.shelflife.model.ProductLocation
import java.time.LocalDate
import java.time.ZoneId
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ProductDetailFragment : Fragment() {

    private var productId: String? = null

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

        val product = when (productId) {
            "product_1" -> Product(
                id = "product_1",
                name = "Süt",
                category = ProductCategory.FOOD,
                location = ProductLocation.FRIDGE,
                quantity = 1.0,
                unit = "L",
                purchaseDate = dateAfterDays(-2),
                expiryDate = dateAfterDays(12),
                notes = "Buzdolabında saklanacak"
            )

            "product_2" -> Product(
                id = "product_2",
                name = "Yoğurt",
                category = ProductCategory.FOOD,
                location = ProductLocation.FRIDGE,
                quantity = 1.0,
                unit = "Adet",
                purchaseDate = dateAfterDays(-3),
                expiryDate = dateAfterDays(0),
                notes = "Açıldıktan sonra kısa sürede tüketilmeli"
            )

            "product_3" -> Product(
                id = "product_3",
                name = "Şampuan",
                category = ProductCategory.COSMETIC,
                location = ProductLocation.BATHROOM,
                quantity = 1.0,
                unit = "Adet",
                purchaseDate = dateAfterDays(-30),
                expiryDate = dateAfterDays(-3),
                notes = "Banyo dolabında"
            )

            else -> null
        }

        val productNameTextView =
            view.findViewById<TextView>(R.id.textViewDetailProductName)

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


        if (product != null) {

            productNameTextView.text =
                "Ürün Adı: ${product.name}"

            categoryTextView.text =
                "Kategori: ${product.category}"

            locationTextView.text =
                "Bulunduğu Yer: ${product.location}"

            quantityTextView.text =
                "Miktar: ${product.quantity} ${product.unit}"

            purchaseDateTextView.text =
                "Satın Alma Tarihi: ${formatDate(product.purchaseDate)}"

            expiryDateTextView.text =
                "Son Kullanma Tarihi: ${formatDate(product.expiryDate)}"

            notesTextView.text =
                "Notlar: ${product.notes.ifEmpty { "Belirtilmedi" }}"
        }

    }

    private fun dateAfterDays(days: Long): Long {

        return LocalDate.now()
            .plusDays(days)
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
    }

    private fun formatDate(time: Long?): String {

        if (time == null) {
            return "Belirtilmedi"
        }

        val formatter =
            SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

        return formatter.format(Date(time))
    }
}