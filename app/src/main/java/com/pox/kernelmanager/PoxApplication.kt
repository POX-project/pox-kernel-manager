package com.pox.kernelmanager

import android.app.Application
import com.pox.kernelmanager.data.repo.TuningRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class PoxApplication : Application() {

    /** App-scoped, supervised; cancelled in [onTerminate] so nothing outlives the process. */
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    companion object {
        lateinit var instance: PoxApplication
            private set
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        com.pox.kernelmanager.data.learning.AdaptiveLearningManager.init(this)

        appScope.launch {
            com.pox.kernelmanager.data.repo.VanillaControls.register()
            // Repair saved settings when the boot receiver could not run.
            runCatching {
                TuningRepository.restoreChargeLimitFromPrefs()
                TuningRepository.restoreBoundPresetOnBoot()
            }
        }
    }

    override fun onTerminate() {
        appScope.cancel()
        super.onTerminate()
    }
}