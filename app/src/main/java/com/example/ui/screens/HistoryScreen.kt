package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.TransactionEntity
import com.example.data.model.CurrencyCode
import com.example.data.model.TransactionType
import com.example.ui.components.CurrencyToggleSwitch
import com.example.ui.components.TransactionItemRow
import com.example.ui.theme.ExpenseTerracotta
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.SoftSurfaceVariant
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextSecondaryGray
import com.example.ui.viewmodel.LaPlataUiState
import com.example.util.CurrencyUtils

/**
 * Pantalla de Registro Histórico agrupado por mes.
 * Cada transacción muestra fecha, categoría, monto original y su equivalente
 * en la moneda seleccionada para visualización.
 */
@Composable
fun HistoryScreen(
    uiState: LaPlataUiState,
    onToggleCurrency: (CurrencyCode) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val grouped = uiState.allTransactionsGroupedByMonth

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .testTag("history_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Historial",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Movimientos agrupados por mes",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondaryGray
                        )
                    }

                    CurrencyToggleSwitch(
                        selectedCurrency = uiState.displayCurrency,
                        onSelectCurrency = onToggleCurrency
                    )
                }
            }

            if (grouped.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                            .testTag("empty_history_card"),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, SubtleBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 36.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ReceiptLong,
                                contentDescription = "Historial vacío",
                                tint = NavyDeep,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "Aún no tienes movimientos",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Tus ingresos y gastos aparecerán aquí organizados por mes con su equivalencia en CUP y USD.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondaryGray,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                grouped.forEach { (yearMonth, monthTransactions) ->
                    val monthNetCentavos = monthTransactions.sumOf { tx ->
                        if (tx.type == TransactionType.INCOME.name) tx.amountCupCentavos else -tx.amountCupCentavos
                    }

                    item(key = "header_$yearMonth") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SoftSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = CurrencyUtils.formatMonthName(yearMonth, includeYear = true),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = NavyDeep
                                )
                                Text(
                                    text = CurrencyUtils.formatCupCentavos(
                                        amountCupCentavos = monthNetCentavos,
                                        displayCurrency = uiState.displayCurrency,
                                        usdToCupRate = uiState.usdToCupRate,
                                        showSign = true
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (monthNetCentavos >= 0L) IncomeEmerald else ExpenseTerracotta
                                )
                            }
                        }
                    }

                    items(
                        items = monthTransactions,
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
    }
}
