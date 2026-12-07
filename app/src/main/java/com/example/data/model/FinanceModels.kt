package com.example.data.model

/**
 * Monedas soportadas por LaPlata.
 * Todos los montos internos se normalizan a CUP para preservar precisión financiera.
 */
enum class CurrencyCode(val symbol: String, val code: String) {
    CUP(symbol = "$", code = "CUP"),
    USD(symbol = "$", code = "USD")
}

/**
 * Tipo de movimiento financiero.
 */
enum class TransactionType(val label: String) {
    INCOME("Ingreso"),
    EXPENSE("Gasto")
}
