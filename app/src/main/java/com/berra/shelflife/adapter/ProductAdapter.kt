
package com.berra.shelflife.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.berra.shelflife.R
import com.berra.shelflife.model.Product
import com.berra.shelflife.network.SupabaseImageService
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

class ProductAdapter(
    private val productList: List<Product>,
    private val onProductClick: (Product) -> Unit
) : RecyclerView.Adapter<ProductAdapter.ProductViewHolder>() {

    class ProductViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        val productImageView: ImageView =
            itemView.findViewById(R.id.imageViewProduct)

        val productNameTextView: TextView =
            itemView.findViewById(R.id.textViewProductName)

        val categoryTextView: TextView =
            itemView.findViewById(R.id.textViewCategory)

        val locationTextView: TextView =
            itemView.findViewById(R.id.textViewLocation)

        val expiryDateTextView: TextView =
            itemView.findViewById(R.id.textViewExpiryDate)

        val expiryStatusTextView: TextView =
            itemView.findViewById(R.id.textViewExpiryStatus)

        var boundImagePath: String? = null
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ProductViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_product, parent, false)

        return ProductViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: ProductViewHolder,
        position: Int
    ) {
        val product = productList[position]

        holder.productNameTextView.text = product.name
        holder.categoryTextView.text = "Kategori: ${product.category}"
        holder.locationTextView.text = "Bulunduğu Yer: ${product.location}"

        if (product.consumedAt != null) {

            holder.expiryDateTextView.text =
                "Tüketildi: ${formatDate(product.consumedAt)}"

            holder.expiryStatusTextView.text = "✓ Tüketildi"

            holder.expiryStatusTextView.setTextColor(
                android.graphics.Color.rgb(34, 139, 34)
            )

        } else {

            holder.expiryDateTextView.text =
                "Son Kullanma: ${formatDate(product.expiryDate)}"

            holder.expiryStatusTextView.text =
                getExpiryStatus(product.expiryDate)

            holder.expiryStatusTextView.setTextColor(
                holder.categoryTextView.currentTextColor
            )
        }

        // Önce eski fotoğrafı temizle.
        holder.productImageView.clearAnimation()
        holder.productImageView.setImageDrawable(null)
        holder.productImageView.visibility = View.GONE

        val imagePath = product.imagePath
            ?.takeIf { it.isNotBlank() }

        android.util.Log.d(
            "ProductAdapter",
            "Ürün: ${product.name}, imagePath var mı: ${imagePath != null}"
        )

        holder.boundImagePath = imagePath

        if (imagePath != null) {

            val lifecycleOwner =
                holder.itemView.context as? LifecycleOwner

            android.util.Log.d(
                "ProductAdapter",
                "LifecycleOwner var mı: ${lifecycleOwner != null}"
            )

            lifecycleOwner?.lifecycleScope?.launch {

                try {
                    val imageUrl =
                        SupabaseImageService.getImageUrl(imagePath)

                    android.util.Log.d(
                        "ProductAdapter",
                        "Supabase fotoğraf bağlantısı başarıyla alındı"
                    )

                    // RecyclerView başka ürüne geçmiş olabilir.
                    if (holder.boundImagePath == imagePath) {

                        holder.productImageView.visibility = View.VISIBLE

                        holder.productImageView.load(imageUrl) {
                            crossfade(true)
                        }
                    }

                } catch (e: Exception) {

                    if (holder.boundImagePath == imagePath) {
                        holder.productImageView.visibility = View.GONE
                    }

                    android.util.Log.e(
                        "ProductAdapter",
                        "Ürün fotoğrafı yüklenemedi",
                        e
                    )
                }
            }
        }

        holder.itemView.setOnClickListener {
            onProductClick(product)
        }
    }

    override fun onViewRecycled(holder: ProductViewHolder) {
        holder.boundImagePath = null
        holder.productImageView.setImageDrawable(null)
        holder.productImageView.visibility = View.GONE
        super.onViewRecycled(holder)
    }

    override fun getItemCount(): Int {
        return productList.size
    }

    private fun formatDate(time: Long): String {
        val formatter =
            SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

        return formatter.format(Date(time))
    }

    private fun getExpiryStatus(expiryDate: Long): String {

        val zoneId = ZoneId.systemDefault()
        val today = LocalDate.now(zoneId)

        val expiry = Instant.ofEpochMilli(expiryDate)
            .atZone(zoneId)
            .toLocalDate()

        val daysDifference =
            ChronoUnit.DAYS.between(today, expiry)

        return when {
            daysDifference > 0 ->
                "$daysDifference gün kaldı"

            daysDifference == 0L ->
                "Bugün bitiyor"

            else ->
                "${-daysDifference} gün geçti"
        }
    }
}
