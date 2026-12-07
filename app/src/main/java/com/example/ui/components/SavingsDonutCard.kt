package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CurrencyCode
import com.example.ui.theme.ExpenseSoftBg
import com.example.ui.theme.ExpenseTerracotta
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.IncomeSoftBg
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.SoftSurfaceVariant
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextSecondaryGray
import com.example.util.CurrencyUtils
import kotlin.math.roundToInt

/**
 * Switch elegante tipo píldora para alternar instantáneamente entre CUP y USD.
 */
@Composable
fun CurrencyToggleSwitch(
    selectedCurrency: CurrencyCode,
    onSelectCurrency: (CurrencyCode) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .testTag("currency_toggle_container"),
        shape = RoundedCornerShape(24.dp),
        color = SoftSurfaceVariant,
        border = BorderStroke(1.dp, SubtleBorder)
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CurrencyCode.entries.forEach { currency ->
                val isSelected = selectedCurrency == currency
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) NavyDeep else Color.Transparent,
                    animationSpec = tween(200),
                    label = "currencyBg"
                )
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) Color.White else TextSecondaryGray,
                    animationSpec = tween(200),
                    label = "currencyText"
                )

                Box(
                    modifier = Modifier
                        .height(40.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(bgColor)
                        .clickable { onSelectCurrency(currency) }
                        .padding(horizontal = 16.dp)
                        .testTag("currency_toggle_${currency.code.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = currency.code,
                        style = MaterialTheme.typography.labelLarge,
                        color = textColor,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

/**
 * Tarjeta principal de Ahorros del Mes con gráfico de anillo minimalista
 * que representa la proporción de Ingresos vs. Gastos.
 */
@Composable
fun SavingsDonutCard(
    incomeCupCentavos: Long,
    expenseCupCentavos: Long,
    savingsCupCentavos: Long,
    displayCurrency: CurrencyCode,
    usdToCupRate: Double,
    modifier: Modifier = Modifier
) {
    val totalFlow = (incomeCupCentavos + expenseCupCentavos).coerceAtLeast(0L)
    val targetIncomeRatio = if (totalFlow > 0L) {
        incomeCupCentavos.toFloat() / totalFlow.toFloat()
    } else {
        0f
    }
    val targetExpenseRatio = if (totalFlow > 0L) {
        expenseCupCentavos.toFloat() / totalFlow.toFloat()
    } else {
        0f
    }

    val animatedIncomeRatio by animateFloatAsState(
        targetValue = targetIncomeRatio,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "incomeArc"
    )
    val animatedExpenseRatio by animateFloatAsState(
        targetValue = targetExpenseRatio,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "expenseArc"
    )

    val secondaryCurrency = if (displayCurrency == CurrencyCode.CUP) CurrencyCode.USD else CurrencyCode.CUP
    val savingsFormatted = CurrencyUtils.formatCupCentavos(
        amountCupCentavos = savingsCupCentavos,
        displayCurrency = displayCurrency,
        usdToCupRate = usdToCupRate,
        showSign = savingsCupCentavos < 0L
    )
    val equivalentFormatted = CurrencyUtils.formatCupCentavos(
        amountCupCentavos = savingsCupCentavos,
        displayCurrency = secondaryCurrency,
        usdToCupRate = usdToCupRate,
        showSign = savingsCupCentavos < 0L
    )

    val savingsRatePercent = if (incomeCupCentavos > 0L) {
        ((savingsCupCentavos.toDouble() / incomeCupCentavos.toDouble()) * 100.0).roundToInt()
    } else {
        0
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("savings_summary_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, SubtleBorder)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Ahorros del mes",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextSecondaryGray
                    )
                    Text(
                        text = savingsFormatted,
                        style = MaterialTheme.typography.displaySmall,
                        color = if (savingsCupCentavos >= 0L) NavyDeep else ExpenseTerracotta,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "≈ $equivalentFormatted",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryGray
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Gráfico de anillo minimalista: Ingresos vs. Gastos
                Box(
                    modifier = Modifier.size(96.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                        val strokeWidth = 10.dp.toPx()
                        val arcStroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)

                        // Pista base neutra
                        drawArc(
                            color = SoftSurfaceVariant,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokeWidth)
                        )

                        if (totalFlow > 0L) {
                            val gapDegrees = if (animatedIncomeRatio > 0f && animatedExpenseRatio > 0f) 10f else 0f
                            val availableSweep = 360f - (gapDegrees * 2f)
                            val incomeSweep = (animatedIncomeRatio * availableSweep).coerceAtLeast(0f)
                            val expenseSweep = (animatedExpenseRatio * availableSweep).coerceAtLeast(0f)

                            if (incomeSweep > 0f) {
                                drawArc(
                                    color = IncomeEmerald,
                                    startAngle = -90f,
                                    sweepAngle = incomeSweep,
                                    useCenter = false,
                                    style = arcStroke
                                )
                            }
                            if (expenseSweep > 0f) {
                                drawArc(
                                    color = ExpenseTerracotta,
                                    startAngle = -90f + incomeSweep + gapDegrees,
                                    sweepAngle = expenseSweep,
                                    useCenter = false,
                                    style = arcStroke
                                )
                            }
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (incomeCupCentavos > 0L) "$savingsRatePercent%" else "—",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (savingsCupCentavos >= 0L) NavyDeep else ExpenseTerracotta
                        )
                        Text(
                            text = "ahorro",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondaryGray
                        )
                    }
                }
            }

            HorizontalDivider(color = SubtleBorder)

            // Desglose Ingresos vs. Gastos
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricPill(
                    label = "Ingresos",
                    amountText = CurrencyUtils.formatCupCentavos(
                        amountCupCentavos = incomeCupCentavos,
                        displayCurrency = displayCurrency,
                        usdToCupRate = usdToCupRate
                    ),
                    icon = Icons.Rounded.ArrowUpward,
                    tint = IncomeEmerald,
                    containerColor = IncomeSoftBg,
                    modifier = Modifier.weight(1f)
                )
                MetricPill(
                    label = "Gastos",
                    amountText = CurrencyUtils.formatCupCentavos(
                        amountCupCentavos = expenseCupCentavos,
                        displayCurrency = displayCurrency,
                        usdToCupRate = usdToCupRate
                    ),
                    icon = Icons.Rounded.ArrowDownward,
                    tint = ExpenseTerracotta,
                    containerColor = ExpenseSoftBg,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun MetricPill(
    label: String,
    amountText: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = SoftSurfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(containerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondaryGray
                )
                Text(
                    text = amountText,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
