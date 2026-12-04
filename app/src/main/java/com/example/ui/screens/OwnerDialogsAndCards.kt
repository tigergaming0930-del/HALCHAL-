package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.data.local.MenuItemEntity
import com.example.data.model.FoodCategory
import com.example.data.model.OrderRecord
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.foodDrawableForKey
import com.example.ui.PeriodReport
import com.example.ui.ReportPeriod
import com.example.ui.SalesSummary
import com.example.ui.components.DietaryMark
import com.example.ui.components.OrderStatusChip
import com.example.ui.components.PaymentStatusChip
import com.example.ui.theme.CardWhite
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.DividerWarm
import com.example.ui.theme.HalchalOrangeRed
import com.example.ui.theme.HalchalOrangeSoft
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberSoft
import com.example.ui.theme.StatusClosedRed
import com.example.ui.theme.StatusOpenGreen
import com.example.ui.theme.StatusOpenGreenSoft
import com.example.util.Formatters

@Composable
fun NewOrderAlertBanner(
    newOrders: List<OrderRecord>,
    onAccept: (String) -> Unit,
    onReject: (String) -> Unit
) {
    val topOrder = newOrders.firstOrNull() ?: return
    val itemsText = topOrder.items.joinToString(", ") { "${it.quantity}x ${it.name}" }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("owner_new_order_banner"),
        shape = RoundedCornerShape(20.dp),
        color = HalchalOrangeRed,
        shadowElevation = 6.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = "New order alert",
                    tint = Color.White
                )
                Text(
                    text = if (newOrders.size > 1) {
                        "NEW ORDER (${newOrders.size} pending) • ${topOrder.orderId}"
                    } else {
                        "NEW ORDER • ${topOrder.orderId}"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "${topOrder.customerName} (${topOrder.mobileNumber}) • ₹${topOrder.totalAmount}",
                style = MaterialTheme.typography.titleSmall,
                color = Color.White
            )
            Text(
                text = itemsText,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.92f)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { onAccept(topOrder.orderId) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("banner_accept_${topOrder.orderId}"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = HalchalOrangeRed
                    )
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Accept Order", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { onReject(topOrder.orderId) },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    modifier = Modifier.testTag("banner_reject_${topOrder.orderId}")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reject")
                }
            }
        }
    }
}

@Composable
fun OwnerMetricsGrid(summary: SalesSummary) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricTile(
                label = "Today's Sales",
                value = "₹${summary.todaySales}",
                accent = HalchalOrangeRed,
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                label = "Today's Orders",
                value = "${summary.todayOrdersCount}",
                accent = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricTile(
                label = "Pending",
                value = "${summary.pendingOrdersCount}",
                accent = StatusAmber,
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                label = "Completed",
                value = "${summary.completedOrdersCount}",
                accent = StatusOpenGreen,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricTile(
                label = "Cash Total",
                value = "₹${summary.cashRevenue}",
                accent = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                label = "UPI / QR Total",
                value = "₹${summary.upiRevenue}",
                accent = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                label = "All Revenue",
                value = "₹${summary.totalRevenue}",
                accent = HalchalOrangeRed,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, DividerWarm)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = accent
            )
        }
    }
}

