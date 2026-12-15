package com.bamboo.app.ui.reader

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bamboo.app.data.BitmapLoader
import com.bamboo.app.data.ReaderPosition
import com.bamboo.app.data.ScanSummary
import com.bamboo.app.domain.PageCoverage
import com.bamboo.app.domain.WordToken
import com.bamboo.app.ui.components.BambooIcons
import com.bamboo.app.ui.components.ScanMeta
import com.bamboo.app.ui.components.SectionLabel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    state: ReaderUiState,
    onBack: () -> Unit,
    onWord: (String) -> Unit,
    onSearch: () -> Unit,
    onDelete: (() -> Unit) -> Unit,
    onToggleStudyMode: () -> Unit,
    onSaveScrollPosition: (Int, Int) -> Unit,
) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Reading") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (state.scan != null) {
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete this scan")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { padding ->
        when {
            state.loading -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
            state.scan == null -> MissingScan(onBack = onBack)
            else -> ReaderContent(
                scan = state.scan,
                lines = state.lines,
                annotations = state.annotations,
                coverage = state.coverage,
                knownWords = state.knownWords,
                studyMode = state.studyMode,
                showPinyin = state.showPinyin,
                scrollPosition = state.scrollPosition,
                padding = padding,
                onWord = onWord,
                onSearch = onSearch,
                onToggleStudyMode = onToggleStudyMode,
                onSaveScrollPosition = onSaveScrollPosition,
            )
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete this scan?") },
            text = { Text("The photo and its recognized text will be removed from this device.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDelete(onBack)
                    },
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun ReaderContent(
    scan: ScanSummary,
    lines: List<ReaderLineUi>,
    annotations: Map<String, WordAnnotation>,
    coverage: PageCoverage,
    knownWords: Set<String>,
    studyMode: Boolean,
    showPinyin: Boolean,
    scrollPosition: ReaderPosition?,
    padding: PaddingValues,
    onWord: (String) -> Unit,
    onSearch: () -> Unit,
    onToggleStudyMode: () -> Unit,
    onSaveScrollPosition: (Int, Int) -> Unit,
) {
    var showPhoto by rememberSaveable(scan.id) { mutableStateOf(false) }
    val bitmap by produceState<Bitmap?>(initialValue = null, scan.imagePath, showPhoto) {
        value = if (scan.imagePath == null) null else withContext(Dispatchers.IO) {
            BitmapLoader.decodeSampled(scan.imagePath, if (showPhoto) 1500 else 600)
        }
    }
    val listState = rememberLazyListState()
    var restoredScroll by rememberSaveable(scan.id) { mutableStateOf(false) }
    LaunchedEffect(scan.id, scrollPosition) {
        val position = scrollPosition ?: return@LaunchedEffect
        if (!restoredScroll) {
            restoredScroll = true
            listState.scrollToItem(
                position.index.coerceAtLeast(0),
                position.offset.coerceAtLeast(0),
            )
        }
    }
    LaunchedEffect(listState, scan.id) {
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .distinctUntilChanged()
            .collectLatest { (index, offset) ->
                delay(300)
                onSaveScrollPosition(index, offset)
            }
    }
    DisposableEffect(listState) {
        onDispose {
            onSaveScrollPosition(
                listState.firstVisibleItemIndex,
                listState.firstVisibleItemScrollOffset,
            )
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .padding(padding),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SectionLabel("Scanned page")
                Text(
                    text = scan.title,
                    style = MaterialTheme.typography.headlineLarge.copy(fontFamily = FontFamily.Default),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                ScanMeta(scan)
            }
        }

        item {
            PageCoverageCard(
                coverage = coverage,
                studyMode = studyMode,
                showPinyin = showPinyin,
                onToggleStudyMode = onToggleStudyMode,
            )
        }

        scan.imagePath?.let { path ->
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column {
                        val image = bitmap
                        if (image != null) {
                            Image(
                                bitmap = image.asImageBitmap(),
                                contentDescription = "Original scanned page",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (showPhoto) Modifier
                                        else Modifier.height(150.dp),
                                    ),
                                contentScale = if (showPhoto) ContentScale.FillWidth else ContentScale.Crop,
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(BambooIcons.Book, contentDescription = null)
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            TextButton(onClick = { showPhoto = !showPhoto }) {
                                Text(if (showPhoto) "Collapse photo" else "Show photo")
                            }
                        }
                    }
                }
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shadowElevation = 1.dp,
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Tap a word to read its entry",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 14.dp),
                    )
                    if (lines.isEmpty()) {
                        Column(
                            modifier = Modifier.padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(Icons.Outlined.Search, contentDescription = null)
                            Text(
                                "No text was found in this page.",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                "Try a sharper photo, more light, or a closer crop.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Button(onClick = onSearch) { Text("Search a word instead") }
                        }
                    } else {
                        lines.forEachIndexed { index, line ->
                            LineOfWords(
                                tokens = line.tokens,
                                annotations = annotations,
                                knownWords = knownWords,
                                studyMode = studyMode,
                                showPinyin = showPinyin,
                                onWord = onWord,
                                isLast = index == lines.lastIndex,
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Outlined.Info,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    "Recognized on this device with PP-OCRv5. Tap any word again from the page.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PageCoverageCard(
    coverage: PageCoverage,
    studyMode: Boolean,
    showPinyin: Boolean,
    onToggleStudyMode: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SectionLabel("Page coverage")
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${coverage.percent}%",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    FilterChip(
                        selected = studyMode,
                        onClick = onToggleStudyMode,
                        label = { Text("Study") },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.45f),
                            labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    )
                }
            }
            Text(
                text = if (coverage.total == 0) {
                    "No dictionary words were recognized on this page."
                } else {
                    "You know ${coverage.known} of ${coverage.total} unique dictionary words here."
                },
                style = MaterialTheme.typography.bodyMedium,
            )
            if (coverage.total > 0) {
                LinearProgressIndicator(
                    progress = { coverage.fraction },
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.12f),
                )
            }
            Text(
                text = when {
                    studyMode && showPinyin ->
                        "Underline: new · Muted: known\nPinyin above · English below"
                    studyMode ->
                        "Underline: new · Muted: known\nEnglish below"
                    showPinyin ->
                        "Pinyin above · Mark words known from an entry."
                    else ->
                        "Mark words known from an entry."
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LineOfWords(
    tokens: List<WordToken>,
    annotations: Map<String, WordAnnotation>,
    knownWords: Set<String>,
    studyMode: Boolean,
    showPinyin: Boolean,
    onWord: (String) -> Unit,
    isLast: Boolean,
) {
    val pinyinStyle = MaterialTheme.typography.labelSmall.copy(
        fontFamily = FontFamily.Default,
        fontSize = 10.sp,
        lineHeight = 13.sp,
        letterSpacing = 0.2.sp,
    )
    val glossWords = if (studyMode) {
        tokens
            .filter { token ->
                token.inDictionary && annotations[token.text]?.english?.isNotBlank() == true
            }
            .distinctBy { token -> token.text }
    } else {
        emptyList()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = if (isLast) 0.dp else if (studyMode) 14.dp else 10.dp),
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(0.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            tokens.forEach { token ->
                val annotation = annotations[token.text]
                val known = token.inDictionary && token.text in knownWords
                val unknown = token.inDictionary && !known
                val color = when {
                    studyMode && known -> MaterialTheme.colorScheme.onSurfaceVariant
                    studyMode && unknown -> MaterialTheme.colorScheme.primary
                    token.clickable -> MaterialTheme.colorScheme.onSurface
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                val wordModifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .then(
                        if (token.clickable) {
                            Modifier.clickable(
                                onClickLabel = "Look up ${token.text}",
                            ) { onWord(token.text) }
                        } else {
                            Modifier
                        },
                    )
                    .padding(vertical = 1.dp)

                Column(
                    modifier = wordModifier,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (showPinyin) {
                        if (annotation != null) {
                            Text(
                                text = annotation.pinyin,
                                style = pinyinStyle,
                                color = when {
                                    !studyMode -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                                    known -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                    else -> MaterialTheme.colorScheme.primary
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.widthIn(max = 88.dp),
                            )
                        } else {
                            Text(
                                text = "\u00A0",
                                style = pinyinStyle,
                                color = Color.Transparent,
                                maxLines = 1,
                            )
                        }
                    }
                    Text(
                        text = token.text,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = FontFamily.Default,
                            fontSize = 25.sp,
                            lineHeight = 36.sp,
                            textDecoration = if (studyMode && unknown) TextDecoration.Underline else null,
                        ),
                        color = color,
                    )
                }
            }
        }

        if (glossWords.isNotEmpty()) {
            Text(
                text = buildAnnotatedString {
                    glossWords.forEachIndexed { index, token ->
                        val known = token.text in knownWords
                        val english = annotations[token.text]?.english.orEmpty()
                        if (index > 0) append("  ·  ")
                        withStyle(
                            SpanStyle(
                                color = if (known) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                fontWeight = if (known) FontWeight.Normal else FontWeight.Medium,
                            ),
                        ) {
                            append(token.text)
                        }
                        append(" ")
                        withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) {
                            append(english)
                        }
                    }
                },
                style = MaterialTheme.typography.labelMedium.copy(lineHeight = 18.sp),
                modifier = Modifier.padding(top = 5.dp),
            )
        }
    }
}

@Composable
private fun MissingScan(onBack: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(BambooIcons.Book, contentDescription = null)
            Text("This scan is no longer available.", style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = onBack) { Text("Go back") }
        }
    }
}
