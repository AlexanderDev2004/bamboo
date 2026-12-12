package com.bamboo.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.bamboo.app.AppContainer
import com.bamboo.app.BambooApplication

@Composable
inline fun <reified T : ViewModel> bambooViewModel(
    key: String? = null,
    crossinline create: (AppContainer) -> T,
): T {
    val container = (LocalContext.current.applicationContext as BambooApplication).container
    return viewModel(
        key = key,
        factory = viewModelFactory {
            initializer { create(container) }
        },
    )
}
