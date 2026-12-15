package com.bamboo.app.ui.settings

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.bamboo.app.BuildConfig
import com.bamboo.app.DictionaryState
import com.bamboo.app.data.ThemeMode
import com.bamboo.app.lens.FloatingLensService
import com.bamboo.app.speech.SpeechState
import com.bamboo.app.ui.components.BambooIcons
import com.bamboo.app.ui.components.BambooScaffold
import com.bamboo.app.ui.components.SectionLabel
import com.bamboo.app.ui.components.TopDestination
import com.bamboo.app.ui.components.formatCount
import java.util.Locale

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onThemeChange: (ThemeMode) -> Unit,
    onSpeechRatePreview: (Float) -> Unit,
    onSpeechRateCommit: (Float) -> Unit,
    onShowPinyinChange: (Boolean) -> Unit,
    onTestVoice: () -> Unit,
    onRetryDictionary: () -> Unit,
    onClearLocalData: () -> Unit,
    onDestinationSelected: (TopDestination) -> Unit,
) {
    val context = LocalContext.current
    var showClearDialog by remember { mutableStateOf(false) }
    var rate by remember(state.settings.ttsRate) { mutableFloatStateOf(state.settings.ttsRate) }
    var floatingLensEnabled by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        floatingLensEnabled = FloatingLensService.isEnabled(context)
    }

    BambooScaffold(
        selected = TopDestination.Settings,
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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Settings",
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        "Small choices. Everything stays offline.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item {
                SettingsCard {
                    SectionLabel("Appearance")
                    Spacer(Modifier.size(10.dp))
                    ThemeSegments(selected = state.settings.theme, onSelect = onThemeChange)
                    Spacer(Modifier.size(14.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.size(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text("Reader pinyin", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Show readings above Chinese words. Study mode still shows English glosses.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Switch(
                            checked = state.settings.showPinyin,
                            onCheckedChange = onShowPinyinChange,
                        )
                    }
                }
            }

            item {
                SettingsCard {
                    SettingHeading(
                        icon = BambooIcons.Waveform,
                        title = "Japanese voice",
                        subtitle = speechSubtitle(state.speech),
                    )
                    Spacer(Modifier.size(12.dp))
                    when (val speech = state.speech) {
                        is SpeechState.Ready -> {
                            StatusLine(
                                text = "${speech.voiceName} · ${speech.locale} · offline",
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(Modifier.size(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = onTestVoice) { Text("Hear a sample") }
                                TextButton(onClick = { openTtsSettings(context) }) {
                                    Text("Voice settings")
                                }
                            }
                        }
                        SpeechState.MissingJapaneseVoice -> {
                            Text(
                                "Install a Japanese voice for offline speech in Android settings.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.size(8.dp))
                            Button(onClick = { openTtsSettings(context) }) {
                                Text("Open voice settings")
                            }
                        }
                        SpeechState.Initializing -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Text("Starting the speech engine…", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        is SpeechState.Unavailable -> {
                            Text(
                                speech.reason ?: "The speech engine is unavailable.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.size(8.dp))
                            OutlinedButton(onClick = { openTtsSettings(context) }) {
                                Text("Voice settings")
                            }
                        }
                    }
                    Spacer(Modifier.size(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Speed", style = MaterialTheme.typography.labelMedium)
                        Text(
                            String.format(Locale.getDefault(), "%.2f×", rate),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Slider(
                        value = rate,
                        onValueChange = {
                            rate = it
                            onSpeechRatePreview(it)
                        },
                        onValueChangeFinished = { onSpeechRateCommit(rate) },
                        valueRange = 0.6f..1.4f,
                    )
                }
            }

            item {
                SettingsCard {
                    SettingHeading(
                        icon = BambooIcons.Lens,
                        title = "Screen lens",
                        subtitle = "Scan other apps with a floating button or Assist",
                    )
                    Spacer(Modifier.size(12.dp))
                    Text("Floating lens", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.size(4.dp))
                    Text(
                        "A read button over other apps. Tap it to capture and scan the screen without opening Bamboo first.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.size(10.dp))
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
                        Text(
                            "Requires Android 11 or newer.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            StatusLine(
                                text = if (floatingLensEnabled) "On" else "Off",
                                color = if (floatingLensEnabled) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                            OutlinedButton(onClick = { openAccessibilitySettings(context) }) {
                                Text(if (floatingLensEnabled) "Manage access" else "Enable floating lens")
                            }
                        }
                        Spacer(Modifier.size(4.dp))
                        Text(
                            "Accessibility access is required for the button and screenshot. Bamboo captures the screen only when you tap it.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.size(4.dp))
                        Text(
                            "If the toggle is unavailable, allow restricted settings for Bamboo in App info.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.size(14.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.size(12.dp))
                    Text("Assist API", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.size(4.dp))
                    Text(
                        "Set Bamboo as your digital assistant. Then invoke it on a screen to scan the visible text or a screenshot.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.size(12.dp))
                    OutlinedButton(onClick = { openAssistantSettings(context) }) {
                        Text("Choose an assistant")
                    }
                }
            }

            item {
                SettingsCard {
                    SettingHeading(
                        icon = BambooIcons.Database,
                        title = "Dictionary",
                        subtitle = "CC-CEDICT · bundled SQLite · FTS4",
                    )
                    Spacer(Modifier.size(10.dp))
                    when (val dictionary = state.dictionary) {
                        is DictionaryState.Ready -> {
                            StatusLine(
                                "${formatCount(dictionary.stats.entries)} entries · ${formatCount(dictionary.stats.headwords)} headwords",
                                MaterialTheme.colorScheme.primary,
                            )
                            Spacer(Modifier.size(6.dp))
                            Text(
                                "Built once on this device. Definitions licensed CC BY-SA 4.0.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        is DictionaryState.Preparing -> {
                            LinearProgressIndicator(
                                progress = { dictionary.progress.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.size(6.dp))
                            Text(
                                "${dictionary.message}… ${(dictionary.progress * 100).toInt()}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        is DictionaryState.Error -> {
                            Text(
                                dictionary.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.size(8.dp))
                            OutlinedButton(onClick = onRetryDictionary) { Text("Rebuild dictionary") }
                        }
                    }
                }
            }

            item {
                SettingsCard {
                    SettingHeading(
                        icon = Icons.Outlined.Lock,
                        title = "Privacy",
                        subtitle = "Nothing leaves the device",
                    )
                    Spacer(Modifier.size(10.dp))
                    PrivacyLine("No internet permission. The app cannot open a connection.")
                    PrivacyLine("PP-OCRv5 and SQLite run inside this process.")
                    PrivacyLine("The floating lens captures only after you tap it.")
                    PrivacyLine("Notes and scans live in app-private storage.")
                }
            }

            item {
                SettingsCard {
                    SettingHeading(
                        icon = Icons.Outlined.Delete,
                        title = "Local data",
                        subtitle = "Notes, recent words, known words, scans, Reader positions, and review cards",
                    )
                    Spacer(Modifier.size(10.dp))
                    Text(
                        "The dictionary can be rebuilt at any time. Your notes, known words, and review schedule cannot be recovered after clearing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.size(10.dp))
                    OutlinedButton(onClick = { showClearDialog = true }) {
                        Text("Clear local study data")
                    }
                }
            }

            item {
                SettingsCard {
                    SettingHeading(
                        icon = BambooIcons.Bolt,
                        title = "About Bamboo",
                        subtitle = "Version ${BuildConfig.VERSION_NAME}",
                    )
                    Spacer(Modifier.size(10.dp))
                    Text(
                        "PP-OCRv5 mobile on ONNX Runtime · Kuromoji IPADIC · AndroidX SQLite · Jetpack Compose",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.size(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.size(10.dp))
                    Text(
                        "Dictionary data © CC-CEDICT contributors, licensed CC BY-SA 4.0. Code built for local, private reading.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear local data?") },
            text = {
                Text(
                    "This removes every note, recent word, known-word mark, saved scan, Reader position, and review card. The dictionary and settings are kept.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearLocalData()
                    },
                ) { Text("Clear") }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun ThemeSegments(selected: ThemeMode, onSelect: (ThemeMode) -> Unit) {
    val options = listOf(ThemeMode.System to "System", ThemeMode.Light to "Light", ThemeMode.Dark to "Dark")
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, (mode, label) ->
            SegmentedButton(
                selected = selected == mode,
                onClick = { onSelect(mode) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
            ) {
                Text(label)
            }
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            content()
        }
    }
}

@Composable
private fun SettingHeading(icon: ImageVector, title: String, subtitle: String) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(40.dp),
        ) {
            androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StatusLine(text: String, color: androidx.compose.ui.graphics.Color) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = color,
    )
}

@Composable
private fun PrivacyLine(text: String) {
    Row(
        modifier = Modifier.padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 7.dp)
                .size(6.dp),
        ) {}
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun speechSubtitle(speech: SpeechState): String = when (speech) {
    is SpeechState.Ready -> "Installed offline voice · ${speech.locale}"
    SpeechState.MissingJapaneseVoice -> "Japanese voice not installed"
    is SpeechState.Unavailable -> "Speech engine unavailable"
    SpeechState.Initializing -> "Starting the speech engine"
}

private fun openTtsSettings(context: Context) {
    val intent = Intent("com.android.settings.TTS_SETTINGS")
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }.onFailure {
        val fallback = Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(fallback) }
    }
}

private fun openAssistantSettings(context: Context) {
    val intent = Intent(Settings.ACTION_VOICE_INPUT_SETTINGS)
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }.onFailure {
        val fallback = Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(fallback) }
    }
}

private fun openAccessibilitySettings(context: Context) {
    val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }.onFailure {
        val fallback = Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(fallback) }
    }
}
