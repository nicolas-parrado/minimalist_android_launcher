package com.tropa.launcher

import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

data class IconPackInfo(val label: String, val packageName: String)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val preferencesRepository = PreferencesRepository(application)
    private val appRepository = AppRepository(application)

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

    val customWallpapersList = preferencesRepository.customWallpapersListFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val wallpaperOpacity = preferencesRepository.wallpaperOpacityFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.5f)

    val selectedFlatColorHex = preferencesRepository.selectedFlatColorHexFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "#000000")

    val veloColorHex = preferencesRepository.veloColorHexFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "#000000")

    // Iconos
    val selectedIconPack = preferencesRepository.selectedIconPackFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val iconEffectMode = preferencesRepository.iconEffectModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "ORIGINAL")

    val showNotificationPreview = preferencesRepository.showNotificationPreviewFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    // Gestión de Favoritos (Lista de PackageNames de favoritos)
    val favoriteAppsPkgList = preferencesRepository.favoritesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Lista de todas las aplicaciones instaladas del sistema
    private val _allInstalledApps = MutableStateFlow<List<AppModel>>(emptyList())
    val allInstalledAppsFlow: StateFlow<List<AppModel>> = _allInstalledApps.asStateFlow()

    init {
        refreshInstalledApps()
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            _allInstalledApps.value = appRepository.getInstalledApps()
        }
    }

    // Guardar lista completa ordenada (llamada al finalizar Drag & Drop)
    fun saveFavoritesList(list: List<String>) {
        viewModelScope.launch {
            preferencesRepository.saveFavorites(list)
        }
    }

    // Añadir una app a favoritos (máximo 8)
    fun addAppToFavorites(packageName: String) {
        viewModelScope.launch {
            val currentList = preferencesRepository.favoritesFlow.first().toMutableList()
            if (!currentList.contains(packageName) && currentList.size < 8) {
                currentList.add(packageName)
                preferencesRepository.saveFavorites(currentList)
            }
        }
    }

    // Eliminar una app de favoritos
    fun removeAppFromFavorites(packageName: String) {
        viewModelScope.launch {
            val currentList = preferencesRepository.favoritesFlow.first().toMutableList()
            currentList.remove(packageName)
            preferencesRepository.saveFavorites(currentList)
        }
    }

    // Consultar el PackageManager para listar los packs de iconos instalados
    fun getInstalledIconPacks(): List<IconPackInfo> {
        val pm = getApplication<Application>().packageManager
        val iconPackIntents = listOf(
            Intent("com.novalauncher.THEME"),
            Intent("org.adw.launcher.THEMES.ICON_PACK"),
            Intent("com.dlto.atom.launcher.THEME"),
            Intent("com.fede.work.iconpack")
        )
        val packages = mutableSetOf<String>()
        val iconPacks = mutableListOf<IconPackInfo>()

        for (intent in iconPackIntents) {
            val resolveInfos = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
            for (ri in resolveInfos) {
                val packageName = ri.activityInfo.packageName
                if (packages.add(packageName)) {
                    val label = ri.loadLabel(pm).toString()
                    iconPacks.add(IconPackInfo(label, packageName))
                }
            }
        }
        return iconPacks.sortedBy { it.label.lowercase() }
    }

    // Copiar la imagen seleccionada de la galería a la memoria interna privada
    fun handleWallpaperSelected(uri: Uri) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val contentResolver = context.contentResolver
            try {
                val wallpaperDir = File(context.filesDir, "wallpapers")
                if (!wallpaperDir.exists()) {
                    wallpaperDir.mkdirs()
                }
                val fileName = "wp_${System.currentTimeMillis()}.jpg"
                val destFile = File(wallpaperDir, fileName)

                contentResolver.openInputStream(uri)?.use { input ->
                    destFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                
                preferencesRepository.addCustomWallpaper(destFile.absolutePath)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun setClockFontSize(size: Int) {
        viewModelScope.launch {
            preferencesRepository.setClockFontSize(size)
        }
    }

    fun setSelectedFont(fontName: String) {
        viewModelScope.launch {
            preferencesRepository.setSelectedFont(fontName)
        }
    }

    fun setClockColorHex(hex: String) {
        viewModelScope.launch {
            preferencesRepository.setClockColorHex(hex)
        }
    }

    // Setters Fecha
    fun setDateFontSize(size: Int) {
        viewModelScope.launch {
            preferencesRepository.setDateFontSize(size)
        }
    }

    fun setDateFont(fontName: String) {
        viewModelScope.launch {
            preferencesRepository.setDateFont(fontName)
        }
    }

    fun setDateColorHex(hex: String) {
        viewModelScope.launch {
            preferencesRepository.setDateColorHex(hex)
        }
    }

    // Setter Cuadrícula Cajón
    fun setDrawerColumns(columns: Int) {
        viewModelScope.launch {
            preferencesRepository.setDrawerColumns(columns)
        }
    }

    fun setSelectedIconPack(packageName: String) {
        viewModelScope.launch {
            preferencesRepository.setSelectedIconPack(packageName)
        }
    }

    fun setIconEffectMode(mode: String) {
        viewModelScope.launch {
            preferencesRepository.setIconEffectMode(mode)
        }
    }

    fun setSelectedWallpaperType(type: String) {
        viewModelScope.launch {
            preferencesRepository.setSelectedWallpaperType(type)
        }
    }

    fun setSelectedCustomWallpaperPath(path: String) {
        viewModelScope.launch {
            preferencesRepository.setSelectedCustomWallpaperPath(path)
        }
    }

    fun setWallpaperOpacity(opacity: Float) {
        viewModelScope.launch {
            preferencesRepository.setWallpaperOpacity(opacity)
        }
    }

    fun setSelectedFlatColorHex(hex: String) {
        viewModelScope.launch {
            preferencesRepository.setSelectedFlatColorHex(hex)
        }
    }

    fun setVeloColorHex(hex: String) {
        viewModelScope.launch {
            preferencesRepository.setVeloColorHex(hex)
        }
    }

    fun setShowNotificationPreview(show: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setShowNotificationPreview(show)
        }
    }
}
