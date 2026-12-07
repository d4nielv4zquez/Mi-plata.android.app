package com.example.data.repository

import com.example.data.local.AppDatabase
import com.example.data.local.CategoryDao
import com.example.data.local.PreferencesManager
import com.example.data.local.TransactionDao
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.model.CurrencyCode
import com.example.data.model.TransactionType
import com.example.data.remote.ExchangeRateApi
import com.example.data.remote.ExchangeRateParser
import com.example.util.CurrencyUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.Calendar
import java.util.Locale

sealed interface RateRefreshResult {
    data class Success(val usdToCupRate: Double) : RateRefreshResult
    data class CachedFallback(
        val cachedRate: Double,
        val friendlyMessage: String
    ) : RateRefreshResult
}

/**
 * Repositorio central (Repository Pattern) que unifica:
 * - Persistencia local offline-first (Room para transacciones y categorías)
 * - Preferencias y caché de tasa (DataStore)
 * - Actualización de tasa TRMI vía Cuban Insights API (Retrofit)
 */
class TransactionRepository(
    private val transactionDao: TransactionDao,
    private val categoryDao: CategoryDao,
    private val preferencesManager: PreferencesManager,
    private val exchangeRateApi: ExchangeRateApi
) {

    val ratePreferencesFlow: Flow<PreferencesManager.RatePreferences> =
        preferencesManager.ratePreferencesFlow

    val allTransactionsFlow: Flow<List<TransactionEntity>> =
        transactionDao.getAllTransactions()

    val availableMonthsFlow: Flow<List<String>> =
        transactionDao.getAvailableMonths()

    fun getTransactionsByMonth(yearMonth: String): Flow<List<TransactionEntity>> =
        transactionDao.getTransactionsByMonth(yearMonth)

    fun getRecentTransactionsByMonth(yearMonth: String): Flow<List<TransactionEntity>> =
        transactionDao.getRecentTransactionsByMonth(yearMonth)

    fun getCategoriesByType(type: TransactionType): Flow<List<CategoryEntity>> =
        categoryDao.getCategoriesByType(type.name)

    suspend fun ensureDefaultCategoriesSeeded() {
        AppDatabase.seedCategories(categoryDao)
    }

    /**
     * Registra una transacción offline-first.
     * Convierte cualquier entrada en USD a centavos de CUP usando la tasa vigente,
     * manteniendo también el monto y moneda originales para auditoría e historial.
     */
    suspend fun addTransaction(
        type: TransactionType,
        category: String,
        amount: Double,
        inputCurrency: CurrencyCode,
        note: String,
        currentUsdRate: Double,
        timestampMillis: Long = System.currentTimeMillis()
    ) {
        val cupCentavos = CurrencyUtils.convertInputToCupCentavos(
            inputAmount = amount,
            inputCurrency = inputCurrency,
            usdToCupRate = currentUsdRate
        )
        val originalCentavos = CurrencyUtils.toCentavos(amount)
        val cal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
        val yearMonth = String.format(
            Locale.US,
            "%04d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1
        )

        val entity = TransactionEntity(
            type = type.name,
            category = category.trim(),
            amountCupCentavos = cupCentavos,
            originalAmountCentavos = originalCentavos,
            originalCurrency = inputCurrency.code,
            exchangeRateUsed = currentUsdRate,
            note = note.trim(),
            timestampMillis = timestampMillis,
            yearMonth = yearMonth
        )
        transactionDao.insertTransaction(entity)
    }

    suspend fun restoreTransaction(transaction: TransactionEntity) {
        transactionDao.insertTransaction(transaction)
    }

    suspend fun deleteTransaction(transactionId: Long) {
        transactionDao.deleteTransactionById(transactionId)
    }

    suspend fun addCustomCategory(name: String, type: TransactionType): Boolean {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return false
        val id = categoryDao.insertCategory(
            CategoryEntity(name = cleanName, type = type.name, isDefault = false)
        )
        return id != -1L
    }

    suspend fun renameCategory(category: CategoryEntity, newName: String) {
        val cleanName = newName.trim()
        if (cleanName.isNotEmpty()) {
            categoryDao.updateCategory(category.copy(name = cleanName))
        }
    }

    suspend fun deleteCustomCategory(categoryId: Long) {
        categoryDao.deleteCustomCategory(categoryId)
    }

    suspend fun setDisplayCurrency(currency: CurrencyCode) {
        preferencesManager.setDisplayCurrency(currency)
    }

    suspend fun setManualExchangeRate(rate: Double) {
        if (rate > 0.0) {
            preferencesManager.saveManualRate(rate)
        }
    }

    /**
     * Obtiene la tasa informal USD -> CUP desde Cuban Insights (`api/v1/fx/rates`).
     * Si ocurre cualquier fallo de red, límite de cuota (HTTP 429) o error de parseo,
     * conserva la última tasa guardada en DataStore y notifica de forma amigable.
     */
    suspend fun refreshExchangeRate(): RateRefreshResult = withContext(Dispatchers.IO) {
        val currentPrefs = preferencesManager.ratePreferencesFlow.first()
        try {
            val response = exchangeRateApi.getFxRates()
            if (!response.isSuccessful) {
                preferencesManager.markRateAsCachedFallback()
                val detail = when (response.code()) {
                    429 -> "Límite diario de consultas alcanzado. Usando último valor guardado."
                    in 500..599 -> "Servicio temporalmente no disponible. Usando último valor guardado."
                    else -> "No se pudo actualizar la tasa. Usando último valor guardado."
                }
                return@withContext RateRefreshResult.CachedFallback(
                    cachedRate = currentPrefs.usdToCupRate,
                    friendlyMessage = detail
                )
            }

            val rawJson = response.body()?.string().orEmpty()
            val usdRate = ExchangeRateParser.extractUsdToCupRate(rawJson)

            if (usdRate != null && usdRate > 0.0) {
                preferencesManager.saveFetchedRate(usdRate)
                RateRefreshResult.Success(usdRate)
            } else {
                preferencesManager.markRateAsCachedFallback()
                RateRefreshResult.CachedFallback(
                    cachedRate = currentPrefs.usdToCupRate,
                    friendlyMessage = "Respuesta inesperada del servidor. Usando último valor guardado."
                )
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: SocketTimeoutException) {
            preferencesManager.markRateAsCachedFallback()
            RateRefreshResult.CachedFallback(
                cachedRate = currentPrefs.usdToCupRate,
                friendlyMessage = "Conexión lenta o sin respuesta. Usando último valor guardado."
            )
        } catch (_: IOException) {
            preferencesManager.markRateAsCachedFallback()
            RateRefreshResult.CachedFallback(
                cachedRate = currentPrefs.usdToCupRate,
                friendlyMessage = "Sin conexión a Internet. Usando último valor guardado."
            )
        } catch (_: Exception) {
            preferencesManager.markRateAsCachedFallback()
            RateRefreshResult.CachedFallback(
                cachedRate = currentPrefs.usdToCupRate,
                friendlyMessage = "No se pudo actualizar la tasa. Usando último valor guardado."
            )
        }
    }
}
