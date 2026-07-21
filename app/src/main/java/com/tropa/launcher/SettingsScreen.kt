package com.tropa.launcher

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import java.io.File

enum class SettingsSubScreen {
    MAIN,
    ICONS,
    WALLPAPERS,
    FAVORITES,
    CLOCK,
    GRID
}

fun hexToRgb(hex: String): Triple<Int, Int, Int> {
    val cleanHex = hex.replace("#", "")
    if (cleanHex.length != 6) return Triple(0, 0, 0)
    return try {
        val r = cleanHex.substring(0, 2).toInt(16)
        val g = cleanHex.substring(2, 4).toInt(16)
        val b = cleanHex.substring(4, 6).toInt(16)
        Triple(r, g, b)
    } catch (e: Exception) {
        Triple(0, 0, 0)
    }
}

fun rgbToHex(r: Int, g: Int, b: Int): String {
    val cleanR = r.coerceIn(0, 255)
    val cleanG = g.coerceIn(0, 255)
    val cleanB = b.coerceIn(0, 255)
    return String.format("#%02X%02X%02X", cleanR, cleanG, cleanB)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onSubScreenChanged: (SettingsSubScreen) -> Unit,
    viewModel: SettingsViewModel = viewModel(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var currentSubScreen by remember { mutableStateOf(SettingsSubScreen.MAIN) }

    LaunchedEffect(currentSubScreen) {
        onSubScreenChanged(currentSubScreen)
    }

    // Configuración del Reloj
    val clockFontSize by viewModel.clockFontSize.collectAsStateWithLifecycle()
    val selectedFont by viewModel.selectedFont.collectAsStateWithLifecycle()
    val clockColorHex by viewModel.clockColorHex.collectAsStateWithLifecycle()

    // Configuración de la Fecha
    val dateFontSize by viewModel.dateFontSize.collectAsStateWithLifecycle()
    val dateFont by viewModel.dateFont.collectAsStateWithLifecycle()
    val dateColorHex by viewModel.dateColorHex.collectAsStateWithLifecycle()

    // Configuración de la Cuadrícula del Cajón
    val drawerColumns by viewModel.drawerColumns.collectAsStateWithLifecycle()

    // Otras preferencias
    val showNotificationPreview by viewModel.showNotificationPreview.collectAsStateWithLifecycle()
    val selectedWallpaperType by viewModel.selectedWallpaperType.collectAsStateWithLifecycle()
    val selectedCustomWallpaperPath by viewModel.selectedCustomWallpaperPath.collectAsStateWithLifecycle()
    val customWallpapersList by viewModel.customWallpapersList.collectAsStateWithLifecycle()
    val wallpaperOpacity by viewModel.wallpaperOpacity.collectAsStateWithLifecycle()
    val selectedFlatColorHex by viewModel.selectedFlatColorHex.collectAsStateWithLifecycle()
    val veloColorHex by viewModel.veloColorHex.collectAsStateWithLifecycle()

    val selectedIconPack by viewModel.selectedIconPack.collectAsStateWithLifecycle()
    val iconEffectMode by viewModel.iconEffectMode.collectAsStateWithLifecycle()

    // Gestión de Favoritos
    val favoriteAppsPkgList by viewModel.favoriteAppsPkgList.collectAsStateWithLifecycle()
    val allInstalledApps by viewModel.allInstalledAppsFlow.collectAsStateWithLifecycle()

    val currentFavorites = remember(favoriteAppsPkgList, allInstalledApps) {
        favoriteAppsPkgList.mapNotNull { pkg ->
            allInstalledApps.firstOrNull { it.packageName == pkg }
        }
    }

    val nonFavoriteApps = remember(favoriteAppsPkgList, allInstalledApps) {
        allInstalledApps.filter { !favoriteAppsPkgList.contains(it.packageName) }
            .sortedBy { it.label.lowercase() }
    }

    val wallpaperPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.handleWallpaperSelected(uri)
        }
    }

    var isNotificationPermissionGranted by remember {
        mutableStateOf(
            NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
        )
    }

    LaunchedEffect(showNotificationPreview) {
        isNotificationPermissionGranted = NotificationManagerCompat.getEnabledListenerPackages(context)
            .contains(context.packageName)
    }

    val screenTitle = when (currentSubScreen) {
        SettingsSubScreen.MAIN -> "Ajustes del Launcher"
        SettingsSubScreen.ICONS -> "Personalizar Iconos"
        SettingsSubScreen.WALLPAPERS -> "Fondo de Pantalla"
        SettingsSubScreen.FAVORITES -> "Gestionar Favoritos"
        SettingsSubScreen.CLOCK -> "Ajustes del Reloj y Fecha"
        SettingsSubScreen.GRID -> "Cuadrícula del Cajón"
    }

    val handleNavigationBack = {
        if (currentSubScreen == SettingsSubScreen.MAIN) {
            onBack()
        } else {
            currentSubScreen = SettingsSubScreen.MAIN
        }
    }

    // Paleta de colores de baja dopamina reutilizable
    val lowDopamineColors = listOf(
        "#000000" to "Negro OLED",
        "#101010" to "Gris Oscuro",
        "#252525" to "Gris Medio",
        "#CCCCCC" to "Gris Claro",
        "#FFFFFF" to "Blanco Sólido",
        "#2E3B2E" to "Oliva Apagado",
        "#2D3748" to "Azul Pizarra",
        "#3C2F2F" to "Arcilla Mate",
        "#2B2A27" to "Arena Apagado",
        "#4A3525" to "Terracota"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(screenTitle) },
                navigationIcon = {
                    IconButton(onClick = handleNavigationBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        containerColor = Color.Transparent
    ) { paddingValues ->
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (currentSubScreen) {
                SettingsSubScreen.MAIN -> {
                    val scrollState = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp)
                            .verticalScroll(scrollState),
                        verticalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        Spacer(modifier = Modifier.height(8.dp))

                        // 1. Fondo de Pantalla
                        Card(
                            onClick = { currentSubScreen = SettingsSubScreen.WALLPAPERS },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_wallpaper),
                                    contentDescription = "Fondo de Pantalla",
                                    modifier = Modifier.size(28.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                                Column {
                                    Text("Fondo de Pantalla", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Normal)
                                    val currentWpLabel = when (selectedWallpaperType) {
                                        "SYSTEM" -> "Fondo del sistema Android"
                                        "FLAT_COLOR" -> "Color plano ($selectedFlatColorHex)"
                                        else -> "Fondo de galería personalizado"
                                    }
                                    Text(currentWpLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                                }
                            }
                        }

                        // 2. Estilo de Iconos
                        Card(
                            onClick = { currentSubScreen = SettingsSubScreen.ICONS },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_palette),
                                    contentDescription = "Estilo de Iconos",
                                    modifier = Modifier.size(28.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                                Column {
                                    Text("Estilo de Iconos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Normal)
                                    val currentIconEffectLabel = when (iconEffectMode) {
                                        "GRAYSCALE" -> "Efecto: Escala de grises"
                                        "MONOCHROME" -> "Efecto: Silueta monocromática"
                                        else -> "Efecto: Originales de fábrica"
                                    }
                                    Text(currentIconEffectLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                                }
                            }
                        }

                        // 3. Cuadrícula del Cajón (Nueva Opción)
                        Card(
                            onClick = { currentSubScreen = SettingsSubScreen.GRID },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_grid),
                                    contentDescription = "Cuadrícula del Cajón",
                                    modifier = Modifier.size(28.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                                Column {
                                    Text("Cuadrícula del Cajón", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Normal)
                                    Text("Columnas horizontales: $drawerColumns", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                                }
                            }
                        }

                        // 4. Gestionar Favoritos
                        Card(
                            onClick = { currentSubScreen = SettingsSubScreen.FAVORITES },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_star),
                                    contentDescription = "Gestionar Favoritos",
                                    modifier = Modifier.size(28.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                                Column {
                                    Text("Gestionar Favoritos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Normal)
                                    Text("Reorganizar, agregar y eliminar accesos del Home", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                                }
                            }
                        }

                        // 5. Ajustes del Reloj y Fecha
                        Card(
                            onClick = { currentSubScreen = SettingsSubScreen.CLOCK },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_clock),
                                    contentDescription = "Ajustes del Reloj y Fecha",
                                    modifier = Modifier.size(28.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                                Column {
                                    Text("Ajustes de Reloj y Fecha", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Normal)
                                    Text("Definir tamaño, tipografía y color por separado", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                                }
                            }
                        }

                        HorizontalDivider()

                        Text("Notificaciones", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.outline)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Mostrar Previsualización", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    "Despliega el texto de la última notificación bajo los favoritos.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                            Switch(
                                checked = showNotificationPreview,
                                onCheckedChange = { viewModel.setShowNotificationPreview(it) }
                            )
                        }

                        if (showNotificationPreview && !isNotificationPermissionGranted) {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("Acceso Requerido", style = MaterialTheme.typography.titleSmall)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("El Launcher necesita permiso para leer notificaciones y mostrarlas en la UI.", style = MaterialTheme.typography.bodySmall)
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Button(
                                        onClick = {
                                            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.error,
                                            contentColor = MaterialTheme.colorScheme.onError
                                        )
                                    ) {
                                        Text("Otorgar Permiso")
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }

                SettingsSubScreen.ICONS -> {
                    var installedIconPacks by remember { mutableStateOf<List<IconPackInfo>>(emptyList()) }

                    LaunchedEffect(Unit) {
                        installedIconPacks = viewModel.getInstalledIconPacks()
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp)
                    ) {
                        Text("Previsualización", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(vertical = 12.dp))
                        
                        val onBackgroundColor = MaterialTheme.colorScheme.onBackground

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White.copy(alpha = 0.05f), shape = RoundedCornerShape(12.dp))
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val testPackages = listOf("com.whatsapp", "com.android.chrome", "com.android.settings")
                            val testLabels = listOf("WhatsApp", "Chrome", "Ajustes")

                            testPackages.forEachIndexed { index, pkg ->
                                val iconDrawable = remember(pkg, selectedIconPack) {
                                    val packDrawable = getIconFromPack(context, pkg, selectedIconPack)
                                    packDrawable ?: run {
                                        try {
                                            context.packageManager.getApplicationIcon(pkg)
                                        } catch (e: Exception) {
                                            null
                                        }
                                    }
                                }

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
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.width(64.dp)
                                ) {
                                    iconDrawable?.let { drawable ->
                                        AsyncImage(
                                            model = ImageRequest.Builder(context)
                                                .data(drawable)
                                                .allowHardware(true)
                                                .build(),
                                            contentDescription = null,
                                            modifier = Modifier.size(44.dp),
                                            colorFilter = colorFilter
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        testLabels[index],
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        Text("Estilo de Renderizado", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.outline)
                        Spacer(modifier = Modifier.height(12.dp))

                        listOf("ORIGINAL" to "Originales de Fábrica (Color)", "GRAYSCALE" to "Escala de Grises (Apaga dopamina)", "MONOCHROME" to "Silueta Monocromática (Minimalismo)").forEach { (mode, label) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.setIconEffectMode(mode) }
                                    .padding(vertical = 12.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = iconEffectMode == mode,
                                    onClick = { viewModel.setIconEffectMode(mode) }
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(label, style = MaterialTheme.typography.bodyLarge)
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

                        Text("Pack de Iconos (Terceros)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.outline)
                        Spacer(modifier = Modifier.height(12.dp))

                        LazyColumn(modifier = Modifier.weight(1f)) {
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.setSelectedIconPack("") }
                                        .padding(vertical = 12.dp, horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = selectedIconPack.isEmpty(),
                                        onClick = { viewModel.setSelectedIconPack("") }
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text("Ninguno (Estilo de fábrica)", style = MaterialTheme.typography.bodyLarge)
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.05f))
                            }

                            if (installedIconPacks.isEmpty()) {
                                item {
                                    Text(
                                        text = "No se detectaron packs de iconos de terceros en tu dispositivo.\nPuedes descargarlos desde la Play Store (ej. CandyCons, viral).",
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.padding(16.dp),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            } else {
                                items(installedIconPacks) { pack ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { viewModel.setSelectedIconPack(pack.packageName) }
                                            .padding(vertical = 12.dp, horizontal = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = selectedIconPack == pack.packageName,
                                            onClick = { viewModel.setSelectedIconPack(pack.packageName) }
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(pack.label, style = MaterialTheme.typography.bodyLarge)
                                            Text(pack.packageName, fontSize = 10.sp, color = MaterialTheme.colorScheme.outline)
                                        }
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.05f))
                                }
                            }
                        }
                    }
                }

                SettingsSubScreen.WALLPAPERS -> {
                    val (currVeloR, currVeloG, currVeloB) = remember(veloColorHex) { hexToRgb(veloColorHex) }
                    var veloRInput by remember(currVeloR) { mutableStateOf(currVeloR.toString()) }
                    var veloGInput by remember(currVeloG) { mutableStateOf(currVeloG.toString()) }
                    var veloBInput by remember(currVeloB) { mutableStateOf(currVeloB.toString()) }

                    val (currFlatR, currFlatG, currFlatB) = remember(selectedFlatColorHex) { hexToRgb(selectedFlatColorHex) }
                    var flatRInput by remember(currFlatR) { mutableStateOf(currFlatR.toString()) }
                    var flatGInput by remember(currFlatG) { mutableStateOf(currFlatG.toString()) }
                    var flatBInput by remember(currFlatB) { mutableStateOf(currFlatB.toString()) }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text("Tipo de Fondo", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(vertical = 12.dp))

                        listOf(
                            "SYSTEM" to "Fondo de Pantalla del Sistema (Translúcido)",
                            "CUSTOM" to "Fondo de Pantalla Personalizado (Galería)",
                            "FLAT_COLOR" to "Color Plano de Baja Dopamina"
                        ).forEach { (type, label) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.setSelectedWallpaperType(type) }
                                    .padding(vertical = 10.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selectedWallpaperType == type,
                                    onClick = { viewModel.setSelectedWallpaperType(type) }
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(label, style = MaterialTheme.typography.bodyLarge)
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

                        if (selectedWallpaperType == "SYSTEM" || selectedWallpaperType == "CUSTOM") {
                            Text("Opacidad del Velo de Fondo", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.outline)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Atenuación a la derecha (Gradiente)", style = MaterialTheme.typography.bodyLarge)
                                Text("${(wallpaperOpacity * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = wallpaperOpacity,
                                onValueChange = { viewModel.setWallpaperOpacity(it) },
                                valueRange = 0f..1f
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            Text("Color del Velo de Fondo", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.outline)
                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                lowDopamineColors.forEach { (hex, _) ->
                                    val isColorSelected = veloColorHex == hex
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .background(Color(android.graphics.Color.parseColor(hex)), shape = CircleShape)
                                            .border(
                                                width = if (isColorSelected) 3.dp else 1.dp,
                                                color = if (isColorSelected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.5f),
                                                shape = CircleShape
                                            )
                                            .clickable {
                                                viewModel.setVeloColorHex(hex)
                                            }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Text("Ajuste Manual RGB del Velo", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline)
                            Spacer(modifier = Modifier.height(8.dp))

                            val onVeloRGBChange = { newVal: String, component: String ->
                                val cleanVal = newVal.filter { it.isDigit() }.take(3)
                                val intVal = cleanVal.toIntOrNull() ?: 0
                                if (cleanVal.isEmpty() || intVal in 0..255) {
                                    val r = if (component == "R") intVal else (veloRInput.toIntOrNull() ?: 0)
                                    val g = if (component == "G") intVal else (veloGInput.toIntOrNull() ?: 0)
                                    val b = if (component == "B") intVal else (veloBInput.toIntOrNull() ?: 0)
                                    
                                    when (component) {
                                        "R" -> veloRInput = cleanVal
                                        "G" -> veloGInput = cleanVal
                                        "B" -> veloBInput = cleanVal
                                    }
                                    viewModel.setVeloColorHex(rgbToHex(r, g, b))
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                OutlinedTextField(value = veloRInput, onValueChange = { onVeloRGBChange(it, "R") }, label = { Text("R") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                                OutlinedTextField(value = veloGInput, onValueChange = { onVeloRGBChange(it, "G") }, label = { Text("G") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                                OutlinedTextField(value = veloBInput, onValueChange = { onVeloRGBChange(it, "B") }, label = { Text("B") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .background(Color(android.graphics.Color.parseColor(veloColorHex)), shape = RoundedCornerShape(8.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.outline, shape = RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Velo Activo: $veloColorHex",
                                    color = if (hexToRgb(veloColorHex).let { (r, g, b) -> (r.toDouble() * 0.299 + g.toDouble() * 0.587 + b.toDouble() * 0.114) > 186.0 }) Color.Black else Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))
                        }

                        if (selectedWallpaperType == "FLAT_COLOR") {
                            Text("Color Plano (Baja Dopamina)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.outline)
                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                lowDopamineColors.forEach { (hex, _) ->
                                    val isColorSelected = selectedFlatColorHex == hex
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .background(Color(android.graphics.Color.parseColor(hex)), shape = CircleShape)
                                            .border(
                                                width = if (isColorSelected) 3.dp else 1.dp,
                                                color = if (isColorSelected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.5f),
                                                shape = CircleShape
                                            )
                                            .clickable {
                                                viewModel.setSelectedFlatColorHex(hex)
                                            }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Text("Ajuste Manual RGB del Fondo", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline)
                            Spacer(modifier = Modifier.height(12.dp))

                            val onFlatRGBChange = { newVal: String, component: String ->
                                val cleanVal = newVal.filter { it.isDigit() }.take(3)
                                val intVal = cleanVal.toIntOrNull() ?: 0
                                if (cleanVal.isEmpty() || intVal in 0..255) {
                                    val r = if (component == "R") intVal else (flatRInput.toIntOrNull() ?: 0)
                                    val g = if (component == "G") intVal else (flatGInput.toIntOrNull() ?: 0)
                                    val b = if (component == "B") intVal else (flatBInput.toIntOrNull() ?: 0)
                                    
                                    when (component) {
                                        "R" -> flatRInput = cleanVal
                                        "G" -> flatGInput = cleanVal
                                        "B" -> flatBInput = cleanVal
                                    }
                                    viewModel.setSelectedFlatColorHex(rgbToHex(r, g, b))
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                OutlinedTextField(value = flatRInput, onValueChange = { onFlatRGBChange(it, "R") }, label = { Text("R") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                                OutlinedTextField(value = flatGInput, onValueChange = { onFlatRGBChange(it, "G") }, label = { Text("G") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                                OutlinedTextField(value = flatBInput, onValueChange = { onFlatRGBChange(it, "B") }, label = { Text("B") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                            }
                            
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .background(Color(android.graphics.Color.parseColor(selectedFlatColorHex)), shape = RoundedCornerShape(8.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.outline, shape = RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Fondo Activo: $selectedFlatColorHex",
                                    color = if (hexToRgb(selectedFlatColorHex).let { (r, g, b) -> (r.toDouble() * 0.299 + g.toDouble() * 0.587 + b.toDouble() * 0.114) > 186.0 }) Color.Black else Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))
                        }

                        if (selectedWallpaperType == "CUSTOM" || customWallpapersList.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Mis Fondos Guardados", color = MaterialTheme.colorScheme.outline)
                                Button(
                                    onClick = {
                                        wallpaperPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                ) {
                                    Text("+ Subir Fondo")
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (customWallpapersList.isEmpty()) {
                                    Text(
                                        text = "Presiona '+ Subir Fondo' arriba para importar imágenes de tu galería y guardarlas de forma permanente.",
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.padding(16.dp),
                                        textAlign = TextAlign.Center
                                    )
                                } else {
                                    customWallpapersList.forEach { path ->
                                        val isSelected = selectedWallpaperType == "CUSTOM" && selectedCustomWallpaperPath == path
                                        val file = File(path)
                                        
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.03f),
                                                    shape = RoundedCornerShape(8.dp)
                                                )
                                                .clickable {
                                                    viewModel.setSelectedCustomWallpaperPath(path)
                                                    viewModel.setSelectedWallpaperType("CUSTOM")
                                                }
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (file.exists()) {
                                                AsyncImage(
                                                    model = ImageRequest.Builder(context)
                                                        .data(file)
                                                        .build(),
                                                    contentDescription = null,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .size(50.dp, 70.dp)
                                                        .background(Color.DarkGray, shape = RoundedCornerShape(4.dp))
                                                )
                                            } else {
                                                Box(modifier = Modifier.size(50.dp, 70.dp).background(Color.Gray))
                                            }

                                            Spacer(modifier = Modifier.width(16.dp))

                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("Fondo Personalizado", style = MaterialTheme.typography.bodyLarge, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                                                Text(file.name, fontSize = 10.sp, color = MaterialTheme.colorScheme.outline)
                                            }

                                            if (isSelected) {
                                                Text("Activo", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }

                SettingsSubScreen.FAVORITES -> {
                    var dragDropList by remember(currentFavorites) { mutableStateOf(currentFavorites) }
                    var draggedIndex by remember { mutableStateOf<Int?>(null) }
                    var draggedOffset by remember { mutableStateOf(0f) }

                    val currentListState = rememberUpdatedState(dragDropList)

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        item {
                            Text(
                                text = "Favoritos Actuales (${currentFavorites.size} de 8)",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        }

                        if (currentFavorites.isEmpty()) {
                            item {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.03f))
                                ) {
                                    Text(
                                        text = "No has agregado favoritos todavía. Selecciona aplicaciones en la lista de abajo para añadirlas.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.padding(16.dp),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        } else {
                            itemsIndexed(dragDropList, key = { _, app -> app.packageName }) { index, app ->
                                val isBeingDragged = index == draggedIndex
                                val iconDrawable = remember(app.packageName, selectedIconPack) {
                                    val packDrawable = getIconFromPack(context, app.packageName, selectedIconPack)
                                    packDrawable ?: run {
                                        try {
                                            context.packageManager.getApplicationIcon(app.packageName)
                                        } catch (e: Exception) {
                                            null
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .offset {
                                            if (isBeingDragged) {
                                                IntOffset(0, draggedOffset.toInt())
                                            } else {
                                                IntOffset.Zero
                                            }
                                        }
                                        .background(
                                            color = if (isBeingDragged) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.05f),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .border(
                                            width = if (isBeingDragged) 1.dp else 0.dp,
                                            color = if (isBeingDragged) MaterialTheme.colorScheme.primary else Color.Transparent,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .pointerInput(app.packageName) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = {
                                                    draggedIndex = currentListState.value.indexOfFirst { it.packageName == app.packageName }
                                                    draggedOffset = 0f
                                                },
                                                onDragEnd = {
                                                    viewModel.saveFavoritesList(currentListState.value.map { it.packageName })
                                                    draggedIndex = null
                                                },
                                                onDragCancel = {
                                                    draggedIndex = null
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    draggedOffset += dragAmount.y

                                                    val itemHeight = 76.dp.toPx()
                                                    val list = currentListState.value
                                                    val target = list.indexOfFirst { it.packageName == app.packageName }
                                                    
                                                    if (target != -1) {
                                                        if (draggedOffset > itemHeight && target < list.size - 1) {
                                                            val newList = list.toMutableList()
                                                            val temp = newList[target]
                                                            newList[target] = newList[target + 1]
                                                            newList[target + 1] = temp
                                                            dragDropList = newList
                                                            draggedIndex = target + 1
                                                            draggedOffset -= itemHeight
                                                        } else if (draggedOffset < -itemHeight && target > 0) {
                                                            val newList = list.toMutableList()
                                                            val temp = newList[target]
                                                            newList[target] = newList[target - 1]
                                                            newList[target - 1] = temp
                                                            dragDropList = newList
                                                            draggedIndex = target - 1
                                                            draggedOffset += itemHeight
                                                        }
                                                    }
                                                }
                                            )
                                        }
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    iconDrawable?.let { drawable ->
                                        AsyncImage(
                                            model = ImageRequest.Builder(context)
                                                .data(drawable)
                                                .build(),
                                            contentDescription = null,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(16.dp))

                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.bodyLarge,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    Text(
                                        text = "☰",
                                        color = Color.Gray.copy(alpha = 0.5f),
                                        fontSize = 18.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp)
                                    )

                                    Spacer(modifier = Modifier.width(8.dp))

                                    IconButton(
                                        onClick = { viewModel.removeAppFromFavorites(app.packageName) }
                                    ) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_minus),
                                            contentDescription = "Quitar",
                                            tint = Color.Unspecified,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

                            Text(
                                text = "Añadir a Favoritos",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )
                        }

                        if (nonFavoriteApps.isEmpty()) {
                            item {
                                Text(
                                    text = "Todas tus aplicaciones ya están en favoritos.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.outline,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            items(nonFavoriteApps, key = { it.packageName }) { app ->
                                val iconDrawable = remember(app.packageName, selectedIconPack) {
                                    val packDrawable = getIconFromPack(context, app.packageName, selectedIconPack)
                                    packDrawable ?: run {
                                        try {
                                            context.packageManager.getApplicationIcon(app.packageName)
                                        } catch (e: Exception) {
                                            null
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = currentFavorites.size < 8) {
                                            viewModel.addAppToFavorites(app.packageName)
                                        }
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    iconDrawable?.let { drawable ->
                                        AsyncImage(
                                            model = ImageRequest.Builder(context)
                                                .data(drawable)
                                                .build(),
                                            contentDescription = null,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(16.dp))

                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.bodyLarge,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    IconButton(
                                        onClick = { viewModel.addAppToFavorites(app.packageName) },
                                        enabled = currentFavorites.size < 8
                                    ) {
                                        Icon(
                                            Icons.Default.Add,
                                            contentDescription = "Añadir",
                                            tint = if (currentFavorites.size < 8) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.3f)
                                        )
                                    }
                                }
                                HorizontalDivider(color = Color.White.copy(alpha = 0.03f))
                            }
                        }
                    }
                }

                SettingsSubScreen.CLOCK -> {
                    val (currClockR, currClockG, currClockB) = remember(clockColorHex) { hexToRgb(clockColorHex) }
                    var clockRInput by remember(currClockR) { mutableStateOf(currClockR.toString()) }
                    var clockGInput by remember(currClockG) { mutableStateOf(currClockG.toString()) }
                    var clockBInput by remember(currClockB) { mutableStateOf(currClockB.toString()) }

                    val (currDateR, currDateG, currDateB) = remember(dateColorHex) { hexToRgb(dateColorHex) }
                    var dateRInput by remember(currDateR) { mutableStateOf(currDateR.toString()) }
                    var dateGInput by remember(currDateG) { mutableStateOf(currDateG.toString()) }
                    var dateBInput by remember(currDateB) { mutableStateOf(currDateB.toString()) }

                    val clockColor = remember(clockColorHex) {
                        try {
                            Color(android.graphics.Color.parseColor(clockColorHex))
                        } catch (e: Exception) {
                            Color.White
                        }
                    }

                    val dateColor = remember(dateColorHex) {
                        try {
                            Color(android.graphics.Color.parseColor(dateColorHex))
                        } catch (e: Exception) {
                            Color(0xFFCCCCCC)
                        }
                    }

                    val clockFontFamily = when (selectedFont) {
                        "SERIF" -> FontFamily.Serif
                        "MONOSPACE" -> FontFamily.Monospace
                        "SANS_SERIF" -> FontFamily.SansSerif
                        "CURSIVE" -> FontFamily.Cursive
                        else -> FontFamily.Default
                    }

                    val dateFontFamily = when (dateFont) {
                        "SERIF" -> FontFamily.Serif
                        "MONOSPACE" -> FontFamily.Monospace
                        "SANS_SERIF" -> FontFamily.SansSerif
                        "CURSIVE" -> FontFamily.Cursive
                        else -> FontFamily.Default
                    }

                    val systemFonts = listOf(
                        "DEFAULT" to FontFamily.Default,
                        "SERIF" to FontFamily.Serif,
                        "MONOSPACE" to FontFamily.Monospace,
                        "SANS_SERIF" to FontFamily.SansSerif,
                        "CURSIVE" to FontFamily.Cursive
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        Text("Previsualización en Tiempo Real", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(top = 12.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White.copy(alpha = 0.05f), shape = RoundedCornerShape(12.dp))
                                .padding(24.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Column {
                                Text(
                                    text = "12:34",
                                    fontSize = clockFontSize.sp,
                                    fontFamily = clockFontFamily,
                                    color = clockColor,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = (clockFontSize * 1.15).sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Viernes, 17 de Julio",
                                    fontSize = dateFontSize.sp,
                                    fontFamily = dateFontFamily,
                                    color = dateColor,
                                    lineHeight = (dateFontSize * 1.15).sp
                                )
                            }
                        }

                        HorizontalDivider()

                        Text("Configuración de la Hora (Reloj)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)

                        // 1. Tamaño del Reloj
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Tamaño de la Hora", style = MaterialTheme.typography.bodyLarge)
                                Text("${clockFontSize} sp", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = clockFontSize.toFloat(),
                                onValueChange = { viewModel.setClockFontSize(it.toInt()) },
                                valueRange = 24f..120f,
                                steps = 11
                            )
                        }

                        // 2. Tipografía del Reloj
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text("Tipografía de la Hora", style = MaterialTheme.typography.bodyLarge)
                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                systemFonts.forEach { (name, family) ->
                                    FilterChip(
                                        selected = selectedFont == name,
                                        onClick = { viewModel.setSelectedFont(name) },
                                        label = {
                                            Text(
                                                text = name.replace("_", " "),
                                                fontFamily = family,
                                                fontSize = 12.sp
                                            )
                                        }
                                    )
                                }
                            }
                        }

                        // 3. Color de la Hora
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text("Color de la Hora", style = MaterialTheme.typography.bodyLarge)
                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                lowDopamineColors.forEach { (hex, _) ->
                                    val isColorSelected = clockColorHex == hex
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .background(Color(android.graphics.Color.parseColor(hex)), shape = CircleShape)
                                            .border(
                                                width = if (isColorSelected) 3.dp else 1.dp,
                                                color = if (isColorSelected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.5f),
                                                shape = CircleShape
                                            )
                                            .clickable {
                                                viewModel.setClockColorHex(hex)
                                            }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Text("Ajuste Manual RGB de la Hora", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline)
                            Spacer(modifier = Modifier.height(8.dp))

                            val onClockRGBChange = { newVal: String, component: String ->
                                val cleanVal = newVal.filter { it.isDigit() }.take(3)
                                val intVal = cleanVal.toIntOrNull() ?: 0
                                if (cleanVal.isEmpty() || intVal in 0..255) {
                                    val r = if (component == "R") intVal else (clockRInput.toIntOrNull() ?: 0)
                                    val g = if (component == "G") intVal else (clockGInput.toIntOrNull() ?: 0)
                                    val b = if (component == "B") intVal else (clockBInput.toIntOrNull() ?: 0)
                                    
                                    when (component) {
                                        "R" -> clockRInput = cleanVal
                                        "G" -> clockGInput = cleanVal
                                        "B" -> clockBInput = cleanVal
                                    }
                                    viewModel.setClockColorHex(rgbToHex(r, g, b))
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                OutlinedTextField(value = clockRInput, onValueChange = { onClockRGBChange(it, "R") }, label = { Text("R") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                                OutlinedTextField(value = clockGInput, onValueChange = { onClockRGBChange(it, "G") }, label = { Text("G") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                                OutlinedTextField(value = clockBInput, onValueChange = { onClockRGBChange(it, "B") }, label = { Text("B") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                        Text("Configuración de la Fecha", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)

                        // 1. Tamaño de la Fecha
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Tamaño de la Fecha", style = MaterialTheme.typography.bodyLarge)
                                Text("${dateFontSize} sp", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = dateFontSize.toFloat(),
                                onValueChange = { viewModel.setDateFontSize(it.toInt()) },
                                valueRange = 12f..64f,
                                steps = 12
                            )
                        }

                        // 2. Tipografía de la Fecha
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text("Tipografía de la Fecha", style = MaterialTheme.typography.bodyLarge)
                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                systemFonts.forEach { (name, family) ->
                                    FilterChip(
                                        selected = dateFont == name,
                                        onClick = { viewModel.setDateFont(name) },
                                        label = {
                                            Text(
                                                text = name.replace("_", " "),
                                                fontFamily = family,
                                                fontSize = 12.sp
                                            )
                                        }
                                    )
                                }
                            }
                        }

                        // 3. Color de la Fecha
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text("Color de la Fecha", style = MaterialTheme.typography.bodyLarge)
                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                lowDopamineColors.forEach { (hex, _) ->
                                    val isColorSelected = dateColorHex == hex
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .background(Color(android.graphics.Color.parseColor(hex)), shape = CircleShape)
                                            .border(
                                                width = if (isColorSelected) 3.dp else 1.dp,
                                                color = if (isColorSelected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.5f),
                                                shape = CircleShape
                                            )
                                            .clickable {
                                                viewModel.setDateColorHex(hex)
                                            }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Text("Ajuste Manual RGB de la Fecha", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline)
                            Spacer(modifier = Modifier.height(8.dp))

                            val onDateRGBChange = { newVal: String, component: String ->
                                val cleanVal = newVal.filter { it.isDigit() }.take(3)
                                val intVal = cleanVal.toIntOrNull() ?: 0
                                if (cleanVal.isEmpty() || intVal in 0..255) {
                                    val r = if (component == "R") intVal else (dateRInput.toIntOrNull() ?: 0)
                                    val g = if (component == "G") intVal else (dateGInput.toIntOrNull() ?: 0)
                                    val b = if (component == "B") intVal else (dateBInput.toIntOrNull() ?: 0)
                                    
                                    when (component) {
                                        "R" -> dateRInput = cleanVal
                                        "G" -> dateGInput = cleanVal
                                        "B" -> dateBInput = cleanVal
                                    }
                                    viewModel.setDateColorHex(rgbToHex(r, g, b))
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                OutlinedTextField(value = dateRInput, onValueChange = { onDateRGBChange(it, "R") }, label = { Text("R") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                                OutlinedTextField(value = dateGInput, onValueChange = { onDateRGBChange(it, "G") }, label = { Text("G") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                                OutlinedTextField(value = dateBInput, onValueChange = { onDateRGBChange(it, "B") }, label = { Text("B") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                            }
                        }

                        Spacer(modifier = Modifier.height(32.dp))
                    }
                }

                SettingsSubScreen.GRID -> {
                    // NUEVA SUBPANTALLA DE AJUSTES DE LA CUADRÍCULA
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        Text("Previsualización en Tiempo Real", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(top = 12.dp))

                        // Simulación del Cajón con aplicaciones de ejemplo
                        val testApps = listOf(
                            "WhatsApp" to R.drawable.ic_chat,
                            "Chrome" to R.drawable.ic_web,
                            "Play Store" to R.drawable.ic_store,
                            "Juegos" to R.drawable.ic_game,
                            "Multimedia" to R.drawable.ic_media,
                            "Ajustes" to R.drawable.ic_settings
                        )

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

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White.copy(alpha = 0.05f), shape = RoundedCornerShape(12.dp))
                                .padding(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                        ) {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(drawerColumns),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(testApps) { (label, iconRes) ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(
                                            painter = painterResource(id = iconRes),
                                            contentDescription = label,
                                            tint = Color.White,
                                            modifier = Modifier.size(iconSize)
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = label,
                                            fontSize = textSize,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider()

                        // Control de Selección
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Columnas horizontales", style = MaterialTheme.typography.bodyLarge)
                                Text("$drawerColumns columnas", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Slider(
                                value = drawerColumns.toFloat(),
                                onValueChange = { viewModel.setDrawerColumns(it.toInt()) },
                                valueRange = 3f..6f,
                                steps = 2
                            )
                        }

                        Spacer(modifier = Modifier.height(32.dp))
                    }
                }
            }
        }
    }
}
