package com.pox.kernelmanager.service

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import com.pox.kernelmanager.data.repo.AppRulesRepository
import com.pox.kernelmanager.data.root.ShellUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Learns which app is on screen, and nothing else: it asks for no window
 * content. Android tells it when the screen changes, so nothing polls.
 */
class AppRulesService : AccessibilityService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** A rule that was on when the service died is undone as soon as it is back. */
    override fun onServiceConnected() {
        scope.launch { AppRulesRepository.leave() }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val app = event.packageName?.toString() ?: return
        val screen = event.className?.toString() ?: return
        // Keyboards, the shade and pop-ups are windows too; only a real screen counts.
        if (runCatching { packageManager.getActivityInfo(ComponentName(app, screen), 0) }.isFailure) return
        scope.launch { AppRulesRepository.onForeground(app) }
    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        scope.launch { AppRulesRepository.leave() }
        return super.onUnbind(intent)
    }

    companion object {
        private fun component(context: Context) =
            ComponentName(context, AppRulesService::class.java).flattenToString()

        fun isEnabled(context: Context): Boolean =
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
                .orEmpty().split(':').any {
                    ComponentName.unflattenFromString(it)?.flattenToString() == component(context)
                }

        /** With root, switches the service on without a trip through Android's settings. */
        suspend fun enableWithRoot(context: Context): Boolean {
            val name = component(context)
            // Appends to the list, so services that are already on stay on.
            val command = """
                cur=${'$'}(settings get secure enabled_accessibility_services)
                [ "${'$'}cur" = null ] && cur=
                settings put secure enabled_accessibility_services "${'$'}{cur:+${'$'}cur:}$name" &&
                settings put secure accessibility_enabled 1
            """.trimIndent()
            val result = ShellUtils.runCommand(command)
            return result.isSuccess && isEnabled(context)
        }
    }
}
