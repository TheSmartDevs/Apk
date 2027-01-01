package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DictionaryEntryDetail
import com.example.ui.components.EntryTypeBadge
import com.example.ui.theme.LexoraBrightBlue
import com.example.ui.theme.LexoraCyan
import com.example.ui.theme.LexoraNavyDeep
import com.example.ui.theme.LexoraRoyalBlue
import com.example.ui.theme.LocalLexoraMeta
import com.example.ui.theme.banglaTextStyle
import java.util.Locale

@Composable
fun EntryDetailScreen(
    entry: DictionaryEntryDetail,
    onBack: () -> Unit,
    onToggleBookmark: () -> Unit,
    onRelatedClick: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scale = LocalLexoraMeta.current.textScale
    var ttsReady by remember { mutableStateOf(false) }

    val tts = remember(context) {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                instance?.language = Locale.US
                ttsReady = true
            }
        }
        instance
    }

    DisposableEffect(tts) {
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    val shareText = remember(entry) {
        buildString {
            appendLine(entry.headword)
            appendLine("বাংলা অর্থ: ${entry.meaningBn}")
            appendLine("Meaning: ${entry.meaningEn}")
            if (entry.examples.isNotEmpty()) {
                appendLine()
                appendLine("Examples:")
                entry.examples.forEachIndexed { idx, ex -> appendLine("${idx + 1}. $ex") }
            }
            appendLine()
            append("— Lexora (English ↔ বাংলা)")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Branded Gradient Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(LexoraNavyDeep, LexoraRoyalBlue, LexoraBrightBlue)
                    )
                )
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(modifier = Modifier.widthIn(max = 840.dp).fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("detail_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.detail_back),
                            tint = Color.White,
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier.testTag("detail_bookmark_button"),
                    ) {
                        Icon(
                            imageVector = if (entry.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = if (entry.isBookmarked) {
                                stringResource(R.string.detail_bookmark_remove)
                            } else {
                                stringResource(R.string.detail_bookmark_add)
                            },
                            tint = if (entry.isBookmarked) LexoraCyan else Color.White,
                        )
                    }
                }

                Column(modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 14.dp)) {
                    EntryTypeBadge(entryType = entry.entryType)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = entry.headword,
                        style = MaterialTheme.typography.displaySmall.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    // Action row: Pronounce / Copy / Share
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HeaderActionPill(
                            icon = Icons.AutoMirrored.Filled.VolumeUp,
                            label = stringResource(R.string.detail_pronounce),
                            onClick = {
                                if (ttsReady) {
                                    tts.speak(entry.headword, TextToSpeech.QUEUE_FLUSH, null, "lexora_${entry.id}")
                                } else {
                                    Toast.makeText(context, "Speech engine initializing…", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.testTag("detail_pronounce_button"),
                        )
                        HeaderActionPill(
                            icon = Icons.Filled.ContentCopy,
                            label = stringResource(R.string.detail_copy),
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Lexora", shareText))
                                Toast.makeText(context, R.string.detail_copied_toast, Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.testTag("detail_copy_button"),
                        )
                        HeaderActionPill(
                            icon = Icons.Filled.Share,
                            label = stringResource(R.string.detail_share),
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share via"))
                            },
                            modifier = Modifier.testTag("detail_share_button"),
                        )
                    }
                }
            }
        }

        // Scrollable detail body
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Bengali Meaning Spotlight
            item {
                DetailCard(
                    title = stringResource(R.string.detail_bangla_meaning),
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.widthIn(max = 840.dp),
                ) {
                    Text(
                        text = entry.meaningBn,
                        style = banglaTextStyle(sizeSp = 22f, weight = FontWeight.Bold, scale = scale),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            // English Meaning
            item {
                DetailCard(
                    title = stringResource(R.string.detail_english_meaning),
                    accentColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.widthIn(max = 840.dp),
                ) {
                    Text(
                        text = entry.meaningEn,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            // Optional Secondary Meanings
            if (entry.otherMeanings.isNotEmpty()) {
                item {
                    DetailCard(
                        title = stringResource(R.string.detail_other_meanings),
                        icon = Icons.Filled.Lightbulb,
                        modifier = Modifier.widthIn(max = 840.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            entry.otherMeanings.forEach { other ->
                                Text(
                                    text = "• $other",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }

            // Examples
            if (entry.examples.isNotEmpty()) {
                item {
                    DetailCard(
                        title = stringResource(R.string.detail_examples),
                        icon = Icons.Filled.FormatListBulleted,
                        modifier = Modifier.widthIn(max = 840.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            entry.examples.forEachIndexed { idx, ex ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), CircleShape),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = "${idx + 1}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = ex,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Similar Expressions
            if (entry.similarExpressions.isNotEmpty()) {
                item {
                    DetailCard(
                        title = stringResource(R.string.detail_similar),
                        icon = Icons.Filled.SwapHoriz,
                        modifier = Modifier.widthIn(max = 840.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            entry.similarExpressions.forEach { sim ->
                                FilledTonalButton(
                                    onClick = { onRelatedClick(sim) },
                                    modifier = Modifier.testTag("similar_expr_chip"),
                                ) {
                                    Text(sim)
                                }
                            }
                        }
                    }
                }
            }

            // Source & Reference Footer
            item {
                DetailCard(
                    title = stringResource(R.string.detail_source_info),
                    icon = Icons.Filled.Info,
                    modifier = Modifier.widthIn(max = 840.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        entry.sources.forEach { src ->
                            Text(
                                text = "Source: $src",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (entry.pdfNumbers.isNotEmpty()) {
                            Text(
                                text = "Reference #: ${entry.pdfNumbers.joinToString(", ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = "Entry ID: #${entry.id}  ·  Status: ${entry.reviewStatus.replaceFirstChar { it.uppercase() }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = Color.White.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                ),
            )
        }
    }
}

@Composable
private fun DetailCard(
    title: String,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = accentColor,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            content()
        }
    }
}
