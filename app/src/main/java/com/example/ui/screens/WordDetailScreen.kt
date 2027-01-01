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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.SwapHoriz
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AudioAccent
import com.example.data.WordDetail
import com.example.ui.components.EntryTypeBadge
import com.example.ui.theme.LexoraPurple
import com.example.ui.theme.LexoraPurpleBright
import com.example.ui.theme.LexoraPurpleDeep
import com.example.ui.theme.LocalLexoraMeta
import com.example.ui.theme.banglaTextStyle
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordDetailScreen(
    word: WordDetail,
    defaultAccent: AudioAccent,
    onBack: () -> Unit,
    onToggleBookmark: () -> Unit,
    onRelatedClick: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val meta = LocalLexoraMeta.current
    val isDark = meta.isDark
    var ttsReady by remember { mutableStateOf(false) }

    val displayWord = remember(word.word) {
        val trimmed = word.word.trim()
        if (trimmed.length > 1 && trimmed == trimmed.uppercase(Locale.ROOT) && trimmed.any { it.isLetter() }) {
            trimmed.lowercase(Locale.ROOT).split(" ").joinToString(" ") { part ->
                part.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
            }
        } else {
            trimmed
        }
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
        tts.speak(displayWord, TextToSpeech.QUEUE_FLUSH, null, "lexora_word_${word.id}_${locale.country}")
    }

    val shareText = remember(word, displayWord) {
        buildString {
            appendLine(displayWord)
            word.pronunciation.ipa?.let { appendLine("Pronunciation: $it") }
            word.meanings.forEachIndexed { idx, m ->
                val pos = m.partOfSpeech?.takeIf { !it.equals("MORE", true) }?.let { "[$it] " } ?: ""
                if (m.banglaMeanings.isNotEmpty()) {
                    appendLine("${idx + 1}. $pos${m.banglaMeanings.joinToString(", ")}")
                }
                m.englishDefinition?.let { appendLine("   $it") }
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
        // Royal Purple Gradient Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = if (isDark) {
                            listOf(Color(0xFF1A0F3B), Color(0xFF33187A), Color(0xFF141126))
                        } else {
                            listOf(LexoraPurpleDeep, LexoraPurple, LexoraPurpleBright)
                        }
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
                        modifier = Modifier.testTag("word_detail_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.detail_back),
                            tint = Color.White,
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    IconButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Lexora", shareText))
                            Toast.makeText(context, R.string.detail_copied_toast, Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.testTag("word_detail_copy_button"),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = stringResource(R.string.detail_copy), tint = Color.White)
                    }
                    IconButton(
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share via"))
                        },
                        modifier = Modifier.testTag("word_detail_share_button"),
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = stringResource(R.string.detail_share), tint = Color.White)
                    }
                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier.testTag("word_detail_bookmark_button"),
                    ) {
                        Icon(
                            imageVector = if (word.isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = if (word.isBookmarked) stringResource(R.string.detail_bookmark_remove) else stringResource(R.string.detail_bookmark_add),
                            tint = if (word.isBookmarked) Color(0xFFFFD54F) else Color.White,
                        )
                    }
                }

                Column(modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 16.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        EntryTypeBadge(entryType = "word")
                        word.partsOfSpeech
                            .filter { !it.equals("MORE", ignoreCase = true) }
                            .take(4)
                            .forEach { pos ->
                                Surface(
                                    color = Color.White.copy(alpha = 0.18f),
                                    shape = RoundedCornerShape(50),
                                ) {
                                    Text(
                                        text = pos.lowercase(Locale.ROOT).replaceFirstChar { it.titlecase(Locale.ROOT) },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = displayWord,
                        style = MaterialTheme.typography.displaySmall.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        ),
                    )

                    if (word.pronunciation.hasAny) {
                        Spacer(modifier = Modifier.height(4.dp))
                        val pronLine = listOfNotNull(
                            word.pronunciation.ipa,
                            word.pronunciation.ukIpa?.let { "UK $it" },
                            word.pronunciation.usIpa?.let { "US $it" },
                            word.pronunciation.bangla,
                        ).distinct().joinToString("  ·  ")
                        Text(
                            text = pronLine,
                            style = banglaTextStyle(sizeSp = 14.5f, weight = FontWeight.Medium, scale = meta.textScale),
                            color = Color.White.copy(alpha = 0.88f),
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        WordAudioPill("UK Audio", onClick = { speakIn(Locale.UK, "British English") }, Modifier.testTag("word_uk_audio_button"))
                        WordAudioPill("US Audio", onClick = { speakIn(Locale.US, "American English") }, Modifier.testTag("word_us_audio_button"))
                    }
                }
            }
        }

        // Scrollable Word Detail Body (gracefully hides empty sections)
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Meanings grouped by Part of Speech
            word.meanings.forEachIndexed { idx, meaning ->
                val hasContent = meaning.banglaMeanings.isNotEmpty() ||
                    !meaning.englishDefinition.isNullOrBlank() ||
                    !meaning.banglaDefinition.isNullOrBlank() ||
                    meaning.examples.isNotEmpty()
                if (hasContent) {
                    item(key = "meaning_${meaning.id}_$idx") {
                        val posTitle = meaning.partOfSpeech
                            ?.takeIf { !it.equals("MORE", ignoreCase = true) }
                            ?.lowercase(Locale.ROOT)
                            ?.replaceFirstChar { it.titlecase(Locale.ROOT) }
                            ?: "Meaning"
                        val title = if (word.meanings.size > 1) "$posTitle · Sense ${idx + 1}" else stringResource(R.string.detail_bangla_meaning)

                        WordDetailCard(
                            title = title,
                            icon = Icons.AutoMirrored.Rounded.MenuBook,
                            modifier = Modifier.widthIn(max = 840.dp),
                        ) {
                            if (meaning.banglaMeanings.isNotEmpty()) {
                                Text(
                                    text = meaning.banglaMeanings.joinToString(", "),
                                    style = banglaTextStyle(sizeSp = 20f, weight = FontWeight.Bold, scale = meta.textScale),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            meaning.englishDefinition?.let { enDef ->
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = enDef,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            meaning.banglaDefinition?.let { bnDef ->
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = bnDef,
                                    style = banglaTextStyle(sizeSp = 15f, scale = meta.textScale),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (meaning.examples.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    meaning.examples.forEachIndexed { exIdx, ex ->
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.Top,
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(22.dp)
                                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f), CircleShape),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Text(
                                                        text = "${exIdx + 1}",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            color = MaterialTheme.colorScheme.primary,
                                                            fontWeight = FontWeight.Bold,
                                                        ),
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column {
                                                    Text(
                                                        text = ex.english,
                                                        style = MaterialTheme.typography.bodyLarge,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                    )
                                                    ex.bangla?.let { bn ->
                                                        Spacer(modifier = Modifier.height(3.dp))
                                                        Text(
                                                            text = bn,
                                                            style = banglaTextStyle(sizeSp = 14f, scale = meta.textScale),
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Synonyms
            if (word.allSynonyms.isNotEmpty()) {
                item(key = "synonyms") {
                    WordDetailCard(
                        title = "Synonyms",
                        icon = Icons.Rounded.SwapHoriz,
                        modifier = Modifier.widthIn(max = 840.dp),
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            word.allSynonyms.take(24).forEach { syn ->
                                FilledTonalButton(
                                    onClick = { onRelatedClick(syn) },
                                    modifier = Modifier.testTag("synonym_chip"),
                                ) {
                                    Text(syn)
                                }
                            }
                        }
                    }
                }
            }

            // Antonyms
            if (word.allAntonyms.isNotEmpty()) {
                item(key = "antonyms") {
                    WordDetailCard(
                        title = "Antonyms",
                        icon = Icons.Rounded.SwapHoriz,
                        accentColor = MaterialTheme.colorScheme.error,
                        modifier = Modifier.widthIn(max = 840.dp),
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            word.allAntonyms.take(20).forEach { ant ->
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clickable { onRelatedClick(ant) },
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = ant,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Word Forms
            if (word.wordForms.hasExtraForms) {
                item(key = "word_forms") {
                    WordDetailCard(
                        title = "Word Forms",
                        icon = Icons.Rounded.Spellcheck,
                        modifier = Modifier.widthIn(max = 840.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            word.wordForms.thirdPerson?.let { WordFormRow("3rd Person", it) }
                            word.wordForms.past?.let { WordFormRow("Past Tense", it) }
                            word.wordForms.pastParticiple?.let { WordFormRow("Past Participle", it) }
                            word.wordForms.presentParticiple?.let { WordFormRow("Present Participle", it) }
                            if (word.wordForms.relatedForms.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    word.wordForms.relatedForms.forEach { rf ->
                                        FilledTonalButton(onClick = { onRelatedClick(rf) }) { Text(rf) }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Related Phrasal Verbs
            if (word.phrasalVerbs.isNotEmpty()) {
                item(key = "phrasal_verbs") {
                    WordDetailCard(
                        title = "Related Phrasal Verbs",
                        icon = Icons.Rounded.FormatListBulleted,
                        modifier = Modifier.widthIn(max = 840.dp),
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            word.phrasalVerbs.forEach { pv ->
                                FilledTonalButton(onClick = { onRelatedClick(pv) }) { Text(pv) }
                            }
                        }
                    }
                }
            }

            // Related Idioms
            if (word.idioms.isNotEmpty()) {
                item(key = "idioms") {
                    WordDetailCard(
                        title = "Related Idioms",
                        icon = Icons.Rounded.FormatListBulleted,
                        modifier = Modifier.widthIn(max = 840.dp),
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            word.idioms.forEach { idm ->
                                FilledTonalButton(onClick = { onRelatedClick(idm) }) { Text(idm) }
                            }
                        }
                    }
                }
            }

            // Etymology
            if (word.etymology.hasAny) {
                item(key = "etymology") {
                    WordDetailCard(
                        title = "Etymology",
                        icon = Icons.Rounded.HistoryEdu,
                        modifier = Modifier.widthIn(max = 840.dp),
                    ) {
                        word.etymology.origin?.let {
                            Text(
                                text = "Origin: $it",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        word.etymology.description?.let {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WordFormRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun WordAudioPill(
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
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(19.dp),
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
private fun WordDetailCard(
    title: String,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    icon: ImageVector? = null,
    content: @Composable () -> Unit,
) {
    val isDark = LocalLexoraMeta.current.isDark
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
