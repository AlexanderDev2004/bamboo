package com.bamboo.app.ui.character

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bamboo.app.ui.components.EntryCard
import com.bamboo.app.ui.components.SectionLabel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CharacterScreen(
    state: CharacterUiState,
    onBack: () -> Unit,
    onWord: (String) -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Character") },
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
            state.error != null -> CharacterMessage(
                character = state.character,
                title = "The dictionary is unavailable",
                body = state.error,
                onBack = onBack,
                padding = padding,
            )
            state.notFound -> CharacterMessage(
                character = state.character,
                title = "No entry for this character",
                body = "CC-CEDICT has no reading or meaning for it, and there is no structure data on this device.",
                onBack = onBack,
                padding = padding,
            )
            else -> CharacterContent(
                state = state,
                padding = padding,
                onWord = onWord,
            )
        }
    }
}

@Composable
private fun CharacterContent(
    state: CharacterUiState,
    padding: PaddingValues,
    onWord: (String) -> Unit,
) {
    val pinyin = state.entries
        .map { it.pinyin }
        .distinct()
        .joinToString(" · ")
        .ifBlank { "No dictionary reading" }
    val traditional = state.entries.firstOrNull()?.traditional
        ?.takeIf { it != state.character }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = state.character,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = FontFamily.Default,
                        fontSize = 96.sp,
                        lineHeight = 100.sp,
                    ),
                )
                traditional?.let { value ->
                    Text(
                        text = value,
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FontFamily.Default),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = pinyin,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (state.entries.isNotEmpty()) {
                    TextButton(onClick = { onWord(state.character) }) {
                        Text("Open word entry")
                    }
                }
            }
        }

        item {
            StructureCard(state)
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("Meanings")
                if (state.entries.isEmpty()) {
                    Text(
                        "CC-CEDICT has no entry for this character. It may be a variant or appear only inside compounds.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            state.entries.forEach { entry ->
                                if (state.entries.size > 1) {
                                    Text(
                                        text = entry.pinyin,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                entry.senses.forEachIndexed { index, sense ->
                                    SenseRow(number = index + 1, sense = sense)
                                }
                                if (entry.classifiers.isNotEmpty()) {
                                    Text(
                                        text = "Measure word · ${entry.classifiers.joinToString(" · ")}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("Words with ${state.character}")
                if (state.words.isEmpty()) {
                    Text(
                        "No compounds with this character were found in the local dictionary.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.words.forEach { entry ->
                            EntryCard(
                                entry = entry,
                                onClick = { onWord(entry.simplified) },
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                "Readings and senses from CC-CEDICT · strokes and radicals from Unicode Unihan · " +
                    "HSK 3.0 character levels from hsk3-vocabulary by Yujay, CC BY 4.0 · stored on this device",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StructureCard(state: CharacterUiState) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionLabel("Structure")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Metric(
                    label = "Strokes",
                    value = state.metadata?.strokes?.toString() ?: "—",
                    modifier = Modifier.weight(1f),
                )
                Metric(
                    label = "Radical",
                    value = state.radical?.character ?: "—",
                    modifier = Modifier.weight(1f),
                )
            }
            val radical = state.radical
            if (radical != null) {
                Text(
                    text = "Radical ${radical.number} · ${radical.character} · ${radical.pinyin} · ${radical.english}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    "Radical and stroke data are unavailable for this character.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = "HSK 3.0 level",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Character recognition",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val hskLevel = state.metadata?.hskLevel
                Text(
                    text = hskLevelLabel(hskLevel),
                    style = MaterialTheme.typography.titleLarge,
                    color = if (hskLevel != null) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}

private fun hskLevelLabel(level: Int?): String = when (level) {
    null -> "Not listed"
    7 -> "7–9"
    else -> level.toString()
}

@Composable
private fun Metric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FontFamily.Default),
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun SenseRow(number: Int, sense: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
        Surface(
            shape = MaterialTheme.shapes.extraSmall,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(24.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = number.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
        Text(
            text = sense,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(top = 1.dp),
        )
    }
}

@Composable
private fun CharacterMessage(
    character: String,
    title: String,
    body: String,
    onBack: () -> Unit,
    padding: PaddingValues,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = character,
            style = MaterialTheme.typography.displayLarge.copy(fontFamily = FontFamily.Default),
        )
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(onClick = onBack) { Text("Go back") }
    }
}
