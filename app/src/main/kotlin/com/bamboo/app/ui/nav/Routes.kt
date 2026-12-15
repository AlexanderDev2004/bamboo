package com.bamboo.app.ui.nav

import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

@Serializable
data class SearchRoute(val query: String? = null)

@Serializable
data object SettingsRoute

@Serializable
data object ReviewRoute

@Serializable
data object CameraRoute

@Serializable
data object HistoryRoute

@Serializable
data object RadicalsRoute

@Serializable
data class ReaderRoute(val scanId: String)

@Serializable
data class WordRoute(val word: String)

@Serializable
data class CharacterRoute(val character: String)

@Serializable
data class LensRoute(val imagePath: String? = null, val text: String? = null)
