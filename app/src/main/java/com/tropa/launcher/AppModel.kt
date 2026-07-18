package com.tropa.launcher

data class AppModel(
    val packageName: String,
    val label: String,
    val componentName: String,
    val initialCategory: String = "Uncategorized"
)
