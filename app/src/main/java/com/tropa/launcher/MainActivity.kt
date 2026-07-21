package com.tropa.launcher

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.AlarmClock
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.launch
import java.io.File

class MainActivity : ComponentActivity() {

    private val homeViewModel: HomeViewModel by viewModels()
    private val drawerViewModel: DrawerViewModel by viewModels()

    private var onHomePressedCallback: (() -> Unit)? = null

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        onHomePressedCallback?.invoke()
    }

    @OptIn(ExperimentalFoundationApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            val favoriteAppsState by homeViewModel.favoriteApps.collectAsStateWithLifecycle()
            val timeState by homeViewModel.currentTime.collectAsStateWithLifecycle()
            val dateState by homeViewModel.currentDate.collectAsStateWithLifecycle()

            // Preferencias del Reloj
            val clockFontSizeState by homeViewModel.clockFontSize.collectAsStateWithLifecycle()
            val fontNameState by homeViewModel.selectedFont.collectAsStateWithLifecycle()
            val clockColorHexState by homeViewModel.clockColorHex.collectAsStateWithLifecycle()

            // Preferencias de la Fecha
            val dateFontSizeState by homeViewModel.dateFontSize.collectAsStateWithLifecycle()
            val dateFontNameState by homeViewModel.dateFont.collectAsStateWithLifecycle()
            val dateColorHexState by homeViewModel.dateColorHex.collectAsStateWithLifecycle()

            // Columnas del Drawer
            val drawerColumnsState by homeViewModel.drawerColumns.collectAsStateWithLifecycle()

            // Preferencias de Fondos
            val wallpaperType by homeViewModel.selectedWallpaperType.collectAsStateWithLifecycle()
            val customWallpaperPath by homeViewModel.selectedCustomWallpaperPath.collectAsStateWithLifecycle()
            val wallpaperOpacity by homeViewModel.wallpaperOpacity.collectAsStateWithLifecycle()
            val selectedFlatColorHex by homeViewModel.selectedFlatColorHex.collectAsStateWithLifecycle()

            // Preferencias de Velo
            val veloColorHexState by homeViewModel.veloColorHex.collectAsStateWithLifecycle()

            // Preferencias de Iconos
            val iconEffectModeState by homeViewModel.iconEffectMode.collectAsStateWithLifecycle()
            val selectedIconPackState by homeViewModel.selectedIconPack.collectAsStateWithLifecycle()

            val showNotificationState by homeViewModel.showNotificationPreview.collectAsStateWithLifecycle()
            val notificationsMap by NotificationRepository.notifications.collectAsStateWithLifecycle()

            // Estados de Navegación de Ajustes
            var showSettings by remember { mutableStateOf(false) }
            var activeSettingsSubScreen by remember { mutableStateOf(SettingsSubScreen.MAIN) }

            val coroutineScope = rememberCoroutineScope()
            
            // PagerState con exactamente 2 páginas (Página 0 = Home Screen, Página 1 = Cajón de Aplicaciones Completo)
            val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })

            // Callback del botón Home declarado al nivel superior para interceptar el botón Home incluso dentro de Ajustes
            DisposableEffect(Unit) {
                onHomePressedCallback = {
                    showSettings = false
                    drawerViewModel.setSearchMode(false)
                    coroutineScope.launch {
                        pagerState.scrollToPage(0)
                    }
                }
                onDispose {
                    onHomePressedCallback = null
                }
            }

            // Ocultar o mostrar barra de estado superior
            val activity = LocalContext.current as? ComponentActivity
            LaunchedEffect(pagerState.currentPage, showSettings) {
                activity?.window?.let { window ->
                    val controller = WindowCompat.getInsetsController(window, window.decorView)
                    if (pagerState.currentPage == 0 && !showSettings) {
                        controller.hide(WindowInsetsCompat.Type.statusBars())
                    } else {
                        controller.show(WindowInsetsCompat.Type.statusBars())
                    }
                }
            }

            // Definir color de superficie del launcher
            val surfaceColor = remember(showSettings, activeSettingsSubScreen, wallpaperType, selectedFlatColorHex) {
                if (showSettings && activeSettingsSubScreen != SettingsSubScreen.WALLPAPERS) {
                    Color(0xFF101010) // Gris oscuro fijo para Ajustes
                } else {
                    when (wallpaperType) {
                        "FLAT_COLOR" -> {
                            try {
                                Color(android.graphics.Color.parseColor(selectedFlatColorHex))
                            } catch (e: Exception) {
                                Color.Black
                            }
                        }
                        else -> Color.Transparent
                    }
                }
            }

            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = Color.Transparent,
                    onBackground = Color.White,
                    surface = if (wallpaperType == "FLAT_COLOR" && selectedFlatColorHex == "#000000" && (!showSettings || activeSettingsSubScreen == SettingsSubScreen.WALLPAPERS)) Color(0xFF121212) else Color(0xFF1E1E1E),
                    onSurface = Color.White,
                    primary = Color.White,
                    onPrimary = Color.Black
                )
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // 1. Custom Wallpaper
                    if (!(showSettings && activeSettingsSubScreen != SettingsSubScreen.WALLPAPERS)) {
                        if (wallpaperType == "CUSTOM" && customWallpaperPath.isNotEmpty()) {
                            val file = File(customWallpaperPath)
                            if (file.exists()) {
                                AsyncImage(
                                    model = ImageRequest.Builder(LocalContext.current)
                                        .data(file)
                                        .allowHardware(true)
                                        .build(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }

                    // 2. Velo con Gradiente
                    if (!(showSettings && activeSettingsSubScreen != SettingsSubScreen.WALLPAPERS)) {
                        if (wallpaperType == "SYSTEM" || wallpaperType == "CUSTOM") {
                            val veloColor = remember(veloColorHexState) {
                                try {
                                    Color(android.graphics.Color.parseColor(veloColorHexState))
                                } catch (e: Exception) {
                                    Color.Black
                                }
                            }
                            val startVeloColor = veloColor.copy(alpha = 0.95f)
                            val endVeloColor = veloColor.copy(alpha = wallpaperOpacity)
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        brush = Brush.horizontalGradient(
                                            colors = listOf(startVeloColor, endVeloColor)
                                        )
                                    )
                            )
                        }
                    }

                    // 3. Surface principal
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = surfaceColor
                    ) {
                        if (showSettings) {
                            SettingsScreen(
                                onBack = { 
                                    showSettings = false 
                                    homeViewModel.refreshInstalledApps()
                                    drawerViewModel.refreshApps()
                                },
                                onSubScreenChanged = { activeSettingsSubScreen = it }
                            )
                        } else {
                            HorizontalPager(state = pagerState) { page ->
                                if (page == 0) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .pointerInput(Unit) {
                                                detectTapGestures(
                                                    onLongPress = {
                                                        showSettings = true
                                                    }
                                                )
                                            }
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(top = 48.dp, start = 24.dp, end = 24.dp, bottom = 24.dp),
                                            horizontalAlignment = Alignment.Start
                                        ) {
                                            LiveClockComponent(
                                                timeState = timeState,
                                                dateState = dateState,
                                                clockFontSize = clockFontSizeState,
                                                clockFontName = fontNameState,
                                                clockColorHex = clockColorHexState,
                                                dateFontSize = dateFontSizeState,
                                                dateFontName = dateFontNameState,
                                                dateColorHex = dateColorHexState,
                                                onClockClick = { openClockApp() },
                                                onDateClick = { openCalendarApp() }
                                            )

                                            Spacer(modifier = Modifier.height(24.dp))

                                            Box(modifier = Modifier.weight(1f)) {
                                                if (favoriteAppsState.isNotEmpty()) {
                                                    FavoriteAppsList(
                                                        favoriteApps = favoriteAppsState,
                                                        iconEffectMode = iconEffectModeState,
                                                        selectedIconPack = selectedIconPackState,
                                                        showNotificationPreview = showNotificationState,
                                                        notificationsMap = notificationsMap,
                                                        onAppClick = { app -> launchApp(app.packageName) },
                                                        onRemoveFavorite = { app -> homeViewModel.removeAppFromFavorites(app.packageName) }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    AppDrawerScreen(
                                        drawerViewModel = drawerViewModel,
                                        iconEffectMode = iconEffectModeState,
                                        selectedIconPack = selectedIconPackState,
                                        favoritesList = favoriteAppsState.map { it.packageName },
                                        drawerColumns = drawerColumnsState,
                                        onAppClick = { app -> launchApp(app.packageName) },
                                        onOpenSettings = { showSettings = true }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        homeViewModel.refreshInstalledApps()
        drawerViewModel.refreshApps()
    }

    private fun launchApp(packageName: String) {
        try {
            val intent = packageManager.getLaunchIntentForPackage(packageName)
            if (intent != null) {
                startActivity(intent)
            } else {
                Toast.makeText(this, "No se puede abrir la aplicación", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Error al lanzar la aplicación: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openClockApp() {
        val clockPackageNames = listOf(
            "com.sec.android.app.clockpackage",
            "com.google.android.deskclock",
            "com.android.deskclock",
            "com.coloros.alarmclock",
            "com.oneplus.deskclock"
        )

        // 1. Intent Estándar ACTION_SHOW_ALARMS
        try {
            val alarmIntent = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            if (alarmIntent.resolveActivity(packageManager) != null) {
                startActivity(alarmIntent)
                return
            }
        } catch (e: Exception) {
            // Continuar con los fallbacks
        }

        // 2. Intent CATEGORY_DESK_CLOCK
        try {
            val deskClockIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory("android.intent.category.DESK_CLOCK")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            if (deskClockIntent.resolveActivity(packageManager) != null) {
                startActivity(deskClockIntent)
                return
            }
        } catch (e: Exception) {
            // Continuar con los fallbacks
        }

        // 3. Fallback directo por paquete conocido
        for (pkg in clockPackageNames) {
            val launchIntent = packageManager.getLaunchIntentForPackage(pkg)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(launchIntent)
                return
            }
        }

        Toast.makeText(this, "No se encontró la aplicación de reloj", Toast.LENGTH_SHORT).show()
    }

    private fun openCalendarApp() {
        val calendarPackageNames = listOf(
            "com.google.android.calendar",
            "com.samsung.android.calendar",
            "com.android.calendar",
            "com.coloros.calendar",
            "com.oneplus.calendar"
        )

        // 1. Intent CATEGORY_APP_CALENDAR
        try {
            val calendarIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_APP_CALENDAR)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            if (calendarIntent.resolveActivity(packageManager) != null) {
                startActivity(calendarIntent)
                return
            }
        } catch (e: Exception) {
            // Continuar con los fallbacks
        }

        // 2. Intent por URI content://
        try {
            val calendarUri = Uri.parse("content://com.android.calendar/time/${System.currentTimeMillis()}")
            val uriIntent = Intent(Intent.ACTION_VIEW, calendarUri).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            if (uriIntent.resolveActivity(packageManager) != null) {
                startActivity(uriIntent)
                return
            }
        } catch (e: Exception) {
            // Continuar con los fallbacks
        }

        // 3. Fallback por paquete conocido
        for (pkg in calendarPackageNames) {
            val launchIntent = packageManager.getLaunchIntentForPackage(pkg)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(launchIntent)
                return
            }
        }

        Toast.makeText(this, "No se encontró la aplicación de calendario", Toast.LENGTH_SHORT).show()
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerScreen(
    drawerViewModel: DrawerViewModel,
    iconEffectMode: String,
    selectedIconPack: String,
    favoritesList: List<String>,
    drawerColumns: Int,
    onAppClick: (AppModel) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val packageManager = context.packageManager

    // Observar la categoría activa desde el viewmodel para cambios instantáneos
    val activeCategory by drawerViewModel.selectedCategory.collectAsStateWithLifecycle()

    val isSearchMode by drawerViewModel.isSearchMode.collectAsStateWithLifecycle(initialValue = false)
    val selectedLetter by drawerViewModel.selectedLetter.collectAsStateWithLifecycle(initialValue = null)

    val allApps by drawerViewModel.allApps.collectAsStateWithLifecycle(initialValue = emptyList())
    val customCategories by drawerViewModel.customCategories.collectAsStateWithLifecycle(initialValue = emptyMap())

    val categoryApps = remember(allApps, customCategories, activeCategory, isSearchMode, selectedLetter) {
        if (isSearchMode) {
            val letter = selectedLetter
            if (letter != null) {
                allApps.filter { app ->
                    val label = app.label.trim().uppercase()
                    if (letter == '#') {
                        label.isNotEmpty() && !label.first().isLetter()
                    } else {
                        label.startsWith(letter)
                    }
                }
            } else {
                emptyList()
            }
        } else {
            allApps.filter { app ->
                val assignedCategoryId = customCategories[app.packageName] ?: app.initialCategory
                assignedCategoryId == activeCategory.id
            }
        }
    }

    var showMenuOptions by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(top = 16.dp, start = 16.dp, end = 16.dp, bottom = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSearchMode) {
                if (selectedLetter != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { drawerViewModel.selectLetter(null) }
                    ) {
                        Text(
                            text = "Resultados para '${selectedLetter}'",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Light,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { drawerViewModel.setSearchMode(false) }
                    ) {
                        Text(
                            text = "Buscar por inicial",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Light,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            } else {
                Text(
                    text = activeCategory.label,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isSearchMode) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_search),
                        contentDescription = "Buscar",
                        tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f),
                        modifier = Modifier
                            .size(24.dp)
                            .clickable { drawerViewModel.setSearchMode(true) }
                    )

                    Icon(
                        painter = painterResource(id = R.drawable.ic_store),
                        contentDescription = "Play Store",
                        tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f),
                        modifier = Modifier
                            .size(24.dp)
                            .clickable {
                                try {
                                    val playIntent = packageManager.getLaunchIntentForPackage("com.android.vending")
                                    if (playIntent != null) {
                                        context.startActivity(playIntent)
                                    } else {
                                        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com"))
                                        context.startActivity(webIntent)
                                    }
                                } catch (e: Exception) {
                                    Toast.makeText(context, "No se puede abrir Play Store", Toast.LENGTH_SHORT).show()
                                }
                            }
                    )
                }

                Box {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_menu),
                        contentDescription = "Opciones",
                        tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f),
                        modifier = Modifier
                            .size(24.dp)
                            .clickable { showMenuOptions = true }
                    )
                    DropdownMenu(
                        expanded = showMenuOptions,
                        onDismissRequest = { showMenuOptions = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Ajustes del Launcher") },
                            onClick = {
                                showMenuOptions = false
                                onOpenSettings()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Ajustes de Android") },
                            onClick = {
                                showMenuOptions = false
                                try {
                                    context.startActivity(Intent(Settings.ACTION_SETTINGS))
                                } catch (e: Exception) {
                                    Toast.makeText(context, "No se pueden abrir los ajustes", Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    }
                }
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            if (isSearchMode && selectedLetter == null) {
                val alphabet = listOf("2") + ('A'..'Z').map { it.toString() }
                
                LazyVerticalGrid(
                    columns = GridCells.Fixed(5),
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    items(alphabet) { item ->
                        val letterChar = item.first()
                        
                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .background(
                                    color = Color.White.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    if (item == "2") {
                                        drawerViewModel.selectLetter('#')
                                    } else {
                                        drawerViewModel.selectLetter(letterChar)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = item,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color.White
                            )
                        }
                    }
                }
            } else {
                if (categoryApps.isEmpty()) {
                    Text(
                        text = "No hay aplicaciones en esta sección.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.align(Alignment.Center)
                    )
                } else {
                    val iconSize = remember(drawerColumns) {
                        when (drawerColumns) {
                            3 -> 52.dp
                            4 -> 46.dp
                            5 -> 38.dp
                            else -> 32.dp
                        }
                    }
                    val textSize = remember(drawerColumns) {
                        when (drawerColumns) {
                            3 -> 12.sp
                            4 -> 11.sp
                            5 -> 10.sp
                            else -> 9.sp
                        }
                    }

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(drawerColumns),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(24.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(categoryApps, key = { app -> app.packageName }) { app ->
                            var showAppContextMenu by remember { mutableStateOf(false) }

                            val iconDrawable = remember(app.packageName, selectedIconPack) {
                                val packDrawable = getIconFromPack(context, app.packageName, selectedIconPack)
                                packDrawable ?: run {
                                    try {
                                        context.packageManager.getApplicationIcon(app.packageName)
                                    } catch (e: PackageManager.NameNotFoundException) {
                                        null
                                    }
                                }
                            }

                            val onBackgroundColor = MaterialTheme.colorScheme.onBackground
                            val colorFilter = remember(iconEffectMode, onBackgroundColor) {
                                when (iconEffectMode) {
                                    "MONOCHROME" -> ColorFilter.tint(onBackgroundColor)
                                    "GRAYSCALE" -> {
                                        val matrix = ColorMatrix().apply { setToSaturation(0f) }
                                        ColorFilter.colorMatrix(matrix)
                                    }
                                    else -> null
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .combinedClickable(
                                        onClick = { onAppClick(app) },
                                        onLongClick = { showAppContextMenu = true }
                                    )
                                    .padding(vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                iconDrawable?.let { drawable ->
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(drawable)
                                            .allowHardware(true)
                                            .crossfade(true)
                                            .build(),
                                        contentDescription = app.label,
                                        modifier = Modifier.size(iconSize),
                                        colorFilter = colorFilter
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = textSize),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }

                            DropdownMenu(
                                expanded = showAppContextMenu,
                                onDismissRequest = { showAppContextMenu = false }
                            ) {
                                Text(
                                    text = "Mover a categoría:",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    color = MaterialTheme.colorScheme.outline
                                )

                                AppCategory.values().forEach { cat ->
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(
                                                painter = painterResource(id = cat.iconResId),
                                                contentDescription = cat.label,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        text = { Text(cat.label) },
                                        onClick = {
                                            drawerViewModel.changeAppCategory(app.packageName, cat.id)
                                            showAppContextMenu = false
                                        }
                                    )
                                }

                                HorizontalDivider()

                                val isFavorite = favoritesList.contains(app.packageName)
                                DropdownMenuItem(
                                    text = { Text(if (isFavorite) "Quitar de Favoritos" else "Añadir a Favoritos") },
                                    onClick = {
                                        drawerViewModel.toggleFavorite(app.packageName)
                                        showAppContextMenu = false
                                    }
                                )

                                DropdownMenuItem(
                                    text = { Text("Información del Sistema") },
                                    onClick = {
                                        try {
                                            val sysIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                                data = Uri.parse("package:${app.packageName}")
                                            }
                                            context.startActivity(sysIntent)
                                        } catch (e: Exception) {
                                            Toast.makeText(context, "No se puede abrir información", Toast.LENGTH_SHORT).show()
                                        }
                                        showAppContextMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f))
        
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppCategory.values().forEach { cat ->
                val isSelected = cat == activeCategory && !isSearchMode
                
                IconButton(
                    onClick = {
                        // Cambio 100% instantáneo y libre de slides dentro del Cajón actualizando la categoría en el ViewModel
                        drawerViewModel.selectCategory(cat)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            painter = painterResource(id = cat.iconResId),
                            contentDescription = cat.label,
                            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f),
                            modifier = Modifier.size(24.dp)
                        )
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 4.dp)
                                    .size(5.dp)
                                    .background(MaterialTheme.colorScheme.primary, shape = MaterialTheme.shapes.extraSmall)
                            )
                        }
                    }
                }
            }
        }
    }
}
