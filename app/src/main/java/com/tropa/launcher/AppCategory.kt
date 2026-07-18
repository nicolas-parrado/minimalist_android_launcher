package com.tropa.launcher

enum class AppCategory(val id: String, val iconResId: Int, val label: String) {
    COMMUNICATION("Communication", R.drawable.ic_chat, "Comunicación"),
    INTERNET("Internet", R.drawable.ic_web, "Internet"),
    GAMES("Games", R.drawable.ic_game, "Juegos"),
    MULTIMEDIA("Multimedia", R.drawable.ic_media, "Multimedia"),
    UTILITIES("Utilities", R.drawable.ic_tools, "Utilidades"),
    SETTINGS("Settings", R.drawable.ic_settings, "Configuración")
}
