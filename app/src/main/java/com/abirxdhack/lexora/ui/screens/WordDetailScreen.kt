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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VisibilityOff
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abirxdhack.lexora.R
import com.abirxdhack.lexora.data.AudioAccent
import com.abirxdhack.lexora.data.WordDetail
import com.abirxdhack.lexora.data.WordMeaning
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
fun WordDetailScreen(
    word: WordDetail,
    defaultAccent: AudioAccent,
    onBack: () -> Unit,
    onToggleBookmark: () -> Unit,
    onRelatedClick: (String) -> Unit,
    onExpressionClick: (String) -> Unit = onRelatedClick,
    onExploreMore: () -> Unit = {},
    autoPronunciation: Boolean = false,
    exampleHighlighting: Boolean = true,
    hapticFeedback: Boolean = true,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val meta = LocalLexoraMeta.current
    var ttsReady by remember { mutableStateOf(false) }

    val displayWord = remember(word.word) { formatHeadword(word.word) }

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

    androidx.compose.runtime.LaunchedEffect(word.id, ttsReady, autoPronunciation) {
        if (autoPronunciation && ttsReady) {
            val locale = if (defaultAccent == AudioAccent.UK) Locale.UK else Locale.US
            speakIn(locale, if (defaultAccent == AudioAccent.UK) "British English" else "American English")
        }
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

    val visiblePosTags = remember(word.partsOfSpeech) {
        word.partsOfSpeech
            .filter { it.isNotBlank() && !it.equals("MORE", ignoreCase = true) }
            .distinctBy { it.lowercase(Locale.ROOT) }
            .take(3)
            .map { formatPosTitle(it) }
    }

    val meaningfulSenses = remember(word.meanings) {
        word.meanings.filter { m ->
            m.banglaMeanings.isNotEmpty() ||
                !m.englishDefinition.isNullOrBlank() ||
                !m.banglaDefinition.isNullOrBlank() ||
                m.examples.isNotEmpty()
        }
    }

    val headerPronLine = remember(word.pronunciation) {
        val parts = mutableListOf<String>()
        val mainIpa = word.pronunciation.ipa ?: word.pronunciation.ukIpa ?: word.pronunciation.usIpa
        if (!mainIpa.isNullOrBlank()) parts.add(mainIpa)
        val syllableStr = when {
            word.pronunciation.syllableCount != null && word.pronunciation.syllableCount > 0 -> {
                val n = word.pronunciation.syllableCount
                "$n ${if (n == 1) "syllable" else "syllables"}"
            }
            !word.pronunciation.syllables.isNullOrBlank() -> word.pronunciation.syllables
            else -> null
        }
        if (!syllableStr.isNullOrBlank()) parts.add(syllableStr)
        if (!word.pronunciation.bangla.isNullOrBlank()) parts.add(word.pronunciation.bangla)
        parts.joinToString("  •  ")
    }

    val hasDetailedPronCard = remember(word.pronunciation) {
        val distinctIpas = listOfNotNull(
            word.pronunciation.ipa,
            word.pronunciation.ukIpa,
            word.pronunciation.usIpa,
        ).distinct()
        distinctIpas.size > 1 || (!word.pronunciation.syllables.isNullOrBlank() && word.pronunciation.syllableCount != null)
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
        // 1. Atmospheric Header (Back, Lexora Branding, Copy, Share, Bookmark, Word Title, POS, IPA, UK/US Audio)
        item(key = "word_header") {
            LexoraDetailHeader(
                isBookmarked = word.isBookmarked,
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
                backTestTag = "word_detail_back_button",
                copyTestTag = "word_detail_copy_button",
                shareTestTag = "word_detail_share_button",
                bookmarkTestTag = "word_detail_bookmark_button",
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = displayWord,
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    visiblePosTags.forEach { pos ->
                        Surface(
                            color = meta.chipSurface,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, meta.chipBorder),
                        ) {
                            Text(
                                text = pos,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = meta.chipText,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                maxLines = 1,
                            )
                        }
                    }
                }

                if (headerPronLine.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = headerPronLine,
                        style = banglaTextStyle(sizeSp = 15f, weight = FontWeight.Medium, scale = meta.textScale),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LexoraAudioPill(
                        label = "UK Audio",
                        isPrimary = true,
                        onClick = { speakIn(Locale.UK, "British English") },
                        modifier = Modifier.testTag("word_uk_audio_button"),
                    )
                    LexoraAudioPill(
                        label = "US Audio",
                        isPrimary = false,
                        onClick = { speakIn(Locale.US, "American English") },
                        modifier = Modifier.testTag("word_us_audio_button"),
                    )
                }
            }
        }

        // 2. Meanings Card (Independent numbered senses with POS, Bengali meanings, English definition & Example callout)
        if (meaningfulSenses.isNotEmpty()) {
            item(key = "meanings_card") {
                MeaningsCollectionCard(
                    meanings = meaningfulSenses,
                    highlightWord = if (exampleHighlighting) displayWord else "",
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .padding(horizontal = 16.dp),
                )
            }
        }

        // 3. Synonyms & Antonyms (Side-by-side 2-column row when both present, just like reference)
        val synonyms = word.allSynonyms
        val antonyms = word.allAntonyms
        if (synonyms.isNotEmpty() || antonyms.isNotEmpty()) {
            item(key = "synonyms_antonyms") {
                BoxWithConstraints(
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    val sideBySide = synonyms.isNotEmpty() && antonyms.isNotEmpty() && maxWidth >= 320.dp
                    if (sideBySide) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            VocabularyChipCard(
                                title = stringResource(R.string.word_detail_synonyms),
                                icon = Icons.Rounded.SwapHoriz,
                                items = synonyms,
                                chipTag = "synonym_chip",
                                onChipClick = onRelatedClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            )
                            VocabularyChipCard(
                                title = stringResource(R.string.word_detail_antonyms),
                                icon = Icons.Rounded.VisibilityOff,
                                items = antonyms,
                                chipTag = "antonym_chip",
                                onChipClick = onRelatedClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (synonyms.isNotEmpty()) {
                                VocabularyChipCard(
                                    title = stringResource(R.string.word_detail_synonyms),
                                    icon = Icons.Rounded.SwapHoriz,
                                    items = synonyms,
                                    chipTag = "synonym_chip",
                                    onChipClick = onRelatedClick,
                                )
                            }
                            if (antonyms.isNotEmpty()) {
                                VocabularyChipCard(
                                    title = stringResource(R.string.word_detail_antonyms),
                                    icon = Icons.Rounded.VisibilityOff,
                                    items = antonyms,
                                    chipTag = "antonym_chip",
                                    onChipClick = onRelatedClick,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Word Forms & Phrasal Verbs (Side-by-side 2-column row when both present, just like reference)
        val hasWordForms = word.wordForms.hasExtraForms
        val hasPhrasalVerbs = word.phrasalVerbs.isNotEmpty()
        if (hasWordForms || hasPhrasalVerbs) {
            item(key = "forms_phrasal") {
                BoxWithConstraints(
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    val sideBySide = hasWordForms && hasPhrasalVerbs && maxWidth >= 320.dp
                    if (sideBySide) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            WordFormsSectionCard(
                                wordForms = word.wordForms,
                                onFormClick = onRelatedClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            )
                            PhrasalVerbsSectionCard(
                                phrasalVerbs = word.phrasalVerbs,
                                onPhraseClick = onExpressionClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (hasWordForms) {
                                WordFormsSectionCard(
                                    wordForms = word.wordForms,
                                    onFormClick = onRelatedClick,
                                )
                            }
                            if (hasPhrasalVerbs) {
                                PhrasalVerbsSectionCard(
                                    phrasalVerbs = word.phrasalVerbs,
                                    onPhraseClick = onExpressionClick,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Related Idioms
        if (word.idioms.isNotEmpty()) {
            item(key = "idioms") {
                VocabularyChipCard(
                    title = stringResource(R.string.word_detail_idioms),
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    items = word.idioms,
                    chipTag = "word_idiom_chip",
                    onChipClick = onExpressionClick,
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .padding(horizontal = 16.dp),
                )
            }
        }

        // 6. Detailed Pronunciation (when separate UK/US IPA or syllable breakdown exists)
        if (hasDetailedPronCard) {
            item(key = "pronunciation_details") {
                DetailSectionSurface(
                    title = stringResource(R.string.word_detail_pronunciation),
                    icon = Icons.Rounded.RecordVoiceOver,
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .padding(horizontal = 16.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        word.pronunciation.ukIpa?.let { PronunciationRow("UK IPA", it) }
                        word.pronunciation.usIpa?.let { PronunciationRow("US IPA", it) }
                        word.pronunciation.syllables?.let { PronunciationRow("Syllables", it) }
                        word.pronunciation.bangla?.let { PronunciationRow("Bengali Guide", it, isBangla = true) }
                    }
                }
            }
        }

        // 7. Etymology
        if (word.etymology.hasAny) {
            item(key = "etymology") {
                DetailSectionSurface(
                    title = stringResource(R.string.word_detail_etymology),
                    icon = Icons.Rounded.HistoryEdu,
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .padding(horizontal = 16.dp),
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

        // 8. Explore More Banner
        item(key = "explore_more") {
            LexoraExploreMoreBanner(
                onClick = onExploreMore,
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .padding(horizontal = 16.dp),
            )
        }

        // 9. Lexora Companion Footer Pill
        item(key = "companion_footer") {
            LexoraCompanionFooter(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .padding(horizontal = 16.dp),
            )
        }
    }
}

@Composable
private fun MeaningsCollectionCard(
    meanings: List<WordMeaning>,
    highlightWord: String,
    modifier: Modifier = Modifier,
) {
    val meta = LocalLexoraMeta.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (meta.isDark) 6.dp else 10.dp,
                shape = RoundedCornerShape(22.dp),
                ambientColor = LexoraPurple.copy(alpha = if (meta.isDark) 0.18f else 0.08f),
                spotColor = LexoraPurple.copy(alpha = if (meta.isDark) 0.20f else 0.10f),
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
                Icon(
                    imageVector = Icons.Rounded.Lightbulb,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.word_detail_meanings),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = meta.chipSurface,
                    border = BorderStroke(1.dp, meta.chipBorder),
                ) {
                    val count = meanings.size
                    Text(
                        text = "$count ${if (count == 1) "Sense" else "Senses"}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = meta.chipText,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            meanings.forEachIndexed { idx, meaning ->
                if (idx > 0) {
                    HorizontalDivider(
                        color = meta.dividerColor,
                        modifier = Modifier.padding(vertical = 14.dp),
                    )
                }
                SenseItemBlock(
                    senseNumber = idx + 1,
                    meaning = meaning,
                    highlightWord = highlightWord,
                )
            }
        }
    }
}

@Composable
private fun SenseItemBlock(
    senseNumber: Int,
    meaning: WordMeaning,
    highlightWord: String,
) {
    val meta = LocalLexoraMeta.current
    val posLabel = meaning.partOfSpeech
        ?.takeIf { it.isNotBlank() && !it.equals("MORE", ignoreCase = true) }
        ?.let { formatPosTitle(it) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .padding(top = 2.dp)
                .size(26.dp)
                .background(MaterialTheme.colorScheme.primary, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "$senseNumber",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            if (!posLabel.isNullOrBlank()) {
                Text(
                    text = posLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.height(3.dp))
            }

            if (meaning.banglaMeanings.isNotEmpty()) {
                Text(
                    text = meaning.banglaMeanings.joinToString(", "),
                    style = banglaTextStyle(
                        sizeSp = 20.5f,
                        weight = FontWeight.Bold,
                        scale = meta.textScale,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            meaning.englishDefinition?.let { enDef ->
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = enDef,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            meaning.banglaDefinition?.let { bnDef ->
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = bnDef,
                    style = banglaTextStyle(sizeSp = 14.5f, scale = meta.textScale),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (meaning.examples.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    meaning.examples.forEach { ex ->
                        LexoraExampleCallout(
                            english = ex.english,
                            bangla = ex.bangla,
                            highlightWord = highlightWord,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VocabularyChipCard(
    title: String,
    icon: ImageVector,
    items: List<String>,
    chipTag: String,
    onChipClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val meta = LocalLexoraMeta.current
    var expanded by remember(items) { mutableStateOf(false) }
    val defaultCap = 8
    val visibleItems = if (expanded || items.size <= defaultCap) items else items.take(defaultCap)

    DetailSectionSurface(
        title = title,
        icon = icon,
        modifier = modifier,
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            visibleItems.forEach { wordItem ->
                InteractiveWordPill(
                    text = formatHeadword(wordItem),
                    onClick = { onChipClick(wordItem) },
                    modifier = Modifier.testTag(chipTag),
                )
            }
            if (items.size > defaultCap) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, meta.chipBorder),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .clickable { expanded = !expanded },
                ) {
                    Text(
                        text = if (expanded) "Show less" else "+${items.size - defaultCap} more",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun InteractiveWordPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val meta = LocalLexoraMeta.current
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = meta.chipSurface,
            border = BorderStroke(1.dp, meta.chipBorder),
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = meta.chipText,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WordFormsSectionCard(
    wordForms: com.abirxdhack.lexora.data.WordForms,
    onFormClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    DetailSectionSurface(
        title = stringResource(R.string.word_detail_word_forms),
        icon = Icons.Rounded.Extension,
        modifier = modifier,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            wordForms.thirdPerson?.let {
                WordFormArrowRow(label = "3rd Person", formWord = it, onClick = { onFormClick(it) })
            }
            wordForms.past?.let {
                WordFormArrowRow(label = "Past Tense", formWord = it, onClick = { onFormClick(it) })
            }
            wordForms.pastParticiple?.let {
                WordFormArrowRow(label = "Past Part.", formWord = it, onClick = { onFormClick(it) })
            }
            wordForms.presentParticiple?.let {
                WordFormArrowRow(label = "Present Part.", formWord = it, onClick = { onFormClick(it) })
            }
            wordForms.relatedForms.take(6).forEach { rawForm ->
                val (label, targetWord) = parseRelatedFormLabel(rawForm)
                WordFormArrowRow(
                    label = label,
                    formWord = targetWord,
                    onClick = { onFormClick(targetWord) },
                )
            }
        }
    }
}

@Composable
private fun WordFormArrowRow(
    label: String,
    formWord: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(0.42f, fill = false),
        )
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.size(13.dp),
        )
        Box(modifier = Modifier.weight(0.58f), contentAlignment = Alignment.CenterEnd) {
            InteractiveWordPill(
                text = formatHeadword(formWord),
                onClick = onClick,
            )
        }
    }
}

@Composable
private fun PhrasalVerbsSectionCard(
    phrasalVerbs: List<String>,
    onPhraseClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val meta = LocalLexoraMeta.current
    DetailSectionSurface(
        title = stringResource(R.string.word_detail_phrasal_verbs),
        icon = Icons.Rounded.Bolt,
        modifier = modifier,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            phrasalVerbs.take(6).forEachIndexed { idx, rawPv ->
                val (phrase, meaning) = parsePhraseAndGloss(rawPv)
                if (idx > 0) {
                    HorizontalDivider(color = meta.dividerColor.copy(alpha = 0.7f))
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onPhraseClick(phrase) }
                        .padding(vertical = 4.dp),
                ) {
                    Text(
                        text = phrase,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!meaning.isNullOrBlank()) {
                        Text(
                            text = meaning,
                            style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailSectionSurface(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val meta = LocalLexoraMeta.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (meta.isDark) 5.dp else 8.dp,
                shape = RoundedCornerShape(20.dp),
                ambientColor = LexoraPurple.copy(alpha = if (meta.isDark) 0.16f else 0.07f),
                spotColor = LexoraPurple.copy(alpha = if (meta.isDark) 0.18f else 0.09f),
            ),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, meta.dividerColor),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun PronunciationRow(label: String, value: String, isBangla: Boolean = false) {
    val meta = LocalLexoraMeta.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = if (isBangla) {
                banglaTextStyle(sizeSp = 14.5f, weight = FontWeight.SemiBold, scale = meta.textScale)
            } else {
                MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
            },
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

private fun formatHeadword(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.length <= 1) return trimmed
    return if (trimmed == trimmed.uppercase(Locale.ROOT) && trimmed.any { it.isLetter() }) {
        trimmed.lowercase(Locale.ROOT).split(" ").joinToString(" ") { part ->
            part.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
        }
    } else {
        trimmed
    }
}

private fun formatPosTitle(raw: String): String =
    raw.trim().lowercase(Locale.ROOT).replaceFirstChar { it.titlecase(Locale.ROOT) }

private fun parseRelatedFormLabel(raw: String): Pair<String, String> {
    val clean = raw.trim()
    val colonIdx = clean.indexOf(':')
    if (colonIdx in 2..18) {
        val left = clean.substring(0, colonIdx).trim()
        val right = clean.substring(colonIdx + 1).trim()
        if (right.isNotEmpty()) return formatPosTitle(left) to right
    }
    val openParen = clean.indexOf('(')
    val closeParen = clean.indexOf(')')
    if (openParen > 0 && closeParen > openParen) {
        val wordPart = clean.substring(0, openParen).trim()
        val posPart = clean.substring(openParen + 1, closeParen).trim()
        if (wordPart.isNotEmpty() && posPart.isNotEmpty()) return formatPosTitle(posPart) to wordPart
    }
    return "Form" to clean
}

private fun parsePhraseAndGloss(raw: String): Pair<String, String?> {
    val separators = listOf(" — ", " - ", ": ")
    for (sep in separators) {
        val idx = raw.indexOf(sep)
        if (idx > 0) {
            return raw.substring(0, idx).trim() to raw.substring(idx + sep.length).trim().takeIf { it.isNotEmpty() }
        }
    }
    return raw.trim() to null
}
