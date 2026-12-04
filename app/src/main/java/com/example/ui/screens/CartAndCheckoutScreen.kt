package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.OrderType
import com.example.data.model.PaymentMethod
import com.example.data.model.foodDrawableForKey
import com.example.data.repository.CartLineItem
import com.example.ui.HalchalUiState
import com.example.ui.components.DietaryMark
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.QuantityStepper
import com.example.ui.components.UpiQrCodeCard
import com.example.ui.theme.CardWhite
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.DividerWarm
import com.example.ui.theme.HalchalOrangeRed
import com.example.ui.theme.HalchalOrangeSoft
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberSoft
import com.example.ui.theme.StatusClosedRed
import com.example.ui.theme.StatusClosedRedSoft
import com.example.util.Formatters

@Composable
fun CartAndCheckoutScreen(
    state: HalchalUiState,
    onIncrement: (Long) -> Unit,
    onDecrement: (Long) -> Unit,
    onRemove: (Long) -> Unit,
    onClearCart: () -> Unit,
    onBrowseMenu: () -> Unit,
    onPlaceOrder: (
        customerName: String,
        mobileNumber: String,
        orderType: OrderType,
        deliveryAddress: String,
        specialInstructions: String,
        paymentMethod: PaymentMethod,
        transactionId: String
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCheckoutStep by rememberSaveable { mutableStateOf(false) }

    if (showCheckoutStep && state.cartItems.isNotEmpty()) {
        BackHandler { showCheckoutStep = false }
        CheckoutScreen(
            state = state,
            onBackToCart = { showCheckoutStep = false },
            onPlaceOrder = onPlaceOrder,
            modifier = modifier
        )
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CreamBackground)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Your Food Cart",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = if (state.cartCount == 0) "Nothing added yet" else "${state.cartCount} items ready for checkout",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (state.cartItems.isNotEmpty()) {
                OutlinedButton(
                    onClick = onClearCart,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, DividerWarm),
                    modifier = Modifier.testTag("clear_cart_button")
                ) {
                    Text(
                        text = "Clear",
                        style = MaterialTheme.typography.labelMedium,
                        color = StatusClosedRed
                    )
                }
            }
        }

        if (state.cartItems.isEmpty()) {
            EmptyStatePanel(
                title = "Your cart is empty",
                subtitle = "Explore crispy Patties, sizzling Chowmein, Momos, Egg items & Finger Chips.",
                actionButton = {
                    Button(
                        onClick = onBrowseMenu,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = HalchalOrangeRed),
                        modifier = Modifier.testTag("browse_menu_button")
                    ) {
                        Text("Browse Menu", style = MaterialTheme.typography.labelLarge)
                    }
                }
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.cartItems, key = { it.menuItem.id }) { line ->
                    CartItemCard(
                        line = line,
                        onIncrement = { onIncrement(line.menuItem.id) },
                        onDecrement = { onDecrement(line.menuItem.id) },
                        onRemove = { onRemove(line.menuItem.id) }
                    )
                }

                item(key = "bill_summary") {
                    BillSummaryCard(subtotal = state.cartSubtotal)
                }
            }

            // Bottom Checkout CTA
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = CardWhite,
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, DividerWarm)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    if (!state.settings.isStoreOpen) {
                        Text(
                            text = "Store is currently CLOSED. Checkout will unlock when Halchal opens.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusClosedRed,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                    Button(
                        onClick = { showCheckoutStep = true },
                        enabled = state.settings.isStoreOpen,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("proceed_checkout_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HalchalOrangeRed,
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            text = "Proceed to Checkout • ₹${state.cartSubtotal}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CartItemCard(
    line: CartLineItem,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, DividerWarm)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = foodDrawableForKey(line.menuItem.imageKey)),
                contentDescription = line.menuItem.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DietaryMark(isEggItem = line.menuItem.isEggItem)
                    Text(
                        text = line.menuItem.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "₹${line.menuItem.price} × ${line.quantity} = ₹${line.lineTotal}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = HalchalOrangeRed
                )
            }
            QuantityStepper(
                quantity = line.quantity,
                onIncrement = onIncrement,
                onDecrement = onDecrement,
                testTagPrefix = "cart_qty_${line.menuItem.id}"
            )
            IconButton(
                onClick = onRemove,
                modifier = Modifier.testTag("cart_remove_${line.menuItem.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Remove ${line.menuItem.name}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun BillSummaryCard(subtotal: Int) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, DividerWarm)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Bill Details",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Item Subtotal", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("₹$subtotal", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Packaging & Cart Charges", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("FREE", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Color(0xFF16A34A))
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = DividerWarm)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Total Bill", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                Text("₹$subtotal", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = HalchalOrangeRed)
            }
        }
    }
}

