package com.example.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.LaPlataApplication
import com.example.data.repository.RateRefreshResult

/**
 * Worker periódico (cada 12 horas) para actualizar la tasa TRMI de Cuban Insights
 * en segundo plano cuando haya conectividad, cuidando la cuota gratuita de 100 req/día.
 */
class ExchangeRateWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? LaPlataApplication ?: return Result.failure()
        return when (app.container.transactionRepository.refreshExchangeRate()) {
            is RateRefreshResult.Success -> Result.success()
            is RateRefreshResult.CachedFallback -> Result.retry()
        }
    }

    companion object {
        const val UNIQUE_WORK_NAME = "laplata_exchange_rate_sync_12h"
    }
}
