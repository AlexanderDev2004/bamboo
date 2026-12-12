package com.bamboo.app.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Warning
import com.bamboo.app.ui.components.BambooIcons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bamboo.app.DictionaryState
import com.bamboo.app.data.ScanSummary
import com.bamboo.app.ui.components.ScanThumbnail
import com.bamboo.app.ui.components.SectionLabel
import com.bamboo.app.ui.components.TopDestination
import com.bamboo.app.ui.components.BambooScaffold
import com.bamboo.app.ui.components.formatCount
import com.bamboo.app.ui.components.formatDate

private val starterWords = listOf("学习", "你好", "中国", "朋友")

@Composable
fun HomeScreen(
    state: HomeUiState,
    onScan: () -> Unit,
    onSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenScan: (String) -> Unit,
    onHistory: () -> Unit,
    onWord: (String) -> Unit,
    onRetryDictionary: () -> Unit,
    onDestinationSelected: (TopDestination) -> Unit,
) {
    BambooScaffold(
        selected = TopDestination.Read,
        onDestinationSelected = onDestinationSelected,
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = padding.calculateTopPadding() + 8.dp,
                bottom = padding.calculateBottomPadding() + 28.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item {
                HomeHeader(onSearch = onSearch, onOpenSettings = onOpenSettings)
            }
            item {
                ScanHero(
                    dictionary = state.dictionary,
                    onScan = onScan,
                    onSearch = onSearch,
                )
            }
            if (state.dictionary is DictionaryState.Error) {
                item {
                    DictionaryError(
                        message = state.dictionary.message,
                        onRetry = onRetryDictionary,
                    )
                }
            }
            state.latestScan?.let { scan ->
                item {
                    ContinueReading(
                        scan = scan,
                        onClick = { onOpenScan(scan.id) },
                        showHistory = state.scans.size > 1,
                        onHistory = onHistory,
                    )
                }
            } ?: item {
                HowItWorks()
            }
            item {
                RecentWords(
                    words = if (state.recentWords.isEmpty()) starterWords else state.recentWords,
                    isSuggestion = state.recentWords.isEmpty(),
                    onWord = onWord,
                )
            }
            item { PrivacyCard() }
            item {
                Text(
                    text = "Bamboo · CC-CEDICT · PP-OCRv5",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun HomeHeader(onSearch: () -> Unit, onOpenSettings: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Column {
            Text(
                text = "Bamboo",
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = "Read the page. Keep the moment.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        Row {
            IconButton(onClick = onSearch) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = "Search the dictionary",
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
            IconButton(onClick = onOpenSettings) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = "Settings",
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun ScanHero(
    dictionary: DictionaryState,
    onScan: () -> Unit,
    onSearch: () -> Unit,
) {
    val ready = dictionary is DictionaryState.Ready
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
    ) {
        Box {
            HeroArtwork(modifier = Modifier.matchParentSize())
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = "OFFLINE READER",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.8.sp),
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.72f),
                )
                Text(
                    text = "The page,\nunfolded.",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
                Text(
                    text = "Point your camera at Chinese text. Tap any word to open its entry. Everything stays on this device.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f),
                    modifier = Modifier.fillMaxWidth(0.92f),
                )
                Spacer(Modifier.height(2.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onScan,
                        enabled = ready,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.onPrimary,
                            contentColor = MaterialTheme.colorScheme.primary,
                            disabledContainerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.55f),
                            disabledContentColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
                        ),
                    ) {
                        Icon(BambooIcons.Camera, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Scan a page")
                    }
                    OutlinedButton(
                        onClick = onSearch,
                        enabled = ready,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            disabledContentColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                        ),
                    ) {
                        Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Browse")
                    }
                }
                when (dictionary) {
                    is DictionaryState.Preparing -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            LinearProgressIndicator(
                                progress = { dictionary.progress.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth(),
                                color = MaterialTheme.colorScheme.onPrimary,
                                trackColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f),
                            )
                            Text(
                                text = "${dictionary.message}… ${(dictionary.progress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f),
                            )
                        }
                    }
                    is DictionaryState.Ready -> {
                        Text(
                            text = "${formatCount(dictionary.stats.entries)} entries · ${formatCount(dictionary.stats.headwords)} words · on device",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.72f),
                        )
                    }
                    is DictionaryState.Error -> Unit
                }
            }
        }
    }
}

