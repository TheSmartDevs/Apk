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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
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
import com.abirxdhack.lexora.data.EntryTypeFilter
import com.abirxdhack.lexora.data.PrepositionDetail
import com.abirxdhack.lexora.ui.components.LexoraAudioPill
import com.abirxdhack.lexora.ui.components.LexoraCompanionFooter
import com.abirxdhack.lexora.ui.components.LexoraDetailHeader
import com.abirxdhack.lexora.ui.components.LexoraExampleCallout
import com.abirxdhack.lexora.ui.components.LexoraExploreMoreBanner
import com.abirxdhack.lexora.ui.theme.LexoraPurple
import com.abirxdhack.lexora.ui.theme.LocalLexoraMeta
import com.abirxdhack.lexora.ui.theme.banglaTextStyle
import java.util.Locale

@Composable
fun PrepositionDetailScreen(
    preposition: PrepositionDetail,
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
        tts.speak(
            preposition.expression,
            TextToSpeech.QUEUE_FLUSH,
            null,
            "lexora_prep_${preposition.id}_${locale.country}",
        )
    }

    androidx.compose.runtime.LaunchedEffect(preposition.id, ttsReady, autoPronunciation) {
        if (autoPronunciation && ttsReady) {
            val locale = if (defaultAccent == AudioAccent.UK) Locale.UK else Locale.US
            speakIn(locale, if (defaultAccent == AudioAccent.UK) "British English" else "American English")
        }
    }

    val shareText = remember(preposition) {
        buildString {
            appendLine(preposition.expression)
            appendLine("Type: ${EntryTypeFilter.displayLabelFor(preposition.prepType)}")
            appendLine("বাংলা অর্থ: ${preposition.meaningBn}")
            appendLine("Meaning: ${preposition.meaningEn}")
            if (preposition.examples.isNotEmpty()) {
                appendLine()
                appendLine("Examples:")
                preposition.examples.forEachIndexed { idx, ex -> appendLine("${idx + 1}. $ex") }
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
        item(key = "prep_header") {
            LexoraDetailHeader(
                isBookmarked = preposition.isBookmarked,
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
                backTestTag = "prep_detail_back_button",
                copyTestTag = "prep_detail_copy_button",
                shareTestTag = "prep_detail_share_button",
                bookmarkTestTag = "prep_detail_bookmark_button",
            ) {
                Surface(
                    color = meta.chipSurface,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, meta.chipBorder),
                ) {
                    Text(
                        text = EntryTypeFilter.displayLabelFor(preposition.prepType),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = meta.chipText,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = preposition.expression,
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LexoraAudioPill(
                        label = "UK Audio",
                        isPrimary = true,
                        onClick = { speakIn(Locale.UK, "British English") },
                        modifier = Modifier.testTag("prep_uk_audio_button"),
                    )
                    LexoraAudioPill(
                        label = "US Audio",
                        isPrimary = false,
                        onClick = { speakIn(Locale.US, "American English") },
                        modifier = Modifier.testTag("prep_us_audio_button"),
                    )
                }
            }
        }

        // Meaning & Usage Examples
        item(key = "prep_meanings") {
            PrepDetailCard(
                title = stringResource(R.string.word_detail_meanings),
                icon = Icons.Rounded.Lightbulb,
                badgeText = EntryTypeFilter.displayLabelFor(preposition.prepType),
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .padding(horizontal = 16.dp),
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Box(
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(26.dp)
                            .background(MaterialTheme.colorScheme.primary, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "1",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = preposition.meaningBn,
                            style = banglaTextStyle(
                                sizeSp = 21f,
                                weight = FontWeight.Bold,
                                scale = meta.textScale,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (preposition.meaningEn.isNotBlank()) {
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(
                                text = preposition.meaningEn,
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                if (preposition.examples.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        preposition.examples.forEach { ex ->
                            LexoraExampleCallout(
                                english = ex,
                                bangla = null,
                                highlightWord = if (exampleHighlighting) preposition.expression else null,
                            )
                        }
                    }
                }
            }
        }

        // Similar Prepositions (expression + optional English meaning gloss)
        if (preposition.similarItems.isNotEmpty()) {
            item(key = "prep_similar") {
                PrepDetailCard(
                    title = stringResource(R.string.detail_similar_prepositions),
                    icon = Icons.Rounded.SwapHoriz,
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .padding(horizontal = 16.dp),
                ) {
                    Column {
                        preposition.similarItems.forEachIndexed { idx, sim ->
                            if (idx > 0) {
                                HorizontalDivider(
                                    color = meta.dividerColor.copy(alpha = 0.7f),
                                    modifier = Modifier.padding(vertical = 4.dp),
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("prep_similar_item_$idx")
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onRelatedClick(sim.expression) }
                                    .padding(horizontal = 6.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = sim.expression,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    if (!sim.meaningEn.isNullOrBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = sim.meaningEn,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = "Open ${sim.expression}",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Source & Reference
        item(key = "prep_source") {
            PrepDetailCard(
                title = stringResource(R.string.detail_source_info),
                icon = Icons.Rounded.Info,
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .padding(horizontal = 16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    preposition.sources.forEach { src ->
                        Text(
                            text = "Source: $src",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = "Entry ID: #${preposition.id}  ·  Category: ${EntryTypeFilter.displayLabelFor(preposition.prepType)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    )
                }
            }
        }

        item(key = "prep_explore") {
            LexoraExploreMoreBanner(
                onClick = onExploreMore,
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .padding(horizontal = 16.dp),
            )
        }

        item(key = "prep_footer") {
            LexoraCompanionFooter(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .padding(horizontal = 16.dp),
            )
        }
    }
}

@Composable
private fun PrepDetailCard(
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
