package com.abirxdhack.lexora.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abirxdhack.lexora.R
import com.abirxdhack.lexora.data.EntryTypeFilter
import com.abirxdhack.lexora.data.PrepositionSubFilter
import com.abirxdhack.lexora.data.SearchDirection
import com.abirxdhack.lexora.ui.LexoraUiState
import com.abirxdhack.lexora.ui.components.EmptyStatePanel
import com.abirxdhack.lexora.ui.components.EntrySummaryCard
import com.abirxdhack.lexora.ui.theme.InterFontFamily
import com.abirxdhack.lexora.ui.theme.LexoraPurple
import com.abirxdhack.lexora.ui.theme.LexoraPurpleBright
import com.abirxdhack.lexora.ui.theme.LexoraPurpleDeep
import com.abirxdhack.lexora.ui.theme.LocalLexoraMeta
import com.abirxdhack.lexora.ui.theme.banglaTextStyle
import java.util.Locale

import com.abirxdhack.lexora.data.EntryRef
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.CircularProgressIndicator

@Composable
fun SearchScreen(
    state: LexoraUiState,
    onQueryChange: (String) -> Unit,
    onSelectSearchDirection: (SearchDirection) -> Unit,
    onTypeFilterSelect: (EntryTypeFilter) -> Unit,
    onPrepositionSubFilterSelect: (PrepositionSubFilter) -> Unit = {},
    onLetterSelect: (String) -> Unit,
    onLoadMore: () -> Unit,
    onEntryClick: (EntryRef, String?) -> Unit,
    onToggleBookmark: (EntryRef) -> Unit,
    onApplyRecentSearch: (String) -> Unit,
    onDeleteRecentSearch: (String) -> Unit,
    onClearRecentSearches: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val meta = LocalLexoraMeta.current
    val isDark = meta.isDark
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                onQueryChange(spoken)
            }
        }
    }

    fun launchVoiceSearch() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak a word or idiom…")
        }
        runCatching { voiceLauncher.launch(intent) }
            .onFailure {
                Toast.makeText(context, "Voice search is unavailable on this device", Toast.LENGTH_SHORT).show()
            }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Header + Hero Pill Search Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            border = BorderStroke(1.dp, meta.dividerColor),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .widthIn(max = 840.dp)
                    .align(Alignment.CenterHorizontally),
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .shadow(
                            elevation = if (isDark) 6.dp else 10.dp,
                            shape = RoundedCornerShape(27.dp),
                            ambientColor = LexoraPurple.copy(alpha = 0.14f),
                            spotColor = LexoraPurple.copy(alpha = 0.18f),
                        ),
                    shape = RoundedCornerShape(27.dp),
                    color = if (isDark) meta.softLavender else MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 16.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = stringResource(R.string.nav_search),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (state.searchQuery.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.search_hint),
                                    style = banglaTextStyle(sizeSp = 15f, scale = meta.textScale),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            BasicTextField(
                                value = state.searchQuery,
                                onValueChange = onQueryChange,
                                singleLine = true,
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                textStyle = TextStyle(
                                    fontFamily = InterFontFamily,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                ),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("search_input_field"),
                            )
                        }
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onQueryChange("") },
                                modifier = Modifier.testTag("search_clear_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.search_clear),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clickable { launchVoiceSearch() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(
                                        Brush.linearGradient(listOf(LexoraPurpleBright, LexoraPurple, LexoraPurpleDeep)),
                                        CircleShape,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = "Voice search",
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Language direction pills
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    items(SearchDirection.entries) { dir ->
                        val selected = state.searchDirection == dir
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectSearchDirection(dir) },
                            label = {
                                Text(
                                    text = dir.pillLabel,
                                    style = banglaTextStyle(sizeSp = 12f, weight = FontWeight.SemiBold, scale = 1.0f),
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = meta.chipSurface,
                                selectedLabelColor = meta.chipText,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = meta.dividerColor,
                                selectedBorderColor = meta.chipBorder,
                            ),
                            shape = RoundedCornerShape(50),
                        )
                    }
                }

                // Category filter chips
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    items(EntryTypeFilter.entries) { filter ->
                        val selected = state.selectedTypeFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { onTypeFilterSelect(filter) },
                            label = { Text(filter.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}"),
                        )
                    }
                }

                AnimatedVisibility(visible = state.selectedTypeFilter == EntryTypeFilter.PREPOSITION) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                    ) {
                        items(PrepositionSubFilter.entries) { sub ->
                            val selected = state.selectedPrepositionSubFilter == sub
                            FilterChip(
                                selected = selected,
                                onClick = { onPrepositionSubFilterSelect(sub) },
                                label = { Text(sub.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = meta.chipSurface,
                                    selectedLabelColor = meta.chipText,
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = meta.dividerColor,
                                    selectedBorderColor = meta.chipBorder,
                                ),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.testTag("prep_subfilter_${sub.name.lowercase()}"),
                            )
                        }
                    }
                }

                // A–Z browse strip when browsing (empty query)
                if (state.searchQuery.isBlank() && state.availableLetters.size > 2) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        items(state.availableLetters) { letter ->
                            val selected = state.selectedLetter == letter
                            FilterChip(
                                selected = selected,
                                onClick = { onLetterSelect(letter) },
                                label = {
                                    Text(
                                        text = letter,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                    )
                                },
                                shape = RoundedCornerShape(10.dp),
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = state.isSearching) {
                    LinearProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                    )
                }
            }
        }

        // Recent Search Chips when query is empty
        if (state.searchQuery.isBlank() && state.recentSearches.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Recent Searches",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }
                    TextButton(onClick = onClearRecentSearches) {
                        Text("Clear")
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.recentSearches, key = { it }) { item ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = meta.chipSurface,
                            border = BorderStroke(1.dp, meta.chipBorder),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable { onApplyRecentSearch(item) },
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 14.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = item,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = meta.chipText,
                                )
                                IconButton(
                                    onClick = { onDeleteRecentSearch(item) },
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Remove $item",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Result count + live timing indicator
        Row(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val countLabel = if (state.searchQuery.isBlank()) {
                val suffix = if (state.hasMoreResults) "+" else ""
                "Showing ${state.searchResults.size}$suffix entries"
            } else {
                val suffix = if (state.hasMoreResults) "+" else ""
                "${state.searchResults.size}$suffix live match${if (state.searchResults.size == 1 && !state.hasMoreResults) "" else "es"}"
            }
            Text(
                text = countLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (state.lastSearchMs > 0.0) {
                Text(
                    text = String.format(Locale.US, "Offline · %.1f ms", state.lastSearchMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        if (state.searchResults.isEmpty() && !state.isSearching) {
            EmptyStatePanel(
                icon = Icons.Rounded.SearchOff,
                title = stringResource(R.string.search_empty_title),
                body = stringResource(R.string.search_empty_body),
                action = {
                    Button(
                        onClick = {
                            onQueryChange("")
                            onTypeFilterSelect(EntryTypeFilter.ALL)
                            onSelectSearchDirection(SearchDirection.BOTH)
                        },
                        modifier = Modifier.testTag("reset_search_button"),
                    ) {
                        Text("Reset Filters")
                    }
                },
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                items(state.searchResults, key = { it.uniqueKey }) { entry ->
                    EntrySummaryCard(
                        entry = entry,
                        onClick = {
                            focusManager.clearFocus()
                            onEntryClick(entry.ref, state.searchQuery)
                        },
                        onToggleBookmark = { onToggleBookmark(entry.ref) },
                        highlightQuery = state.searchQuery,
                        modifier = Modifier.widthIn(max = 840.dp),
                    )
                }

                if (state.hasMoreResults) {
                    item(key = "load_more_button") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            OutlinedButton(
                                onClick = onLoadMore,
                                enabled = !state.isLoadingMore,
                                modifier = Modifier.testTag("load_more_results_button"),
                            ) {
                                if (state.isLoadingMore) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Loading…")
                                } else {
                                    Text("Load more results")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
