package com.tropa.launcher

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class DrawerViewModel(application: Application) : AndroidViewModel(application) {

    private val preferencesRepository = PreferencesRepository(application)
    private val appRepository = AppRepository(application)

    // Modo Búsqueda activo (Muestra la interfaz de búsqueda en el Drawer)
    private val _isSearchMode = MutableStateFlow(false)
    val isSearchMode = _isSearchMode.asStateFlow()

    // Letra de búsqueda táctil (A-Z, #)
    private val _selectedLetter = MutableStateFlow<Char?>(null)
    val selectedLetter = _selectedLetter.asStateFlow()

    // Categoría de aplicaciones seleccionada en el Dock inferior
    private val _selectedCategory = MutableStateFlow(AppCategory.COMMUNICATION)
    val selectedCategory = _selectedCategory.asStateFlow()

    // Categorías guardadas por el usuario
    val customCategories = preferencesRepository.customCategoriesFlow

    // Lista de favoritos guardados (paquetes)
    val favorites = preferencesRepository.favoritesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Caché local inmutable de todas las apps instaladas
    private val _allApps = MutableStateFlow<List<AppModel>>(emptyList())
    val allApps = _allApps.asStateFlow()

    // Estado derivado ultra-eficiente para la grilla de Compose (UDF)
    val filteredApps: StateFlow<List<AppModel>> = combine(
        _allApps,
        _selectedLetter,
        _selectedCategory,
        _isSearchMode
    ) { apps, letter, category, searchMode ->
        if (searchMode) {
            if (letter != null) {
                // Modo búsqueda con letra seleccionada: filtrar globalmente
                apps.filter { app ->
                    if (letter == '#') {
                        app.label.firstOrNull()?.isDigit() == true
                    } else {
                        app.label.startsWith(letter, ignoreCase = true)
                    }
                }
            } else {
                // Modo búsqueda sin letra seleccionada: la rejilla de apps estará vacía (se muestra la matriz de letras en su lugar)
                emptyList()
            }
        } else {
            // Modo normal: filtrar estrictamente por la categoría seleccionada
            apps.filter { app -> app.initialCategory == category.id }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        // Escuchar cambios en las categorías personalizadas del DataStore y refrescar
        viewModelScope.launch {
            customCategories.collect { customMap ->
                loadApps(customMap)
            }
        }
    }

    private fun loadApps(customMap: Map<String, String>) {
        viewModelScope.launch {
            _allApps.value = appRepository.getInstalledApps(customMap)
        }
    }

    fun refreshApps() {
        viewModelScope.launch {
            val customMap = customCategories.first()
            loadApps(customMap)
        }
    }

    fun setSearchMode(active: Boolean) {
        _isSearchMode.value = active
        if (!active) {
            _selectedLetter.value = null
        }
    }

    fun selectLetter(letter: Char?) {
        _selectedLetter.value = letter
        if (letter != null) {
            _isSearchMode.value = true
        }
    }

    fun selectCategory(category: AppCategory) {
        // Al seleccionar categoría, desactivamos el modo de búsqueda y volvemos al modo normal
        _isSearchMode.value = false
        _selectedLetter.value = null
        _selectedCategory.value = category
    }

    fun changeAppCategory(packageName: String, categoryId: String) {
        viewModelScope.launch {
            preferencesRepository.saveAppCategory(packageName, categoryId)
        }
    }

    fun toggleFavorite(packageName: String) {
        viewModelScope.launch {
            val currentFavorites = preferencesRepository.favoritesFlow.first().toMutableList()
            if (currentFavorites.contains(packageName)) {
                currentFavorites.remove(packageName)
            } else {
                if (currentFavorites.size < 8) {
                    currentFavorites.add(packageName)
                }
            }
            preferencesRepository.saveFavorites(currentFavorites)
        }
    }
}
