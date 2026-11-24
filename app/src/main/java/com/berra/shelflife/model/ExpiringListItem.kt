package com.berra.shelflife.model

sealed class ExpiringListItem {

    data class Header(
        val title: String
    ) : ExpiringListItem()

    data class ProductItem(
        val product: Product
    ) : ExpiringListItem()
}