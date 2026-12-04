package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

private val Context.halchalDataStore: DataStore<Preferences> by preferencesDataStore(name = "halchal_settings")

data class StoreSettings(
    val isStoreOpen: Boolean = true,
    val merchantUpiId: String = "halchal.tundla@upi",
    val merchantName: String = "HALCHAL Street Food",
    val hasOwnerPin: Boolean = false
)

class StoreSettingsRepository(private val context: Context) {

    private object Keys {
        val IS_STORE_OPEN = booleanPreferencesKey("is_store_open")
        val MERCHANT_UPI_ID = stringPreferencesKey("merchant_upi_id")
        val MERCHANT_NAME = stringPreferencesKey("merchant_name")
        val OWNER_PIN_HASH = stringPreferencesKey("owner_pin_hash")
        val NEXT_ORDER_SEQ = intPreferencesKey("next_order_seq")
    }

    val settingsFlow: Flow<StoreSettings> = context.halchalDataStore.data.map { prefs ->
        StoreSettings(
            isStoreOpen = prefs[Keys.IS_STORE_OPEN] ?: true,
            merchantUpiId = prefs[Keys.MERCHANT_UPI_ID] ?: "halchal.tundla@upi",
            merchantName = prefs[Keys.MERCHANT_NAME] ?: "HALCHAL Street Food",
            hasOwnerPin = !prefs[Keys.OWNER_PIN_HASH].isNullOrBlank()
        )
    }

    suspend fun setStoreOpen(isOpen: Boolean) {
        context.halchalDataStore.edit { prefs ->
            prefs[Keys.IS_STORE_OPEN] = isOpen
        }
    }

    suspend fun updateMerchantUpi(upiId: String, merchantName: String) {
        context.halchalDataStore.edit { prefs ->
            prefs[Keys.MERCHANT_UPI_ID] = upiId.trim()
            prefs[Keys.MERCHANT_NAME] = merchantName.trim().ifBlank { "HALCHAL Street Food" }
        }
    }

    suspend fun setOwnerPin(pin: String) {
        val hash = sha256(pin)
        context.halchalDataStore.edit { prefs ->
            prefs[Keys.OWNER_PIN_HASH] = hash
        }
    }

    suspend fun verifyOwnerPin(pin: String): Boolean {
        val stored = context.halchalDataStore.data.first()[Keys.OWNER_PIN_HASH] ?: return false
        return stored == sha256(pin)
    }

    suspend fun allocateOrderNumber(): Int {
        var allocated = 1001
        context.halchalDataStore.edit { prefs ->
            val current = prefs[Keys.NEXT_ORDER_SEQ] ?: 1001
            allocated = current
            prefs[Keys.NEXT_ORDER_SEQ] = current + 1
        }
        return allocated
    }

    private fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(("halchal_tundla_salt_$input").toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
