package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.MenuItemEntity
import com.example.data.local.StoreSettings
import com.example.data.local.StoreSettingsRepository
import com.example.data.model.FoodCategory
import com.example.data.model.OrderRecord
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.repository.CartLineItem
import com.example.data.repository.HalchalRepository
import com.example.util.Formatters
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab(val label: String) {
    MENU("Menu"),
    CART("Cart"),
    ORDERS("Orders"),
    OWNER("Owner")
}

enum class ReportPeriod(val label: String) {
    DAILY("Today"),
    WEEKLY("7 Days"),
    MONTHLY("30 Days")
}

data class SalesSummary(
    val todaySales: Int = 0,
    val todayOrdersCount: Int = 0,
    val pendingOrdersCount: Int = 0,
    val completedOrdersCount: Int = 0,
    val cashRevenue: Int = 0,
    val upiRevenue: Int = 0,
    val totalRevenue: Int = 0
)

data class PeriodReport(
    val period: ReportPeriod,
    val ordersCount: Int,
    val completedCount: Int,
    val revenue: Int,
    val cashAmount: Int,
    val upiAmount: Int,
    val topItems: List<Pair<String, Int>>
)

data class HalchalUiState(
    val selectedTab: AppTab = AppTab.MENU,
    val selectedCategory: FoodCategory = FoodCategory.ALL,
    val searchQuery: String = "",
    val menuItems: List<MenuItemEntity> = emptyList(),
    val filteredMenuItems: List<MenuItemEntity> = emptyList(),
    val cartItems: List<CartLineItem> = emptyList(),
    val cartItemQuantities: Map<Long, Int> = emptyMap(),
    val cartSubtotal: Int = 0,
    val cartCount: Int = 0,
    val orders: List<OrderRecord> = emptyList(),
    val settings: StoreSettings = StoreSettings(),
    val salesSummary: SalesSummary = SalesSummary(),
    val isPlacingOrder: Boolean = false,
    val lastPlacedOrderId: String? = null,
    val isOwnerUnlocked: Boolean = false,
    val unacknowledgedNewOrders: List<OrderRecord> = emptyList()
)

sealed interface UiEvent {
    data class ShowMessage(val message: String, val isError: Boolean = false) : UiEvent
    data class OrderPlaced(val orderId: String) : UiEvent
    data class NewOrderAlert(val order: OrderRecord) : UiEvent
}

