package com.productratelist.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Only the five business fields + sync bookkeeping (id, updatedAt, isDeleted). */
@Entity(tableName = "products")
data class Product(
    @PrimaryKey val id: String,
    val name: String,
    val company: String,
    val purchaseRate: Double,
    val saleRate: Double,
    val unitCartonRate: Double,
    val updatedAt: Long,
    val isDeleted: Boolean = false
)
