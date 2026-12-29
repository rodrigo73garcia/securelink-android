package com.securelink

import android.app.Application
import android.util.Log
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.securelink.core.NotificationHelper
import com.securelink.core.SecureLinkEngine
import com.securelink.worker.DefaultBrowserCheckWorker
import java.util.concurrent.TimeUnit

class SecureLinkApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        // Inicializa motor de análise (Kotlin puro ou Rust nativo se disponível)
        SecureLinkEngine.init(this)
        Log.d("SecureLink", "Engine inicializado. Nativo disponível: ${SecureLinkEngine.isNativeAvailable()}")

        NotificationHelper.ensureChannels(this)

        // Retire the legacy unsigned download, including on upgrades.
        WorkManager.getInstance(this).cancelUniqueWork("blocklist_update")
        scheduleDefaultBrowserCheck()
    }

    private fun scheduleDefaultBrowserCheck() {
        // WorkManager exige mínimo de 15 minutos; usamos 12h
        val checkRequest = PeriodicWorkRequestBuilder<DefaultBrowserCheckWorker>(
            12, TimeUnit.HOURS
        )
            .setConstraints(
                Constraints.Builder()
                    .setRequiresCharging(false)
                    .build()
            )
            .build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            DefaultBrowserCheckWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            checkRequest
        )
    }
}