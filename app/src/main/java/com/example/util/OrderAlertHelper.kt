package com.example.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.model.OrderRecord

object OrderAlertHelper {
    private const val CHANNEL_ID = "halchal_new_orders_silent"
    private const val CHANNEL_NAME = "New Customer Orders"

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Silent vibration & visual alerts when new customer orders arrive at Halchal."
                    setSound(null, null)
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 220, 120, 220, 120, 300)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun triggerVibrationAlert(context: Context) {
        try {
            val pattern = longArrayOf(0L, 240L, 120L, 240L, 120L, 340L)
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(pattern, -1)
                }
            }
        } catch (_: Exception) {
            // Ignore hardware vibration restrictions gracefully
        }
    }

    fun postSilentOrderNotification(context: Context, order: OrderRecord) {
        ensureNotificationChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val itemsSummary = order.items.joinToString(", ") { "${it.quantity}x ${it.name}" }
        val title = "NEW ORDER ${order.orderId} • ₹${order.totalAmount}"
        val body = "${order.customerName} (${order.orderType.displayName}): $itemsSummary"

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSilent(true)
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(order.orderId.hashCode(), notification)
        } catch (_: SecurityException) {
            // Permission may have been revoked at runtime
        }
    }
}
