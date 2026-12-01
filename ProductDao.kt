package com.productratelist.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class ProductDao {

    @Query(
        "SELECT * FROM products WHERE isDeleted = 0 AND " +
            "(name LIKE :q OR company LIKE :q) ORDER BY name COLLATE NOCASE"
    )
    abstract fun search(q: String): Flow<List<Product>>

    @Query("SELECT COUNT(*) FROM products WHERE isDeleted = 0")
    abstract fun count(): Flow<Int>

    /** Includes deleted rows (tombstones) so deletions can sync too. */
    @Query("SELECT * FROM products")
    abstract suspend fun all(): List<Product>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsert(p: Product)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertAll(list: List<Product>)

    @Query("UPDATE products SET isDeleted = 1, updatedAt = :time WHERE id = :id")
    abstract suspend fun softDelete(id: String, time: Long)

    @Query("DELETE FROM products")
    abstract suspend fun clear()

    @Transaction
    open suspend fun replaceAll(list: List<Product>) {
        clear()
        upsertAll(list)
    }
}
