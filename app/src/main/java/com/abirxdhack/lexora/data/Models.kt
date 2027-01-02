package com.abirxdhack.lexora.data

enum class ThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class ReadingSize(val key: String, val scale: Float) {
    COMPACT("compact", 0.90f),
    NORMAL("normal", 1.0f),
    LARGE("large", 1.15f);

    companion object {
        fun fromKey(key: String?): ReadingSize = entries.firstOrNull { it.key == key } ?: NORMAL
    }
}

enum class AudioAccent(val key: String, val label: String) {
    UK("uk", "UK"),
    US("us", "US");

    companion object {
        fun fromKey(key: String?): AudioAccent = entries.firstOrNull { it.key == key } ?: US
    }
}

enum class SearchDirection(val key: String, val pillLabel: String, val fullLabel: String) {
    BOTH("both", "EN ⇌ বাংলা", "English & বাংলা (Both)"),
    EN_TO_BN("en_bn", "EN → বাংলা", "English to বাংলা"),
    BN_TO_EN("bn_en", "বাংলা → EN", "বাংলা to English");

    companion object {
        fun fromKey(key: String?): SearchDirection = entries.firstOrNull { it.key == key } ?: BOTH
    }
}

enum class EntrySource(val key: String) {
    WORD("word"),
    IDIOM("idiom"),
    PREPOSITION("preposition");

    companion object {
        fun fromKey(key: String?): EntrySource = entries.firstOrNull { it.key == key } ?: IDIOM
    }
}

enum class EntryTypeFilter(val dbValue: String?, val label: String) {
    ALL(null, "All"),
    WORD("word", "Words"),
    IDIOM("idiom", "Idioms"),
    PHRASAL_VERB("phrasal_verb", "Phrasal Verbs"),
    PREPOSITION("preposition", "Prepositions"),
    PROVERB("proverb", "Proverbs"),
    PHRASE("phrase", "Phrases");

    companion object {
        fun displayLabelFor(rawType: String): String = when (rawType) {
            "idiom" -> "Idiom"
            "phrasal_verb" -> "Phrasal Verb"
            "proverb" -> "Proverb"
            "phrase" -> "Phrase"
            "word" -> "Word"
            "preposition" -> "Preposition"
            "appropriate_preposition" -> "Appropriate Preposition"
            "phrase_preposition" -> "Phrase Preposition"
            else -> rawType.replace('_', ' ').replaceFirstChar { it.uppercase() }
        }
    }
}

enum class PrepositionSubFilter(val dbValue: String?, val label: String) {
    ALL(null, "All Types"),
    APPROPRIATE("appropriate_preposition", "Appropriate"),
    SIMPLE("preposition", "Preposition"),
    PHRASE("phrase_preposition", "Phrase Prep"),
}

data class EntryRef(
    val source: EntrySource,
    val id: Int,
) {
    val uniqueKey: String get() = "${source.key}:$id"
}

enum class SavedTab {
    BOOKMARKS,
    HISTORY,
    FAVORITES,
}

data class DictionaryEntrySummary(
    val id: Int,
    val headword: String,
    val entryType: String,
    val meaningEn: String,
    val meaningBn: String,
    val firstLetter: String,
    val isBookmarked: Boolean = false,
    val source: EntrySource = EntrySource.IDIOM,
    val posLabel: String = "",
    val isFavorite: Boolean = false,
) {
    val uniqueKey: String get() = "${source.key}:$id"
    val ref: EntryRef get() = EntryRef(source, id)
}

data class EntrySense(
    val senseOrder: Int,
    val meaningEn: String,
    val meaningBn: String,
    val example: String? = null,
    val page: Int? = null,
)

data class DictionaryEntryDetail(
    val id: Int,
    val headword: String,
    val entryType: String,
    val meaningEn: String,
    val meaningBn: String,
    val otherMeanings: List<String>,
    val examples: List<String>,
    val similarExpressions: List<String>,
    val sources: List<String>,
    val pdfNumbers: List<Int>,
    val reviewStatus: String,
    val isBookmarked: Boolean,
    val senses: List<EntrySense> = emptyList(),
    val pvPages: List<Int> = emptyList(),
)

data class PrepositionSimilarItem(
    val expression: String,
    val meaningEn: String? = null,
)

data class PrepositionDetail(
    val id: Int,
    val expression: String,
    val prepType: String,
    val meaningEn: String,
    val meaningBn: String,
    val examples: List<String>,
    val similarItems: List<PrepositionSimilarItem>,
    val sources: List<String>,
    val reviewStatus: String,
    val isBookmarked: Boolean,
)

