package com.abirxdhack.lexora.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abirxdhack.lexora.R
import com.abirxdhack.lexora.data.DictionaryEntrySummary
import com.abirxdhack.lexora.data.EntryRef
import com.abirxdhack.lexora.data.SavedTab
import com.abirxdhack.lexora.ui.LexoraUiState
import com.abirxdhack.lexora.ui.components.EntrySummaryCard
import com.abirxdhack.lexora.ui.components.LexoraAsyncArt
import com.abirxdhack.lexora.ui.components.LexoraCompanionFooter
import com.abirxdhack.lexora.ui.theme.LexoraPurple
import com.abirxdhack.lexora.ui.theme.LexoraPurpleBright
import com.abirxdhack.lexora.ui.theme.LocalLexoraMeta

@Composable
fun BookmarksScreen(
    state: LexoraUiState,
    onEntryClick: (EntryRef) -> Unit,
    onToggleBookmark: (EntryRef) -> Unit,
    onClearAllBookmarks: () -> Unit,
    modifier: Modifier = Modifier,
    onSelectTab: (SavedTab) -> Unit = {},
    onToggleFavorite: (EntryRef) -> Unit = {},
    onClearHistory: () -> Unit = {},
    onClearFavorites: () -> Unit = {},
    onExploreDictionary: () -> Unit = {},
) {
    var showConfirmClear by remember { mutableStateOf(false) }
    val meta = LocalLexoraMeta.current
    val isDark = meta.isDark
    val haptics = LocalHapticFeedback.current

    // Keep fallback tab state in sync for standalone tests that don't wire onSelectTab
    var localTab by remember { mutableStateOf(state.activeSavedTab) }
    val activeTab = if (onSelectTab === DefaultSelectTab) localTab else state.activeSavedTab

    val entriesForTab: List<DictionaryEntrySummary> = when (activeTab) {
        SavedTab.BOOKMARKS -> state.bookmarks
        SavedTab.HISTORY -> state.recentHistory.map { it.entry }
        SavedTab.FAVORITES -> state.favorites
    }

    val tabCounts = mapOf(
        SavedTab.BOOKMARKS to state.bookmarks.size,
        SavedTab.HISTORY to state.recentHistory.size,
        SavedTab.FAVORITES to state.favorites.size,
    )

    fun performHaptic() {
        if (state.hapticFeedback) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Subtle ambient purple glow at the top (matches reference aesthetic)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp),
        ) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        if (isDark) LexoraPurple.copy(alpha = 0.24f) else Color(0xFFD9CCFF).copy(alpha = 0.45f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.08f),
                    radius = size.width * 0.65f,
                ),
                center = Offset(size.width * 0.85f, size.height * 0.08f),
                radius = size.width * 0.65f,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Header row matching reference: Purple Bookmark icon + Title/Subtitle + Outlined Clear All pill
            Row(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isDark) Color(0xFF281D4B) else Color(0xFFEDE7FE),
                    border = BorderStroke(
                        1.dp,
                        (if (isDark) LexoraPurpleBright else LexoraPurple).copy(alpha = if (isDark) 0.30f else 0.18f),
                    ),
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Bookmark,
                            contentDescription = null,
                            tint = if (isDark) LexoraPurpleBright else LexoraPurple,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.bookmarks_title),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 23.sp,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.bookmarks_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                val canClear = entriesForTab.isNotEmpty()
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isDark) Color(0xFF17112B).copy(alpha = 0.85f) else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (canClear) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                        } else {
                            meta.dividerColor
                        },
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .testTag("clear_bookmarks_button")
                        .clickable(enabled = canClear) {
                            performHaptic()
                            showConfirmClear = true
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.clear_all),
                            tint = if (canClear) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                            },
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.clear_all),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = if (canClear) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.50f)
                            },
                            maxLines = 1,
                        )
                    }
                }
            }

            // Segmented 3-Tab Capsule (Bookmarks / History / Favorites)
            SavedSegmentedTabs(
                activeTab = activeTab,
                counts = tabCounts,
                onSelect = { tab ->
                    performHaptic()
                    localTab = tab
                    onSelectTab(tab)
                },
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            )

            Spacer(modifier = Modifier.height(6.dp))

            AnimatedContent(
                targetState = activeTab to entriesForTab.isEmpty(),
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "saved_tab_content",
                modifier = Modifier.weight(1f),
            ) { (tab, isEmpty) ->
                if (isEmpty) {
                    SavedEntriesEmptyState(
                        tab = tab,
                        isDark = isDark,
                        onExploreClick = {
                            performHaptic()
                            onExploreDictionary()
                        },
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        items(entriesForTab, key = { "${tab.name}_${it.uniqueKey}" }) { entry ->
                            EntrySummaryCard(
                                entry = entry,
                                onClick = { onEntryClick(entry.ref) },
                                onToggleBookmark = {
                                    performHaptic()
                                    onToggleBookmark(entry.ref)
                                },
                                onToggleFavorite = {
                                    performHaptic()
                                    onToggleFavorite(entry.ref)
                                },
                                modifier = Modifier.widthIn(max = 840.dp),
                            )
                        }

                        item {
                            Spacer(modifier = Modifier.height(6.dp))
                            LexoraCompanionFooter(modifier = Modifier.widthIn(max = 840.dp))
                        }
                    }
                }
            }
        }
    }

    if (showConfirmClear) {
        val (title, body) = when (activeTab) {
            SavedTab.BOOKMARKS -> "Clear All Bookmarks?" to stringResource(R.string.settings_clear_bookmarks_confirm)
            SavedTab.HISTORY -> "Clear Viewing History?" to stringResource(R.string.settings_clear_history_confirm)
            SavedTab.FAVORITES -> "Clear All Favorites?" to stringResource(R.string.clear_favorites_confirm)
        }
        AlertDialog(
            onDismissRequest = { showConfirmClear = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = title,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = body,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmClear = false
                        when (activeTab) {
                            SavedTab.BOOKMARKS -> onClearAllBookmarks()
                            SavedTab.HISTORY -> onClearHistory()
                            SavedTab.FAVORITES -> onClearFavorites()
                        }
                    },
                    modifier = Modifier.testTag("confirm_clear_bookmarks"),
                ) {
                    Text(stringResource(R.string.confirm), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmClear = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

private val DefaultSelectTab: (SavedTab) -> Unit = {}

@Composable
private fun SavedSegmentedTabs(
    activeTab: SavedTab,
    counts: Map<SavedTab, Int>,
    onSelect: (SavedTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val meta = LocalLexoraMeta.current
    val isDark = meta.isDark
    val tabs = listOf(
        Triple(SavedTab.BOOKMARKS, R.string.saved_tab_bookmarks, Icons.Rounded.Bookmark to Icons.Rounded.BookmarkBorder),
        Triple(SavedTab.HISTORY, R.string.saved_tab_history, Icons.Rounded.History to Icons.Rounded.Schedule),
        Triple(SavedTab.FAVORITES, R.string.saved_tab_favorites, Icons.Rounded.Star to Icons.Rounded.StarOutline),
    )

    Surface(
        modifier = modifier.heightIn(min = 52.dp),
        shape = RoundedCornerShape(28.dp),
        color = if (isDark) Color(0xFF151029) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, meta.dividerColor),
        shadowElevation = if (isDark) 4.dp else 6.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { index, (tab, labelRes, icons) ->
                val selected = activeTab == tab
                val count = counts[tab] ?: 0
                val activeBrush = Brush.horizontalGradient(
                    colors = if (isDark) {
                        listOf(Color(0xFF9333EA), Color(0xFF6B21A8))
                    } else {
                        listOf(Color(0xFF8347E8), Color(0xFF6434C8))
                    },
                )
                val contentColor = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(28.dp))
                        .then(
                            if (selected) {
                                Modifier.background(activeBrush, RoundedCornerShape(28.dp))
                            } else {
                                Modifier
                            }
                        )
                        .testTag("saved_tab_${tab.name.lowercase()}")
                        .clickable { onSelect(tab) },
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = if (selected) icons.first else icons.second,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) {
                                Color.White.copy(alpha = 0.24f)
                            } else if (isDark) {
                                Color(0xFF282043)
                            } else {
                                meta.chipSurface
                            },
                        ) {
                            Text(
                                text = count.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                ),
                                color = if (selected) Color.White else meta.chipText,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                maxLines = 1,
                            )
                        }
                    }
                }

                // Subtle vertical divider between inactive tabs
                if (index < tabs.lastIndex && !selected && activeTab != tabs[index + 1].first) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(24.dp)
                            .background(meta.dividerColor),
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedEntriesEmptyState(
    tab: SavedTab,
    isDark: Boolean,
    onExploreClick: () -> Unit,
) {
    val (titleRes, bodyRes) = when (tab) {
        SavedTab.BOOKMARKS -> R.string.bookmarks_empty_title to R.string.bookmarks_empty_body
        SavedTab.HISTORY -> R.string.history_empty_title to R.string.history_empty_body
        SavedTab.FAVORITES -> R.string.favorites_empty_title to R.string.favorites_empty_body
    }
    val artRes = if (isDark) R.drawable.img_saved_empty_state else R.drawable.img_saved_empty_state_light
    val bgColor = MaterialTheme.colorScheme.background

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // Custom 3D bookmark-over-open-book illustration softly feathered into screen background
        Box(
            modifier = Modifier
                .size(196.dp)
                .clip(RoundedCornerShape(32.dp)),
            contentAlignment = Alignment.Center,
        ) {
            LexoraAsyncArt(
                resId = artRes,
                contentDescription = stringResource(titleRes),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            // Soft edge vignette so illustration blends seamlessly into dark or light background
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colorStops = arrayOf(
                                0.58f to Color.Transparent,
                                1.0f to bgColor,
                            ),
                        )
                    ),
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = stringResource(titleRes),
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 23.sp,
            ),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = stringResource(bodyRes),
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 310.dp),
        )

        Spacer(modifier = Modifier.height(26.dp))

        // Gradient "Explore Dictionary" CTA pill button
        Box(
            modifier = Modifier
                .heightIn(min = 54.dp)
                .shadow(
                    elevation = if (isDark) 16.dp else 12.dp,
                    shape = RoundedCornerShape(28.dp),
                    ambientColor = LexoraPurple.copy(alpha = 0.55f),
                    spotColor = LexoraPurpleBright.copy(alpha = 0.50f),
                )
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color(0xFF9333EA), Color(0xFF6B21A8)),
                    ),
                )
                .testTag("explore_dictionary_cta")
                .clickable(onClick = onExploreClick),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 30.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bookmark,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = stringResource(R.string.explore_dictionary),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                    ),
                    color = Color.White,
                )
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}