@Composable
private fun CheckoutScreen(
    state: HalchalUiState,
    onBackToCart: () -> Unit,
    onPlaceOrder: (
        customerName: String,
        mobileNumber: String,
        orderType: OrderType,
        deliveryAddress: String,
        specialInstructions: String,
        paymentMethod: PaymentMethod,
        transactionId: String
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var customerName by rememberSaveable { mutableStateOf("") }
    var mobileNumber by rememberSaveable { mutableStateOf("") }
    var orderType by rememberSaveable { mutableStateOf(OrderType.TAKEAWAY) }
    var deliveryAddress by rememberSaveable { mutableStateOf("") }
    var specialInstructions by rememberSaveable { mutableStateOf("") }
    var paymentMethod by rememberSaveable { mutableStateOf(PaymentMethod.CASH_ON_COUNTER) }
    var transactionId by rememberSaveable { mutableStateOf("") }

    val upiUri = Formatters.buildUpiPaymentUri(
        upiId = state.settings.merchantUpiId,
        merchantName = state.settings.merchantName,
        amount = state.cartSubtotal,
        note = "HALCHAL Street Food Order"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CreamBackground)
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBackToCart,
                modifier = Modifier.testTag("checkout_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back to Cart"
                )
            }
            Column {
                Text(
                    text = "Checkout & Payment",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "HALCHAL • Tundla, Firozabad",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Customer Info Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CardWhite,
                    border = BorderStroke(1.dp, DividerWarm)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Customer Details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = customerName,
                            onValueChange = { customerName = it },
                            label = { Text("Customer Name *") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_name_input"),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = HalchalOrangeRed,
                                unfocusedBorderColor = DividerWarm
                            )
                        )
                        OutlinedTextField(
                            value = mobileNumber,
                            onValueChange = { input ->
                                if (input.length <= 10 && input.all { it.isDigit() }) {
                                    mobileNumber = input
                                }
                            },
                            label = { Text("10-Digit Mobile Number *") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_mobile_input"),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = HalchalOrangeRed,
                                unfocusedBorderColor = DividerWarm
                            )
                        )

                        Text("Order Type", style = MaterialTheme.typography.titleSmall)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OrderTypeOption(
                                selected = orderType == OrderType.TAKEAWAY,
                                title = "Takeaway",
                                subtitle = "Pickup at cart",
                                icon = Icons.Rounded.Storefront,
                                onClick = { orderType = OrderType.TAKEAWAY },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("order_type_takeaway")
                            )
                            OrderTypeOption(
                                selected = orderType == OrderType.DELIVERY,
                                title = "Delivery",
                                subtitle = "Tundla local",
                                icon = Icons.Rounded.DeliveryDining,
                                onClick = { orderType = OrderType.DELIVERY },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("order_type_delivery")
                            )
                        }

                        AnimatedVisibility(visible = orderType == OrderType.DELIVERY) {
                            OutlinedTextField(
                                value = deliveryAddress,
                                onValueChange = { deliveryAddress = it },
                                label = { Text("Delivery Address (Tundla) *") },
                                minLines = 2,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("checkout_address_input"),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = HalchalOrangeRed,
                                    unfocusedBorderColor = DividerWarm
                                )
                            )
                        }

                        OutlinedTextField(
                            value = specialInstructions,
                            onValueChange = { specialInstructions = it },
                            label = { Text("Special Instructions (optional)") },
                            placeholder = { Text("e.g. Extra spicy red chutney, less oil") },
                            minLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_instructions_input"),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = HalchalOrangeRed,
                                unfocusedBorderColor = DividerWarm
                            )
                        )
                    }
                }
            }

            // Payment Method Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CardWhite,
                    border = BorderStroke(1.dp, DividerWarm)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Payment Method", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = "₹${state.cartSubtotal}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = HalchalOrangeRed
                            )
                        }

                        PaymentOptionRow(
                            selected = paymentMethod == PaymentMethod.CASH_ON_COUNTER,
                            title = "Cash on Counter",
                            subtitle = "Pay cash at pickup/delivery (marked Unpaid until received)",
                            icon = Icons.Rounded.Payments,
                            onClick = { paymentMethod = PaymentMethod.CASH_ON_COUNTER },
                            modifier = Modifier.testTag("payment_cash_option")
                        )
                        PaymentOptionRow(
                            selected = paymentMethod == PaymentMethod.UPI,
                            title = "UPI Payment",
                            subtitle = "Pay via GPay / PhonePe / Paytm & submit UTR ID",
                            icon = Icons.Rounded.AccountBalanceWallet,
                            onClick = { paymentMethod = PaymentMethod.UPI },
                            modifier = Modifier.testTag("payment_upi_option")
                        )
                        PaymentOptionRow(
                            selected = paymentMethod == PaymentMethod.QR_CODE,
                            title = "QR Code Payment",
                            subtitle = "Scan live Halchal UPI QR & enter Transaction ID",
                            icon = Icons.Rounded.QrCode2,
                            onClick = { paymentMethod = PaymentMethod.QR_CODE },
                            modifier = Modifier.testTag("payment_qr_option")
                        )

                        AnimatedVisibility(visible = paymentMethod == PaymentMethod.UPI) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = HalchalOrangeSoft,
                                border = BorderStroke(1.dp, HalchalOrangeRed.copy(alpha = 0.25f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text("Merchant UPI ID", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(
                                                text = state.settings.merchantUpiId,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = HalchalOrangeRed
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                copyToClipboard(context, state.settings.merchantUpiId)
                                            },
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Copy")
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(upiUri))
                                            try {
                                                context.startActivity(intent)
                                            } catch (_: Exception) {
                                                Toast.makeText(
                                                    context,
                                                    "No UPI app found. Copy UPI ID ${state.settings.merchantUpiId} to pay manually.",
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = HalchalOrangeRed)
                                    ) {
                                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Open UPI App to Pay ₹${state.cartSubtotal}")
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(visible = paymentMethod == PaymentMethod.QR_CODE) {
                            UpiQrCodeCard(
                                upiUri = upiUri,
                                upiId = state.settings.merchantUpiId,
                                amount = state.cartSubtotal
                            )
                        }

                        AnimatedVisibility(visible = paymentMethod == PaymentMethod.UPI || paymentMethod == PaymentMethod.QR_CODE) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = transactionId,
                                    onValueChange = { transactionId = it },
                                    label = { Text("UPI Transaction / UTR Reference ID *") },
                                    placeholder = { Text("Enter 12-digit UTR / Ref number") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("checkout_utr_input"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = HalchalOrangeRed,
                                        unfocusedBorderColor = DividerWarm
                                    )
                                )
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = StatusAmberSoft
                                ) {
                                    Text(
                                        text = "Note: Digital payments remain 'Pending Verification' until the Halchal owner verifies receipt in their dashboard.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StatusAmber,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                BillSummaryCard(subtotal = state.cartSubtotal)
            }
        }

        // Bottom Place Order CTA
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = CardWhite,
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, DividerWarm)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Button(
                    onClick = {
                        onPlaceOrder(
                            customerName,
                            mobileNumber,
                            orderType,
                            deliveryAddress,
                            specialInstructions,
                            paymentMethod,
                            transactionId
                        )
                    },
                    enabled = !state.isPlacingOrder && state.settings.isStoreOpen,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("place_order_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HalchalOrangeRed,
                        contentColor = Color.White
                    )
                ) {
                    if (state.isPlacingOrder) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Place Order • ₹${state.cartSubtotal}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderTypeOption(
    selected: Boolean,
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) HalchalOrangeSoft else CreamBackground,
        border = BorderStroke(1.5.dp, if (selected) HalchalOrangeRed else DividerWarm)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) HalchalOrangeRed else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selected) HalchalOrangeRed else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PaymentOptionRow(
    selected: Boolean,
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) HalchalOrangeSoft else CreamBackground,
        border = BorderStroke(1.5.dp, if (selected) HalchalOrangeRed else DividerWarm)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = selected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(selectedColor = HalchalOrangeRed)
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) HalchalOrangeRed else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun copyToClipboard(context: Context, value: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("Halchal UPI ID", value))
    Toast.makeText(context, "Copied $value", Toast.LENGTH_SHORT).show()
}
