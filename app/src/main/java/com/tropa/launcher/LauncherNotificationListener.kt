package com.tropa.launcher

import android.app.Notification
import android.content.ComponentName
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class LauncherNotificationListener : NotificationListenerService() {

    private val job = SupervisorJob()
    private val scope = CoroutineScope(Dispatchers.Main + job)
    private lateinit var preferencesRepository: PreferencesRepository

    override fun onCreate() {
        super.onCreate()
        preferencesRepository = PreferencesRepository(applicationContext)
        
        // Monitorear el toggle de notificaciones. Si se desactiva, desconectar el servicio de inmediato.
        scope.launch {
            preferencesRepository.showNotificationPreviewFlow.collect { enabled ->
                if (!enabled) {
                    try {
                        requestUnbind()
                    } catch (e: Exception) {
                        // Ignorar fallos si ya está desconectado
                    }
                }
            }
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        scope.launch {
            val enabled = preferencesRepository.showNotificationPreviewFlow.first()
            if (!enabled) {
                requestUnbind()
            }
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val packageName = sbn.packageName
        val extras = sbn.notification.extras
        
        // Evitar procesar notificaciones del propio Launcher
        if (packageName == applicationContext.packageName) return
        
        val title = extras.getString(Notification.EXTRA_TITLE) ?: ""
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: ""

        // Solo notificar si no están vacías
        if (text.isNotEmpty() || title.isNotEmpty()) {
            NotificationRepository.updateNotification(packageName, title, text)
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        NotificationRepository.clearNotification(sbn.packageName)
    }

    override fun onDestroy() {
        super.onDestroy()
        job.cancel()
    }
}