@Composable
private fun HeroArtwork(modifier: Modifier = Modifier) {
    val ink = MaterialTheme.colorScheme.onPrimary
    Canvas(modifier) {
        drawCircle(
            color = ink.copy(alpha = 0.06f),
            radius = size.minDimension * 0.55f,
            center = androidx.compose.ui.geometry.Offset(size.width * 0.94f, size.height * 0.08f),
        )
        drawCircle(
            color = ink.copy(alpha = 0.05f),
            radius = size.minDimension * 0.32f,
            center = androidx.compose.ui.geometry.Offset(size.width * 0.86f, size.height * 0.72f),
        )
        val stem = Path().apply {
            moveTo(size.width * 0.82f, size.height * 0.98f)
            cubicTo(
                size.width * 0.86f,
                size.height * 0.68f,
                size.width * 0.76f,
                size.height * 0.44f,
                size.width * 0.84f,
                size.height * 0.1f,
            )
        }
        drawPath(
            path = stem,
            color = ink.copy(alpha = 0.13f),
            style = Stroke(width = 10.dp.toPx()),
        )
        val leaf = Path().apply {
            moveTo(size.width * 0.82f, size.height * 0.44f)
            cubicTo(
                size.width * 0.91f,
                size.height * 0.35f,
                size.width * 0.97f,
                size.height * 0.36f,
                size.width * 1.02f,
                size.height * 0.42f,
            )
            cubicTo(
                size.width * 0.94f,
                size.height * 0.48f,
                size.width * 0.87f,
                size.height * 0.5f,
                size.width * 0.82f,
                size.height * 0.44f,
            )
            close()
        }
        drawPath(leaf, color = ink.copy(alpha = 0.12f))
        val leafTwo = Path().apply {
            moveTo(size.width * 0.79f, size.height * 0.66f)
            cubicTo(
                size.width * 0.69f,
                size.height * 0.58f,
                size.width * 0.64f,
                size.height * 0.6f,
                size.width * 0.61f,
                size.height * 0.64f,
            )
            cubicTo(
                size.width * 0.68f,
                size.height * 0.69f,
                size.width * 0.74f,
                size.height * 0.7f,
                size.width * 0.79f,
                size.height * 0.66f,
            )
            close()
        }
        drawPath(leafTwo, color = ink.copy(alpha = 0.1f))
    }
}

@Composable
private fun DictionaryError(message: String, onRetry: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(Icons.Outlined.Warning, contentDescription = null)
            Column(Modifier.weight(1f)) {
                Text("The dictionary could not be prepared", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            TextButton(onClick = onRetry) { Text("Retry") }
        }
    }
}

@Composable
private fun ContinueReading(
    scan: ScanSummary,
    onClick: () -> Unit,
    showHistory: Boolean,
    onHistory: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionLabel("Pick up where you left off")
            if (showHistory) {
                TextButton(
                    onClick = onHistory,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                ) {
                    Text("See all")
                }
            }
        }
        Surface(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ScanThumbnail(
                    path = scan.imagePath,
                    modifier = Modifier.size(76.dp),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = scan.title,
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Default),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = scan.preview.ifBlank { "Tap to reopen the page" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = formatDate(scan.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Icon(
                    BambooIcons.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun HowItWorks() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SectionLabel("How it works")
            Step(number = "01", title = "Point at a page", body = "Camera or photos, including screenshots.")
            Step(number = "02", title = "Tap a word", body = "Words are segmented against the local dictionary.")
            Step(number = "03", title = "Read and keep", body = "See pinyin and senses, then write a note.")
        }
    }
}

@Composable
private fun Step(number: String, title: String, body: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.Top) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(38.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = number,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RecentWords(
    words: List<String>,
    isSuggestion: Boolean,
    onWord: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionLabel(if (isSuggestion) "Start with a word" else "Recent words")
            if (isSuggestion) {
                Text(
                    "Tap to explore",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(words, key = { it }) { word ->
                Surface(
                    onClick = { onWord(word) },
                    shape = MaterialTheme.shapes.large,
                    color = if (isSuggestion) MaterialTheme.colorScheme.surfaceContainerLow
                    else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.size(64.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = word,
                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FontFamily.Default),
                            color = if (isSuggestion) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PrivacyCard() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.tertiary,
                contentColor = MaterialTheme.colorScheme.onTertiary,
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(20.dp))
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Nothing leaves the device", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Recognition, lookup, and your notes all run offline. Bamboo has no internet permission.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
