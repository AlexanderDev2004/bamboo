package com.bamboo.app.ui.lens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bamboo.app.ui.bambooViewModel
import com.bamboo.app.ui.components.BambooIcons
import com.bamboo.app.ui.components.DarkSystemBars
import com.bamboo.app.ui.scan.ScanUiState

@Composable
fun LensScreen(
    imagePath: String?,
    text: String?,
    onClose: () -> Unit,
    onScanReady: (String) -> Unit,
) {
    val viewModel: LensViewModel = bambooViewModel(key = "lens:${imagePath ?: text.hashCode()}") { container ->
        LensViewModel(container, imagePath, text)
    }
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state) {
        val done = state as? ScanUiState.Done ?: return@LaunchedEffect
        onScanReady(done.scanId)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF173F2B), Color(0xFF0C1710)),
                ),
            ),
    ) {
        DarkSystemBars()
        IconButton(
            onClick = onClose,
            modifier = Modifier
                .systemBarsPadding()
                .padding(8.dp),
        ) {
            Icon(Icons.Outlined.Close, contentDescription = "Close lens", tint = Color.White)
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.1f),
                modifier = Modifier.size(76.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        BambooIcons.Lens,
                        contentDescription = null,
                        tint = Color(0xFFD3E8D7),
                        modifier = Modifier.size(34.dp),
                    )
                }
            }
            Text(
                "Bamboo lens",
                style = MaterialTheme.typography.displayMedium,
                color = Color.White,
            )
            Text(
                "Read what is on the screen without leaving it.",
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.72f),
                textAlign = TextAlign.Center,
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = Color.White.copy(alpha = 0.08f),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    when (val current = state) {
                        is ScanUiState.Processing -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = Color(0xFFD3E8D7),
                                )
                                Text(
                                    current.message,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                )
                            }
                            LinearProgressIndicator(
                                progress = { current.progress.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth(),
                                color = Color(0xFFD3E8D7),
                                trackColor = Color.White.copy(alpha = 0.15f),
                            )
                            Text(
                                "PP-OCRv5 is reading the screen on this device.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.65f),
                            )
                        }
                        is ScanUiState.Error -> {
                            Text(
                                "The screen could not be read",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                            )
                            Text(
                                current.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.7f),
                            )
                            Button(onClick = onClose) { Text("Close") }
                        }
                        is ScanUiState.Done -> {
                            Text(
                                "Opening the page…",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                            )
                            Spacer(Modifier.height(4.dp))
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth(),
                                color = Color(0xFFD3E8D7),
                                trackColor = Color.White.copy(alpha = 0.15f),
                            )
                        }
                        ScanUiState.Idle -> Unit
                    }
                }
            }
        }
    }
}
