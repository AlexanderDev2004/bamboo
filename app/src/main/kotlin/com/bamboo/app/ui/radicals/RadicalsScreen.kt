package com.bamboo.app.ui.radicals

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bamboo.app.radicals.KangxiRadical
import com.bamboo.app.radicals.KangxiRadicals
import com.bamboo.app.ui.components.BambooScaffold
import com.bamboo.app.ui.components.SectionLabel
import com.bamboo.app.ui.components.TopDestination

private val NumberWidth = 22.dp
private val CharacterWidth = 56.dp
private val PinyinWidth = 76.dp
private val ColumnGap = 8.dp
private val HorizontalPadding = 14.dp

@Composable
fun RadicalsScreen(
    state: RadicalsUiState,
    onQueryChange: (String) -> Unit,
    onCharacter: (String) -> Unit,
    onDestinationSelected: (TopDestination) -> Unit,
) {
    BambooScaffold(
        selected = TopDestination.Radicals,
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
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 18.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "Radicals",
                            style = MaterialTheme.typography.displayLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "The ${KangxiRadicals.all.size} Kangxi building blocks, " +
                                "with pinyin and English.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(16.dp))
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ) {
                        Box(
                            modifier = Modifier.size(64.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "部首",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = FontFamily.Default,
                                ),
                            )
                        }
                    }
                }
            }
            item {
                RadicalSearchField(
                    query = state.query,
                    onQueryChange = onQueryChange,
                    modifier = Modifier.padding(bottom = 16.dp),
                )
            }
            item {
                SectionLabel(
                    text = when {
                        state.query.isBlank() -> "${KangxiRadicals.all.size} radicals"
                        state.results.size == 1 -> "1 match"
                        else -> "${state.results.size} matches"
                    },
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            if (state.results.isEmpty()) {
                item {
                    EmptyRadicals(
                        query = state.query,
                        onClear = { onQueryChange("") },
                    )
                }
            } else {
                item { RadicalTableHeader() }
                itemsIndexed(
                    items = state.results,
                    key = { _, radical -> radical.number },
                ) { index, radical ->
                    RadicalRow(radical, onClick = { onCharacter(radical.character) })
                    if (index < state.results.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = HorizontalPadding),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                        )
                    }
                }
            }
            item {
                Text(
                    text = "Simplified radical forms. Tap a radical to open its character. " +
                        "Pinyin from Unicode Unihan; meanings follow Unicode Kangxi radical names. " +
                        "Stored on this device.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 18.dp),
                )
            }
        }
    }
}

@Composable
private fun RadicalSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = { Text("Search 水, shui, or water") },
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
        keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
    )
}

@Composable
private fun RadicalTableHeader() {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = HorizontalPadding, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.width(NumberWidth))
            Spacer(Modifier.width(ColumnGap))
            SectionLabel("Radical", modifier = Modifier.width(CharacterWidth))
            Spacer(Modifier.width(ColumnGap))
            SectionLabel("Pinyin", modifier = Modifier.width(PinyinWidth))
            Spacer(Modifier.width(ColumnGap))
            SectionLabel("English", modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun RadicalRow(radical: KangxiRadical, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "Open ${radical.character}", onClick = onClick)
            .heightIn(min = 58.dp)
            .padding(horizontal = HorizontalPadding, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = radical.number.toString(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.outline,
            textAlign = TextAlign.End,
            modifier = Modifier.width(NumberWidth),
        )
        Spacer(Modifier.width(ColumnGap))
        Text(
            text = radical.character,
            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = FontFamily.Default),
            modifier = Modifier.width(CharacterWidth),
        )
        Spacer(Modifier.width(ColumnGap))
        Text(
            text = radical.pinyin,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.width(PinyinWidth),
        )
        Spacer(Modifier.width(ColumnGap))
        Text(
            text = radical.english,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun EmptyRadicals(
    query: String,
    onClear: () -> Unit,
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
                text = "No radical matches “${query.trim()}”",
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Try a character like 水, pinyin like shui, or a meaning like water.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            TextButton(onClick = onClear) { Text("Clear search") }
        }
    }
}
