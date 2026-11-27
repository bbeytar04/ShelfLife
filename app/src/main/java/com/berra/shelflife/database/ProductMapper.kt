
package com.berra.shelflife.database

import com.berra.shelflife.model.Product
import com.berra.shelflife.model.ProductCategory
import com.berra.shelflife.model.ProductLocation

fun Product.toEntity(): ProductEntity {
    return ProductEntity(
        id = id,
        userId = userId,
        name = name,
        category = category.name,
        location = location.name,
        quantity = quantity,
        unit = unit,
        purchaseDate = purchaseDate,
        expiryDate = expiryDate,
        openedDate = openedDate,
        notes = notes,
        imageUrl = imageUrl,
        barcode = barcode,
        createdAt = createdAt,
        consumedAt = consumedAt,
        wastedAt = wastedAt,
        wasteReason = wasteReason
    )
}

fun ProductEntity.toProduct(): Product {
    return Product(
        id = id,
        userId = userId,
        name = name,
        category = ProductCategory.entries.firstOrNull {
            it.name == category
        } ?: ProductCategory.FOOD,
        location = ProductLocation.entries.firstOrNull {
            it.name == location
        } ?: ProductLocation.PANTRY,
        quantity = quantity,
        unit = unit,
        purchaseDate = purchaseDate,
        expiryDate = expiryDate,
        openedDate = openedDate,
        notes = notes,
        imageUrl = imageUrl,
        barcode = barcode,
        createdAt = createdAt,
        consumedAt = consumedAt,
        wastedAt = wastedAt,
        wasteReason = wasteReason
    )
}
