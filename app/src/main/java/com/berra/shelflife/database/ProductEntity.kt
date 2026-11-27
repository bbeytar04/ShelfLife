
package com.berra.shelflife.database

import androidx.room.Entity

@Entity(
    tableName = "products",
    primaryKeys = ["userId", "id"]
)
data class ProductEntity(
    val id: String,
    val userId: String,
    val name: String,
    val category: String,
    val location: String,
    val quantity: Double,
    val unit: String,
    val purchaseDate: Long?,
    val expiryDate: Long,
    val openedDate: Long?,
    val notes: String,
    val imageUrl: String?,
    val barcode: String?,
    val createdAt: Long,
    val consumedAt: Long? = null,
    val wastedAt: Long? = null,
    val wasteReason: String? = null
)
