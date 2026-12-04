package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "menu_items")
data class MenuItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val description: String,
    val category: String,
    val price: Int,
    val imageKey: String,
    val isEggItem: Boolean = false,
    val isAvailable: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "cart_items")
data class CartItemEntity(
    @PrimaryKey val menuItemId: Long,
    val quantity: Int
)

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey val orderId: String,
    val customerName: String,
    val mobileNumber: String,
    val orderType: String,
    val deliveryAddress: String,
    val specialInstructions: String,
    val itemsJson: String,
    val subtotal: Int,
    val deliveryFee: Int,
    val totalAmount: Int,
    val status: String,
    val paymentMethod: String,
    val paymentStatus: String,
    val transactionId: String,
    val ownerAcknowledged: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
