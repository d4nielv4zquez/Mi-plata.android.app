package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.CurrencyCode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "laplata_preferences")

/**
 * Preferencias persistentes en DataStore para almacenar:
 * - La última tasa de cambio USD -> CUP obtenida de Cuban Insights.
 * - Bandera de caché / estado de actualización para entornos offline.
 * - Moneda de visualización preferida (CUP o USD).
 */
class PreferencesManager(private val context: Context) {

    companion object {
        // Valor de respaldo inicial mientras nunca se haya completado una descarga exitosa
        const val DEFAULT_FALLBACK_USD_RATE = 320.0

        private val KEY_USD_TO_CUP_RATE = doublePreferencesKey("usd_to_cup_rate")
        private val KEY_LAST_RATE_UPDATE_MILLIS = longPreferencesKey("last_rate_update_millis")
        private val KEY_IS_USING_CACHED_RATE = booleanPreferencesKey("is_using_cached_rate")
        private val KEY_DISPLAY_CURRENCY = stringPreferencesKey("display_currency")
        private val KEY_HAS_LIVE_RATE = booleanPreferencesKey("has_live_rate")
    }

    data class RatePreferences(
        val usdToCupRate: Double = DEFAULT_FALLBACK_USD_RATE,
        val lastUpdatedMillis: Long = 0L,
        val isUsingCachedRate: Boolean = true,
        val hasEverFetchedLiveRate: Boolean = false,
        val displayCurrency: CurrencyCode = CurrencyCode.CUP
    )

    val ratePreferencesFlow: Flow<RatePreferences> = context.dataStore.data.map { prefs ->
        val savedCurrency = prefs[KEY_DISPLAY_CURRENCY]
        val currency = CurrencyCode.entries.firstOrNull { it.code == savedCurrency } ?: CurrencyCode.CUP
        RatePreferences(
            usdToCupRate = prefs[KEY_USD_TO_CUP_RATE] ?: DEFAULT_FALLBACK_USD_RATE,
            lastUpdatedMillis = prefs[KEY_LAST_RATE_UPDATE_MILLIS] ?: 0L,
            isUsingCachedRate = prefs[KEY_IS_USING_CACHED_RATE] ?: true,
            hasEverFetchedLiveRate = prefs[KEY_HAS_LIVE_RATE] ?: false,
            displayCurrency = currency
        )
    }

    suspend fun saveFetchedRate(usdToCupRate: Double, timestampMillis: Long = System.currentTimeMillis()) {
        context.dataStore.edit { prefs ->
            prefs[KEY_USD_TO_CUP_RATE] = usdToCupRate
            prefs[KEY_LAST_RATE_UPDATE_MILLIS] = timestampMillis
            prefs[KEY_IS_USING_CACHED_RATE] = false
            prefs[KEY_HAS_LIVE_RATE] = true
        }
    }

    suspend fun saveManualRate(usdToCupRate: Double, timestampMillis: Long = System.currentTimeMillis()) {
        context.dataStore.edit { prefs ->
            prefs[KEY_USD_TO_CUP_RATE] = usdToCupRate
            prefs[KEY_LAST_RATE_UPDATE_MILLIS] = timestampMillis
            prefs[KEY_IS_USING_CACHED_RATE] = true
        }
    }

    suspend fun markRateAsCachedFallback() {
        context.dataStore.edit { prefs ->
            prefs[KEY_IS_USING_CACHED_RATE] = true
        }
    }

    suspend fun setDisplayCurrency(currency: CurrencyCode) {
        context.dataStore.edit { prefs ->
            prefs[KEY_DISPLAY_CURRENCY] = currency.code
        }
    }
}
