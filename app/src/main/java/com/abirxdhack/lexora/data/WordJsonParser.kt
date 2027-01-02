package com.abirxdhack.lexora.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * Losslessly parses a complete word record JSON object stored in `dictionary.db.words.raw_json`
 * into typed Kotlin models for the Word Detail page. Never invents missing fields.
 */
object WordJsonParser {

    fun parse(rawJson: String, isBookmarked: Boolean): WordDetail {
        val obj = JSONObject(rawJson)

        val pronObj = obj.optJSONObject("pronunciation")
        val rawSyllablesArr = pronObj?.optJSONArray("syllables") ?: obj.optJSONArray("syllables")
        val parsedSyllablesList = rawSyllablesArr.toNonBlankStringList()
        val parsedSyllablesText = if (parsedSyllablesList.isNotEmpty()) {
            parsedSyllablesList.joinToString(" · ")
        } else {
            pronObj.optNonBlankString("syllables") ?: obj.optNonBlankString("syllables")
        }
        val rawSyllableCount = when {
            pronObj != null && pronObj.optInt("syllable_count", 0) > 0 -> pronObj.optInt("syllable_count", 0)
            obj.optInt("syllable_count", 0) > 0 -> obj.optInt("syllable_count", 0)
            parsedSyllablesList.isNotEmpty() -> parsedSyllablesList.size
            else -> null
        }

        val pronunciation = WordPronunciation(
            ipa = pronObj.optNonBlankString("ipa"),
            ukIpa = pronObj.optNonBlankString("uk_ipa"),
            usIpa = pronObj.optNonBlankString("us_ipa"),
            bangla = pronObj.optNonBlankString("bangla"),
            syllables = parsedSyllablesText,
            syllableCount = rawSyllableCount,
        )

        val partsOfSpeech = obj.optJSONArray("parts_of_speech").toNonBlankStringList()

        val meanings = mutableListOf<WordMeaning>()
        val meaningsArr = obj.optJSONArray("meanings")
        if (meaningsArr != null) {
            for (i in 0 until meaningsArr.length()) {
                val mObj = meaningsArr.optJSONObject(i) ?: continue
                val examples = mutableListOf<WordExample>()
                val exArr = mObj.optJSONArray("examples")
                if (exArr != null) {
                    for (j in 0 until exArr.length()) {
                        when (val item = exArr.opt(j)) {
                            is JSONObject -> {
                                val en = item.optNonBlankString("english")
                                val bn = item.optNonBlankString("bangla")
                                if (en != null) {
                                    examples.add(WordExample(english = en, bangla = bn))
                                }
                            }
                            is String -> {
                                if (item.isNotBlank()) {
                                    examples.add(WordExample(english = item.trim()))
                                }
                            }
                        }
                    }
                }

                meanings.add(
                    WordMeaning(
                        id = mObj.optInt("id", i + 1),
                        partOfSpeech = mObj.optNonBlankString("part_of_speech"),
                        banglaMeanings = mObj.optJSONArray("bangla_meanings").toNonBlankStringList(),
                        englishDefinition = mObj.optNonBlankString("english_definition"),
                        banglaDefinition = mObj.optNonBlankString("bangla_definition"),
                        examples = examples,
                        synonyms = mObj.optJSONArray("synonyms").toNonBlankStringList(),
                        antonyms = mObj.optJSONArray("antonyms").toNonBlankStringList(),
                    )
                )
            }
        }

        val wfObj = obj.optJSONObject("word_forms")
        val wordForms = WordForms(
            base = wfObj.optNonBlankString("base"),
            thirdPerson = wfObj.optNonBlankString("third_person"),
            past = wfObj.optNonBlankString("past"),
            pastParticiple = wfObj.optNonBlankString("past_participle"),
            presentParticiple = wfObj.optNonBlankString("present_participle"),
            relatedForms = wfObj?.optJSONArray("related_forms").toNonBlankStringList(),
        )

        val etymObj = obj.optJSONObject("etymology")
        val etymology = WordEtymology(
            origin = etymObj.optNonBlankString("origin"),
            description = etymObj.optNonBlankString("description"),
        )

        val audioObj = obj.optJSONObject("audio")
        val audio = WordAudio(
            uk = audioObj.optNonBlankString("uk"),
            us = audioObj.optNonBlankString("us"),
        )

        return WordDetail(
            id = obj.getInt("id"),
            word = obj.getString("word"),
            normalizedWord = obj.optString("normalized_word", obj.getString("word").lowercase()),
            pronunciation = pronunciation,
            partsOfSpeech = partsOfSpeech,
            meanings = meanings,
            wordForms = wordForms,
            phrasalVerbs = obj.optJSONArray("phrasal_verbs").toNonBlankTextList(),
            idioms = obj.optJSONArray("idioms").toNonBlankTextList(),
            etymology = etymology,
            audio = audio,
            isBookmarked = isBookmarked,
        )
    }

    private fun JSONObject?.optNonBlankString(key: String): String? {
        if (this == null || isNull(key)) return null
        val value = opt(key)?.toString()?.trim() ?: return null
        return value.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
    }

    private fun JSONArray?.toNonBlankStringList(): List<String> {
        if (this == null) return emptyList()
        val result = mutableListOf<String>()
        for (i in 0 until length()) {
            if (isNull(i)) continue
            val s = opt(i)?.toString()?.trim() ?: continue
            if (s.isNotEmpty() && !s.equals("null", ignoreCase = true)) {
                result.add(s)
            }
        }
        return result
    }

    private fun JSONArray?.toNonBlankTextList(): List<String> {
        if (this == null) return emptyList()
        val result = mutableListOf<String>()
        for (i in 0 until length()) {
            when (val item = opt(i)) {
                is String -> item.trim().takeIf { it.isNotEmpty() }?.let(result::add)
                is JSONObject -> {
                    val label = item.optNonBlankString("phrase")
                        ?: item.optNonBlankString("word")
                        ?: item.optNonBlankString("title")
                        ?: item.optNonBlankString("text")
                    if (label != null) result.add(label)
                }
            }
        }
        return result
    }
}