@Composable
fun OwnerOrderCard(
    order: OrderRecord,
    onUpdateStatus: (String, OrderStatus) -> Unit,
    onVerifyPayment: (String, String) -> Unit
) {
    val context = LocalContext.current
    val isPendingNew = order.status == OrderStatus.NEW_ORDER

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("owner_order_card_${order.orderId}"),
        shape = RoundedCornerShape(20.dp),
        color = CardWhite,
        border = BorderStroke(
            width = if (isPendingNew) 2.dp else 1.dp,
            color = if (isPendingNew) HalchalOrangeRed else DividerWarm
        ),
        shadowElevation = if (isPendingNew) 4.dp else 1.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "${order.orderId} • ₹${order.totalAmount}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = HalchalOrangeRed
                    )
                    Text(
                        text = "${Formatters.formatDateTime(order.createdAt)} • ${order.orderType.displayName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OrderStatusChip(status = order.status)
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Customer details + call button
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CreamBackground
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = order.customerName,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = order.mobileNumber,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (order.orderType == OrderType.DELIVERY && order.deliveryAddress.isNotBlank()) {
                            Text(
                                text = "Address: ${order.deliveryAddress}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (order.specialInstructions.isNotBlank()) {
                            Text(
                                text = "Note: ${order.specialInstructions}",
                                style = MaterialTheme.typography.bodySmall,
                                color = HalchalOrangeRed,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${order.mobileNumber}"))
                            runCatching { context.startActivity(dialIntent) }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Call,
                            contentDescription = "Call ${order.customerName}",
                            tint = StatusOpenGreen
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            order.items.forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("${item.quantity} × ${item.name}", style = MaterialTheme.typography.bodyMedium)
                    Text("₹${item.lineTotal}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = DividerWarm)

            // Payment row + verify button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = order.paymentMethod.displayName,
                        style = MaterialTheme.typography.titleSmall
                    )
                    if (order.transactionId.isNotBlank()) {
                        Text(
                            text = "UTR / Ref: ${order.transactionId}",
                            style = MaterialTheme.typography.bodySmall,
                            color = HalchalOrangeRed,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    PaymentStatusChip(status = order.paymentStatus)
                }

                if (order.paymentStatus != PaymentStatus.PAID && order.status != OrderStatus.CANCELLED) {
                    val isCash = order.paymentMethod == PaymentMethod.CASH_ON_COUNTER
                    Button(
                        onClick = {
                            onVerifyPayment(order.orderId, if (isCash) "Cash" else "UPI")
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = StatusOpenGreen),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("verify_payment_${order.orderId}")
                    ) {
                        Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isCash) "Cash Received" else "Verify UPI",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            // Order status action buttons
            if (order.status != OrderStatus.COMPLETED && order.status != OrderStatus.CANCELLED) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (order.status) {
                        OrderStatus.NEW_ORDER -> {
                            Button(
                                onClick = { onUpdateStatus(order.orderId, OrderStatus.ACCEPTED) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("owner_accept_${order.orderId}"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = HalchalOrangeRed)
                            ) {
                                Text("Accept")
                            }
                            OutlinedButton(
                                onClick = { onUpdateStatus(order.orderId, OrderStatus.CANCELLED) },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, StatusClosedRed),
                                modifier = Modifier.testTag("owner_reject_${order.orderId}")
                            ) {
                                Text("Reject", color = StatusClosedRed)
                            }
                        }
                        OrderStatus.ACCEPTED -> {
                            Button(
                                onClick = { onUpdateStatus(order.orderId, OrderStatus.PREPARING) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = HalchalOrangeRed)
                            ) {
                                Text("Start Preparing")
                            }
                        }
                        OrderStatus.PREPARING -> {
                            Button(
                                onClick = { onUpdateStatus(order.orderId, OrderStatus.READY) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = StatusOpenGreen)
                            ) {
                                Text("Mark Ready")
                            }
                        }
                        OrderStatus.READY -> {
                            Button(
                                onClick = { onUpdateStatus(order.orderId, OrderStatus.COMPLETED) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = StatusOpenGreen)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Complete Order")
                            }
                        }
                        else -> {}
                    }
                }
            }
        }
    }
}

@Composable
fun OwnerMenuItemRow(
    item: MenuItemEntity,
    onEdit: () -> Unit,
    onToggleAvailable: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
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
                painter = painterResource(id = foodDrawableForKey(item.imageKey)),
                contentDescription = item.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DietaryMark(isEggItem = item.isEggItem)
                    Text(item.name, style = MaterialTheme.typography.titleSmall)
                }
                Text(
                    text = "${FoodCategory.fromKey(item.category).displayName} • ₹${item.price}",
                    style = MaterialTheme.typography.bodySmall,
                    color = HalchalOrangeRed,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (item.isAvailable) "In Stock" else "Sold Out",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (item.isAvailable) StatusOpenGreen else StatusClosedRed
                )
            }
            Switch(
                checked = item.isAvailable,
                onCheckedChange = { onToggleAvailable() },
                colors = SwitchDefaults.colors(checkedTrackColor = StatusOpenGreen)
            )
            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag("owner_edit_item_${item.id}")
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = "Edit ${item.name}", tint = HalchalOrangeRed)
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("owner_delete_item_${item.id}")
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete ${item.name}", tint = StatusClosedRed)
            }
        }
    }
}

