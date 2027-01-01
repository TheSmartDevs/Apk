package com.example.data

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

enum class SearchDirection(val key: String, val pillLabel: String, val fullLabel: String) {
    BOTH("both", "EN ⇌ বাংলা", "English & বাংলা (Both)"),
    EN_TO_BN("en_bn", "EN → বাংলা", "English to বাংলা"),
    BN_TO_EN("bn_en", "বাংলা → EN", "বাংলা to English");

    companion object {
        fun fromKey(key: String?): SearchDirection = entries.firstOrNull { it.key == key } ?: BOTH
    }
}

enum class EntryTypeFilter(val dbValue: String?, val label: String) {
    ALL(null, "All"),
    IDIOM("idiom", "Idioms"),
    PHRASAL_VERB("phrasal_verb", "Phrasal Verbs"),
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
            else -> rawType.replace('_', ' ').replaceFirstChar { it.uppercase() }
        }
    }
}

data class DictionaryEntrySummary(
    val id: Int,
    val headword: String,
    val entryType: String,
    val meaningEn: String,
    val meaningBn: String,
    val firstLetter: String,
    val isBookmarked: Boolean = false,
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
)

data class DatabaseStats(
    val totalEntries: Int = 0,
    val idiomsCount: Int = 0,
    val phrasalVerbsCount: Int = 0,
    val proverbsCount: Int = 0,
    val phrasesCount: Int = 0,
    val schemaVersion: String = "1",
    val datasetScope: String = "idioms_v1",
    val builtAtUtc: String = "",
    val sources: List<String> = emptyList(),
)

data class SearchResult(
    val entries: List<DictionaryEntrySummary>,
    val elapsedMs: Double,
    val usedFts: Boolean,
)

data class HistoryItem(
    val entry: DictionaryEntrySummary,
    val viewedAt: Long,
)
