package com.abirxdhack.lexora.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NorthWest
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.abirxdhack.lexora.data.DictionaryEntrySummary
import com.abirxdhack.lexora.data.EntryTypeFilter
import com.abirxdhack.lexora.ui.theme.BadgeIdiomBgDark
import com.abirxdhack.lexora.ui.theme.BadgeIdiomBgLight
import com.abirxdhack.lexora.ui.theme.BadgeIdiomFgDark
import com.abirxdhack.lexora.ui.theme.BadgeIdiomFgLight
import com.abirxdhack.lexora.ui.theme.BadgePhrasalBgDark
import com.abirxdhack.lexora.ui.theme.BadgePhrasalBgLight
import com.abirxdhack.lexora.ui.theme.BadgePhrasalFgDark
import com.abirxdhack.lexora.ui.theme.BadgePhrasalFgLight
import com.abirxdhack.lexora.ui.theme.BadgePhraseBgDark
import com.abirxdhack.lexora.ui.theme.BadgePhraseBgLight
import com.abirxdhack.lexora.ui.theme.BadgePhraseFgDark
import com.abirxdhack.lexora.ui.theme.BadgePhraseFgLight
import com.abirxdhack.lexora.ui.theme.BadgeProverbBgDark
import com.abirxdhack.lexora.ui.theme.BadgeProverbBgLight
import com.abirxdhack.lexora.ui.theme.BadgeProverbFgDark
import com.abirxdhack.lexora.ui.theme.BadgeProverbFgLight
import com.abirxdhack.lexora.ui.theme.HighlightBgDark
import com.abirxdhack.lexora.ui.theme.HighlightBgLight
import com.abirxdhack.lexora.ui.theme.HighlightFgDark
import com.abirxdhack.lexora.ui.theme.HighlightFgLight
import com.abirxdhack.lexora.ui.theme.InterFontFamily
import com.abirxdhack.lexora.ui.theme.LocalLexoraMeta
import com.abirxdhack.lexora.ui.theme.banglaTextStyle
import java.util.Locale

@Composable
fun LexoraAsyncArt(
    resId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(id = resId)
    } else {
        null
    }
    AsyncImage(
        model = resId,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = contentScale,
        modifier = modifier,
    )
}

fun buildHighlightedString(
    text: String,
    query: String,
    highlightBg: Color,
    highlightFg: Color,
): AnnotatedString {
    val cleanQuery = query.trim()
    if (cleanQuery.isEmpty()) return AnnotatedString(text)
    val lowerText = text.lowercase()
    val lowerQuery = cleanQuery.lowercase()
    return buildAnnotatedString {
        append(text)
        var startIndex = 0
        while (startIndex < lowerText.length) {
            val found = lowerText.indexOf(lowerQuery, startIndex)
            if (found < 0) break
            addStyle(
                style = SpanStyle(
                    background = highlightBg,
                    color = highlightFg,
                    fontWeight = FontWeight.Bold,
                ),
                start = found,
                end = found + lowerQuery.length,
            )
            startIndex = found + lowerQuery.length
        }
    }
}

@Composable
fun EntryTypeBadge(entryType: String, modifier: Modifier = Modifier) {
    val isDark = LocalLexoraMeta.current.isDark
    val (bg, fg) = when (entryType) {
        "word" -> if (isDark) Color(0xFF1F2752) to Color(0xFFA5B4FC) else Color(0xFFEEF2FF) to Color(0xFF4338CA)
        "phrasal_verb" -> if (isDark) BadgePhrasalBgDark to BadgePhrasalFgDark else BadgePhrasalBgLight to BadgePhrasalFgLight
        "proverb" -> if (isDark) BadgeProverbBgDark to BadgeProverbFgDark else BadgeProverbBgLight to BadgeProverbFgLight
        "phrase" -> if (isDark) BadgePhraseBgDark to BadgePhraseFgDark else BadgePhraseBgLight to BadgePhraseFgLight
        "preposition", "appropriate_preposition", "phrase_preposition" ->
            if (isDark) Color(0xFF16324A) to Color(0xFF7DD3FC) else Color(0xFFE0F2FE) to Color(0xFF0369A1)
        else -> if (isDark) BadgeIdiomBgDark to BadgeIdiomFgDark else BadgeIdiomBgLight to BadgeIdiomFgLight
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(50),
    ) {
        Text(
            text = EntryTypeFilter.displayLabelFor(entryType),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            maxLines = 1,
        )
    }
}

