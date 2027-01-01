package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DictionaryEntrySummary
import com.example.data.EntryTypeFilter
import com.example.ui.theme.BadgeIdiomBgDark
import com.example.ui.theme.BadgeIdiomBgLight
import com.example.ui.theme.BadgeIdiomFgDark
import com.example.ui.theme.BadgeIdiomFgLight
import com.example.ui.theme.BadgePhrasalBgDark
import com.example.ui.theme.BadgePhrasalBgLight
import com.example.ui.theme.BadgePhrasalFgDark
import com.example.ui.theme.BadgePhrasalFgLight
import com.example.ui.theme.BadgePhraseBgDark
import com.example.ui.theme.BadgePhraseBgLight
import com.example.ui.theme.BadgePhraseFgDark
import com.example.ui.theme.BadgePhraseFgLight
import com.example.ui.theme.BadgeProverbBgDark
import com.example.ui.theme.BadgeProverbBgLight
import com.example.ui.theme.BadgeProverbFgDark
import com.example.ui.theme.BadgeProverbFgLight
import com.example.ui.theme.LocalLexoraMeta
import com.example.ui.theme.banglaTextStyle

@Composable
fun EntryTypeBadge(entryType: String, modifier: Modifier = Modifier) {
    val isDark = LocalLexoraMeta.current.isDark
    val (bg, fg) = when (entryType) {
        "phrasal_verb" -> if (isDark) BadgePhrasalBgDark to BadgePhrasalFgDark else BadgePhrasalBgLight to BadgePhrasalFgLight
        "proverb" -> if (isDark) BadgeProverbBgDark to BadgeProverbFgDark else BadgeProverbBgLight to BadgeProverbFgLight
        "phrase" -> if (isDark) BadgePhraseBgDark to BadgePhraseFgDark else BadgePhraseBgLight to BadgePhraseFgLight
        else -> if (isDark) BadgeIdiomBgDark to BadgeIdiomFgDark else BadgeIdiomBgLight to BadgeIdiomFgLight
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(8.dp),
    ) {
        Text(
            text = EntryTypeFilter.displayLabelFor(entryType),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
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
) {
    val scale = LocalLexoraMeta.current.textScale
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("entry_card_${entry.id}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = entry.headword,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = entry.meaningBn,
                    style = banglaTextStyle(sizeSp = 15.5f, weight = FontWeight.Medium, scale = scale),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = entry.meaningEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            IconButton(
                onClick = onToggleBookmark,
                modifier = Modifier.testTag("bookmark_toggle_${entry.id}"),
            ) {
                Icon(
                    imageVector = if (entry.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = if (entry.isBookmarked) "Remove bookmark" else "Save expression",
                    tint = if (entry.isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
fun EmptyStatePanel(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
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
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        if (action != null) {
            Spacer(modifier = Modifier.height(16.dp))
            action()
        }
    }
}
