package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.PreferencesManager
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.model.CurrencyCode
import com.example.data.model.TransactionType
import com.example.data.repository.RateRefreshResult
import com.example.data.repository.TransactionRepository
import com.example.util.CurrencyUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MonthlyTotals(
    val incomeCupCentavos: Long = 0L,
    val expenseCupCentavos: Long = 0L
) {
    val savingsCupCentavos: Long
        get() = incomeCupCentavos - expenseCupCentavos
}

data class LaPlataUiState(
    val selectedYearMonth: String = CurrencyUtils.currentYearMonth(),
    val availableMonths: List<String> = CurrencyUtils.recentYearMonths(12),
    val displayCurrency: CurrencyCode = CurrencyCode.CUP,
    val usdToCupRate: Double = PreferencesManager.DEFAULT_FALLBACK_USD_RATE,
    val isUsingCachedRate: Boolean = true,
    val hasEverFetchedLiveRate: Boolean = false,
    val lastRateUpdatedMillis: Long = 0L,
    val isRefreshingRate: Boolean = false,
    val rateErrorMessage: String? = null,
    val monthlyTotals: MonthlyTotals = MonthlyTotals(),
    val recentTransactions: List<TransactionEntity> = emptyList(),
    val allTransactionsGroupedByMonth: Map<String, List<TransactionEntity>> = emptyMap(),
    val incomeCategories: List<CategoryEntity> = emptyList(),
    val expenseCategories: List<CategoryEntity> = emptyList()
)

private data class BaseControlState(
    val selectedMonth: String,
    val ratePrefs: PreferencesManager.RatePreferences,
    val isRefreshing: Boolean,
    val errorMsg: String?,
    val availableDbMonths: List<String>
)

private data class TransactionSnapshotState(
    val monthTransactions: List<TransactionEntity>,
    val allTransactions: List<TransactionEntity>,
    val incomeCategories: List<CategoryEntity>,
    val expenseCategories: List<CategoryEntity>
)

