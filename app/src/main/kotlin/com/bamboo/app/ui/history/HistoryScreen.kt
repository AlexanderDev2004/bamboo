package com.bamboo.app.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bamboo.app.data.ScanStore
import com.bamboo.app.data.ScanSummary
import com.bamboo.app.ui.components.BambooIcons
import com.bamboo.app.ui.components.ScanThumbnail
import com.bamboo.app.ui.components.SectionLabel
import com.bamboo.app.ui.components.formatTime
import com.bamboo.app.ui.components.scanSourceLabel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private data class HistorySection(
    val label: String,
    val scans: List<ScanSummary>,
)

private val historyDateFormatter = DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.getDefault())

private fun groupHistory(scans: List<ScanSummary>): List<HistorySection> =
    scans.groupBy { scan ->
        Instant.ofEpochMilli(scan.createdAt)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
    }
        .toSortedMap(compareByDescending { it })
        .map { (date, entries) ->
            HistorySection(
                label = date.format(historyDateFormatter),
                scans = entries.sortedByDescending { it.createdAt },
            )
        }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    state: HistoryUiState,
    onBack: () -> Unit,
    onOpenScan: (String) -> Unit,
    onDeleteScan: (String) -> Unit,
    onScan: () -> Unit,
    onFilterChange: (HistoryFilter) -> Unit,
    onQueryChange: (String) -> Unit,
) {
    var pendingDelete by remember { mutableStateOf<ScanSummary?>(null) }
    val visibleScans = state.visibleScans
    val sections = remember(visibleScans) { groupHistory(visibleScans) }
    val totalLines = remember(visibleScans) { visibleScans.sumOf { it.lines.size } }
    val pageCount = "${visibleScans.size} ${if (visibleScans.size == 1) "page" else "pages"}"
    val lineCount = "$totalLines ${if (totalLines == 1) "line" else "lines"}"
    val filteredCount = if (state.scans.size > 1) {
        "${visibleScans.size} of ${state.scans.size} pages"
    } else {
        pageCount
    }
    val summary = when {
        state.query.isNotBlank() -> buildString {
            if (state.selectedFilter != HistoryFilter.All) {
                append(state.selectedFilter.label).append(" · ")
            }
            append(visibleScans.size)
            append(if (visibleScans.size == 1) " match" else " matches")
            append(" · ").append(lineCount)
        }
        state.selectedFilter == HistoryFilter.All -> "$pageCount · $lineCount · newest first"
        else -> "${state.selectedFilter.label} · $filteredCount · $lineCount"
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("History") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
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
            state.scans.isEmpty() -> EmptyHistory(
                padding = padding,
                onScan = onScan,
            )
            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Your pages",
                            style = MaterialTheme.typography.headlineLarge,
                        )
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                item {
                    HistorySearchField(
                        query = state.query,
                        onQueryChange = onQueryChange,
                    )
                }
                item {
                    HistoryFilters(
                        selected = state.selectedFilter,
                        onSelect = onFilterChange,
                    )
                }
                if (sections.isEmpty()) {
                    item {
                        if (state.query.isNotBlank()) {
                            SearchEmpty(
                                query = state.query,
                                filter = state.selectedFilter,
                                onClearSearch = { onQueryChange("") },
                                onShowAll = {
                                    onFilterChange(HistoryFilter.All)
                                    onQueryChange("")
                                },
                            )
                        } else {
                            FilteredEmpty(
                                filter = state.selectedFilter,
                                onShowAll = { onFilterChange(HistoryFilter.All) },
                            )
                        }
                    }
                }
                sections.forEach { section ->
                    item(key = "date-${section.label}") {
                        SectionLabel(
                            text = section.label,
                            modifier = Modifier.padding(top = 12.dp, bottom = 2.dp),
                        )
                    }
                    items(section.scans, key = { it.id }) { scan ->
                        HistoryCard(
                            scan = scan,
                            onOpen = { onOpenScan(scan.id) },
                            onDeleteRequest = { pendingDelete = scan },
                        )
                    }
                }
                item {
                    Text(
                        text = "Bamboo keeps the ${ScanStore.MAX_SCANS} most recent pages. Deleting a page removes its photo and text from this device.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
            }
        }
    }

    pendingDelete?.let { scan ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete this page?") },
            text = { Text("The photo and recognized text will be removed from this device.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDelete = null
                        onDeleteScan(scan.id)
                    },
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun HistorySearchField(
    query: String,
    onQueryChange: (String) -> Unit,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text("Search pages") },
        leadingIcon = {
            Icon(Icons.Outlined.Search, contentDescription = null)
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = {
                        onQueryChange("")
                        keyboard?.show()
                    },
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                }
            }
        },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge,
        shape = MaterialTheme.shapes.large,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
        ),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(
            onSearch = { keyboard?.hide() },
        ),
    )
}

@Composable
private fun SearchEmpty(
    query: String,
    filter: HistoryFilter,
    onClearSearch: () -> Unit,
    onShowAll: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "No pages match “${query.trim()}”",
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Try a shorter phrase, or clear the search to see every page.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onClearSearch) { Text("Clear search") }
                if (filter != HistoryFilter.All) {
                    TextButton(onClick = onShowAll) { Text("Show all pages") }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HistoryFilters(
    selected: HistoryFilter,
    onSelect: (HistoryFilter) -> Unit,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        HistoryFilter.entries.forEach { filter ->
            FilterChip(
                selected = selected == filter,
                onClick = { onSelect(filter) },
                label = { Text(filter.label) },
                leadingIcon = if (selected == filter) {
                    {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                } else {
                    null
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
        }
    }
}

@Composable
private fun FilteredEmpty(
    filter: HistoryFilter,
    onShowAll: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = when (filter) {
                    HistoryFilter.All -> "No pages"
                    HistoryFilter.Camera -> "No camera pages"
                    HistoryFilter.Photos -> "No photo pages"
                    HistoryFilter.Lens -> "No lens pages"
                },
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = "Other pages are still saved. Try another filter or show every page.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = onShowAll) { Text("Show all pages") }
        }
    }
}

@Composable
private fun HistoryCard(
    scan: ScanSummary,
    onOpen: () -> Unit,
    onDeleteRequest: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Surface(
        onClick = onOpen,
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
                modifier = Modifier.size(82.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = scan.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Default),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = scan.preview.ifBlank { "Tap to open this page" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${scanSourceLabel(scan.source)} · ${scan.lines.size} " +
                        "${if (scan.lines.size == 1) "line" else "lines"} · ${formatTime(scan.createdAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Outlined.MoreVert, contentDescription = "Page actions")
                }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("Delete page") },
                        leadingIcon = {
                            Icon(Icons.Outlined.Delete, contentDescription = null)
                        },
                        onClick = {
                            menuOpen = false
                            onDeleteRequest()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyHistory(
    padding: PaddingValues,
    onScan: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(88.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = BambooIcons.Book,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(38.dp),
                )
            }
        }
        Spacer(Modifier.size(20.dp))
        Text("No pages yet", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.size(6.dp))
        Text(
            "Scan a page and it will appear here. Every page stays on this device.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        Spacer(Modifier.size(22.dp))
        Button(onClick = onScan) {
            Icon(BambooIcons.Camera, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Scan a page")
        }
    }
}
