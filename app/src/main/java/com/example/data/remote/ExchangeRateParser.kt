package com.example.data.remote

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

/**
 * Parser resiliente basado 100% en Moshi para extraer la tasa USD -> CUP
 * desde la respuesta JSON de Cuban Insights (/api/v1/fx/rates).
 * Soporta tanto el DTO estándar como estructuras anidadas (`data.rates.USD`,
 * `tasas.USD`, arreglos de objetos `{currency, rate}`, etc.).
 */
object ExchangeRateParser {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val dtoAdapter = moshi.adapter(ExchangeRateDto::class.java)
    private val anyAdapter = moshi.adapter(Any::class.java)

    fun extractUsdToCupRate(rawJson: String): Double? {
        if (rawJson.isBlank()) return null

        // 1. Intento directo mediante Moshi DTO
        runCatching {
            val dto = dtoAdapter.fromJson(rawJson)
            val fromRates = dto?.rates?.entries?.firstOrNull { it.key.equals("USD", ignoreCase = true) }?.value
            val fromTasas = dto?.tasas?.entries?.firstOrNull { it.key.equals("USD", ignoreCase = true) }?.value
            val candidate = fromRates ?: fromTasas ?: dto?.usdDirect ?: dto?.usdLower
            if (candidate != null && candidate > 0.0) {
                return candidate
            }
        }

        // 2. Respaldo recursivo con Moshi genérico (Map/List) para variantes anidadas o arreglos
        return runCatching {
            val parsed = anyAdapter.fromJson(rawJson)
            when (parsed) {
                is Map<*, *> -> findUsdInMap(parsed)
                is List<*> -> findUsdInList(parsed)
                else -> null
            }
        }.getOrNull()?.takeIf { it > 0.0 }
    }

    private fun findUsdInMap(map: Map<*, *>): Double? {
        // Claves directas "USD" o "usd_cup"
        for ((k, v) in map) {
            val key = k as? String ?: continue
            if (key.equals("USD", ignoreCase = true) || key.equals("usd_cup", ignoreCase = true)) {
                extractNumericRate(v)?.let { return it }
            }
        }

        // Contenedores habituales: rates, tasas, data, informal, trmi, fx
        val containerKeys = listOf("rates", "tasas", "data", "informal", "trmi", "fx")
        for (container in containerKeys) {
            val child = map.entries.firstOrNull {
                (it.key as? String)?.equals(container, ignoreCase = true) == true
            }?.value
            when (child) {
                is Map<*, *> -> findUsdInMap(child)?.let { return it }
                is List<*> -> findUsdInList(child)?.let { return it }
            }
        }

        // Búsqueda en cualquier otro contenedor hijo
        for ((_, value) in map) {
            when (value) {
                is Map<*, *> -> findUsdInMap(value)?.let { return it }
                is List<*> -> findUsdInList(value)?.let { return it }
            }
        }
        return null
    }

    private fun findUsdInList(list: List<*>): Double? {
        for (item in list) {
            val map = item as? Map<*, *> ?: continue
            val code = listOf("currency", "code", "symbol", "name")
                .firstNotNullOfOrNull { key -> map[key] as? String }
                .orEmpty()
            if (code.equals("USD", ignoreCase = true)) {
                val numeric = extractNumericRate(map)
                if (numeric != null && numeric > 0.0) return numeric
            }
        }
        return null
    }

    private fun extractNumericRate(value: Any?): Double? {
        return when (value) {
            is Number -> value.toDouble().takeIf { it > 0.0 }
            is String -> value.toDoubleOrNull()?.takeIf { it > 0.0 }
            is Map<*, *> -> {
                val numericKeys = listOf("rate", "value", "cup", "mid", "median", "avg", "sell", "buy", "price")
                numericKeys.firstNotNullOfOrNull { key ->
                    when (val raw = value[key]) {
                        is Number -> raw.toDouble().takeIf { it > 0.0 }
                        is String -> raw.toDoubleOrNull()?.takeIf { it > 0.0 }
                        else -> null
                    }
                }
            }
            else -> null
        }
    }
}
