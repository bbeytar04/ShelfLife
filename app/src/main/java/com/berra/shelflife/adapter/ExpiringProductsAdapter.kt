package com.berra.shelflife.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.berra.shelflife.R
import com.berra.shelflife.model.ExpiringListItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.Calendar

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

        return if (viewType == TYPE_HEADER) {

            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_expiring_header, parent, false)

            HeaderViewHolder(view)

        } else {

            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_expiring_product, parent, false)

            ProductViewHolder(view)
        }
    }

    override fun onBindViewHolder(
        holder: RecyclerView.ViewHolder,
        position: Int
    ) {
        when (val item = items[position]) {

            is ExpiringListItem.Header -> {
                (holder as HeaderViewHolder).bind(item)
            }

            is ExpiringListItem.ProductItem -> {
                (holder as ProductViewHolder).bind(item)
            }
        }
    }

    override fun getItemCount(): Int {
        return items.size
    }

    class HeaderViewHolder(
        itemView: View
    ) : RecyclerView.ViewHolder(itemView) {

        private val textGroupTitle: TextView =
            itemView.findViewById(R.id.textGroupTitle)

        fun bind(item: ExpiringListItem.Header) {
            textGroupTitle.text = item.title
        }
    }

    class ProductViewHolder(
        itemView: View
    ) : RecyclerView.ViewHolder(itemView) {

        private val textName: TextView =
            itemView.findViewById(R.id.textExpiringProductName)

        private val textDate: TextView =
            itemView.findViewById(R.id.textExpiringProductDate)

        private val textStatus: TextView =
            itemView.findViewById(R.id.textExpiringProductStatus)

        fun bind(item: ExpiringListItem.ProductItem) {

            val product = item.product

            textName.text = product.name

            val dateFormat =
                SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

            textDate.text =
                "Son kullanma: ${dateFormat.format(Date(product.expiryDate))}"

            val calendar = Calendar.getInstance()

            calendar.set(Calendar.HOUR_OF_DAY, 0)
            calendar.set(Calendar.MINUTE, 0)
            calendar.set(Calendar.SECOND, 0)
            calendar.set(Calendar.MILLISECOND, 0)

            val today = calendar.timeInMillis

            val daysDifference = TimeUnit.MILLISECONDS.toDays(
                product.expiryDate - today
            )

            textStatus.text = when {
                daysDifference < 0 ->
                    "${-daysDifference} gün geçti"

                daysDifference == 0L ->
                    "Bugün bitiyor"

                else ->
                    "$daysDifference gün kaldı"
            }
        }
    }
}