@Composable
fun EntrySummaryCard(
    entry: DictionaryEntrySummary,
    onClick: () -> Unit,
    onToggleBookmark: () -> Unit,
    modifier: Modifier = Modifier,
    highlightQuery: String = "",
    onToggleFavorite: (() -> Unit)? = null,
) {
    val meta = LocalLexoraMeta.current
    val highlightBg = if (meta.isDark) HighlightBgDark else HighlightBgLight
    val highlightFg = if (meta.isDark) HighlightFgDark else HighlightFgLight

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (meta.isDark) 6.dp else 10.dp,
                shape = RoundedCornerShape(20.dp),
                ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = if (meta.isDark) 0.16f else 0.08f),
                spotColor = MaterialTheme.colorScheme.primary.copy(alpha = if (meta.isDark) 0.2f else 0.1f),
            )
            .testTag("entry_card_${entry.source.key}_${entry.id}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, meta.dividerColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    EntryTypeBadge(entryType = entry.entryType)
                    if (entry.posLabel.isNotBlank()) {
                        Text(
                            text = entry.posLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(7.dp))
                Text(
                    text = buildHighlightedString(entry.headword, highlightQuery, highlightBg, highlightFg),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (entry.meaningBn.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = buildHighlightedString(entry.meaningBn, highlightQuery, highlightBg, highlightFg),
                        style = banglaTextStyle(sizeSp = 15.5f, weight = FontWeight.Medium, scale = meta.textScale),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (entry.meaningEn.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = buildHighlightedString(entry.meaningEn, highlightQuery, highlightBg, highlightFg),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(modifier = Modifier.width(4.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = onToggleBookmark,
                    modifier = Modifier.testTag("bookmark_toggle_${entry.source.key}_${entry.id}"),
                ) {
                    Icon(
                        imageVector = if (entry.isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = if (entry.isBookmarked) "Remove bookmark" else "Save expression",
                        tint = if (entry.isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp),
                    )
                }
                if (onToggleFavorite != null) {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.testTag("favorite_toggle_${entry.source.key}_${entry.id}"),
                    ) {
                        Icon(
                            imageVector = if (entry.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = if (entry.isFavorite) "Remove favorite" else "Add to favorites",
                            tint = if (entry.isFavorite) Color(0xFFFFB300) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Live dropdown suggestion panel showing highlighted prefix/partial matches,
 * Bengali meanings, entry types, loading state, empty state, and recent searches.
 */
@Composable
fun SearchSuggestionPanel(
    query: String,
    suggestions: List<DictionaryEntrySummary>,
    recentSearches: List<String>,
    isLoading: Boolean,
    elapsedMs: Double,
    onSuggestionClick: (DictionaryEntrySummary) -> Unit,
    onRecentClick: (String) -> Unit,
    onDeleteRecent: (String) -> Unit,
    onClearRecent: () -> Unit,
    onViewAllResults: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val meta = LocalLexoraMeta.current
    val highlightBg = if (meta.isDark) HighlightBgDark else HighlightBgLight
    val highlightFg = if (meta.isDark) HighlightFgDark else HighlightFgLight

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (meta.isDark) 12.dp else 16.dp,
                shape = RoundedCornerShape(22.dp),
                ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = if (meta.isDark) 0.25f else 0.14f),
                spotColor = MaterialTheme.colorScheme.primary.copy(alpha = if (meta.isDark) 0.25f else 0.16f),
            )
            .testTag("search_suggestion_panel"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, meta.dividerColor),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (query.isBlank()) {
                if (recentSearches.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 2.dp),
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
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        TextButton(
                            onClick = onClearRecent,
                            modifier = Modifier.testTag("clear_recent_searches_button"),
                        ) {
                            Text("Clear", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(recentSearches, key = { it }) { item ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = meta.chipSurface,
                                border = BorderStroke(1.dp, meta.chipBorder),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clickable { onRecentClick(item) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = item,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = meta.chipText,
                                    )
                                    IconButton(
                                        onClick = { onDeleteRecent(item) },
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
            } else {
                // Header status bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (isLoading) {
                            "Searching suggestions…"
                        } else {
                            "${suggestions.size} suggestion${if (suggestions.size == 1) "" else "s"}"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    } else if (elapsedMs > 0.0) {
                        Text(
                            text = String.format(Locale.US, "%.1f ms · Live", elapsedMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                AnimatedVisibility(visible = !isLoading && suggestions.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SearchOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(32.dp),
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "No matching words for \"$query\"",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Try a shorter English prefix or a Bengali meaning.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                suggestions.take(7).forEachIndexed { index, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 58.dp)
                            .testTag("suggestion_row_${item.source.key}_${item.id}")
                            .clickable { onSuggestionClick(item) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(34.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = item.firstLetter,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = buildHighlightedString(item.headword, query, highlightBg, highlightFg),
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = buildHighlightedString(item.meaningBn, query, highlightBg, highlightFg),
                                    style = banglaTextStyle(sizeSp = 13.5f, scale = meta.textScale),
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                Text(
                                    text = "· ${item.posLabel.ifBlank { EntryTypeFilter.displayLabelFor(item.entryType) }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Rounded.NorthWest,
                            contentDescription = "Open ${item.headword}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    if (index < suggestions.take(7).lastIndex) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                            modifier = Modifier.padding(start = 62.dp, end = 16.dp),
                        )
                    }
                }

                if (onViewAllResults != null && suggestions.size > 7) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable(onClick = onViewAllResults)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = "See all matches in Search",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Custom 3D-shaded category badges closely reproducing the reference screenshots:
 * - Idioms: tilted glossy purple book with "Aa"
 * - Phrasal Verbs: 3D golden lightning bolt (Light) / lavender-violet bolt (Dark)
 * - Proverbs: 3D golden trophy cup
 * - Phrases: 3D emerald speech bubble with 3 dots
 */
@Composable
fun LexoraCategoryIcon(
    filter: EntryTypeFilter,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
) {
    val isDark = LocalLexoraMeta.current.isDark
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        when (filter) {
            EntryTypeFilter.IDIOM -> {
                Canvas(modifier = Modifier.size(size)) {
                    val w = this.size.width
                    val h = this.size.height
                    rotate(-12f) {
                        // Book shadow edge
                        drawRoundRect(
                            color = Color(0xFF3E10A8),
                            topLeft = Offset(w * 0.16f, h * 0.16f),
                            size = Size(w * 0.68f, h * 0.72f),
                            cornerRadius = CornerRadius(w * 0.14f),
                        )
                        // Book cover
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                listOf(Color(0xFFA78BFA), Color(0xFF6D28D9), Color(0xFF4C1D95))
                            ),
                            topLeft = Offset(w * 0.14f, h * 0.1f),
                            size = Size(w * 0.68f, h * 0.68f),
                            cornerRadius = CornerRadius(w * 0.14f),
                        )
                        // Spine stripe
                        drawRoundRect(
                            color = Color(0xFF4C14CC),
                            topLeft = Offset(w * 0.14f, h * 0.1f),
                            size = Size(w * 0.13f, h * 0.68f),
                            cornerRadius = CornerRadius(w * 0.1f),
                        )
                        // Bottom white pages
                        drawRoundRect(
                            color = Color(0xFFEDE9FE),
                            topLeft = Offset(w * 0.22f, h * 0.71f),
                            size = Size(w * 0.56f, h * 0.1f),
                            cornerRadius = CornerRadius(w * 0.05f),
                        )
                    }
                }
                Text(
                    text = "Aa",
                    style = TextStyle(
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = Color.White,
                    ),
                    modifier = Modifier.padding(start = 4.dp, bottom = 5.dp),
                )
            }

            EntryTypeFilter.PHRASAL_VERB -> {
                Canvas(modifier = Modifier.size(size)) {
                    val w = this.size.width
                    val h = this.size.height
                    val bolt = Path().apply {
                        moveTo(w * 0.56f, h * 0.08f)
                        lineTo(w * 0.22f, h * 0.54f)
                        lineTo(w * 0.48f, h * 0.54f)
                        lineTo(w * 0.40f, h * 0.92f)
                        lineTo(w * 0.78f, h * 0.42f)
                        lineTo(w * 0.52f, h * 0.42f)
                        close()
                    }
                    val colors = if (isDark) {
                        listOf(Color(0xFFEDE9FE), Color(0xFFC4B5FD), Color(0xFF8B5CF6))
                    } else {
                        listOf(Color(0xFFFFF176), Color(0xFFFFCA28), Color(0xFFFF9800))
                    }
                    drawPath(
                        path = bolt,
                        brush = Brush.linearGradient(
                            colors = colors,
                            start = Offset(w * 0.2f, h * 0.1f),
                            end = Offset(w * 0.8f, h * 0.9f),
                        ),
                    )
                }
            }

            EntryTypeFilter.PROVERB -> {
                Canvas(modifier = Modifier.size(size)) {
                    val w = this.size.width
                    val h = this.size.height
                    val goldBrush = Brush.linearGradient(
                        listOf(Color(0xFFFFE57F), Color(0xFFFFC107), Color(0xFFE68900)),
                        start = Offset(w * 0.2f, h * 0.1f),
                        end = Offset(w * 0.8f, h * 0.9f),
                    )
                    // Left & right handles
                    drawCircle(
                        color = Color(0xFFFFB300),
                        radius = w * 0.14f,
                        center = Offset(w * 0.23f, h * 0.34f),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = w * 0.06f),
                    )
                    drawCircle(
                        color = Color(0xFFE69500),
                        radius = w * 0.14f,
                        center = Offset(w * 0.77f, h * 0.34f),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = w * 0.06f),
                    )
                    // Cup body
                    val cup = Path().apply {
                        moveTo(w * 0.26f, h * 0.16f)
                        lineTo(w * 0.74f, h * 0.16f)
                        cubicTo(w * 0.74f, h * 0.56f, w * 0.62f, h * 0.63f, w * 0.5f, h * 0.63f)
                        cubicTo(w * 0.38f, h * 0.63f, w * 0.26f, h * 0.56f, w * 0.26f, h * 0.16f)
                        close()
                    }
                    drawPath(cup, brush = goldBrush)
                    // Stem
                    drawRoundRect(
                        brush = goldBrush,
                        topLeft = Offset(w * 0.43f, h * 0.60f),
                        size = Size(w * 0.14f, h * 0.16f),
                        cornerRadius = CornerRadius(w * 0.04f),
                    )
                    // Base
                    drawRoundRect(
                        brush = goldBrush,
                        topLeft = Offset(w * 0.28f, h * 0.74f),
                        size = Size(w * 0.44f, h * 0.13f),
                        cornerRadius = CornerRadius(w * 0.05f),
                    )
                }
            }

            EntryTypeFilter.PREPOSITION -> {
                Canvas(modifier = Modifier.size(size)) {
                    val w = this.size.width
                    val h = this.size.height
                    val pillBrush = Brush.linearGradient(
                        listOf(Color(0xFF7DD3FC), Color(0xFF0EA5E9), Color(0xFF0369A1)),
                        start = Offset(w * 0.1f, h * 0.1f),
                        end = Offset(w * 0.9f, h * 0.9f),
                    )
                    drawRoundRect(
                        color = Color(0xFF075985),
                        topLeft = Offset(w * 0.14f, h * 0.18f),
                        size = Size(w * 0.72f, h * 0.68f),
                        cornerRadius = CornerRadius(w * 0.20f),
                    )
                    drawRoundRect(
                        brush = pillBrush,
                        topLeft = Offset(w * 0.12f, h * 0.12f),
                        size = Size(w * 0.72f, h * 0.66f),
                        cornerRadius = CornerRadius(w * 0.20f),
                    )
                    // Connected nodes representing preposition link (A -> B)
                    drawCircle(
                        color = Color.White,
                        radius = w * 0.08f,
                        center = Offset(w * 0.30f, h * 0.45f),
                    )
                    drawCircle(
                        color = Color.White,
                        radius = w * 0.08f,
                        center = Offset(w * 0.66f, h * 0.45f),
                    )
                    drawLine(
                        color = Color.White,
                        start = Offset(w * 0.34f, h * 0.45f),
                        end = Offset(w * 0.62f, h * 0.45f),
                        strokeWidth = w * 0.07f,
                    )
                }
            }

            else -> {
                Canvas(modifier = Modifier.size(size)) {
                    val w = this.size.width
                    val h = this.size.height
                    val bubbleBrush = Brush.linearGradient(
                        listOf(Color(0xFF69F0AE), Color(0xFF1EB980), Color(0xFF0A8F5D)),
                        start = Offset(w * 0.1f, h * 0.1f),
                        end = Offset(w * 0.9f, h * 0.85f),
                    )
                    drawRoundRect(
                        brush = bubbleBrush,
                        topLeft = Offset(w * 0.1f, h * 0.16f),
                        size = Size(w * 0.8f, h * 0.56f),
                        cornerRadius = CornerRadius(w * 0.24f),
                    )
                    val tail = Path().apply {
                        moveTo(w * 0.58f, h * 0.66f)
                        lineTo(w * 0.76f, h * 0.86f)
                        lineTo(w * 0.74f, h * 0.66f)
                        close()
                    }
                    drawPath(tail, brush = bubbleBrush)
                    // 3 crisp chat dots
                    listOf(0.32f, 0.5f, 0.68f).forEach { cx ->
                        drawCircle(
                            color = Color.White,
                            radius = w * 0.06f,
                            center = Offset(w * cx, h * 0.44f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyStatePanel(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary,
    action: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
            modifier = Modifier.size(72.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.padding(18.dp),
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (action != null) {
            Spacer(modifier = Modifier.height(16.dp))
            action()
        }
    }
}
