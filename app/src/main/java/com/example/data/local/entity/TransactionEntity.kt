package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Entidad Room que representa un movimiento financiero.
 *
 * Estrategia de precisión (CRÍTICA):
 * - Todos los montos internos se guardan en centavos de CUP (`amountCupCentavos: Long`)
 *   para evitar errores de redondeo de punto flotante al sumar ingresos, gastos y ahorros.
 * - Adicionalmente se almacena el monto y moneda original (`originalAmountCentavos`, `originalCurrency`)
 *   y la tasa aplicada (`exchangeRateUsed`) para mostrar el histórico exacto tal como fue ingresado.
 */
@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["yearMonth"]),
        Index(value = ["timestampMillis"])
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val type: String, // "INCOME" o "EXPENSE"
    val category: String,
    val amountCupCentavos: Long,
    val originalAmountCentavos: Long,
    val originalCurrency: String, // "CUP" o "USD"
    val exchangeRateUsed: Double,
    val note: String = "",
    val timestampMillis: Long = System.currentTimeMillis(),
    val yearMonth: String // Formato "YYYY-MM", ej. "2026-12"
) {
    val amountCup: Double
        get() = amountCupCentavos / 100.0

    val originalAmount: Double
        get() = originalAmountCentavos / 100.0
}
