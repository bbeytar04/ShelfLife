
package com.berra.shelflife.adapter

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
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

        val categoryName = when (product.category.name) {
            "FOOD" -> "Gıda"
            "COSMETIC" -> "Kozmetik"
            "CLEANING" -> "Temizlik"
            else -> product.category.name
        }

        val locationName = when (product.location.name) {
            "FRIDGE" -> "Buzdolabı"
            "FREEZER" -> "Dondurucu"
            "PANTRY" -> "Kiler"
            "BATHROOM" -> "Banyo"
            else -> product.location.name
        }

        holder.categoryTextView.text = "Kategori: $categoryName"
        holder.locationTextView.text = "Konum: $locationName"

        val label: String
        val foreground: Int
        val background: Int

        when {
            product.wastedAt != null -> {
                holder.expiryDateTextView.text =
                    "İsraf edildi: ${formatDate(product.wastedAt)}"

                label = "✕ İsraf Edildi"
                foreground = Color.rgb(180, 63, 71)
                background = Color.rgb(251, 226, 227)
            }

            product.consumedAt != null -> {
                holder.expiryDateTextView.text =
                    "Tüketildi: ${formatDate(product.consumedAt)}"

                label = "✓ Tüketildi"
                foreground = Color.rgb(37, 118, 77)
                background = Color.rgb(221, 244, 231)
            }

            else -> {
                holder.expiryDateTextView.text =
                    "Son kullanma: ${formatDate(product.expiryDate)}"

                val days = ChronoUnit.DAYS.between(
                    LocalDate.now(ZoneId.systemDefault()),
                    Instant.ofEpochMilli(product.expiryDate)
                        .atZone(ZoneId.systemDefault())
                        .toLocalDate()
                )

                label = when {
                    days > 0 -> "$days gün kaldı"
                    days == 0L -> "Bugün bitiyor"
                    else -> "${-days} gün geçti"
                }

                when {
                    days < 0 -> {
                        foreground = Color.rgb(180, 63, 71)
                        background = Color.rgb(251, 226, 227)
                    }

                    days <= 7 -> {
                        foreground = Color.rgb(154, 101, 0)
                        background = Color.rgb(255, 240, 206)
                    }

                    else -> {
                        foreground = Color.rgb(37, 118, 77)
                        background = Color.rgb(221, 244, 231)
                    }
                }
            }
        }

        holder.expiryStatusTextView.text = label
        holder.expiryStatusTextView.setTextColor(foreground)

        holder.expiryStatusTextView.background =
            GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius =
                    10f * holder.itemView.resources.displayMetrics.density
                setColor(background)
            }

        // Önce eski fotoğrafı temizle.
        holder.productImageView.clearAnimation()
        holder.productImageView.setImageDrawable(null)
        holder.productImageView.visibility = View.GONE

        val imagePath = product.imagePath
            ?.takeIf { it.isNotBlank() }

        holder.boundImagePath = imagePath

        if (imagePath != null) {
            val lifecycleOwner =
                holder.itemView.context as? LifecycleOwner

            lifecycleOwner?.lifecycleScope?.launch {
                try {
                    val imageUrl =
                        SupabaseImageService.getImageUrl(imagePath)

                    if (holder.boundImagePath == imagePath) {
                        holder.productImageView.visibility =
                            View.VISIBLE

                        holder.productImageView.load(imageUrl) {
                            crossfade(true)
                        }
                    }
                } catch (e: Exception) {
                    if (holder.boundImagePath == imagePath) {
                        holder.productImageView.visibility =
                            View.GONE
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

    override fun getItemCount(): Int = productList.size

    private fun formatDate(time: Long): String =
        SimpleDateFormat(
            "dd/MM/yyyy",
            Locale.getDefault()
        ).format(Date(time))
}
