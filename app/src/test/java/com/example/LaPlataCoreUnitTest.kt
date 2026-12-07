package com.example

import com.example.data.model.CurrencyCode
import com.example.data.remote.ExchangeRateParser
import com.example.ui.viewmodel.MonthlyTotals
import com.example.util.CurrencyUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LaPlataCoreUnitTest {

    @Test
    fun `extracts USD rate from standard rates JSON`() {
        val json = """{"rates":{"USD":325.5,"MLC":270.0,"USDT":330.0}}"""
        val rate = ExchangeRateParser.extractUsdToCupRate(json)
        assertEquals(325.5, rate!!, 0.001)
    }

    @Test
    fun `extracts USD rate from nested data object`() {
        val json = """{"status":"ok","data":{"rates":{"USD":340.0,"MLC":280.0}}}"""
        val rate = ExchangeRateParser.extractUsdToCupRate(json)
        assertEquals(340.0, rate!!, 0.001)
    }

    @Test
    fun `extracts USD rate from array payload`() {
        val json = """[{"currency":"MLC","rate":270},{"currency":"USD","rate":318.0}]"""
        val rate = ExchangeRateParser.extractUsdToCupRate(json)
        assertEquals(318.0, rate!!, 0.001)
    }

    @Test
    fun `returns null for invalid or zero rate JSON`() {
        assertNull(ExchangeRateParser.extractUsdToCupRate("""{"rates":{"USD":0}}"""))
        assertNull(ExchangeRateParser.extractUsdToCupRate(""))
        assertNull(ExchangeRateParser.extractUsdToCupRate("not-json"))
    }

    @Test
    fun `converts USD input to CUP centavos accurately`() {
        val centavos = CurrencyUtils.convertInputToCupCentavos(
            inputAmount = 25.50,
            inputCurrency = CurrencyCode.USD,
            usdToCupRate = 320.0
        )
        // 25.50 * 320 = 8160.00 CUP -> 816000 centavos
        assertEquals(816000L, centavos)

        val convertedBackUsd = CurrencyUtils.convertCupCentavosToDisplayAmount(
            amountCupCentavos = centavos,
            displayCurrency = CurrencyCode.USD,
            usdToCupRate = 320.0
        )
        assertEquals(25.50, convertedBackUsd, 0.001)
    }

    @Test
    fun `calculates monthly savings as income minus expense`() {
        val totals = MonthlyTotals(
            incomeCupCentavos = 1_500_000L,
            expenseCupCentavos = 950_000L
        )
        assertEquals(550_000L, totals.savingsCupCentavos)
    }
}
