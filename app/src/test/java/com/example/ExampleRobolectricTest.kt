package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.HalchalDatabase
import com.example.data.local.SeedCatalog
import com.example.data.local.StoreSettingsRepository
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.repository.HalchalRepository
import com.example.util.Formatters
import com.example.util.QrCodeGenerator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: HalchalDatabase
    private lateinit var settingsRepo: StoreSettingsRepository
    private lateinit var repository: HalchalRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, HalchalDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        settingsRepo = StoreSettingsRepository(context)
        repository = HalchalRepository(db, settingsRepo)
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `app name matches Halchal`() {
        val appName = context.getString(R.string.app_name)
        assertEquals("Halchal", appName)
    }

    @Test
    fun `seed catalog contains all 22 requested street food items`() = runTest {
        repository.ensureSeeded()
        val menu = repository.menuItemsFlow.first()
        assertEquals(22, menu.size)
        assertEquals(25, menu.first { it.name == "Veg Patties" }.price)
        assertEquals(100, menu.first { it.name == "Special Chowmein" }.price)
        assertEquals(15, menu.first { it.name == "Boiled Egg" }.price)
        assertEquals(80, menu.first { it.name == "Special Fried Momos" }.price)
        assertEquals(80, menu.first { it.name == "Peri Peri Finger Chips" }.price)
    }

    @Test
    fun `order placement clears cart and requires owner verification for UPI`() = runTest {
        repository.ensureSeeded()
        val menu = repository.menuItemsFlow.first()
        val patties = menu.first { it.name == "Paneer Patties" } // ₹35
        val momos = menu.first { it.name == "Veg Steamed Momos" } // ₹50

        repository.addToCart(patties.id)
        repository.addToCart(patties.id)
        repository.addToCart(momos.id)

        val cartSnapshot = repository.cartItemsFlow.first()
        assertEquals(2, cartSnapshot.size)
        assertEquals(120, cartSnapshot.sumOf { it.lineTotal })

        val result = repository.placeOrder(
            customerName = "Aarav Sharma",
            mobileNumber = "9876543210",
            orderType = OrderType.DELIVERY,
            deliveryAddress = "Station Road, Tundla",
            specialInstructions = "Extra spicy chutney",
            paymentMethod = PaymentMethod.UPI,
            transactionId = "412345678901",
            cartSnapshot = cartSnapshot
        )

        assertTrue(result.isSuccess)
        val order = result.getOrThrow()
        assertEquals(120, order.totalAmount)
        assertEquals(OrderStatus.NEW_ORDER, order.status)
        assertEquals(PaymentStatus.VERIFICATION_PENDING, order.paymentStatus)
        assertFalse(order.ownerAcknowledged)

        // Cart cleared atomically
        assertTrue(repository.cartItemsFlow.first().isEmpty())

        // Owner accepts & verifies UPI payment
        repository.updateOrderStatus(order.orderId, OrderStatus.ACCEPTED)
        repository.updatePaymentStatus(order.orderId, PaymentStatus.PAID)

        val updatedOrder = repository.ordersFlow.first().first { it.orderId == order.orderId }
        assertEquals(OrderStatus.ACCEPTED, updatedOrder.status)
        assertEquals(PaymentStatus.PAID, updatedOrder.paymentStatus)
        assertTrue(updatedOrder.ownerAcknowledged)
    }

    @Test
    fun `qr code generator builds square matrix with valid finder pattern`() {
        val uri = Formatters.buildUpiPaymentUri("halchal.tundla@upi", "HALCHAL", 150, "HL-1001")
        val matrix = QrCodeGenerator.encode(uri)
        assertTrue(matrix.isNotEmpty())
        assertEquals(matrix.size, matrix[0].size)
        // Top-left finder pattern corner is always dark
        assertTrue(matrix[0][0])
        assertTrue(matrix[0][6])
        assertTrue(matrix[6][0])
    }
}
