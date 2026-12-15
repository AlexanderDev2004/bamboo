package com.bamboo.app.ui.word

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bamboo.app.speech.SpeechState
import com.bamboo.app.ui.components.BambooIcons
import com.bamboo.app.ui.components.SectionLabel
import com.bamboo.dictionary.DictionaryEntry

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordScreen(
    state: WordUiState,
    note: String,
    noteSaved: Boolean,
    inReview: Boolean,
    known: Boolean,
    onBack: () -> Unit,
    onSpeak: () -> Boolean,
    onNoteChange: (String) -> Unit,
    onCharacter: (String) -> Unit,
    onSearchWord: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onAddToReview: () -> Unit,
    onToggleKnown: () -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Entry") },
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
            state.error != null -> WordMessage(
                word = state.word,
                title = "The dictionary is unavailable",
                body = state.error,
                actionLabel = "Go back",
                onAction = onBack,
                padding = padding,
            )
            state.notFound -> NotFound(
                state = state,
                padding = padding,
                onSearchWord = onSearchWord,
                onCharacter = onCharacter,
            )
            else -> WordContent(
                state = state,
                note = note,
                noteSaved = noteSaved,
                inReview = inReview,
                known = known,
                padding = padding,
                onSpeak = onSpeak,
                onNoteChange = onNoteChange,
                onCharacter = onCharacter,
                onOpenSettings = onOpenSettings,
                onAddToReview = onAddToReview,
                onToggleKnown = onToggleKnown,
            )
        }
    }
}

@Composable
private fun WordContent(
    state: WordUiState,
    note: String,
    noteSaved: Boolean,
    inReview: Boolean,
    known: Boolean,
    padding: PaddingValues,
    onSpeak: () -> Boolean,
    onNoteChange: (String) -> Unit,
    onCharacter: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onAddToReview: () -> Unit,
    onToggleKnown: () -> Unit,
) {
    val primary = state.entries.firstOrNull() ?: return
    val speech = state.speech
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = primary.simplified,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = FontFamily.Default,
                        fontSize = 78.sp,
                        lineHeight = 84.sp,
                        letterSpacing = 0.sp,
                    ),
                )
                if (primary.traditional != primary.simplified) {
                    Text(
                        text = primary.traditional,
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FontFamily.Default),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = primary.pinyin,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        state.japaneseReading?.let { reading ->
                            Text(
                                text = "Japanese reading · $reading",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        FilledTonalIconButton(
                            onClick = { onSpeak() },
                            enabled = speech is SpeechState.Ready,
                            modifier = Modifier.size(56.dp),
                        ) {
                            Icon(BambooIcons.Speaker, contentDescription = "Listen")
                        }
                        Text(
                            text = if (speech is SpeechState.Ready) "Listen" else "No voice",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FilterChip(
                        selected = known,
                        onClick = onToggleKnown,
                        label = { Text(if (known) "Known" else "Mark known") },
                        leadingIcon = {
                            Icon(
                                imageVector = if (known) Icons.Outlined.Check else Icons.Outlined.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                    )
                    Text(
                        text = if (known) {
                            "Counts toward page coverage. Review stays separate."
                        } else {
                            "Counts toward page coverage."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (speech !is SpeechState.Ready) {
                    VoiceNotice(speech = speech, onOpenSettings = onOpenSettings)
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                        ClassifierRow(entry.classifiers)
                    }
                }
            }
        }

        item {
            ReviewPrompt(inReview = inReview, onAddToReview = onAddToReview)
        }

        if (state.characters.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel("Characters")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(state.characters, key = { it.character }) { character ->
                            CharacterCard(
                                lookup = character,
                                onClick = { onCharacter(character.character) },
                            )
                        }
                    }
                }
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SectionLabel("Your note")
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (noteSaved) {
                                Icon(
                                    Icons.Outlined.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Text(
                                text = if (noteSaved) "Saved" else "Saving…",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = onNoteChange,
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        placeholder = {
                            Text("A sentence, a mnemonic, or where you saw it…")
                        },
                        textStyle = MaterialTheme.typography.bodyLarge,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                        ),
                        shape = MaterialTheme.shapes.medium,
                        supportingText = {
                            Text("Stored on this device, under this word.")
                        },
                    )
                }
            }
        }

        item {
            Text(
                text = "Definition from CC-CEDICT · CC BY-SA 4.0",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ReviewPrompt(inReview: Boolean, onAddToReview: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Remember this word", style = MaterialTheme.typography.titleSmall)
                    Text(
                        if (inReview) {
                            "This card is waiting in your review deck."
                        } else {
                            "Active recall, spaced over time."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (inReview) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Outlined.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            "In review",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
            if (!inReview) {
                Button(
                    onClick = onAddToReview,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Add to review")
                }
            }
        }
    }
}

@Composable
private fun VoiceNotice(speech: SpeechState, onOpenSettings: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = when (speech) {
                    SpeechState.Initializing -> "Starting the Japanese voice…"
                    SpeechState.MissingJapaneseVoice -> "No offline Japanese voice is installed."
                    is SpeechState.Unavailable -> "The speech engine is unavailable."
                    is SpeechState.Ready -> ""
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            if (speech is SpeechState.MissingJapaneseVoice || speech is SpeechState.Unavailable) {
                TextButton(onClick = onOpenSettings) { Text("Settings") }
            }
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
private fun ClassifierRow(classifiers: List<String>) {
    Row(
        modifier = Modifier.padding(top = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Measure word",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        classifiers.forEach { classifier ->
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Text(
                    text = classifier,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
    }
}

@Composable
private fun CharacterCard(lookup: CharacterLookup, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.width(108.dp),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = lookup.character,
                style = MaterialTheme.typography.headlineLarge.copy(fontFamily = FontFamily.Default),
            )
            Text(
                text = lookup.entry?.pinyin ?: "—",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
            )
            Text(
                text = lookup.entry?.primarySense ?: "No entry",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun NotFound(
    state: WordUiState,
    padding: PaddingValues,
    onSearchWord: (String) -> Unit,
    onCharacter: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Text(
                text = state.word,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFamily = FontFamily.Default,
                    fontSize = 72.sp,
                    lineHeight = 78.sp,
                ),
            )
            Text(
                "This word is not in the local dictionary.",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { onSearchWord(state.word) }) {
                    Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Search")
                }
            }
        }
        if (state.characters.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel("Look up a character")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(state.characters, key = { it.character }) { character ->
                            CharacterCard(
                                lookup = character,
                                onClick = { onCharacter(character.character) },
                            )
                        }
                    }
                }
            }
        }
        item {
            Text(
                "Scanned text may include a name or a rare compound that CC-CEDICT does not list.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun WordMessage(
    word: String,
    title: String,
    body: String,
    actionLabel: String,
    onAction: () -> Unit,
    padding: PaddingValues,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(word, style = MaterialTheme.typography.displayMedium)
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton(onClick = onAction) { Text(actionLabel) }
    }
}
