package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.entity.TransactionEntity
import com.example.data.model.CurrencyCode
import com.example.data.model.TransactionType
import com.example.ui.theme.ExpenseTerracotta
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextSecondaryGray
import com.example.util.CurrencyUtils

/**
 * Fila limpia y espaciosa para cada transacción.
 * Muestra el monto en la moneda de visualización actual y también el monto original
 * si fue registrado en la otra moneda (requisito de auditoría e historial en Cuba).
 */
@Composable
fun TransactionItemRow(
    transaction: TransactionEntity,
    displayCurrency: CurrencyCode,
    usdToCupRate: Double,
    showOriginalAndConverted: Boolean = true,
    onDeleteClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val txType = if (transaction.type == TransactionType.INCOME.name) {
        TransactionType.INCOME
    } else {
        TransactionType.EXPENSE
    }
    val visual = resolveCategoryVisual(transaction.category, txType)
    val originalCurrency = if (transaction.originalCurrency == CurrencyCode.USD.code) {
        CurrencyCode.USD
    } else {
        CurrencyCode.CUP
    }

    val isIncome = txType == TransactionType.INCOME
    val displayAmountText = CurrencyUtils.formatCupCentavos(
        amountCupCentavos = transaction.amountCupCentavos,
        displayCurrency = displayCurrency,
        usdToCupRate = usdToCupRate,
        showSign = true
    ).let { formatted ->
        if (!isIncome && !formatted.startsWith("-")) "-$formatted" else formatted
    }

    val originalAmountText = CurrencyUtils.formatAmount(
        amount = transaction.originalAmount,
        currency = originalCurrency,
        showSign = false
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("transaction_item_${transaction.id}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, SubtleBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(visual.containerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = visual.icon,
                    contentDescription = transaction.category,
                    tint = visual.tint,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = transaction.category,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = if (transaction.note.isNotBlank()) {
                    "${transaction.note} · ${CurrencyUtils.formatTransactionDate(transaction.timestampMillis)}"
                } else {
                    CurrencyUtils.formatTransactionDate(transaction.timestampMillis)
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryGray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = displayAmountText,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isIncome) IncomeEmerald else ExpenseTerracotta
                )
                if (showOriginalAndConverted && originalCurrency != displayCurrency) {
                    Text(
                        text = "Orig: $originalAmountText",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondaryGray
                    )
                }
            }

            if (onDeleteClick != null) {
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("delete_transaction_${transaction.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_transaction),
                        tint = TextSecondaryGray,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
