package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.MenuItemEntity
import com.example.data.model.FoodCategory
import com.example.data.model.OrderRecord
import com.example.data.model.OrderStatus
import com.example.ui.HalchalUiState
import com.example.ui.PeriodReport
import com.example.ui.ReportPeriod
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StoreStatusBadge
import com.example.ui.theme.CardWhite
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.DividerWarm
import com.example.ui.theme.HalchalOrangeRed
import com.example.ui.theme.HalchalOrangeSoft
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberSoft
import com.example.ui.theme.StatusClosedRed
import com.example.ui.theme.StatusOpenGreen
import com.example.util.OrderAlertHelper

private enum class OwnerSubTab(val label: String) {
    ORDERS("Orders"),
    MENU("Menu"),
    REPORTS_STORE("Reports & Store")
}

@Composable
fun OwnerScreen(
    state: HalchalUiState,
    onSetupPin: (String, String) -> Unit,
    onLoginPin: (String) -> Unit,
    onLock: () -> Unit,
    onUpdateOrderStatus: (String, OrderStatus) -> Unit,
    onVerifyPayment: (String, String) -> Unit,
    onToggleStoreOpen: () -> Unit,
    onUpdateMerchantUpi: (String, String) -> Unit,
    onSaveMenuItem: (Long?, String, String, FoodCategory, String, Boolean, Boolean) -> Unit,
    onToggleItemAvailability: (MenuItemEntity) -> Unit,
    onDeleteMenuItem: (MenuItemEntity) -> Unit,
    computePeriodReport: (ReportPeriod, List<OrderRecord>) -> PeriodReport,
    modifier: Modifier = Modifier
) {
    if (!state.isOwnerUnlocked) {
        OwnerAuthGate(
            hasOwnerPin = state.settings.hasOwnerPin,
            onSetupPin = onSetupPin,
            onLoginPin = onLoginPin,
            modifier = modifier
        )
        return
    }

    val context = LocalContext.current
    var subTab by rememberSaveable { mutableStateOf(OwnerSubTab.ORDERS) }
    var reportPeriod by rememberSaveable { mutableStateOf(ReportPeriod.DAILY) }
    var editingItem by remember { mutableStateOf<MenuItemEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var itemPendingDelete by remember { mutableStateOf<MenuItemEntity?>(null) }

    var upiInput by remember(state.settings.merchantUpiId) { mutableStateOf(state.settings.merchantUpiId) }
    var merchantNameInput by remember(state.settings.merchantName) { mutableStateOf(state.settings.merchantName) }
    var newPinInput by remember { mutableStateOf("") }
    var confirmNewPinInput by remember { mutableStateOf("") }

    var hasNotifPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    val sortedOrders = remember(state.orders) {
        state.orders.sortedWith(
            compareBy<OrderRecord> {
                when (it.status) {
                    OrderStatus.NEW_ORDER -> 0
                    OrderStatus.ACCEPTED -> 1
                    OrderStatus.PREPARING -> 2
                    OrderStatus.READY -> 3
                    OrderStatus.COMPLETED -> 4
                    OrderStatus.CANCELLED -> 5
                }
            }.thenByDescending { it.createdAt }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CreamBackground)
    ) {
        // Owner Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Owner Dashboard",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "HALCHAL • Tundla Management",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StoreStatusBadge(
                    isOpen = state.settings.isStoreOpen,
                    modifier = Modifier.clickable(onClick = onToggleStoreOpen)
                )
                OutlinedButton(
                    onClick = onLock,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("owner_lock_button")
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = "Lock dashboard", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Lock", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // Sub-navigation Pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OwnerSubTab.entries.forEach { tab ->
                val selected = subTab == tab
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { subTab = tab }
                        .testTag("owner_subtab_${tab.name}"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) HalchalOrangeRed else CardWhite,
                    border = BorderStroke(1.dp, if (selected) HalchalOrangeRed else DividerWarm)
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Prominent NEW ORDER alert banner stays pinned while unaccepted orders exist
            if (state.unacknowledgedNewOrders.isNotEmpty()) {
                item(key = "new_order_alert") {
                    NewOrderAlertBanner(
                        newOrders = state.unacknowledgedNewOrders,
                        onAccept = { id -> onUpdateOrderStatus(id, OrderStatus.ACCEPTED) },
                        onReject = { id -> onUpdateOrderStatus(id, OrderStatus.CANCELLED) }
                    )
                }
            }

            // Notification Permission & Vibration Alert Info Card
            if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                item(key = "notif_perm") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = StatusAmberSoft,
                        border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Enable Order Notifications",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = StatusAmber
                                )
                                Text(
                                    text = "Allow notifications so new customer orders pop up alongside silent vibration.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Button(
                                onClick = {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = HalchalOrangeRed),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Allow")
                            }
                        }
                    }
                }
            }

            when (subTab) {
                OwnerSubTab.ORDERS -> {
                    item(key = "metrics") {
                        OwnerMetricsGrid(summary = state.salesSummary)
                    }

                    item(key = "alert_note") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = HalchalOrangeSoft
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.Vibration, contentDescription = null, tint = HalchalOrangeRed)
                                    Text(
                                        text = "Silent vibration + visual alert runs live while app is open. System Do Not Disturb or Battery Saver may mute background vibration.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                TextButton(onClick = { OrderAlertHelper.triggerVibrationAlert(context) }) {
                                    Text("Test", color = HalchalOrangeRed, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    if (sortedOrders.isEmpty()) {
                        item(key = "no_orders") {
                            EmptyStatePanel(
                                title = "No customer orders yet",
                                subtitle = "New orders placed from the Menu will trigger a vibration alert and appear here immediately."
                            )
                        }
                    } else {
                        items(sortedOrders, key = { it.orderId }) { order ->
                            OwnerOrderCard(
                                order = order,
                                onUpdateStatus = onUpdateOrderStatus,
                                onVerifyPayment = onVerifyPayment
                            )
                        }
                    }
                }

                OwnerSubTab.MENU -> {
                    item(key = "add_item_cta") {
                        Button(
                            onClick = { showAddDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("owner_add_menu_item_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = HalchalOrangeRed)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Add New Food Item", style = MaterialTheme.typography.titleSmall)
                        }
                    }

                    items(state.menuItems, key = { it.id }) { item ->
                        OwnerMenuItemRow(
                            item = item,
                            onEdit = { editingItem = item },
                            onToggleAvailable = { onToggleItemAvailability(item) },
                            onDelete = { itemPendingDelete = item }
                        )
                    }
                }

                OwnerSubTab.REPORTS_STORE -> {
                    item(key = "sales_reports") {
                        val report = remember(reportPeriod, state.orders) {
                            computePeriodReport(reportPeriod, state.orders)
                        }
                        SalesReportsPanel(
                            selectedPeriod = reportPeriod,
                            onSelectPeriod = { reportPeriod = it },
                            report = report
                        )
                    }

                    item(key = "store_toggle_card") {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = CardWhite,
                            border = BorderStroke(1.dp, DividerWarm)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Stall Status (OPEN / CLOSED)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = if (state.settings.isStoreOpen) "Customers can place live orders right now." else "Ordering is paused for customers.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = state.settings.isStoreOpen,
                                    onCheckedChange = { onToggleStoreOpen() },
                                    colors = SwitchDefaults.colors(checkedTrackColor = StatusOpenGreen),
                                    modifier = Modifier.testTag("owner_store_open_switch")
                                )
                            }
                        }
                    }

                    item(key = "upi_settings_card") {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = CardWhite,
                            border = BorderStroke(1.dp, DividerWarm)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Merchant UPI & QR Settings", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                OutlinedTextField(
                                    value = upiInput,
                                    onValueChange = { upiInput = it },
                                    label = { Text("Merchant UPI ID") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = merchantNameInput,
                                    onValueChange = { merchantNameInput = it },
                                    label = { Text("Display Name on UPI") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = { onUpdateMerchantUpi(upiInput, merchantNameInput) },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = HalchalOrangeRed)
                                ) {
                                    Text("Save UPI Configuration")
                                }
                            }
                        }
                    }

                    item(key = "pin_settings_card") {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = CardWhite,
                            border = BorderStroke(1.dp, DividerWarm)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Change Owner Security PIN", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                OutlinedTextField(
                                    value = newPinInput,
                                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) newPinInput = it },
                                    label = { Text("New 4–6 Digit PIN") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = confirmNewPinInput,
                                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) confirmNewPinInput = it },
                                    label = { Text("Confirm New PIN") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedButton(
                                    onClick = {
                                        onSetupPin(newPinInput, confirmNewPinInput)
                                        newPinInput = ""
                                        confirmNewPinInput = ""
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Update Owner PIN")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        MenuItemEditorDialog(
            initialItem = null,
            onDismiss = { showAddDialog = false },
            onSave = { id, name, desc, cat, price, isEgg, available ->
                onSaveMenuItem(id, name, desc, cat, price, isEgg, available)
                showAddDialog = false
            }
        )
    }

    editingItem?.let { item ->
        MenuItemEditorDialog(
            initialItem = item,
            onDismiss = { editingItem = null },
            onSave = { id, name, desc, cat, price, isEgg, available ->
                onSaveMenuItem(id, name, desc, cat, price, isEgg, available)
                editingItem = null
            }
        )
    }

    itemPendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { itemPendingDelete = null },
            title = { Text("Delete ${item.name}?") },
            text = { Text("This removes the dish from the live customer menu.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteMenuItem(item)
                        itemPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusClosedRed)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { itemPendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun OwnerAuthGate(
    hasOwnerPin: Boolean,
    onSetupPin: (String, String) -> Unit,
    onLoginPin: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var pin by rememberSaveable { mutableStateOf("") }
    var confirmPin by rememberSaveable { mutableStateOf("") }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CreamBackground)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = CardWhite,
            border = BorderStroke(1.dp, DividerWarm),
            shadowElevation = 4.dp
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(HalchalOrangeSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AdminPanelSettings,
                        contentDescription = null,
                        tint = HalchalOrangeRed,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Text(
                    text = if (hasOwnerPin) "Owner Dashboard Login" else "Create Owner Security PIN",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = if (hasOwnerPin) {
                        "Enter your HALCHAL owner PIN to manage live orders, prices & sales."
                    } else {
                        "Set a 4–6 digit PIN to secure your HALCHAL Owner Dashboard."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pin = it },
                    label = { Text(if (hasOwnerPin) "Owner PIN" else "Create 4–6 Digit PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("owner_pin_input"),
                    shape = RoundedCornerShape(14.dp)
                )

                if (!hasOwnerPin) {
                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) confirmPin = it },
                        label = { Text("Confirm PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("owner_confirm_pin_input"),
                        shape = RoundedCornerShape(14.dp)
                    )
                }

                Button(
                    onClick = {
                        if (hasOwnerPin) {
                            onLoginPin(pin)
                            pin = ""
                        } else {
                            onSetupPin(pin, confirmPin)
                            pin = ""
                            confirmPin = ""
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("owner_auth_submit_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = HalchalOrangeRed)
                ) {
                    Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (hasOwnerPin) "Unlock Dashboard" else "Set PIN & Enter",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
            }
        }
    }
}
