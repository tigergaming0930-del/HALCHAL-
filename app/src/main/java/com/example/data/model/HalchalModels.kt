package com.example.data.model

import androidx.annotation.DrawableRes
import com.example.R

enum class FoodCategory(val displayName: String, val key: String) {
    ALL("All", "ALL"),
    PATTIES("Patties", "PATTIES"),
    CHOWMEIN("Chowmein", "CHOWMEIN"),
    EGG("Egg", "EGG"),
    MOMOS("Momos", "MOMOS"),
    FINGER_CHIPS("Finger Chips", "FINGER_CHIPS");

    companion object {
        fun fromKey(key: String): FoodCategory =
            entries.firstOrNull { it.key == key } ?: PATTIES

        val editableCategories: List<FoodCategory>
            get() = entries.filter { it != ALL }
    }
}

enum class OrderType(val displayName: String) {
    TAKEAWAY("Takeaway"),
    DELIVERY("Delivery");

    companion object {
        fun fromName(raw: String): OrderType =
            entries.firstOrNull { it.name == raw } ?: TAKEAWAY
    }
}

enum class OrderStatus(val displayName: String, val stepIndex: Int) {
    NEW_ORDER("New Order", 0),
    ACCEPTED("Accepted", 1),
    PREPARING("Preparing", 2),
    READY("Ready", 3),
    COMPLETED("Completed", 4),
    CANCELLED("Cancelled", -1);

    companion object {
        fun fromName(raw: String): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: NEW_ORDER
    }
}

enum class PaymentMethod(val displayName: String) {
    CASH_ON_COUNTER("Cash on Counter"),
    UPI("UPI Payment"),
    QR_CODE("QR Code Payment");

    companion object {
        fun fromName(raw: String): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: CASH_ON_COUNTER
    }
}

enum class PaymentStatus(val displayName: String) {
    UNPAID("Unpaid"),
    VERIFICATION_PENDING("Pending Verification"),
    PAID("Paid");

    companion object {
        fun fromName(raw: String): PaymentStatus =
            entries.firstOrNull { it.name == raw } ?: UNPAID
    }
}

data class OrderLineItem(
    val menuItemId: Long,
    val name: String,
    val price: Int,
    val quantity: Int,
    val isEggItem: Boolean = false
) {
    val lineTotal: Int get() = price * quantity
}

data class OrderRecord(
    val orderId: String,
    val customerName: String,
    val mobileNumber: String,
    val orderType: OrderType,
    val deliveryAddress: String,
    val specialInstructions: String,
    val items: List<OrderLineItem>,
    val subtotal: Int,
    val deliveryFee: Int,
    val totalAmount: Int,
    val status: OrderStatus,
    val paymentMethod: PaymentMethod,
    val paymentStatus: PaymentStatus,
    val transactionId: String,
    val ownerAcknowledged: Boolean,
    val createdAt: Long,
    val updatedAt: Long
)

@DrawableRes
fun foodDrawableForKey(imageKey: String): Int = when (imageKey) {
    "PATTIES" -> R.drawable.img_food_patties
    "CHOWMEIN" -> R.drawable.img_food_chowmein
    "EGG" -> R.drawable.img_food_egg
    "MOMOS" -> R.drawable.img_food_momos
    "FINGER_CHIPS" -> R.drawable.img_food_chips
    else -> R.drawable.img_food_patties
}
