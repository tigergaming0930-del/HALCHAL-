package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.HalchalDatabase
import com.example.data.local.StoreSettingsRepository
import com.example.data.model.OrderStatus
import com.example.data.repository.HalchalRepository
import com.example.ui.AppTab
import com.example.ui.HalchalViewModel
import com.example.ui.UiEvent
import com.example.ui.screens.CartAndCheckoutScreen
import com.example.ui.screens.MenuScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.OwnerScreen
import com.example.ui.theme.CardWhite
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.HalchalOrangeRed
import com.example.ui.theme.HalchalOrangeSoft
import com.example.ui.theme.HalchalTheme
import com.example.ui.theme.StatusClosedRed
import com.example.util.OrderAlertHelper

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        OrderAlertHelper.ensureNotificationChannel(this)

        setContent {
            HalchalTheme {
                HalchalAppRoot()
            }
        }
    }
}

@Composable
fun HalchalAppRoot() {
    val context = LocalContext.current
    val viewModel: HalchalViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = HalchalDatabase.getInstance(app)
                val settingsRepo = StoreSettingsRepository(app)
                val repo = HalchalRepository(db, settingsRepo)
                HalchalViewModel(repo, settingsRepo)
            }
        }
    )

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(event.message)
                }
                is UiEvent.OrderPlaced -> {
                    snackbarHostState.showSnackbar("Order ${event.orderId} placed successfully!")
                }
                is UiEvent.NewOrderAlert -> {
                    OrderAlertHelper.triggerVibrationAlert(context)
                    OrderAlertHelper.postSilentOrderNotification(context, event.order)
                }
            }
        }
    }

    if (state.selectedTab != AppTab.MENU) {
        BackHandler { viewModel.selectTab(AppTab.MENU) }
    }

    val activeOrdersCount = remember(state.orders) {
        state.orders.count {
            it.status != OrderStatus.COMPLETED && it.status != OrderStatus.CANCELLED
        }
    }
    val pendingOwnerCount = state.unacknowledgedNewOrders.size

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = CreamBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = Color(0xFF1F1612),
                    contentColor = Color.White,
                    actionColor = HalchalOrangeRed
                )
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = CardWhite,
                tonalElevation = 6.dp
            ) {
                AppTab.entries.forEach { tab ->
                    val selected = state.selectedTab == tab
                    val activeIcon = when (tab) {
                        AppTab.MENU -> Icons.Rounded.RestaurantMenu
                        AppTab.CART -> Icons.Rounded.ShoppingCart
                        AppTab.ORDERS -> Icons.Rounded.ReceiptLong
                        AppTab.OWNER -> Icons.Rounded.Storefront
                    }
                    val inactiveIcon = when (tab) {
                        AppTab.MENU -> Icons.Outlined.RestaurantMenu
                        AppTab.CART -> Icons.Outlined.ShoppingCart
                        AppTab.ORDERS -> Icons.Outlined.ReceiptLong
                        AppTab.OWNER -> Icons.Outlined.Storefront
                    }
                    val badgeCount = when (tab) {
                        AppTab.CART -> state.cartCount
                        AppTab.ORDERS -> activeOrdersCount
                        AppTab.OWNER -> pendingOwnerCount
                        AppTab.MENU -> 0
                    }

                    NavigationBarItem(
                        selected = selected,
                        onClick = { viewModel.selectTab(tab) },
                        modifier = Modifier.testTag("bottom_nav_${tab.name.lowercase()}"),
                        icon = {
                            if (badgeCount > 0) {
                                BadgedBox(
                                    badge = {
                                        Badge(
                                            containerColor = if (tab == AppTab.OWNER) StatusClosedRed else HalchalOrangeRed,
                                            contentColor = Color.White
                                        ) {
                                            Text(badgeCount.toString())
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (selected) activeIcon else inactiveIcon,
                                        contentDescription = tab.label
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = if (selected) activeIcon else inactiveIcon,
                                    contentDescription = tab.label
                                )
                            }
                        },
                        label = {
                            Text(
                                text = tab.label,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = HalchalOrangeRed,
                            selectedTextColor = HalchalOrangeRed,
                            indicatorColor = HalchalOrangeSoft,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (state.selectedTab) {
                AppTab.MENU -> MenuScreen(
                    state = state,
                    onSelectCategory = viewModel::selectCategory,
                    onSearchChange = viewModel::updateSearchQuery,
                    onAddToCart = viewModel::addToCart,
                    onDecrementCart = viewModel::decrementCart,
                    onGoToCart = { viewModel.selectTab(AppTab.CART) }
                )

                AppTab.CART -> CartAndCheckoutScreen(
                    state = state,
                    onIncrement = { id ->
                        state.menuItems.firstOrNull { it.id == id }?.let(viewModel::addToCart)
                    },
                    onDecrement = viewModel::decrementCart,
                    onRemove = viewModel::removeFromCart,
                    onClearCart = viewModel::clearCart,
                    onBrowseMenu = { viewModel.selectTab(AppTab.MENU) },
                    onPlaceOrder = viewModel::placeOrder
                )

                AppTab.ORDERS -> OrdersScreen(
                    state = state,
                    onDismissPlacedBanner = viewModel::clearLastPlacedOrderBanner,
                    onBrowseMenu = { viewModel.selectTab(AppTab.MENU) }
                )

                AppTab.OWNER -> OwnerScreen(
                    state = state,
                    onSetupPin = viewModel::setupOwnerPin,
                    onLoginPin = viewModel::loginOwner,
                    onLock = viewModel::lockOwnerDashboard,
                    onUpdateOrderStatus = viewModel::updateOrderStatus,
                    onVerifyPayment = viewModel::markPaymentPaid,
                    onToggleStoreOpen = viewModel::toggleStoreOpen,
                    onUpdateMerchantUpi = viewModel::updateMerchantUpi,
                    onSaveMenuItem = viewModel::saveMenuItem,
                    onToggleItemAvailability = viewModel::toggleItemAvailability,
                    onDeleteMenuItem = viewModel::deleteMenuItem,
                    computePeriodReport = viewModel::computePeriodReport
                )
            }
        }
    }
}
