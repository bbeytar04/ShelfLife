
package com.berra.shelflife.adapter

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.berra.shelflife.R
import com.berra.shelflife.model.ExpiringListItem
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Date
import java.util.Locale

class ExpiringProductsAdapter(
    private val items: List<ExpiringListItem>
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    companion object {
        private const val TYPE_HEADER = 0
        private const val TYPE_PRODUCT = 1
    }

    override fun getItemViewType(position: Int): Int {
        return when (items[position]) {
            is ExpiringListItem.Header -> TYPE_HEADER
            is ExpiringListItem.ProductItem -> TYPE_PRODUCT
        }
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): RecyclerView.ViewHolder {

        val inflater = LayoutInflater.from(parent.context)

        return if (viewType == TYPE_HEADER) {
            HeaderViewHolder(
                inflater.inflate(
                    R.layout.item_expiring_header,
                    parent,
                    false
                )
            )
        } else {
            ProductViewHolder(
                inflater.inflate(
                    R.layout.item_expiring_product,
                    parent,
                    false
                )
            )
        }
    }

    override fun onBindViewHolder(
        holder: RecyclerView.ViewHolder,
        position: Int
    ) {
        when (val item = items[position]) {
            is ExpiringListItem.Header ->
                (holder as HeaderViewHolder).bind(item)

            is ExpiringListItem.ProductItem ->
                (holder as ProductViewHolder).bind(item)
        }
    }

    override fun getItemCount(): Int = items.size

    class HeaderViewHolder(
        itemView: View
    ) : RecyclerView.ViewHolder(itemView) {

        private val textGroupTitle =
            itemView.findViewById<TextView>(
                R.id.textGroupTitle
            )

        fun bind(item: ExpiringListItem.Header) {
            textGroupTitle.text = item.title
        }
    }

    class ProductViewHolder(
        itemView: View
    ) : RecyclerView.ViewHolder(itemView) {

        private val textName =
            itemView.findViewById<TextView>(
                R.id.textExpiringProductName
            )

        private val textDate =
            itemView.findViewById<TextView>(
                R.id.textExpiringProductDate
            )

        private val textStatus =
            itemView.findViewById<TextView>(
                R.id.textExpiringProductStatus
            )

        fun bind(item: ExpiringListItem.ProductItem) {

            val product = item.product

            textName.text = product.name

            val dateFormat = SimpleDateFormat(
                "dd/MM/yyyy",
                Locale.getDefault()
            )

            textDate.text =
                "Son kullanma: ${
                    dateFormat.format(Date(product.expiryDate))
                }"

            val today = LocalDate.now(
                ZoneId.systemDefault()
            )

            val expiryDate =
                Instant.ofEpochMilli(product.expiryDate)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDate()

            val daysDifference =
                ChronoUnit.DAYS.between(
                    today,
                    expiryDate
                )

            val foregroundColor: Int
            val backgroundColor: Int

            when {
                daysDifference < 0 -> {
                    textStatus.text =
                        "${-daysDifference} gün geçti"

                    foregroundColor = Color.rgb(180, 63, 71)
                    backgroundColor = Color.rgb(251, 226, 227)
                }

                daysDifference == 0L -> {
                    textStatus.text = "Bugün bitiyor"

                    foregroundColor = Color.rgb(180, 63, 71)
                    backgroundColor = Color.rgb(251, 226, 227)
                }

                daysDifference <= 3 -> {
                    textStatus.text =
                        "$daysDifference gün kaldı"

                    foregroundColor = Color.rgb(154, 101, 0)
                    backgroundColor = Color.rgb(255, 240, 206)
                }

                daysDifference <= 7 -> {
                    textStatus.text =
                        "$daysDifference gün kaldı"

                    foregroundColor = Color.rgb(154, 101, 0)
                    backgroundColor = Color.rgb(255, 240, 206)
                }

                else -> {
                    textStatus.text =
                        "$daysDifference gün kaldı"

                    foregroundColor = Color.rgb(37, 118, 77)
                    backgroundColor = Color.rgb(221, 244, 231)
                }
            }

            textStatus.setTextColor(foregroundColor)

            textStatus.background =
                GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius =
                        12f * itemView.resources.displayMetrics.density
                    setColor(backgroundColor)
                }
        }
    }
}
