package com.pox.kernelmanager.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pox.kernelmanager.PoxApplication
import com.pox.kernelmanager.data.model.DeviceInfo
import com.pox.kernelmanager.data.model.HardwareStats
import com.pox.kernelmanager.data.repo.HardwareRepository
import com.pox.kernelmanager.data.root.ShellUtils
import com.pox.kernelmanager.data.learning.AdaptiveLearningManager
import com.pox.kernelmanager.util.TelegramShare
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class DashboardUiState(
    val deviceInfo: DeviceInfo = DeviceInfo(),
    val stats: HardwareStats = HardwareStats(),
    val isLoading: Boolean = true,
    val isRootGranted: Boolean = false
)

class DashboardViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    /**
     * The hardware polling loop, held so it can be stopped when the app goes to
     * the background or the Dashboard tab leaves the composition.
     */
    private var monitorJob: Job? = null
    private var previousCpuTicks: HardwareRepository.CpuTicks? = null

    fun onAppForegrounded() {
        if (monitorJob?.isActive == true) return
        ShellUtils.invalidateCache()
        refresh()
    }

    fun onAppBackgrounded() {
        monitorJob?.cancel()
        monitorJob = null
        previousCpuTicks = null
    }

    fun refresh() {
        monitorJob?.cancel()
        monitorJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            while (isActive) {
                try {
                    val previous = previousCpuTicks
                    var sample: HardwareRepository.CpuTicks? = null
                    val stats = HardwareRepository.getHardwareStats { ticks ->
                        sample = ticks
                        ticks?.let { current -> previous?.let(current::usageSince) }
                    }
                    previousCpuTicks = sample
                    val needsDeviceInfo = _uiState.value.isLoading
                    val info = if (needsDeviceInfo) HardwareRepository.getDeviceInfo() else null
                    _uiState.update {
                        it.copy(
                            deviceInfo = info ?: it.deviceInfo,
                            stats = stats,
                            isLoading = false,
                            isRootGranted = info?.rootGranted ?: it.isRootGranted
                        )
                    }
                    if (AdaptiveLearningManager.isEnabled()) {
                        withContext(Dispatchers.IO) {
                            AdaptiveLearningManager.recordUsageFeedback(
                                sampleTempC = stats.batteryTempC,
                                vMv = stats.batteryVoltageMv,
                                iMa = stats.batteryCurrentMa
                            )
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    _uiState.update { it.copy(isLoading = false) }
                }
                delay(3000)
            }
        }
    }

    /** Share current kernel device info to Telegram via system share sheet. */
    fun shareKernelInfo() {
        viewModelScope.launch {
            val info = HardwareRepository.getDeviceInfo()
            val tb = StringBuilder()
            tb.append("Pox Kernel Device Info\n")
            tb.append("=====================\n")
            tb.append("Device: ${info.deviceModel} (${info.codename})\n")
            tb.append(
                "Android: ${android.os.Build.VERSION.RELEASE} " +
                    "(SDK ${android.os.Build.VERSION.SDK_INT})\n"
            )
            tb.append("Kernel: ${info.kernelRelease}\n")
            tb.append("Root: ${if (info.rootGranted) "Granted" else "Not granted"}\n")
            tb.append("\nShared from Pox Kernel Manager")
            TelegramShare.shareText(context = PoxApplication.instance, text = tb.toString(), title = "Pox Kernel Info")
        }
    }

    /** Share build info (variant/commit) to Telegram via system share sheet. */
    fun shareBuildInfo(variant: String, commit: String, gofileLink: String?, release: Boolean) {
        viewModelScope.launch {
            TelegramShare.shareBuildInfo(
                context = PoxApplication.instance,
                variant = variant,
                commit = commit,
                gofileLink = gofileLink,
                release = release
            )
        }
    }
}
