package com.tropa.launcher

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest

// Helper para cargar iconos desde packs de iconos de terceros de Play Store
fun getIconFromPack(context: Context, appPackageName: String, iconPackPackageName: String): Drawable? {
    if (iconPackPackageName.isEmpty()) return null
    val pm = context.packageManager
    try {
        val resources = pm.getResourcesForApplication(iconPackPackageName)
        // Formato estándar de recursos en packs: com_whatsapp
        val resName = appPackageName.replace(".", "_").lowercase()
        var resId = resources.getIdentifier(resName, "drawable", iconPackPackageName)
        if (resId == 0) {
            val lastPart = appPackageName.substringAfterLast(".")
            resId = resources.getIdentifier(lastPart, "drawable", iconPackPackageName)
        }
        if (resId != 0) {
            return resources.getDrawable(resId, null)
        }
    } catch (e: Exception) {
        // Ignorar si falla la resolución
    }
    return null
}

@Composable
fun LiveClockComponent(
    timeState: String,
    dateState: String,
    clockFontSize: Int,
    clockFontName: String,
    clockColorHex: String,
    dateFontSize: Int,
    dateFontName: String,
    dateColorHex: String,
    onClockClick: (() -> Unit)? = null,
    onDateClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val clockFontFamily = when (clockFontName) {
        "SERIF" -> FontFamily.Serif
        "MONOSPACE" -> FontFamily.Monospace
        "SANS_SERIF" -> FontFamily.SansSerif
        "CURSIVE" -> FontFamily.Cursive
        else -> FontFamily.Default
    }

    val dateFontFamily = when (dateFontName) {
        "SERIF" -> FontFamily.Serif
        "MONOSPACE" -> FontFamily.Monospace
        "SANS_SERIF" -> FontFamily.SansSerif
        "CURSIVE" -> FontFamily.Cursive
        else -> FontFamily.Default
    }

    val clockTextColor = remember(clockColorHex) {
        try {
            androidx.compose.ui.graphics.Color(android.graphics.Color.parseColor(clockColorHex))
        } catch (e: Exception) {
            androidx.compose.ui.graphics.Color.White
        }
    }

    val dateTextColor = remember(dateColorHex) {
        try {
            androidx.compose.ui.graphics.Color(android.graphics.Color.parseColor(dateColorHex))
        } catch (e: Exception) {
            androidx.compose.ui.graphics.Color(0xFFCCCCCC)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 32.dp)
    ) {
        Text(
            text = timeState,
            fontSize = clockFontSize.sp,
            fontFamily = clockFontFamily,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
            lineHeight = (clockFontSize * 1.15).sp,
            color = clockTextColor,
            modifier = if (onClockClick != null) Modifier.clickable { onClockClick() } else Modifier
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = dateState,
            fontSize = dateFontSize.sp,
            fontFamily = dateFontFamily,
            lineHeight = (dateFontSize * 1.15).sp,
            color = dateTextColor,
            modifier = if (onDateClick != null) Modifier.clickable { onDateClick() } else Modifier
        )
    }
}

@Composable
fun FavoriteAppsList(
    favoriteApps: List<AppModel>,
    iconEffectMode: String,
    selectedIconPack: String,
    showNotificationPreview: Boolean,
    notificationsMap: Map<String, String>,
    onAppClick: (AppModel) -> Unit,
    onRemoveFavorite: (AppModel) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items(favoriteApps, key = { it.packageName }) { app ->
            val notificationText = notificationsMap[app.packageName]
            
            FavoriteItem(
                app = app,
                iconEffectMode = iconEffectMode,
                selectedIconPack = selectedIconPack,
                showNotificationPreview = showNotificationPreview,
                notificationText = notificationText,
                onAppClick = onAppClick,
                onRemoveFavorite = onRemoveFavorite
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FavoriteItem(
    app: AppModel,
    iconEffectMode: String,
    selectedIconPack: String,
    showNotificationPreview: Boolean,
    notificationText: String?,
    onAppClick: (AppModel) -> Unit,
    onRemoveFavorite: (AppModel) -> Unit
) {
    val context = LocalContext.current
    var showMenu by remember { mutableStateOf(false) }

    // Cargar icono: primero probar desde el pack de iconos de terceros, luego de fábrica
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

    val hasNotification = !notificationText.isNullOrEmpty()

    val onBackgroundColor = MaterialTheme.colorScheme.onBackground

    // Configurar filtros de color según la preferencia estética
    val colorFilter = remember(iconEffectMode, onBackgroundColor) {
        when (iconEffectMode) {
            "MONOCHROME" -> ColorFilter.tint(onBackgroundColor)
            "GRAYSCALE" -> {
                val matrix = ColorMatrix().apply { setToSaturation(0f) }
                ColorFilter.colorMatrix(matrix)
            }
            else -> null // Original
        }
    }

    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = { onAppClick(app) },
                    onLongClick = { showMenu = true }
                )
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icono de la App
            iconDrawable?.let { drawable ->
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(drawable)
                        .allowHardware(true)
                        .crossfade(true)
                        .build(),
                    contentDescription = app.label,
                    modifier = Modifier.size(32.dp),
                    colorFilter = colorFilter
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Nombre y Notificación
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    if (hasNotification && !showNotificationPreview) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(MaterialTheme.colorScheme.primary, shape = MaterialTheme.shapes.extraSmall)
                        )
                    }
                }

                if (hasNotification && showNotificationPreview && notificationText != null) {
                    Text(
                        text = notificationText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false }
        ) {
            DropdownMenuItem(
                text = { Text("Quitar de Favoritos") },
                onClick = {
                    onRemoveFavorite(app)
                    showMenu = false
                }
            )
        }
    }
}
