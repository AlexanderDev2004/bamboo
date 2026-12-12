package com.bamboo.app.ui.lens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bamboo.app.AppContainer
import com.bamboo.app.data.ScanSource
import com.bamboo.app.ui.scan.ScanUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class LensViewModel(
    private val container: AppContainer,
    private val imagePath: String?,
    private val text: String?,
) : ViewModel() {

    private val _state = MutableStateFlow<ScanUiState>(
        ScanUiState.Processing(0.01f, "Reading the screen"),
    )
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                val summary = when {
                    imagePath != null -> runCatching {
                        container.scanRepository.scanFile(imagePath, ScanSource.Lens) { progress ->
                            _state.value = ScanUiState.Processing(
                                progress = progress.coerceIn(0f, 1f),
                                message = if (progress < 0.9f) "Reading the screen" else "Saving the text",
                            )
                        }
                    }.getOrElse { imageError ->
                        if (!text.isNullOrBlank()) {
                            container.scanRepository.scanText(text, ScanSource.Lens)
                        } else {
                            throw imageError
                        }
                    }
                    !text.isNullOrBlank() -> {
                        _state.value = ScanUiState.Processing(0.6f, "Indexing the screen text")
                        container.scanRepository.scanText(text, ScanSource.Lens)
                    }
                    else -> error("There was nothing on the screen to read.")
                }
                _state.value = ScanUiState.Done(summary.id)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                _state.value = ScanUiState.Error(
                    error.message ?: "The screen could not be read.",
                )
            }
        }
    }
}
