package com.bamboo.app.ui.scan

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bamboo.app.AppContainer
import com.bamboo.app.data.BitmapLoader
import com.bamboo.app.data.ScanSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ScanUiState {
    data object Idle : ScanUiState
    data class Processing(val progress: Float, val message: String) : ScanUiState
    data class Done(val scanId: String) : ScanUiState
    data class Error(val message: String) : ScanUiState
}

class ScanViewModel(
    private val container: AppContainer,
    private val appContext: Context,
) : ViewModel() {

    private val _state = MutableStateFlow<ScanUiState>(ScanUiState.Idle)
    val state = _state.asStateFlow()

    private var job: Job? = null

    fun processUri(uri: Uri) {
        start {
            BitmapLoader.fromUri(appContext, uri).let { bitmap ->
                container.scanRepository.scan(bitmap, ScanSource.Gallery) { reportProgress(it) }
            }
        }
    }

    fun processFile(path: String) {
        start {
            container.scanRepository.scanFile(path, ScanSource.Camera) { reportProgress(it) }
        }
    }

    fun reset() {
        job?.cancel()
        _state.value = ScanUiState.Idle
    }

    fun consumeDone() {
        if (_state.value is ScanUiState.Done) _state.value = ScanUiState.Idle
    }

    private fun start(block: suspend () -> com.bamboo.app.data.ScanSummary) {
        if (job?.isActive == true) return
        job = viewModelScope.launch {
            _state.value = ScanUiState.Processing(0.01f, "Opening the image")
            try {
                val summary = block()
                ensureActive()
                _state.value = ScanUiState.Done(summary.id)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                _state.value = ScanUiState.Error(
                    error.message ?: "The page could not be read. Try another photo.",
                )
            }
        }
    }

    private fun reportProgress(progress: Float) {
        _state.value = ScanUiState.Processing(
            progress = progress.coerceIn(0f, 1f),
            message = when {
                progress < 0.05f -> "Opening the image"
                progress < 0.9f -> "Reading the characters"
                progress < 0.99f -> "Saving the scan"
                else -> "Finishing"
            },
        )
    }
}
