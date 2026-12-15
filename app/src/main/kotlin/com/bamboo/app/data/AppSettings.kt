package com.bamboo.app.data

enum class ThemeMode { System, Light, Dark }

data class AppSettings(
    val theme: ThemeMode = ThemeMode.System,
    val ttsRate: Float = 0.92f,
    val showPinyin: Boolean = true,
    val studyMode: Boolean = false,
)
