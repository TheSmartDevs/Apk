package com.abirxdhack.lexora.ui.screens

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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abirxdhack.lexora.R
import com.abirxdhack.lexora.data.AudioAccent
import com.abirxdhack.lexora.data.DictionaryEntryDetail
import com.abirxdhack.lexora.data.EntrySense
import com.abirxdhack.lexora.data.EntryTypeFilter
import com.abirxdhack.lexora.ui.components.LexoraAudioPill
import com.abirxdhack.lexora.ui.components.LexoraCompanionFooter
import com.abirxdhack.lexora.ui.components.LexoraDetailHeader
import com.abirxdhack.lexora.ui.components.LexoraExampleCallout
import com.abirxdhack.lexora.ui.components.LexoraExploreMoreBanner
import com.abirxdhack.lexora.ui.theme.LexoraPurple
import com.abirxdhack.lexora.ui.theme.LocalLexoraMeta
import com.abirxdhack.lexora.ui.theme.banglaTextStyle
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EntryDetailScreen(
    entry: DictionaryEntryDetail,
    defaultAccent: AudioAccent = AudioAccent.US,
    onBack: () -> Unit,
    onToggleBookmark: () -> Unit,
    onRelatedClick: (String) -> Unit,
    onExploreMore: () -> Unit = {},
    autoPronunciation: Boolean = false,
    exampleHighlighting: Boolean = true,
    hapticFeedback: Boolean = true,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val meta = LocalLexoraMeta.current
    var ttsReady by remember { mutableStateOf(false) }

    val displaySenses = remember(entry) {
        buildList {
            val hasZeroOrderSense = entry.senses.any { it.senseOrder == 0 }
            if (!hasZeroOrderSense) {
                add(
                    EntrySense(
                        senseOrder = 0,
                        meaningEn = entry.meaningEn,
                        meaningBn = entry.meaningBn,
                        example = null,
                        page = null,
                    )
                )
            }
            val seen = map { it.meaningEn.trim().lowercase(Locale.ROOT) to it.meaningBn.trim() }.toMutableSet()
            entry.senses.forEach { sense ->
                val key = sense.meaningEn.trim().lowercase(Locale.ROOT) to sense.meaningBn.trim()
                if (seen.add(key) || (hasZeroOrderSense && isEmpty())) {
                    add(sense)
                }
            }
        }
    }

    val senseExamplesLower = remember(displaySenses) {
        displaySenses.mapNotNull { it.example?.trim()?.lowercase(Locale.ROOT) }.toHashSet()
    }
    val remainingExamples = remember(entry.examples, senseExamplesLower) {
        entry.examples.filter { it.trim().lowercase(Locale.ROOT) !in senseExamplesLower }
    }
    val senseMeaningsLower = remember(displaySenses) {
        displaySenses.map { it.meaningEn.trim().lowercase(Locale.ROOT) }.toHashSet()
    }
    val remainingOtherMeanings = remember(entry.otherMeanings, senseMeaningsLower) {
        entry.otherMeanings.filter { it.trim().lowercase(Locale.ROOT) !in senseMeaningsLower }
    }

    val tts = remember(context) {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                instance?.language = if (defaultAccent == AudioAccent.UK) Locale.UK else Locale.US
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

    fun speakIn(locale: Locale, accentLabel: String) {
        if (!ttsReady) {
            Toast.makeText(context, "Speech engine initializing…", Toast.LENGTH_SHORT).show()
            return
        }
        val langResult = tts.setLanguage(locale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts.language = Locale.US
            Toast.makeText(context, "$accentLabel voice unavailable; using default English", Toast.LENGTH_SHORT).show()
        }
        tts.speak(entry.headword, TextToSpeech.QUEUE_FLUSH, null, "lexora_${entry.id}_${locale.country}")
    }

    androidx.compose.runtime.LaunchedEffect(entry.id, ttsReady, autoPronunciation) {
        if (autoPronunciation && ttsReady) {
            val locale = if (defaultAccent == AudioAccent.UK) Locale.UK else Locale.US
            speakIn(locale, if (defaultAccent == AudioAccent.UK) "British English" else "American English")
        }
    }

    val shareText = remember(entry, displaySenses) {
        buildString {
            appendLine(entry.headword)
            displaySenses.forEachIndexed { idx, s ->
                appendLine("${idx + 1}. ${s.meaningBn}")
                if (s.meaningEn.isNotBlank()) appendLine("   ${s.meaningEn}")
                if (!s.example.isNullOrBlank()) appendLine("   Ex: ${s.example}")
            }
            if (entry.examples.isNotEmpty() && displaySenses.all { it.example.isNullOrBlank() }) {
                appendLine()
                appendLine("Examples:")
                entry.examples.forEachIndexed { idx, ex -> appendLine("${idx + 1}. $ex") }
            }
            appendLine()
            append("— Lexora (English ↔ বাংলা)")
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding(),
        contentPadding = PaddingValues(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item(key = "entry_header") {
            LexoraDetailHeader(
                isBookmarked = entry.isBookmarked,
                onBack = onBack,
                onCopy = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Lexora", shareText))
                    Toast.makeText(context, R.string.detail_copied_toast, Toast.LENGTH_SHORT).show()
                },
                onShare = {
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    context.startActivity(Intent.createChooser(sendIntent, "Share via"))
                },
                onToggleBookmark = onToggleBookmark,
                backTestTag = "detail_back_button",
                copyTestTag = "detail_copy_button",
                shareTestTag = "detail_share_button",
                bookmarkTestTag = "detail_bookmark_button",
            ) {
                Surface(
                    color = meta.chipSurface,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, meta.chipBorder),
                ) {
                    Text(
                        text = EntryTypeFilter.displayLabelFor(entry.entryType),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = meta.chipText,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = entry.headword,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LexoraAudioPill(
                        label = "UK Audio",
                        isPrimary = true,
                        onClick = { speakIn(Locale.UK, "British English") },
                        modifier = Modifier.testTag("detail_uk_audio_button"),
                    )
                    LexoraAudioPill(
                        label = "US Audio",
                        isPrimary = false,
                        onClick = { speakIn(Locale.US, "American English") },
                        modifier = Modifier.testTag("detail_us_audio_button"),
                    )
                }
            }
        }

        // Meanings Card supporting numbered multi-senses (especially enriched phrasal verbs)
        item(key = "entry_meanings") {
            val senseBadge = if (displaySenses.size > 1) {
                "${displaySenses.size} Senses"
            } else {
                EntryTypeFilter.displayLabelFor(entry.entryType)
            }
            DetailCard(
                title = stringResource(R.string.word_detail_meanings),
                icon = Icons.Rounded.Lightbulb,
                badgeText = senseBadge,
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .padding(horizontal = 16.dp),
            ) {
                displaySenses.forEachIndexed { idx, sense ->
                    if (idx > 0) {
                        HorizontalDivider(
                            color = meta.dividerColor,
                            modifier = Modifier.padding(vertical = 14.dp),
                        )
                    }
                    Row(verticalAlignment = Alignment.Top) {
                        Box(
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(26.dp)
                                .background(MaterialTheme.colorScheme.primary, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "${idx + 1}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = sense.meaningBn,
                                style = banglaTextStyle(
                                    sizeSp = 21f,
                                    weight = FontWeight.Bold,
                                    scale = meta.textScale,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (sense.meaningEn.isNotBlank()) {
                                Spacer(modifier = Modifier.height(5.dp))
                                Text(
                                    text = sense.meaningEn,
                                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (!sense.example.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                LexoraExampleCallout(
                                    english = sense.example,
                                    bangla = null,
                                    highlightWord = if (exampleHighlighting) entry.headword else null,
                                )
                            }
                        }
                    }
                }

                if (remainingOtherMeanings.isNotEmpty()) {
                    HorizontalDivider(
                        color = meta.dividerColor,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                    Text(
                        text = stringResource(R.string.detail_other_meanings),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        remainingOtherMeanings.forEach { other ->
                            Text(
                                text = "• $other",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                if (remainingExamples.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        remainingExamples.forEach { ex ->
                            LexoraExampleCallout(
                                english = ex,
                                bangla = null,
                                highlightWord = if (exampleHighlighting) entry.headword else null,
                            )
                        }
                    }
                }
            }
        }

        // Similar / Related Expressions
        if (entry.similarExpressions.isNotEmpty()) {
            item(key = "entry_similar") {
                DetailCard(
                    title = stringResource(R.string.detail_similar),
                    icon = Icons.Rounded.SwapHoriz,
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .padding(horizontal = 16.dp),
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        entry.similarExpressions.forEach { sim ->
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("similar_expr_chip")
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onRelatedClick(sim) }
                                    .padding(vertical = 2.dp),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = meta.chipSurface,
                                    border = BorderStroke(1.dp, meta.chipBorder),
                                ) {
                                    Text(
                                        text = sim,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = meta.chipText,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Source & Reference
        item(key = "entry_source") {
            DetailCard(
                title = stringResource(R.string.detail_source_info),
                icon = Icons.Rounded.Info,
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .padding(horizontal = 16.dp),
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
                    if (entry.pvPages.isNotEmpty()) {
                        Text(
                            text = "Reference Page(s): ${entry.pvPages.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = "Entry ID: #${entry.id}  ·  Category: ${EntryTypeFilter.displayLabelFor(entry.entryType)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    )
                }
            }
        }

        // Explore More + Companion Footer
        item(key = "entry_explore") {
            LexoraExploreMoreBanner(
                onClick = onExploreMore,
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .padding(horizontal = 16.dp),
            )
        }

        item(key = "entry_footer") {
            LexoraCompanionFooter(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .padding(horizontal = 16.dp),
            )
        }
    }
}

@Composable
private fun DetailCard(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    badgeText: String? = null,
    content: @Composable () -> Unit,
) {
    val meta = LocalLexoraMeta.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (meta.isDark) 5.dp else 8.dp,
                shape = RoundedCornerShape(22.dp),
                ambientColor = LexoraPurple.copy(alpha = if (meta.isDark) 0.16f else 0.08f),
                spotColor = LexoraPurple.copy(alpha = if (meta.isDark) 0.18f else 0.10f),
            ),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, meta.dividerColor),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                if (!badgeText.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = meta.chipSurface,
                        border = BorderStroke(1.dp, meta.chipBorder),
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = meta.chipText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}
