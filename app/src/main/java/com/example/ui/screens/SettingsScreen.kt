package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.AudioAccent
import com.example.data.ReadingSize
import com.example.data.ThemeMode
import com.example.ui.LexoraUiState
import com.example.ui.components.LexoraAsyncArt
import com.example.ui.components.LexoraCompanionFooter
import com.example.ui.theme.LexoraPurple
import com.example.ui.theme.LexoraPurpleBright
import com.example.ui.theme.LocalLexoraMeta

@Composable
fun SettingsScreen(
    state: LexoraUiState,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectReadingSize: (ReadingSize) -> Unit,
    onSelectAudioAccent: (AudioAccent) -> Unit,
    onClearHistory: () -> Unit,
    onClearSearchHistory: () -> Unit,
    onOpenDeveloperProfile: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var showConfirmHistory by remember { mutableStateOf(false) }
    val meta = LocalLexoraMeta.current
    val context = LocalContext.current
    val githubUrl = stringResource(R.string.dev_profile_github_url)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, meta.dividerColor),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .widthIn(max = 840.dp)
                    .align(Alignment.CenterHorizontally),
            ) {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Appearance Card (Light / Dark / System + Reading Size + Accent)
            item {
                SettingsSectionCard(
                    title = stringResource(R.string.settings_appearance),
                    icon = Icons.Rounded.Palette,
                    modifier = Modifier.widthIn(max = 840.dp),
                ) {
                    val options = listOf(
                        ThemeMode.SYSTEM to stringResource(R.string.settings_theme_system),
                        ThemeMode.LIGHT to stringResource(R.string.settings_theme_light),
                        ThemeMode.DARK to stringResource(R.string.settings_theme_dark),
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        options.forEachIndexed { index, (mode, label) ->
                            SegmentedButton(
                                selected = state.themeMode == mode,
                                onClick = { onSelectTheme(mode) },
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                                colors = SegmentedButtonDefaults.colors(
                                    activeContainerColor = meta.chipSurface,
                                    activeContentColor = meta.chipText,
                                    inactiveContainerColor = MaterialTheme.colorScheme.surface,
                                    inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag("theme_${mode.key}"),
                            ) {
                                Text(label, maxLines = 1)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TextFields,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.settings_reading_size),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    val sizeOptions = listOf(
                        ReadingSize.COMPACT to stringResource(R.string.settings_size_compact),
                        ReadingSize.NORMAL to stringResource(R.string.settings_size_normal),
                        ReadingSize.LARGE to stringResource(R.string.settings_size_large),
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        sizeOptions.forEachIndexed { index, (size, label) ->
                            SegmentedButton(
                                selected = state.readingSize == size,
                                onClick = { onSelectReadingSize(size) },
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = sizeOptions.size),
                                colors = SegmentedButtonDefaults.colors(
                                    activeContainerColor = meta.chipSurface,
                                    activeContentColor = meta.chipText,
                                    inactiveContainerColor = MaterialTheme.colorScheme.surface,
                                    inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag("size_${size.key}"),
                            ) {
                                Text(label, maxLines = 1)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Default Pronunciation Accent",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    val accentOptions = listOf(
                        AudioAccent.US to "US English",
                        AudioAccent.UK to "UK English",
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        accentOptions.forEachIndexed { index, (accent, label) ->
                            SegmentedButton(
                                selected = state.audioAccent == accent,
                                onClick = { onSelectAudioAccent(accent) },
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = accentOptions.size),
                                colors = SegmentedButtonDefaults.colors(
                                    activeContainerColor = meta.chipSurface,
                                    activeContentColor = meta.chipText,
                                    inactiveContainerColor = MaterialTheme.colorScheme.surface,
                                    inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag("accent_${accent.key}"),
                            ) {
                                Text(label, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Study Data Card
            item {
                SettingsSectionCard(
                    title = stringResource(R.string.settings_data),
                    icon = Icons.Rounded.DeleteOutline,
                    modifier = Modifier.widthIn(max = 840.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Viewing history",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            )
                            Text(
                                text = "${state.historyCount} entries recorded locally",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        OutlinedButton(
                            onClick = { showConfirmHistory = true },
                            enabled = state.historyCount > 0,
                            modifier = Modifier.testTag("clear_history_button"),
                        ) {
                            Text("Clear")
                        }
                    }
                    HorizontalDivider(
                        color = meta.dividerColor,
                        modifier = Modifier.padding(vertical = 10.dp),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Recent searches",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            )
                            Text(
                                text = "${state.recentSearches.size} search queries saved",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        OutlinedButton(
                            onClick = onClearSearchHistory,
                            enabled = state.recentSearches.isNotEmpty(),
                            modifier = Modifier.testTag("clear_search_queries_button"),
                        ) {
                            Text("Clear")
                        }
                    }
                }
            }

            // Offline Library Summary Card
            item {
                SettingsSectionCard(
                    title = "Offline Library",
                    icon = Icons.Rounded.Storage,
                    modifier = Modifier.widthIn(max = 840.dp),
                ) {
                    InfoRow("Dictionary Words", String.format("%,d", state.stats.dictionaryWordsCount))
                    InfoRow("Idioms", String.format("%,d", state.stats.idiomsCount))
                    InfoRow("Phrasal Verbs", String.format("%,d", state.stats.phrasalVerbsCount))
                    InfoRow("Proverbs", String.format("%,d", state.stats.proverbsCount))
                    InfoRow("Phrases", String.format("%,d", state.stats.phrasesCount))
                    HorizontalDivider(
                        color = meta.dividerColor,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                    InfoRow("Saved Bookmarks", String.format("%,d", state.bookmarks.size))
                    InfoRow("Offline Access", "Ready")
                }
            }

            // Developer Profile Preview Card (with real developer photo + verified repo link)
            item {
                SettingsSectionCard(
                    title = stringResource(R.string.settings_developer_profile),
                    icon = Icons.Rounded.Person,
                    modifier = Modifier.widthIn(max = 840.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(66.dp)
                                .border(
                                    width = 2.dp,
                                    brush = Brush.linearGradient(
                                        listOf(MaterialTheme.colorScheme.primary, LexoraPurpleBright)
                                    ),
                                    shape = CircleShape,
                                )
                                .padding(3.dp)
                                .clip(CircleShape),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.dev_profile_photo),
                                contentDescription = "${stringResource(R.string.dev_profile_name)} photograph",
                                contentScale = ContentScale.Crop,
                                alignment = Alignment.TopCenter,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape),
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.dev_profile_name),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Verified,
                                    contentDescription = "App creator",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Text(
                                text = stringResource(R.string.dev_profile_role_label),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(githubUrl)))
                                        }.onFailure {
                                            Toast.makeText(context, "Unable to open GitHub", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = meta.chipSurface,
                                    border = BorderStroke(1.dp, meta.chipBorder),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = Color(0xFF181717),
                                            modifier = Modifier.size(18.dp),
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(3.dp),
                                            ) {
                                                Image(
                                                    painter = painterResource(id = R.drawable.ic_brand_github),
                                                    contentDescription = "GitHub",
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            }
                                        }
                                        Text(
                                            text = "github.com/abirxdhack",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = meta.chipText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    FilledTonalButton(
                        onClick = onOpenDeveloperProfile,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_developer_profile_button"),
                    ) {
                        Text("Open Full Developer Profile")
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
            }

            // About Brand Card
            item {
                SettingsSectionCard(
                    title = stringResource(R.string.settings_about),
                    icon = Icons.Rounded.Info,
                    modifier = Modifier.widthIn(max = 840.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LexoraAsyncArt(
                            resId = R.drawable.img_lexora_purple_icon,
                            contentDescription = stringResource(R.string.app_name),
                            modifier = Modifier
                                .size(56.dp)
                                .shadow(
                                    elevation = 8.dp,
                                    shape = RoundedCornerShape(16.dp),
                                    ambientColor = LexoraPurple.copy(alpha = 0.35f),
                                )
                                .clip(RoundedCornerShape(16.dp)),
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = "${stringResource(R.string.app_name)} v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            )
                            Text(
                                text = "The Master English–Bangla Dictionary",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = stringResource(R.string.app_direction),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.app_tagline),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.developer_credit),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            item {
                LexoraCompanionFooter(modifier = Modifier.widthIn(max = 840.dp))
            }
        }
    }

    if (showConfirmHistory) {
        AlertDialog(
            onDismissRequest = { showConfirmHistory = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = stringResource(R.string.settings_clear_history),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.settings_clear_history_confirm),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmHistory = false
                        onClearHistory()
                    },
                    modifier = Modifier.testTag("confirm_clear_history"),
                ) {
                    Text(stringResource(R.string.confirm), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmHistory = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val meta = LocalLexoraMeta.current
    val isDark = meta.isDark
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (isDark) 6.dp else 10.dp,
                shape = RoundedCornerShape(22.dp),
                ambientColor = LexoraPurple.copy(alpha = if (isDark) 0.16f else 0.08f),
                spotColor = LexoraPurple.copy(alpha = if (isDark) 0.18f else 0.10f),
            ),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, meta.dividerColor),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
