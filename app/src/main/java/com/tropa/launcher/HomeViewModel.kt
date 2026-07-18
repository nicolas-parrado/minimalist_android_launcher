package com.tropa.launcher

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val preferencesRepository = PreferencesRepository(application)
    private val appRepository = AppRepository(application)

    // Hora y Fecha separadas de forma reactiva
    private val _currentTime = MutableStateFlow(getCurrentFormattedTime())
    val currentTime: StateFlow<String> = _currentTime.asStateFlow()

    private val _currentDate = MutableStateFlow(getCurrentFormattedDate())
    val currentDate: StateFlow<String> = _currentDate.asStateFlow()

    private val timeTickReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_TIME_TICK) {
                _currentTime.value = getCurrentFormattedTime()
                _currentDate.value = getCurrentFormattedDate()
            }
        }
    }

    // Todos los ajustes expuestos como StateFlows
    // Reloj
    val clockFontSize = preferencesRepository.clockFontSizeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 48)

    val selectedFont = preferencesRepository.selectedFontFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "DEFAULT")

    val clockColorHex = preferencesRepository.clockColorHexFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "#FFFFFF")

    // Fecha
    val dateFontSize = preferencesRepository.dateFontSizeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 18)

    val dateFont = preferencesRepository.dateFontFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "DEFAULT")

    val dateColorHex = preferencesRepository.dateColorHexFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "#CCCCCC")

    // Cuadrícula del Cajón
    val drawerColumns = preferencesRepository.drawerColumnsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 3)

    // Wallpapers
    val selectedWallpaperType = preferencesRepository.selectedWallpaperTypeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "FLAT_COLOR")

    val selectedCustomWallpaperPath = preferencesRepository.selectedCustomWallpaperPathFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val wallpaperOpacity = preferencesRepository.wallpaperOpacityFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.5f)

    val selectedFlatColorHex = preferencesRepository.selectedFlatColorHexFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "#000000")

    // Velo
    val veloColorHex = preferencesRepository.veloColorHexFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "#000000")

    // Iconos
    val selectedIconPack = preferencesRepository.selectedIconPackFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val iconEffectMode = preferencesRepository.iconEffectModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "ORIGINAL")

    val showNotificationPreview = preferencesRepository.showNotificationPreviewFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    // Caché local de aplicaciones instaladas
    private val allInstalledApps = MutableStateFlow<List<AppModel>>(emptyList())

    // Lista de favoritos resueltos (AppModel completos)
    val favoriteApps: StateFlow<List<AppModel>> = combine(
        allInstalledApps,
        preferencesRepository.favoritesFlow
    ) { installed, favorites ->
        favorites.mapNotNull { pkg ->
            installed.firstOrNull { it.packageName == pkg }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        application.registerReceiver(
            timeTickReceiver, 
            IntentFilter(Intent.ACTION_TIME_TICK)
        )
        refreshInstalledApps()
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            allInstalledApps.value = appRepository.getInstalledApps()
        }
    }

    fun removeAppFromFavorites(packageName: String) {
        viewModelScope.launch {
            val currentFavorites = preferencesRepository.favoritesFlow.first()
            val newFavorites = currentFavorites.filter { it != packageName }
            preferencesRepository.saveFavorites(newFavorites)
        }
    }

    override fun onCleared() {
        super.onCleared()
        try {
            getApplication<Application>().unregisterReceiver(timeTickReceiver)
        } catch (e: Exception) {
            // Ignorar
        }
    }

    private fun getCurrentFormattedTime(): String {
        val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
        return timeFormat.format(Date())
    }

    private fun getCurrentFormattedDate(): String {
        val dateFormat = SimpleDateFormat("EEEE, d 'de' MMMM", Locale("es", "CL"))
        return dateFormat.format(Date()).replaceFirstChar { it.titlecase() }
    }
}
