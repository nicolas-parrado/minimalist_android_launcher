package com.tropa.launcher

import android.content.Context
import android.content.Intent
import android.content.pm.ResolveInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AppRepository(private val context: Context) {
    
    private val packageManager = context.packageManager

    suspend fun getInstalledApps(customCategories: Map<String, String> = emptyMap()): List<AppModel> = withContext(Dispatchers.IO) {
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        
        // Consultar de forma asíncrona todas las actividades lanzables
        val resolveInfos = packageManager.queryIntentActivities(mainIntent, 0)
        
        resolveInfos.map { resolveInfo ->
            val packageName = resolveInfo.activityInfo.packageName
            val label = resolveInfo.loadLabel(packageManager).toString()
            val componentName = resolveInfo.activityInfo.name
            
            // Verificar si el usuario ha redefinido la categoría manualmente en los ajustes del Launcher
            val savedCategory = customCategories[packageName]

            val category = savedCategory ?: when {
                packageName.contains("whatsapp", ignoreCase = true) || 
                packageName.contains("telecom", ignoreCase = true) ||
                packageName.contains("telephony", ignoreCase = true) ||
                packageName.contains("messaging", ignoreCase = true) ||
                packageName.contains("telegram", ignoreCase = true) -> AppCategory.COMMUNICATION.id
                
                packageName.contains("chrome", ignoreCase = true) || 
                packageName.contains("browser", ignoreCase = true) ||
                packageName.contains("firefox", ignoreCase = true) -> AppCategory.INTERNET.id
                
                packageName.contains("settings", ignoreCase = true) || 
                packageName.contains("android.settings", ignoreCase = true) -> AppCategory.SETTINGS.id
                
                packageName.contains("game", ignoreCase = true) || 
                packageName.contains("playgames", ignoreCase = true) -> AppCategory.GAMES.id
                
                packageName.contains("music", ignoreCase = true) || 
                packageName.contains("youtube", ignoreCase = true) ||
                packageName.contains("gallery", ignoreCase = true) ||
                packageName.contains("player", ignoreCase = true) ||
                packageName.contains("video", ignoreCase = true) -> AppCategory.MULTIMEDIA.id
                
                else -> AppCategory.UTILITIES.id // En lugar de Uncategorized, por diseño base va a Utilidades
            }
            
            AppModel(packageName, label, componentName, category)
        }.sortedBy { it.label.lowercase() }
    }
}