class HalchalViewModel(
    private val repository: HalchalRepository,
    private val settingsRepository: StoreSettingsRepository
) : ViewModel() {

    private val selectedTab = MutableStateFlow(AppTab.MENU)
    private val selectedCategory = MutableStateFlow(FoodCategory.ALL)
    private val searchQuery = MutableStateFlow("")
    private val isPlacingOrder = MutableStateFlow(false)
    private val lastPlacedOrderId = MutableStateFlow<String?>(null)
    private val isOwnerUnlocked = MutableStateFlow(false)

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private val alertedOrderIds = mutableSetOf<String>()
    private var initialOrdersLoaded = false

    val uiState: StateFlow<HalchalUiState> = combine(
        selectedTab,
        selectedCategory,
        searchQuery,
        repository.menuItemsFlow,
        repository.cartItemsFlow,
        repository.ordersFlow,
        settingsRepository.settingsFlow,
        isPlacingOrder,
        lastPlacedOrderId,
        isOwnerUnlocked
    ) { values ->
        val tab = values[0] as AppTab
        val category = values[1] as FoodCategory
        val query = values[2] as String
        @Suppress("UNCHECKED_CAST")
        val menu = values[3] as List<MenuItemEntity>
        @Suppress("UNCHECKED_CAST")
        val cart = values[4] as List<CartLineItem>
        @Suppress("UNCHECKED_CAST")
        val orders = values[5] as List<OrderRecord>
        val settings = values[6] as StoreSettings
        val placing = values[7] as Boolean
        val lastId = values[8] as String?
        val unlocked = values[9] as Boolean

        val q = query.trim().lowercase()
        val filtered = menu.filter { item ->
            val catMatch = category == FoodCategory.ALL || item.category == category.key
            val queryMatch = q.isEmpty() ||
                item.name.lowercase().contains(q) ||
                item.description.lowercase().contains(q) ||
                FoodCategory.fromKey(item.category).displayName.lowercase().contains(q)
            catMatch && queryMatch
        }

        val qtyMap = cart.associate { it.menuItem.id to it.quantity }
        val subtotal = cart.sumOf { it.lineTotal }
        val count = cart.sumOf { it.quantity }

        val summary = computeSalesSummary(orders)
        val newPending = orders.filter { it.status == OrderStatus.NEW_ORDER && !it.ownerAcknowledged }

        HalchalUiState(
            selectedTab = tab,
            selectedCategory = category,
            searchQuery = query,
            menuItems = menu,
            filteredMenuItems = filtered,
            cartItems = cart,
            cartItemQuantities = qtyMap,
            cartSubtotal = subtotal,
            cartCount = count,
            orders = orders,
            settings = settings,
            salesSummary = summary,
            isPlacingOrder = placing,
            lastPlacedOrderId = lastId,
            isOwnerUnlocked = unlocked,
            unacknowledgedNewOrders = newPending
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = HalchalUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
        viewModelScope.launch {
            repository.ordersFlow.collect { orders ->
                if (!initialOrdersLoaded) {
                    initialOrdersLoaded = true
                    // Seed already-existing unacknowledged orders on startup? Keep them visible, alert if brand new on resume
                    orders.filter { it.status == OrderStatus.NEW_ORDER && !it.ownerAcknowledged }
                        .forEach { order ->
                            if (alertedOrderIds.add(order.orderId)) {
                                _events.tryEmit(UiEvent.NewOrderAlert(order))
                            }
                        }
                } else {
                    orders.filter { it.status == OrderStatus.NEW_ORDER && !it.ownerAcknowledged }
                        .forEach { order ->
                            if (alertedOrderIds.add(order.orderId)) {
                                _events.tryEmit(UiEvent.NewOrderAlert(order))
                            }
                        }
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        selectedTab.value = tab
    }

    fun selectCategory(category: FoodCategory) {
        selectedCategory.value = category
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun addToCart(item: MenuItemEntity) {
        if (!item.isAvailable) {
            _events.tryEmit(UiEvent.ShowMessage("${item.name} is currently out of stock.", isError = true))
            return
        }
        viewModelScope.launch {
            repository.addToCart(item.id)
        }
    }

    fun decrementCart(menuItemId: Long) {
        viewModelScope.launch {
            repository.decrementCart(menuItemId)
        }
    }

    fun removeFromCart(menuItemId: Long) {
        viewModelScope.launch {
            repository.removeFromCart(menuItemId)
        }
    }

    fun clearCart() {
        viewModelScope.launch {
            repository.clearCart()
        }
    }

    fun placeOrder(
        customerName: String,
        mobileNumber: String,
        orderType: OrderType,
        deliveryAddress: String,
        specialInstructions: String,
        paymentMethod: PaymentMethod,
        transactionId: String
    ) {
        if (isPlacingOrder.value) return
        val snapshot = uiState.value
        if (!snapshot.settings.isStoreOpen) {
            _events.tryEmit(UiEvent.ShowMessage("HALCHAL is currently closed. Please check back soon!", isError = true))
            return
        }
        if (snapshot.cartItems.isEmpty()) {
            _events.tryEmit(UiEvent.ShowMessage("Your cart is empty.", isError = true))
            return
        }

        viewModelScope.launch {
            isPlacingOrder.value = true
            try {
                val result = repository.placeOrder(
                    customerName = customerName,
                    mobileNumber = mobileNumber,
                    orderType = orderType,
                    deliveryAddress = deliveryAddress,
                    specialInstructions = specialInstructions,
                    paymentMethod = paymentMethod,
                    transactionId = transactionId,
                    cartSnapshot = snapshot.cartItems
                )
                result.onSuccess { order ->
                    lastPlacedOrderId.value = order.orderId
                    _events.tryEmit(UiEvent.OrderPlaced(order.orderId))
                    selectedTab.value = AppTab.ORDERS
                }.onFailure { err ->
                    _events.tryEmit(UiEvent.ShowMessage(err.message ?: "Could not place order.", isError = true))
                }
            } finally {
                isPlacingOrder.value = false
            }
        }
    }

    fun clearLastPlacedOrderBanner() {
        lastPlacedOrderId.value = null
    }

    fun setupOwnerPin(pin: String, confirmPin: String) {
        if (pin.length < 4 || pin.any { !it.isDigit() }) {
            _events.tryEmit(UiEvent.ShowMessage("PIN must be 4 to 6 digits.", isError = true))
            return
        }
        if (pin != confirmPin) {
            _events.tryEmit(UiEvent.ShowMessage("PINs do not match.", isError = true))
            return
        }
        viewModelScope.launch {
            settingsRepository.setOwnerPin(pin)
            isOwnerUnlocked.value = true
            _events.tryEmit(UiEvent.ShowMessage("Owner PIN set & Dashboard unlocked!"))
        }
    }

    fun loginOwner(pin: String) {
        if (pin.isBlank()) {
            _events.tryEmit(UiEvent.ShowMessage("Please enter your Owner PIN.", isError = true))
            return
        }
        viewModelScope.launch {
            val valid = settingsRepository.verifyOwnerPin(pin)
            if (valid) {
                isOwnerUnlocked.value = true
            } else {
                _events.tryEmit(UiEvent.ShowMessage("Incorrect Owner PIN.", isError = true))
            }
        }
    }

    fun lockOwnerDashboard() {
        isOwnerUnlocked.value = false
    }

    fun updateOrderStatus(orderId: String, status: OrderStatus) {
        viewModelScope.launch {
            repository.updateOrderStatus(orderId, status)
            _events.tryEmit(UiEvent.ShowMessage("Order $orderId marked as ${status.displayName}"))
        }
    }

    fun markPaymentPaid(orderId: String, methodLabel: String) {
        viewModelScope.launch {
            repository.updatePaymentStatus(orderId, PaymentStatus.PAID)
            _events.tryEmit(UiEvent.ShowMessage("$methodLabel verified as PAID for $orderId"))
        }
    }

    fun toggleStoreOpen() {
        val next = !uiState.value.settings.isStoreOpen
        viewModelScope.launch {
            settingsRepository.setStoreOpen(next)
            _events.tryEmit(
                UiEvent.ShowMessage(if (next) "HALCHAL is now OPEN for orders!" else "HALCHAL marked CLOSED.")
            )
        }
    }

    fun updateMerchantUpi(upiId: String, merchantName: String) {
        if (!upiId.contains("@") || upiId.trim().length < 5) {
            _events.tryEmit(UiEvent.ShowMessage("Enter a valid UPI ID (e.g. halchal@okaxis).", isError = true))
            return
        }
        viewModelScope.launch {
            settingsRepository.updateMerchantUpi(upiId, merchantName)
            _events.tryEmit(UiEvent.ShowMessage("Merchant UPI settings saved."))
        }
    }

    fun saveMenuItem(
        existingId: Long?,
        name: String,
        description: String,
        category: FoodCategory,
        priceText: String,
        isEggItem: Boolean,
        isAvailable: Boolean
    ) {
        val price = priceText.trim().toIntOrNull()
        if (price == null || price <= 0) {
            _events.tryEmit(UiEvent.ShowMessage("Enter a valid price in ₹.", isError = true))
            return
        }
        viewModelScope.launch {
            val res = repository.saveMenuItem(
                existingId = existingId,
                name = name,
                description = description,
                category = category,
                price = price,
                isEggItem = isEggItem,
                isAvailable = isAvailable
            )
            res.onSuccess {
                _events.tryEmit(
                    UiEvent.ShowMessage(if (existingId == null) "Added $name to menu!" else "Updated $name!")
                )
            }.onFailure {
                _events.tryEmit(UiEvent.ShowMessage(it.message ?: "Failed to save item.", isError = true))
            }
        }
    }

    fun toggleItemAvailability(item: MenuItemEntity) {
        viewModelScope.launch {
            repository.toggleMenuItemAvailability(item)
        }
    }

    fun deleteMenuItem(item: MenuItemEntity) {
        viewModelScope.launch {
            repository.deleteMenuItem(item.id)
            _events.tryEmit(UiEvent.ShowMessage("Removed ${item.name} from menu."))
        }
    }

    fun computePeriodReport(period: ReportPeriod, orders: List<OrderRecord>): PeriodReport {
        val cutoff = when (period) {
            ReportPeriod.DAILY -> Formatters.startOfTodayMillis()
            ReportPeriod.WEEKLY -> Formatters.startOfDaysAgoMillis(6)
            ReportPeriod.MONTHLY -> Formatters.startOfDaysAgoMillis(29)
        }
        val windowOrders = orders.filter { it.createdAt >= cutoff && it.status != OrderStatus.CANCELLED }
        val completed = windowOrders.count { it.status == OrderStatus.COMPLETED }
        val revenue = windowOrders.sumOf { it.totalAmount }
        val cash = windowOrders.filter { it.paymentMethod == PaymentMethod.CASH_ON_COUNTER }.sumOf { it.totalAmount }
        val upi = windowOrders.filter { it.paymentMethod != PaymentMethod.CASH_ON_COUNTER }.sumOf { it.totalAmount }

        val itemCounts = mutableMapOf<String, Int>()
        windowOrders.forEach { order ->
            order.items.forEach { line ->
                itemCounts[line.name] = (itemCounts[line.name] ?: 0) + line.quantity
            }
        }
        val topItems = itemCounts.entries
            .sortedByDescending { it.value }
            .take(5)
            .map { it.key to it.value }

        return PeriodReport(
            period = period,
            ordersCount = windowOrders.size,
            completedCount = completed,
            revenue = revenue,
            cashAmount = cash,
            upiAmount = upi,
            topItems = topItems
        )
    }

    private fun computeSalesSummary(orders: List<OrderRecord>): SalesSummary {
        val todayStart = Formatters.startOfTodayMillis()
        val activeOrders = orders.filter { it.status != OrderStatus.CANCELLED }
        val todayOrders = activeOrders.filter { it.createdAt >= todayStart }
        val pending = orders.count {
            it.status == OrderStatus.NEW_ORDER ||
                it.status == OrderStatus.ACCEPTED ||
                it.status == OrderStatus.PREPARING ||
                it.status == OrderStatus.READY
        }
        val completed = orders.count { it.status == OrderStatus.COMPLETED }
        val cash = activeOrders.filter { it.paymentMethod == PaymentMethod.CASH_ON_COUNTER }.sumOf { it.totalAmount }
        val upi = activeOrders.filter { it.paymentMethod != PaymentMethod.CASH_ON_COUNTER }.sumOf { it.totalAmount }

        return SalesSummary(
            todaySales = todayOrders.sumOf { it.totalAmount },
            todayOrdersCount = todayOrders.size,
            pendingOrdersCount = pending,
            completedOrdersCount = completed,
            cashRevenue = cash,
            upiRevenue = upi,
            totalRevenue = activeOrders.sumOf { it.totalAmount }
        )
    }
}
