package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.GET

/**
 * Modelo de referencia para la respuesta JSON de Cuban Insights (/api/v1/fx/rates).
 * Replica el índice TRMI (USD -> CUP, MLC -> CUP, USDT -> CUP) evitando tasas.eltoque.com
 * que se encuentra bloqueada/inaccesible desde Cuba.
 */
@JsonClass(generateAdapter = true)
data class ExchangeRateDto(
    @Json(name = "rates") val rates: Map<String, Double>? = null,
    @Json(name = "tasas") val tasas: Map<String, Double>? = null,
    @Json(name = "USD") val usdDirect: Double? = null,
    @Json(name = "usd") val usdLower: Double? = null
)

/**
 * Interfaz Retrofit para consultar las tasas informales desde Cuban Insights.
 * URL base: https://cubaninsights.com/
 */
interface ExchangeRateApi {

    companion object {
        const val BASE_URL = "https://cubaninsights.com/"
    }

    /**
     * Realiza una petición GET a https://cubaninsights.com/api/v1/fx/rates.
     * Se devuelve ResponseBody para soportar variaciones de esquema JSON de forma resiliente
     * y evitar caídas ante cambios menores de la API externa.
     */
    @GET("api/v1/fx/rates")
    suspend fun getFxRates(): Response<ResponseBody>
}
