package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.CartItemEntity
import com.example.data.local.HalchalDatabase
import com.example.data.local.MenuItemEntity
import com.example.data.local.OrderEntity
import com.example.data.local.SeedCatalog
import com.example.data.local.StoreSettingsRepository
import com.example.data.model.FoodCategory
import com.example.data.model.OrderLineItem
import com.example.data.model.OrderRecord
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

data class CartLineItem(
    val menuItem: MenuItemEntity,
    val quantity: Int
) {
    val lineTotal: Int get() = menuItem.price * quantity
}

class HalchalRepository(
    private val db: HalchalDatabase,
    private val settingsRepo: StoreSettingsRepository
) {
    private val menuDao = db.menuDao()
    private val cartDao = db.cartDao()
    private val orderDao = db.orderDao()

    val menuItemsFlow: Flow<List<MenuItemEntity>> = menuDao.observeAllMenuItems()

    val cartItemsFlow: Flow<List<CartLineItem>> = combine(
        menuDao.observeAllMenuItems(),
        cartDao.observeCartItems()
    ) { menu, cart ->
        val menuById = menu.associateBy { it.id }
        cart.mapNotNull { cartEntity ->
            val item = menuById[cartEntity.menuItemId]
            if (item != null && cartEntity.quantity > 0) {
                CartLineItem(menuItem = item, quantity = cartEntity.quantity)
            } else {
                null
            }
        }
    }

    val ordersFlow: Flow<List<OrderRecord>> = orderDao.observeAllOrders().map { entities ->
        entities.map { it.toOrderRecord() }
    }

    suspend fun ensureSeeded() {
        if (menuDao.getCount() == 0) {
            menuDao.insertAll(SeedCatalog.initialMenuItems())
        }
    }

    suspend fun addToCart(menuItemId: Long) {
        val existing = cartDao.getCartItem(menuItemId)
        val nextQty = (existing?.quantity ?: 0) + 1
        cartDao.upsert(CartItemEntity(menuItemId = menuItemId, quantity = nextQty))
    }

    suspend fun decrementCart(menuItemId: Long) {
        val existing = cartDao.getCartItem(menuItemId) ?: return
        if (existing.quantity <= 1) {
            cartDao.deleteByMenuItemId(menuItemId)
        } else {
            cartDao.upsert(existing.copy(quantity = existing.quantity - 1))
        }
    }

    suspend fun removeFromCart(menuItemId: Long) {
        cartDao.deleteByMenuItemId(menuItemId)
    }

    suspend fun clearCart() {
        cartDao.clearCart()
    }

    suspend fun placeOrder(
        customerName: String,
        mobileNumber: String,
        orderType: OrderType,
        deliveryAddress: String,
        specialInstructions: String,
        paymentMethod: PaymentMethod,
        transactionId: String,
        cartSnapshot: List<CartLineItem>
    ): Result<OrderRecord> {
        return try {
            require(cartSnapshot.isNotEmpty()) { "Your cart is empty." }
            require(customerName.trim().length >= 2) { "Please enter your name." }
            val cleanMobile = mobileNumber.filter { it.isDigit() }
            require(cleanMobile.length == 10) { "Please enter a valid 10-digit mobile number." }
            if (orderType == OrderType.DELIVERY) {
                require(deliveryAddress.trim().length >= 5) { "Please enter a complete delivery address." }
            }
            if (paymentMethod == PaymentMethod.UPI || paymentMethod == PaymentMethod.QR_CODE) {
                require(transactionId.trim().length >= 6) {
                    "Please enter your UPI Transaction / UTR ID (min 6 characters) after completing payment so the owner can verify it."
                }
            }

            val seq = settingsRepo.allocateOrderNumber()
            val generatedOrderId = "HL-$seq"
            val now = System.currentTimeMillis()
            val subtotal = cartSnapshot.sumOf { it.lineTotal }
            val deliveryFee = 0
            val total = subtotal + deliveryFee

            val initialPaymentStatus = when (paymentMethod) {
                PaymentMethod.CASH_ON_COUNTER -> PaymentStatus.UNPAID
                PaymentMethod.UPI, PaymentMethod.QR_CODE -> PaymentStatus.VERIFICATION_PENDING
            }

            val lineItems = cartSnapshot.map {
                OrderLineItem(
                    menuItemId = it.menuItem.id,
                    name = it.menuItem.name,
                    price = it.menuItem.price,
                    quantity = it.quantity,
                    isEggItem = it.menuItem.isEggItem
                )
            }

            val entity = OrderEntity(
                orderId = generatedOrderId,
                customerName = customerName.trim(),
                mobileNumber = cleanMobile,
                orderType = orderType.name,
                deliveryAddress = if (orderType == OrderType.DELIVERY) deliveryAddress.trim() else "",
                specialInstructions = specialInstructions.trim(),
                itemsJson = serializeLineItems(lineItems),
                subtotal = subtotal,
                deliveryFee = deliveryFee,
                totalAmount = total,
                status = OrderStatus.NEW_ORDER.name,
                paymentMethod = paymentMethod.name,
                paymentStatus = initialPaymentStatus.name,
                transactionId = transactionId.trim(),
                ownerAcknowledged = false,
                createdAt = now,
                updatedAt = now
            )

            db.withTransaction {
                orderDao.insertOrder(entity)
                cartDao.clearCart()
            }

            Result.success(entity.toOrderRecord())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(orderId: String, status: OrderStatus) {
        val acknowledged = status != OrderStatus.NEW_ORDER
        orderDao.updateOrderStatus(
            orderId = orderId,
            status = status.name,
            acknowledged = acknowledged,
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun updatePaymentStatus(orderId: String, paymentStatus: PaymentStatus) {
        orderDao.updatePaymentStatus(
            orderId = orderId,
            paymentStatus = paymentStatus.name,
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun saveMenuItem(
        existingId: Long?,
        name: String,
        description: String,
        category: FoodCategory,
        price: Int,
        isEggItem: Boolean,
        isAvailable: Boolean
    ): Result<Unit> {
        return try {
            require(name.trim().isNotBlank()) { "Item name cannot be empty." }
            require(price > 0) { "Price must be greater than ₹0." }
            val resolvedCategory = if (category == FoodCategory.ALL) FoodCategory.PATTIES else category
            val item = MenuItemEntity(
                id = existingId ?: 0L,
                name = name.trim(),
                description = description.trim().ifBlank { "Freshly prepared ${name.trim()} at Halchal." },
                category = resolvedCategory.key,
                price = price,
                imageKey = resolvedCategory.key,
                isEggItem = isEggItem,
                isAvailable = isAvailable
            )
            if (existingId != null && existingId > 0L) {
                menuDao.update(item)
            } else {
                menuDao.insert(item)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateMenuItemPrice(item: MenuItemEntity, newPrice: Int) {
        if (newPrice > 0) {
            menuDao.update(item.copy(price = newPrice))
        }
    }

    suspend fun toggleMenuItemAvailability(item: MenuItemEntity) {
        menuDao.update(item.copy(isAvailable = !item.isAvailable))
    }

    suspend fun deleteMenuItem(itemId: Long) {
        db.withTransaction {
            cartDao.deleteByMenuItemId(itemId)
            menuDao.deleteById(itemId)
        }
    }

    private fun serializeLineItems(items: List<OrderLineItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("menuItemId", item.menuItemId)
                    put("name", item.name)
                    put("price", item.price)
                    put("quantity", item.quantity)
                    put("isEggItem", item.isEggItem)
                }
            )
        }
        return arr.toString()
    }

    private fun deserializeLineItems(json: String): List<OrderLineItem> {
        return try {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        OrderLineItem(
                            menuItemId = obj.optLong("menuItemId", 0L),
                            name = obj.optString("name", "Food Item"),
                            price = obj.optInt("price", 0),
                            quantity = obj.optInt("quantity", 1),
                            isEggItem = obj.optBoolean("isEggItem", false)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun OrderEntity.toOrderRecord(): OrderRecord = OrderRecord(
        orderId = orderId,
        customerName = customerName,
        mobileNumber = mobileNumber,
        orderType = OrderType.fromName(orderType),
        deliveryAddress = deliveryAddress,
        specialInstructions = specialInstructions,
        items = deserializeLineItems(itemsJson),
        subtotal = subtotal,
        deliveryFee = deliveryFee,
        totalAmount = totalAmount,
        status = OrderStatus.fromName(status),
        paymentMethod = PaymentMethod.fromName(paymentMethod),
        paymentStatus = PaymentStatus.fromName(paymentStatus),
        transactionId = transactionId,
        ownerAcknowledged = ownerAcknowledged,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}