data class WordPronunciation(
    val ipa: String? = null,
    val ukIpa: String? = null,
    val usIpa: String? = null,
    val bangla: String? = null,
    val syllables: String? = null,
    val syllableCount: Int? = null,
) {
    val hasAny: Boolean
        get() = listOfNotNull(ipa, ukIpa, usIpa, bangla, syllables).any { it.isNotBlank() } ||
            (syllableCount != null && syllableCount > 0)
}

data class WordExample(
    val english: String,
    val bangla: String? = null,
)

data class WordMeaning(
    val id: Int,
    val partOfSpeech: String? = null,
    val banglaMeanings: List<String> = emptyList(),
    val englishDefinition: String? = null,
    val banglaDefinition: String? = null,
    val examples: List<WordExample> = emptyList(),
    val synonyms: List<String> = emptyList(),
    val antonyms: List<String> = emptyList(),
)

data class WordForms(
    val base: String? = null,
    val thirdPerson: String? = null,
    val past: String? = null,
    val pastParticiple: String? = null,
    val presentParticiple: String? = null,
    val relatedForms: List<String> = emptyList(),
) {
    val hasExtraForms: Boolean
        get() = listOfNotNull(thirdPerson, past, pastParticiple, presentParticiple).any { it.isNotBlank() } ||
            relatedForms.isNotEmpty()
}

data class WordEtymology(
    val origin: String? = null,
    val description: String? = null,
) {
    val hasAny: Boolean get() = !origin.isNullOrBlank() || !description.isNullOrBlank()
}

data class WordAudio(
    val uk: String? = null,
    val us: String? = null,
) {
    val hasAny: Boolean get() = !uk.isNullOrBlank() || !us.isNullOrBlank()
}

data class WordDetail(
    val id: Int,
    val word: String,
    val normalizedWord: String,
    val pronunciation: WordPronunciation,
    val partsOfSpeech: List<String>,
    val meanings: List<WordMeaning>,
    val wordForms: WordForms,
    val phrasalVerbs: List<String>,
    val idioms: List<String>,
    val etymology: WordEtymology,
    val audio: WordAudio,
    val isBookmarked: Boolean,
) {
    val allSynonyms: List<String>
        get() = meanings.flatMap { it.synonyms }.map { it.trim() }
            .filter { it.isNotEmpty() && !it.equals(word, ignoreCase = true) }
            .distinctBy { it.lowercase() }

    val allAntonyms: List<String>
        get() = meanings.flatMap { it.antonyms }.map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
}

sealed interface ActiveDetail {
    val ref: EntryRef

    data class Idiom(val detail: DictionaryEntryDetail) : ActiveDetail {
        override val ref: EntryRef = EntryRef(EntrySource.IDIOM, detail.id)
    }

    data class Word(val detail: WordDetail) : ActiveDetail {
        override val ref: EntryRef = EntryRef(EntrySource.WORD, detail.id)
    }

    data class Preposition(val detail: PrepositionDetail) : ActiveDetail {
        override val ref: EntryRef = EntryRef(EntrySource.PREPOSITION, detail.id)
    }
}

data class DatabaseStats(
    val totalEntries: Int = 0,
    val dictionaryWordsCount: Int = 0,
    val idiomDbCount: Int = 0,
    val idiomsCount: Int = 0,
    val phrasalVerbsCount: Int = 0,
    val proverbsCount: Int = 0,
    val phrasesCount: Int = 0,
    val prepositionsCount: Int = 0,
    val appropriatePrepositionsCount: Int = 0,
    val simplePrepositionsCount: Int = 0,
    val phrasePrepositionsCount: Int = 0,
    val totalSensesCount: Int = 0,
    val importedPartsCount: Int = 0,
    val totalOriginalWordsExpected: Int = 0,
    val schemaVersion: String = "2",
    val datasetScope: String = "idioms_and_phrasal_verbs_v2",
    val builtAtUtc: String = "",
    val sources: List<String> = emptyList(),
    val usingBundledSqlite: Boolean = true,
)

data class SearchResult(
    val entries: List<DictionaryEntrySummary>,
    val elapsedMs: Double,
    val usedFts: Boolean,
    val hasMore: Boolean = false,
)

data class HistoryItem(
    val entry: DictionaryEntrySummary,
    val viewedAt: Long,
)

data class DatabaseVerificationReport(
    val isHealthy: Boolean,
    val message: String,
    val verifiedAtMillis: Long,
)

