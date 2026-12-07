package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.entity.TransactionEntity
import com.example.data.model.CurrencyCode
import com.example.ui.components.CurrencyToggleSwitch
import com.example.ui.components.SavingsDonutCard
import com.example.ui.components.TransactionItemRow
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyLightContainer
import com.example.ui.theme.SoftSurfaceVariant
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextSecondaryGray
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningSoftBg
import com.example.ui.viewmodel.LaPlataUiState
import com.example.util.CurrencyUtils

/**
 * Pantalla Principal (Dashboard) minimalista y espaciosa de LaPlata.
 */
@Composable
fun DashboardScreen(
    uiState: LaPlataUiState,
    onSelectMonth: (String) -> Unit,
    onToggleCurrency: (CurrencyCode) -> Unit,
    onRefreshRate: () -> Unit,
    onSaveManualRate: (Double) -> Unit,
    onNavigateToHistory: () -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var monthDropdownExpanded by remember { mutableStateOf(false) }
    var showManualRateDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .testTag("dashboard_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Encabezado: "Resumen de [Mes]" con selector desplegable + Toggle CUP/USD
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { monthDropdownExpanded = true }
                                .minimumInteractiveComponentSize()
                                .padding(horizontal = 4.dp, vertical = 6.dp)
                                .testTag("month_selector_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Column {
                                Text(
                                    text = "LaPlata",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondaryGray
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Resumen de ${CurrencyUtils.formatMonthName(uiState.selectedYearMonth)}",
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = stringResource(R.string.cd_month_selector),
                                        tint = NavyDeep,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }

                        DropdownMenu(
                            expanded = monthDropdownExpanded,
                            onDismissRequest = { monthDropdownExpanded = false }
                        ) {
                            uiState.availableMonths.forEach { yearMonth ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = CurrencyUtils.formatMonthName(yearMonth, includeYear = true),
                                            fontWeight = if (yearMonth == uiState.selectedYearMonth) {
                                                FontWeight.Bold
                                            } else {
                                                FontWeight.Normal
                                            }
                                        )
                                    },
                                    onClick = {
                                        monthDropdownExpanded = false
                                        onSelectMonth(yearMonth)
                                    }
                                )
                            }
                        }
                    }

                    CurrencyToggleSwitch(
                        selectedCurrency = uiState.displayCurrency,
                        onSelectCurrency = onToggleCurrency
                    )
                }
            }

            // 2. Indicador discreto de tasa TRMI (Cuban Insights) y estado caché/offline
            item {
                ExchangeRateStatusCard(
                    usdToCupRate = uiState.usdToCupRate,
                    isUsingCachedRate = uiState.isUsingCachedRate,
                    lastRateUpdatedMillis = uiState.lastRateUpdatedMillis,
                    isRefreshing = uiState.isRefreshingRate,
                    onRefreshClick = onRefreshRate,
                    onEditRateClick = { showManualRateDialog = true }
                )
            }

            // 3. Tarjeta de Ahorro del Mes con gráfico de anillo
            item {
                SavingsDonutCard(
                    incomeCupCentavos = uiState.monthlyTotals.incomeCupCentavos,
                    expenseCupCentavos = uiState.monthlyTotals.expenseCupCentavos,
                    savingsCupCentavos = uiState.monthlyTotals.savingsCupCentavos,
                    displayCurrency = uiState.displayCurrency,
                    usdToCupRate = uiState.usdToCupRate
                )
            }

            // 4. Encabezado de Últimos Movimientos
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Últimos movimientos",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onNavigateToHistory)
                            .minimumInteractiveComponentSize()
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("see_all_history_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Ver historial",
                            style = MaterialTheme.typography.labelLarge,
                            color = NavyDeep
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Ver historial completo",
                            tint = NavyDeep,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // 5. Lista de las últimas 5 transacciones o estado vacío
            if (uiState.recentTransactions.isEmpty()) {
                item {
                    EmptyTransactionsCard(
                        monthName = CurrencyUtils.formatMonthName(uiState.selectedYearMonth)
                    )
                }
            } else {
                items(
                    items = uiState.recentTransactions,
                    key = { it.id }
                ) { transaction ->
                    TransactionItemRow(
                        transaction = transaction,
                        displayCurrency = uiState.displayCurrency,
                        usdToCupRate = uiState.usdToCupRate,
                        showOriginalAndConverted = true,
                        onDeleteClick = { onDeleteTransaction(transaction) }
                    )
                }
            }
        }
    }

    if (showManualRateDialog) {
        ManualRateDialog(
            currentRate = uiState.usdToCupRate,
            onDismiss = { showManualRateDialog = false },
            onSave = { newRate ->
                onSaveManualRate(newRate)
                showManualRateDialog = false
            }
        )
    }
}

@Composable
private fun ExchangeRateStatusCard(
    usdToCupRate: Double,
    isUsingCachedRate: Boolean,
    lastRateUpdatedMillis: Long,
    isRefreshing: Boolean,
    onRefreshClick: () -> Unit,
    onEditRateClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("exchange_rate_card"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, SubtleBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val rateText = if (usdToCupRate % 1.0 == 0.0) {
                        usdToCupRate.toInt().toString()
                    } else {
                        String.format(java.util.Locale.US, "%.2f", usdToCupRate)
                    }
                    Text(
                        text = "Tasa TRMI · 1 USD = $rateText CUP",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = NavyDeep
                    )
                    Text(
                        text = "Fuente: Cuban Insights · ${CurrencyUtils.formatRateTimestamp(lastRateUpdatedMillis)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondaryGray
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEditRateClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("edit_rate_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Ajustar tasa manualmente",
                            tint = TextSecondaryGray,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    IconButton(
                        onClick = onRefreshClick,
                        enabled = !isRefreshing,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("refresh_rate_button")
                    ) {
                        if (isRefreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = NavyDeep
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.cd_refresh_rate),
                                tint = NavyDeep,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = isUsingCachedRate,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = WarningSoftBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cached_rate_notice")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudOff,
                            contentDescription = "Modo caché",
                            tint = WarningAmber,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Tasa de caché (puede no estar actualizada)",
                            style = MaterialTheme.typography.labelSmall,
                            color = WarningAmber,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyTransactionsCard(monthName: String) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("empty_transactions_card"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, SubtleBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(NavyLightContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccountBalanceWallet,
                    contentDescription = "Sin movimientos",
                    tint = NavyDeep,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = "Sin movimientos en $monthName",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Toca el botón + para registrar tus ingresos o gastos en CUP o USD, incluso sin Internet.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondaryGray,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ManualRateDialog(
    currentRate: Double,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    var rateText by remember {
        mutableStateOf(
            if (currentRate % 1.0 == 0.0) currentRate.toInt().toString() else currentRate.toString()
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Tasa manual de respaldo",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Si estás sin conexión, puedes ajustar temporalmente cuántos CUP equivale 1 USD.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryGray
                )
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { input ->
                        if (input.all { it.isDigit() || it == '.' }) {
                            rateText = input
                        }
                    },
                    label = { Text("1 USD en CUP") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val parsed = rateText.toDoubleOrNull()
                    if (parsed != null && parsed > 0.0) {
                        onSave(parsed)
                    }
                }
            ) {
                Text("Guardar", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
