package com.example.util

import com.example.data.model.CurrencyCode
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/**
 * Utilidades de conversión y formateo de moneda para CUP y USD.
 *
 * Lógica crítica de conversión:
 * 1. Al registrar un monto en USD, se multiplica por la tasa vigente (`usdToCupRate`)
 *    usando `BigDecimal` y se almacena internamente en centavos de CUP (`Long`).
 * 2. Al visualizar cualquier monto en la UI en USD, se divide el monto interno en CUP
 *    entre la tasa vigente actual (`amountCup / usdToCupRate`).
 */
object CurrencyUtils {

    private val spanishCubaLocale = Locale("es", "CU")

    private val cupSymbols = DecimalFormatSymbols(Locale.US).apply {
        groupingSeparator = ','
        decimalSeparator = '.'
    }

    fun toCentavos(amount: Double): Long {
        return BigDecimal.valueOf(amount)
            .multiply(BigDecimal(100))
            .setScale(0, RoundingMode.HALF_UP)
            .longValueExact()
    }

    fun convertInputToCupCentavos(
        inputAmount: Double,
        inputCurrency: CurrencyCode,
        usdToCupRate: Double
    ): Long {
        val safeRate = if (usdToCupRate > 0.0) usdToCupRate else 1.0
        val amountInCup = when (inputCurrency) {
            CurrencyCode.CUP -> BigDecimal.valueOf(inputAmount)
            CurrencyCode.USD -> BigDecimal.valueOf(inputAmount).multiply(BigDecimal.valueOf(safeRate))
        }
        return amountInCup
            .multiply(BigDecimal(100))
            .setScale(0, RoundingMode.HALF_UP)
            .longValueExact()
    }

    fun convertCupCentavosToDisplayAmount(
        amountCupCentavos: Long,
        displayCurrency: CurrencyCode,
        usdToCupRate: Double
    ): Double {
        val cupValue = BigDecimal(amountCupCentavos).divide(BigDecimal(100), 6, RoundingMode.HALF_UP)
        return when (displayCurrency) {
            CurrencyCode.CUP -> cupValue.setScale(2, RoundingMode.HALF_UP).toDouble()
            CurrencyCode.USD -> {
                val safeRate = if (usdToCupRate > 0.0) BigDecimal.valueOf(usdToCupRate) else BigDecimal.ONE
                cupValue.divide(safeRate, 2, RoundingMode.HALF_UP).toDouble()
            }
        }
    }

    fun formatAmount(
        amount: Double,
        currency: CurrencyCode,
        showSign: Boolean = false,
        compactWholeCup: Boolean = false
    ): String {
        val isNegative = amount < 0.0
        val absVal = abs(amount)
        val hasDecimals = (absVal * 100.0).let { kotlin.math.round(it) % 100.0 != 0.0 }

        val pattern = when {
            currency == CurrencyCode.CUP && (!hasDecimals || compactWholeCup) -> "#,##0"
            else -> "#,##0.00"
        }
        val formatter = DecimalFormat(pattern, cupSymbols)
        val formattedNumber = formatter.format(absVal)

        val signPrefix = when {
            isNegative -> "-"
            showSign && absVal > 0.0 -> "+"
            else -> ""
        }

        return when (currency) {
            CurrencyCode.CUP -> "$signPrefix$formattedNumber CUP"
            CurrencyCode.USD -> "$signPrefix$$formattedNumber USD"
        }
    }

    fun formatCupCentavos(
        amountCupCentavos: Long,
        displayCurrency: CurrencyCode,
        usdToCupRate: Double,
        showSign: Boolean = false
    ): String {
        val converted = convertCupCentavosToDisplayAmount(amountCupCentavos, displayCurrency, usdToCupRate)
        return formatAmount(converted, displayCurrency, showSign = showSign)
    }

    fun currentYearMonth(): String {
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        return String.format(Locale.US, "%04d-%02d", year, month)
    }

    fun recentYearMonths(count: Int = 12): List<String> {
        val cal = Calendar.getInstance()
        val result = mutableListOf<String>()
        repeat(count) {
            val year = cal.get(Calendar.YEAR)
            val month = cal.get(Calendar.MONTH) + 1
            result.add(String.format(Locale.US, "%04d-%02d", year, month))
            cal.add(Calendar.MONTH, -1)
        }
        return result
    }

    fun formatMonthName(yearMonth: String, includeYear: Boolean = false): String {
        val parts = yearMonth.split("-")
        if (parts.size != 2) return yearMonth
        val year = parts[0].toIntOrNull() ?: return yearMonth
        val month = parts[1].toIntOrNull() ?: return yearMonth

        val monthNames = listOf(
            "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
            "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
        )
        val name = monthNames.getOrElse(month - 1) { yearMonth }
        return if (includeYear) "$name $year" else name
    }

    fun formatTransactionDate(timestampMillis: Long): String {
        val formatter = SimpleDateFormat("dd MMM · HH:mm", spanishCubaLocale)
        return formatter.format(Date(timestampMillis))
    }

    fun formatRateTimestamp(timestampMillis: Long): String {
        if (timestampMillis <= 0L) return "Sin sincronizar"
        val formatter = SimpleDateFormat("dd/MM HH:mm", spanishCubaLocale)
        return formatter.format(Date(timestampMillis))
    }
}
