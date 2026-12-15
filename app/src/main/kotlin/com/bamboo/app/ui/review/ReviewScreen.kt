package com.bamboo.app.ui.review

import android.widget.Toast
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bamboo.app.review.RecallRating
import com.bamboo.app.review.ReviewCard
import com.bamboo.app.speech.SpeechState
import com.bamboo.app.ui.components.BambooIcons
import com.bamboo.app.ui.components.BambooScaffold
import com.bamboo.app.ui.components.SectionLabel
import com.bamboo.app.ui.components.TopDestination
import com.bamboo.app.ui.components.formatDate

@Composable
fun ReviewScreen(
    state: ReviewUiState,
    onRefresh: () -> Unit,
    onReveal: () -> Unit,
    onRate: (RecallRating) -> Unit,
    onSpeak: () -> Boolean,
    onBrowse: () -> Unit,
    onExport: () -> Unit,
    onExportMessageShown: () -> Unit,
    onHskFilterChange: (ReviewHskFilter) -> Unit,
    onDestinationSelected: (TopDestination) -> Unit,
) {
    val context = LocalContext.current
    var showExportHelp by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { onRefresh() }
    LaunchedEffect(state.exportMessage) {
        val message = state.exportMessage ?: return@LaunchedEffect
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        onExportMessageShown()
    }

    BambooScaffold(
        selected = TopDestination.Review,
        onDestinationSelected = onDestinationSelected,
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = padding.calculateTopPadding() + 8.dp,
                bottom = padding.calculateBottomPadding() + 28.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            "Review",
                            style = MaterialTheme.typography.displayLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            "Active recall, spaced over time.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(
                        onClick = { showExportHelp = true },
                        enabled = state.totalCards > 0 && !state.exporting,
                    ) {
                        Text(if (state.exporting) "Exporting…" else "Export to Anki")
                    }
                }
            }

            if (state.totalCards > 0) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionLabel("Filter by HSK 3.0")
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ReviewHskFilter.entries, key = { it.name }) { filter ->
                                FilterChip(
                                    selected = state.hskFilter == filter,
                                    onClick = { onHskFilterChange(filter) },
                                    label = { Text(filter.label) },
                                )
                            }
                        }
                    }
                }
            }

            when {
                state.loading -> item { LoadingCard() }
                state.totalCards == 0 -> item { EmptyDeckCard(onBrowse = onBrowse) }
                state.hskFilter != ReviewHskFilter.All && state.filteredCards == 0 -> item {
                    FilterEmptyCard(
                        filter = state.hskFilter,
                        onShowAll = { onHskFilterChange(ReviewHskFilter.All) },
                    )
                }
                state.current == null -> item {
                    CaughtUpCard(
                        state = state,
                        onBrowse = onBrowse,
                    )
                }
                else -> {
                    item { ReviewProgress(state) }
                    item {
                        RecallCard(
                            state = state,
                            onReveal = onReveal,
                            onRate = onRate,
                            onSpeak = onSpeak,
                        )
                    }
                    item {
                        Text(
                            "Scheduled on this device. No account, no syncing.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    if (showExportHelp) {
        AnkiExportDialog(
            onDismiss = { showExportHelp = false },
            onConfirm = {
                showExportHelp = false
                onExport()
            },
        )
    }
}

@Composable
internal fun AnkiExportDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Export Anki package") },
        text = {
            Text(
                "The .apkg carries Bamboo's due dates, intervals, and ease. " +
                    "In Anki's import dialog, turn on Import scheduling before confirming. " +
                    "The file is saved on this device.",
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text("Choose file") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun LoadingCard() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(240.dp),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun ReviewProgress(state: ReviewUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionLabel("Today's review")
            Text(
                "Card ${state.reviewed + 1} of ${state.totalDue}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        LinearProgressIndicator(
            progress = {
                if (state.totalDue == 0) 0f
                else (state.reviewed + 1).toFloat() / state.totalDue
            },
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        )
    }
}

@Composable
private fun RecallCard(
    state: ReviewUiState,
    onReveal: () -> Unit,
    onRate: (RecallRating) -> Unit,
    onSpeak: () -> Boolean,
) {
    val card = state.current ?: return
    val wordSize = when (card.word.length) {
        0, 1 -> 88.sp
        2 -> 76.sp
        3 -> 64.sp
        else -> 52.sp
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SectionLabel("What does this mean?")
            Text(
                text = card.word,
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFamily = FontFamily.Default,
                    fontSize = wordSize,
                    lineHeight = wordSize * 1.08f,
                    fontWeight = FontWeight.Medium,
                ),
                textAlign = TextAlign.Center,
            )

            if (!state.revealed) {
                Text(
                    "Recall it before you reveal the answer.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(2.dp))
                Button(
                    onClick = onReveal,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                ) {
                    Text("Show answer")
                }
            } else {
                AnswerContent(
                    card = card,
                    note = state.note,
                    speech = state.speech,
                    onSpeak = onSpeak,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    "How well did you remember?",
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.titleSmall,
                )
                RatingButtons(
                    enabled = !state.saving,
                    onRate = onRate,
                )
                if (state.saving) {
                    Text(
                        "Scheduling…",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun AnswerContent(
    card: ReviewCard,
    note: String,
    speech: SpeechState,
    onSpeak: () -> Boolean,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (card.traditional.isNotBlank() && card.traditional != card.word) {
            Text(
                "Traditional · ${card.traditional}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            card.pinyin,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
        )
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            card.senses.forEachIndexed { index, sense ->
                ReviewSenseRow(number = index + 1, sense = sense)
            }
        }
        if (note.isNotBlank()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    SectionLabel("Your note")
                    Text(note, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilledTonalIconButton(
                onClick = { onSpeak() },
                enabled = speech is SpeechState.Ready,
                modifier = Modifier.size(44.dp),
            ) {
                Icon(
                    BambooIcons.Speaker,
                    contentDescription = "Listen",
                    modifier = Modifier.size(20.dp),
                )
            }
            Text(
                if (speech is SpeechState.Ready) "Hear it" else "No offline voice",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ReviewSenseRow(number: Int, sense: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
        Surface(
            shape = MaterialTheme.shapes.extraSmall,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(22.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    number.toString(),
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
private fun RatingButtons(enabled: Boolean, onRate: (RecallRating) -> Unit) {
    val schemes = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RatingButton(
                label = "Again",
                colors = ButtonDefaults.buttonColors(
                    containerColor = schemes.errorContainer,
                    contentColor = schemes.onErrorContainer,
                ),
                enabled = enabled,
                modifier = Modifier.weight(1f),
                onClick = { onRate(RecallRating.Again) },
            )
            RatingButton(
                label = "Hard",
                colors = ButtonDefaults.buttonColors(
                    containerColor = schemes.tertiaryContainer,
                    contentColor = schemes.onTertiaryContainer,
                ),
                enabled = enabled,
                modifier = Modifier.weight(1f),
                onClick = { onRate(RecallRating.Hard) },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RatingButton(
                label = "Good",
                colors = ButtonDefaults.buttonColors(
                    containerColor = schemes.primary,
                    contentColor = schemes.onPrimary,
                ),
                enabled = enabled,
                modifier = Modifier.weight(1f),
                onClick = { onRate(RecallRating.Good) },
            )
            RatingButton(
                label = "Easy",
                colors = ButtonDefaults.buttonColors(
                    containerColor = schemes.secondaryContainer,
                    contentColor = schemes.onSecondaryContainer,
                ),
                enabled = enabled,
                modifier = Modifier.weight(1f),
                onClick = { onRate(RecallRating.Easy) },
            )
        }
    }
}

@Composable
private fun RatingButton(
    label: String,
    colors: ButtonColors,
    enabled: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(50.dp),
        shape = MaterialTheme.shapes.medium,
        colors = colors,
        contentPadding = PaddingValues(horizontal = 6.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun EmptyDeckCard(onBrowse: () -> Unit) {
    ReviewMessageCard(
        title = "Your review deck is empty",
        body = "Open any word and tap Add to review. It will come back when it's due.",
        actionLabel = "Browse words",
        onAction = onBrowse,
    )
}

@Composable
private fun FilterEmptyCard(filter: ReviewHskFilter, onShowAll: () -> Unit) {
    val title = if (filter == ReviewHskFilter.Unlisted) {
        "No unlisted cards"
    } else {
        "No ${filter.label} cards"
    }
    ReviewMessageCard(
        title = title,
        body = "No cards in your review deck match this HSK filter.",
        actionLabel = "Show all",
        onAction = onShowAll,
    )
}

@Composable
private fun CaughtUpCard(state: ReviewUiState, onBrowse: () -> Unit) {
    val title = if (state.complete) "Session complete" else "All caught up"
    val body = if (state.complete) {
        "You reviewed ${cardsLabel(state.reviewed)}."
    } else {
        "Nothing is due right now. The next card will return when it's time."
    }
    val footer = if (state.hskFilter == ReviewHskFilter.All) {
        "${cardsLabel(state.totalCards)} in your deck"
    } else {
        "${cardsLabel(state.filteredCards)} in ${state.hskFilter.label}"
    }
    ReviewMessageCard(
        title = title,
        body = body,
        actionLabel = "Browse words",
        onAction = onBrowse,
        detail = state.nextDueAt?.let { next -> "Next review ${formatDate(next)}" },
        footer = footer,
    )
}

@Composable
private fun ReviewMessageCard(
    title: String,
    body: String,
    actionLabel: String,
    onAction: () -> Unit,
    detail: String? = null,
    footer: String? = null,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(64.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        BambooIcons.Review,
                        contentDescription = null,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
            Text(
                title,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            Text(
                body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (detail != null) {
                Text(
                    detail,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (footer != null) {
                Text(
                    footer,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(2.dp))
            Button(onClick = onAction) { Text(actionLabel) }
        }
    }
}

private fun cardsLabel(count: Int): String = "$count ${if (count == 1) "card" else "cards"}"