@Composable
fun MenuItemEditorDialog(
    initialItem: MenuItemEntity?,
    onDismiss: () -> Unit,
    onSave: (
        existingId: Long?,
        name: String,
        description: String,
        category: FoodCategory,
        priceText: String,
        isEggItem: Boolean,
        isAvailable: Boolean
    ) -> Unit
) {
    var name by remember { mutableStateOf(initialItem?.name ?: "") }
    var description by remember { mutableStateOf(initialItem?.description ?: "") }
    var priceText by remember { mutableStateOf(initialItem?.price?.toString() ?: "") }
    var category by remember {
        mutableStateOf(
            if (initialItem != null) FoodCategory.fromKey(initialItem.category) else FoodCategory.PATTIES
        )
    }
    var isEggItem by remember { mutableStateOf(initialItem?.isEggItem ?: false) }
    var isAvailable by remember { mutableStateOf(initialItem?.isAvailable ?: true) }
    var categoryMenuExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialItem == null) "Add Menu Item" else "Edit ${initialItem.name}",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Food Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { input ->
                        if (input.all { it.isDigit() } && input.length <= 5) priceText = input
                    },
                    label = { Text("Price (₹) *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Box {
                    OutlinedButton(
                        onClick = { categoryMenuExpanded = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Category: ${category.displayName}")
                    }
                    DropdownMenu(
                        expanded = categoryMenuExpanded,
                        onDismissRequest = { categoryMenuExpanded = false }
                    ) {
                        FoodCategory.editableCategories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.displayName) },
                                onClick = {
                                    category = cat
                                    categoryMenuExpanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Contains Egg?", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isEggItem, onCheckedChange = { isEggItem = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Available for Order?", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isAvailable, onCheckedChange = { isAvailable = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(initialItem?.id, name, description, category, priceText, isEggItem, isAvailable)
                },
                colors = ButtonDefaults.buttonColors(containerColor = HalchalOrangeRed)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun SalesReportsPanel(
    selectedPeriod: ReportPeriod,
    onSelectPeriod: (ReportPeriod) -> Unit,
    report: PeriodReport
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, DividerWarm)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Sales Reports", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReportPeriod.entries.forEach { period ->
                    val selected = selectedPeriod == period
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectPeriod(period) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) HalchalOrangeRed else CreamBackground,
                        border = BorderStroke(1.dp, if (selected) HalchalOrangeRed else DividerWarm)
                    ) {
                        Text(
                            text = period.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Orders", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${report.ordersCount} (${report.completedCount} done)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Period Revenue", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("₹${report.revenue}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = HalchalOrangeRed)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Cash: ₹${report.cashAmount}", style = MaterialTheme.typography.bodyMedium)
                Text("UPI / QR: ₹${report.upiAmount}", style = MaterialTheme.typography.bodyMedium)
            }

            if (report.topItems.isNotEmpty()) {
                HorizontalDivider(color = DividerWarm)
                Text("Top Selling Items", style = MaterialTheme.typography.titleSmall)
                report.topItems.forEach { (name, qty) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(name, style = MaterialTheme.typography.bodySmall)
                        Text("$qty sold", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = HalchalOrangeRed)
                    }
                }
            }
        }
    }
}
