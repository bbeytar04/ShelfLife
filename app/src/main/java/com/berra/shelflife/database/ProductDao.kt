
package com.berra.shelflife.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

@Dao
interface ProductDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducts(products: List<ProductEntity>)

    @Query("SELECT * FROM products WHERE userId = :userId")
    suspend fun getProductsByUser(userId: String): List<ProductEntity>

    @Query("DELETE FROM products WHERE userId = :userId")
    suspend fun deleteProductsByUser(userId: String)

    @Query("DELETE FROM products WHERE userId = :userId AND id = :productId")
    suspend fun deleteProduct(userId: String, productId: String)


    @Transaction
    suspend fun replaceProductsForUser(
        userId: String,
        products: List<ProductEntity>
    ) {
        deleteProductsByUser(userId)
        insertProducts(products)
    }

}
