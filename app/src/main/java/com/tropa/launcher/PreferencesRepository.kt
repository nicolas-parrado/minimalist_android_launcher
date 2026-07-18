package com.tropa.launcher

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class PreferencesRepository(private val context: Context) {

    companion object {
        private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "launcher_prefs")
        
        val FAVORITES_KEY = stringSetPreferencesKey("home_favorites")
        val SHOW_NOTIFICATION_PREVIEW = booleanPreferencesKey("show_notification_preview")
        
        // Reloj
        val CLOCK_FONT_SIZE = intPreferencesKey("clock_font_size")
        val SELECTED_FONT = stringPreferencesKey("selected_font") // Tipografía Reloj: "DEFAULT", "SERIF", "MONOSPACE", "SANS_SERIF", "CURSIVE"
        val CLOCK_COLOR_HEX = stringPreferencesKey("clock_color_hex") // ej: "#FFFFFF"
        
        // Fecha
        val DATE_FONT_SIZE = intPreferencesKey("date_font_size")
        val DATE_FONT = stringPreferencesKey("date_font") // Tipografía Fecha: "DEFAULT", "SERIF", "MONOSPACE", "SANS_SERIF", "CURSIVE"
        val DATE_COLOR_HEX = stringPreferencesKey("date_color_hex") // ej: "#CCCCCC"

        // Cuadrícula del Cajón
        val DRAWER_COLUMNS = intPreferencesKey("drawer_columns") // Columnas horizontal (3 a 6), por defecto 3

        val CUSTOM_CATEGORIES = stringSetPreferencesKey("custom_categories") // Formato: "pkg:category"

        // Iconos
        val SELECTED_ICON_PACK = stringPreferencesKey("selected_icon_pack") // packageName del Icon Pack
        val ICON_EFFECT_MODE = stringPreferencesKey("icon_effect_mode") // "ORIGINAL", "GRAYSCALE", "MONOCHROME"

        // Wallpapers
        val SELECTED_WALLPAPER_TYPE = stringPreferencesKey("selected_wallpaper_type") // "SYSTEM", "CUSTOM", "FLAT_COLOR"
        val SELECTED_CUSTOM_WALLPAPER_PATH = stringPreferencesKey("selected_custom_wallpaper_path") // ruta absoluta local
        val CUSTOM_WALLPAPERS_LIST = stringSetPreferencesKey("custom_wallpapers_list") // Set de rutas absolutas locales
        
        // Translucidez y Colores planos (baja dopamina)
        val WALLPAPER_OPACITY = floatPreferencesKey("wallpaper_opacity") // Opacidad del velo (0.0f a 1.0f), inicia en 0.5f (50%)
        val SELECTED_FLAT_COLOR_HEX = stringPreferencesKey("selected_flat_color_hex") // ej: "#000000"
        
        // Color del Velo
        val VELO_COLOR_HEX = stringPreferencesKey("velo_color_hex") // ej: "#000000"
    }

    val favoritesFlow: Flow<List<String>> = context.dataStore.data
        .map { preferences ->
            preferences[FAVORITES_KEY]?.toList() ?: emptyList()
        }

    val showNotificationPreviewFlow: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            preferences[SHOW_NOTIFICATION_PREVIEW] ?: false
        }

    // Flujos Reloj
    val clockFontSizeFlow: Flow<Int> = context.dataStore.data
        .map { preferences ->
            preferences[CLOCK_FONT_SIZE] ?: 48
        }

    val selectedFontFlow: Flow<String> = context.dataStore.data
        .map { preferences ->
            preferences[SELECTED_FONT] ?: "DEFAULT"
        }

    val clockColorHexFlow: Flow<String> = context.dataStore.data
        .map { preferences ->
            preferences[CLOCK_COLOR_HEX] ?: "#FFFFFF"
        }

    // Flujos Fecha
    val dateFontSizeFlow: Flow<Int> = context.dataStore.data
        .map { preferences ->
            preferences[DATE_FONT_SIZE] ?: 18
        }

    val dateFontFlow: Flow<String> = context.dataStore.data
        .map { preferences ->
            preferences[DATE_FONT] ?: "DEFAULT"
        }

    val dateColorHexFlow: Flow<String> = context.dataStore.data
        .map { preferences ->
            preferences[DATE_COLOR_HEX] ?: "#CCCCCC"
        }

    // Flujo Cuadrícula Cajón
    val drawerColumnsFlow: Flow<Int> = context.dataStore.data
        .map { preferences ->
            preferences[DRAWER_COLUMNS] ?: 3 // 3 columnas por defecto
        }

    val customCategoriesFlow: Flow<Map<String, String>> = context.dataStore.data
        .map { preferences ->
            val set = preferences[CUSTOM_CATEGORIES] ?: emptySet()
            set.mapNotNull { entry ->
                val parts = entry.split(":", limit = 2)
                if (parts.size == 2) parts[0] to parts[1] else null
            }.toMap()
        }

    // Flujos de Iconos
    val selectedIconPackFlow: Flow<String> = context.dataStore.data
        .map { preferences ->
            preferences[SELECTED_ICON_PACK] ?: "" // Vacío = Ninguno (De fábrica)
        }

    val iconEffectModeFlow: Flow<String> = context.dataStore.data
        .map { preferences ->
            preferences[ICON_EFFECT_MODE] ?: "ORIGINAL"
        }

    // Flujos de Wallpapers
    val selectedWallpaperTypeFlow: Flow<String> = context.dataStore.data
        .map { preferences ->
            preferences[SELECTED_WALLPAPER_TYPE] ?: "FLAT_COLOR"
        }

    val selectedCustomWallpaperPathFlow: Flow<String> = context.dataStore.data
        .map { preferences ->
            preferences[SELECTED_CUSTOM_WALLPAPER_PATH] ?: ""
        }

    val customWallpapersListFlow: Flow<List<String>> = context.dataStore.data
        .map { preferences ->
            preferences[CUSTOM_WALLPAPERS_LIST]?.toList() ?: emptyList()
        }

    val wallpaperOpacityFlow: Flow<Float> = context.dataStore.data
        .map { preferences ->
            preferences[WALLPAPER_OPACITY] ?: 0.5f // Inicia siempre en 50%
        }

    val selectedFlatColorHexFlow: Flow<String> = context.dataStore.data
        .map { preferences ->
            preferences[SELECTED_FLAT_COLOR_HEX] ?: "#000000"
        }

    val veloColorHexFlow: Flow<String> = context.dataStore.data
        .map { preferences ->
            preferences[VELO_COLOR_HEX] ?: "#000000"
        }

    suspend fun saveFavorites(favorites: List<String>) {
        context.dataStore.edit { preferences ->
            preferences[FAVORITES_KEY] = favorites.take(8).toSet() // Límite estricto de 8
        }
    }

    suspend fun setShowNotificationPreview(show: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[SHOW_NOTIFICATION_PREVIEW] = show
        }
    }

    // Setters Reloj
    suspend fun setClockFontSize(size: Int) {
        context.dataStore.edit { preferences ->
            preferences[CLOCK_FONT_SIZE] = size
        }
    }

    suspend fun setSelectedFont(fontName: String) {
        context.dataStore.edit { preferences ->
            preferences[SELECTED_FONT] = fontName
        }
    }

    suspend fun setClockColorHex(hex: String) {
        context.dataStore.edit { preferences ->
            preferences[CLOCK_COLOR_HEX] = hex
        }
    }

    // Setters Fecha
    suspend fun setDateFontSize(size: Int) {
        context.dataStore.edit { preferences ->
            preferences[DATE_FONT_SIZE] = size
        }
    }

    suspend fun setDateFont(fontName: String) {
        context.dataStore.edit { preferences ->
            preferences[DATE_FONT] = fontName
        }
    }

    suspend fun setDateColorHex(hex: String) {
        context.dataStore.edit { preferences ->
            preferences[DATE_COLOR_HEX] = hex
        }
    }

    // Setter Cuadrícula Cajón
    suspend fun setDrawerColumns(columns: Int) {
        context.dataStore.edit { preferences ->
            preferences[DRAWER_COLUMNS] = columns
        }
    }

    suspend fun saveAppCategory(packageName: String, categoryId: String) {
        context.dataStore.edit { preferences ->
            val currentSet = preferences[CUSTOM_CATEGORIES]?.toMutableSet() ?: mutableSetOf()
            currentSet.removeAll { it.startsWith("$packageName:") }
            currentSet.add("$packageName:$categoryId")
            preferences[CUSTOM_CATEGORIES] = currentSet
        }
    }

    // Setters de Iconos
    suspend fun setSelectedIconPack(packageName: String) {
        context.dataStore.edit { preferences ->
            preferences[SELECTED_ICON_PACK] = packageName
        }
    }

    suspend fun setIconEffectMode(mode: String) {
        context.dataStore.edit { preferences ->
            preferences[ICON_EFFECT_MODE] = mode
        }
    }

    // Setters de Wallpapers
    suspend fun setSelectedWallpaperType(type: String) {
        context.dataStore.edit { preferences ->
            preferences[SELECTED_WALLPAPER_TYPE] = type
        }
    }

    suspend fun setSelectedCustomWallpaperPath(path: String) {
        context.dataStore.edit { preferences ->
            preferences[SELECTED_CUSTOM_WALLPAPER_PATH] = path
        }
    }

    suspend fun addCustomWallpaper(path: String) {
        context.dataStore.edit { preferences ->
            val currentList = preferences[CUSTOM_WALLPAPERS_LIST]?.toMutableSet() ?: mutableSetOf()
            currentList.add(path)
            preferences[CUSTOM_WALLPAPERS_LIST] = currentList
            preferences[SELECTED_CUSTOM_WALLPAPER_PATH] = path
            preferences[SELECTED_WALLPAPER_TYPE] = "CUSTOM"
        }
    }

    suspend fun setWallpaperOpacity(opacity: Float) {
        context.dataStore.edit { preferences ->
            preferences[WALLPAPER_OPACITY] = opacity
        }
    }

    suspend fun setSelectedFlatColorHex(hex: String) {
        context.dataStore.edit { preferences ->
            preferences[SELECTED_FLAT_COLOR_HEX] = hex
        }
    }

    suspend fun setVeloColorHex(hex: String) {
        context.dataStore.edit { preferences ->
            preferences[VELO_COLOR_HEX] = hex
        }
    }
}
