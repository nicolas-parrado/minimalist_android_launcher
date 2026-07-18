package com.tropa.launcher

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object NotificationRepository {

    // Mapa de packageName -> Texto de notificación (última notificación)
    private val _notifications = MutableStateFlow<Map<String, String>>(emptyMap())
    val notifications: StateFlow<Map<String, String>> = _notifications.asStateFlow()

    fun updateNotification(packageName: String, title: String, text: String) {
        val current = _notifications.value.toMutableMap()
        // Crear un texto resumido: "Título: Mensaje" o solo "Mensaje" si no hay título
        val displayStr = if (title.isNotEmpty()) "$title: $text" else text
        current[packageName] = displayStr
        _notifications.value = current
    }

    fun clearNotification(packageName: String) {
        val current = _notifications.value.toMutableMap()
        current.remove(packageName)
        _notifications.value = current
    }
}