@OptIn(ExperimentalCoroutinesApi::class)
class TransactionViewModel(
    private val repository: TransactionRepository
) : ViewModel() {

    private val selectedMonthFlow = MutableStateFlow(CurrencyUtils.currentYearMonth())
    private val isRefreshingRateFlow = MutableStateFlow(false)
    private val rateErrorMessageFlow = MutableStateFlow<String?>(null)

    private val monthTransactionsFlow = selectedMonthFlow.flatMapLatest { month ->
        repository.getTransactionsByMonth(month)
    }

    private val baseControlFlow = combine(
        selectedMonthFlow,
        repository.ratePreferencesFlow,
        isRefreshingRateFlow,
        rateErrorMessageFlow,
        repository.availableMonthsFlow
    ) { month, ratePrefs, isRefreshing, errorMsg, dbMonths ->
        BaseControlState(
            selectedMonth = month,
            ratePrefs = ratePrefs,
            isRefreshing = isRefreshing,
            errorMsg = errorMsg,
            availableDbMonths = dbMonths
        )
    }

    private val transactionSnapshotFlow = combine(
        monthTransactionsFlow,
        repository.allTransactionsFlow,
        repository.getCategoriesByType(TransactionType.INCOME),
        repository.getCategoriesByType(TransactionType.EXPENSE)
    ) { monthTxs, allTxs, incomeCats, expenseCats ->
        TransactionSnapshotState(
            monthTransactions = monthTxs,
            allTransactions = allTxs,
            incomeCategories = incomeCats,
            expenseCategories = expenseCats
        )
    }

    val uiState: StateFlow<LaPlataUiState> = combine(
        baseControlFlow,
        transactionSnapshotFlow
    ) { control, snapshot ->
        var incomeCentavos = 0L
        var expenseCentavos = 0L

        for (tx in snapshot.monthTransactions) {
            if (tx.type == TransactionType.INCOME.name) {
                incomeCentavos += tx.amountCupCentavos
            } else {
                expenseCentavos += tx.amountCupCentavos
            }
        }

        val mergedMonths = (CurrencyUtils.recentYearMonths(12) + control.availableDbMonths)
            .distinct()
            .sortedDescending()

        val groupedHistory = snapshot.allTransactions
            .groupBy { it.yearMonth }
            .toSortedMap(compareByDescending { it })

        LaPlataUiState(
            selectedYearMonth = control.selectedMonth,
            availableMonths = mergedMonths,
            displayCurrency = control.ratePrefs.displayCurrency,
            usdToCupRate = control.ratePrefs.usdToCupRate,
            isUsingCachedRate = control.ratePrefs.isUsingCachedRate,
            hasEverFetchedLiveRate = control.ratePrefs.hasEverFetchedLiveRate,
            lastRateUpdatedMillis = control.ratePrefs.lastUpdatedMillis,
            isRefreshingRate = control.isRefreshing,
            rateErrorMessage = control.errorMsg,
            monthlyTotals = MonthlyTotals(
                incomeCupCentavos = incomeCentavos,
                expenseCupCentavos = expenseCentavos
            ),
            recentTransactions = snapshot.monthTransactions.take(5),
            allTransactionsGroupedByMonth = groupedHistory,
            incomeCategories = snapshot.incomeCategories,
            expenseCategories = snapshot.expenseCategories
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LaPlataUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureDefaultCategoriesSeeded()
        }
        // Al abrir la app, intentamos actualizar la tasa de cambio automáticamente
        refreshExchangeRate()
    }

    fun refreshExchangeRate() {
        if (isRefreshingRateFlow.value) return
        viewModelScope.launch {
            isRefreshingRateFlow.value = true
            when (val result = repository.refreshExchangeRate()) {
                is RateRefreshResult.Success -> {
                    rateErrorMessageFlow.value = null
                }
                is RateRefreshResult.CachedFallback -> {
                    rateErrorMessageFlow.value = result.friendlyMessage
                }
            }
            isRefreshingRateFlow.value = false
        }
    }

    fun dismissRateError() {
        rateErrorMessageFlow.value = null
    }

    fun selectMonth(yearMonth: String) {
        selectedMonthFlow.value = yearMonth
    }

    fun toggleDisplayCurrency(currency: CurrencyCode) {
        viewModelScope.launch {
            repository.setDisplayCurrency(currency)
        }
    }

    fun saveManualRate(rate: Double) {
        if (rate <= 0.0) return
        viewModelScope.launch {
            repository.setManualExchangeRate(rate)
            rateErrorMessageFlow.value = null
        }
    }

    fun addTransaction(
        type: TransactionType,
        category: String,
        amount: Double,
        inputCurrency: CurrencyCode,
        note: String
    ) {
        if (amount <= 0.0 || category.isBlank()) return
        val activeRate = uiState.value.usdToCupRate
        viewModelScope.launch {
            repository.addTransaction(
                type = type,
                category = category,
                amount = amount,
                inputCurrency = inputCurrency,
                note = note,
                currentUsdRate = activeRate
            )
        }
    }

    fun deleteTransaction(transaction: TransactionEntity) {
        viewModelScope.launch {
            repository.deleteTransaction(transaction.id)
        }
    }

    fun restoreTransaction(transaction: TransactionEntity) {
        viewModelScope.launch {
            repository.restoreTransaction(transaction)
        }
    }

    fun addCustomCategory(name: String, type: TransactionType) {
        viewModelScope.launch {
            repository.addCustomCategory(name, type)
        }
    }

    fun renameCategory(category: CategoryEntity, newName: String) {
        viewModelScope.launch {
            repository.renameCategory(category, newName)
        }
    }

    fun deleteCustomCategory(categoryId: Long) {
        viewModelScope.launch {
            repository.deleteCustomCategory(categoryId)
        }
    }

    class Factory(private val repository: TransactionRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(TransactionViewModel::class.java)) {
                return TransactionViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
