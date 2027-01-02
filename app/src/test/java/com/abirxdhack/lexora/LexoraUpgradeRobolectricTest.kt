package com.abirxdhack.lexora

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteFullException
import com.abirxdhack.lexora.data.AudioAccent
import com.abirxdhack.lexora.data.DatabaseStats
import com.abirxdhack.lexora.data.DatabaseStorageGuard
import com.abirxdhack.lexora.data.DictionaryEntryDetail
import com.abirxdhack.lexora.data.DictionaryEntrySummary
import com.abirxdhack.lexora.data.InsufficientStorageException
import java.io.File
import java.io.IOException
import com.abirxdhack.lexora.data.EntrySense
import com.abirxdhack.lexora.data.EntrySource
import com.abirxdhack.lexora.data.EntryTypeFilter
import com.abirxdhack.lexora.data.HistoryItem
import com.abirxdhack.lexora.data.LexoraRepository
import com.abirxdhack.lexora.data.PrepositionDetail
import com.abirxdhack.lexora.data.PrepositionSimilarItem
import com.abirxdhack.lexora.data.PrepositionSubFilter
import com.abirxdhack.lexora.data.ReadingSize
import com.abirxdhack.lexora.data.SavedTab
import com.abirxdhack.lexora.data.SearchDirection
import com.abirxdhack.lexora.data.ThemeMode
import com.abirxdhack.lexora.data.UserDataDatabaseHelper
import com.abirxdhack.lexora.data.WordAudio
import com.abirxdhack.lexora.data.WordDetail
import com.abirxdhack.lexora.data.WordEtymology
import com.abirxdhack.lexora.data.WordExample
import com.abirxdhack.lexora.data.WordForms
import com.abirxdhack.lexora.data.WordJsonParser
import com.abirxdhack.lexora.data.WordMeaning
import com.abirxdhack.lexora.data.WordPronunciation
import com.abirxdhack.lexora.ui.LexoraUiState
import com.abirxdhack.lexora.ui.screens.BookmarksScreen
import com.abirxdhack.lexora.ui.screens.DeveloperProfileScreen
import com.abirxdhack.lexora.ui.screens.EntryDetailScreen
import com.abirxdhack.lexora.ui.screens.HomeScreen
import com.abirxdhack.lexora.ui.screens.PrepositionDetailScreen
import com.abirxdhack.lexora.ui.screens.SearchScreen
import com.abirxdhack.lexora.ui.screens.SettingsScreen
import com.abirxdhack.lexora.ui.screens.SplashScreen
import com.abirxdhack.lexora.ui.screens.WordDetailScreen
import com.abirxdhack.lexora.ui.theme.LexoraTheme
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36]) // Pinned to SDK 36 for Robolectric 4.16.1 compatibility
class LexoraUpgradeRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleWordDetail(): WordDetail = WordDetail(
        id = 101,
        word = "FOOLISH",
        normalizedWord = "foolish",
        pronunciation = WordPronunciation(
            ipa = "/ˈfuːlɪʃ/",
            ukIpa = "/ˈfuːlɪʃ/",
            usIpa = "/ˈfulɪʃ/",
            bangla = "ফুলিশ",
            syllables = "fool·ish",
            syllableCount = 2,
        ),
        partsOfSpeech = listOf("Adjective"),
        meanings = listOf(
            WordMeaning(
                id = 1,
                partOfSpeech = "Adjective",
                banglaMeanings = listOf("বোকা", "নির্বোধ", "মূর্খ"),
                englishDefinition = "Lacking good sense or judgment.",
                banglaDefinition = "সঠিক বিচারবুদ্ধি বা জ্ঞানের অভাবযুক্ত।",
                examples = listOf(
                    WordExample(
                        english = "It was foolish of you to enter into correspondence.",
                        bangla = "তোমার এখন চিঠিপত্রের আদান-প্রদান করা বোকামি ছিল।",
                    )
                ),
                synonyms = listOf("Silly", "Stupid", "Unwise", "Ignorant"),
                antonyms = listOf("Wise", "Intelligent", "Sensible", "Prudent"),
            ),
            WordMeaning(
                id = 2,
                partOfSpeech = "Adjective",
                banglaMeanings = listOf("নির্বোধ", "বোকা"),
                englishDefinition = "Extremely foolish or lacking intelligence.",
                examples = emptyList(),
            ),
        ),
        wordForms = WordForms(
            base = "foolish",
            relatedForms = listOf("Adverb: Foolishly", "Noun: Foolishness"),
        ),
        phrasalVerbs = listOf("look foolish"),
        idioms = listOf("a fool's paradise"),
        etymology = WordEtymology(
            origin = "Middle English",
            description = "From Old French fol, meaning foolish.",
        ),
        audio = WordAudio(uk = "uk", us = "us"),
        isBookmarked = false,
    )

    private fun sampleEntryDetail(): DictionaryEntryDetail = DictionaryEntryDetail(
        id = 12,
        headword = "Break the ice",
        entryType = "idiom",
        meaningEn = "To initiate conversation in a tense or awkward situation.",
        meaningBn = "জড়তা কাটানো",
        otherMeanings = listOf("পরিবেশ সহজ করা"),
        examples = listOf("He told a joke to break the ice at the meeting."),
        similarExpressions = listOf("Break new ground", "Warm up"),
        sources = listOf("Lexora Idioms"),
        pdfNumbers = listOf(1),
        reviewStatus = "verified",
        isBookmarked = true,
    )

    private fun samplePrepositionDetail(): PrepositionDetail = PrepositionDetail(
        id = 1,
        expression = "Abstain from",
        prepType = "appropriate_preposition",
        meaningEn = "To restrain oneself from doing or enjoying something.",
        meaningBn = "কোনো কিছু থেকে বিরত থাকা",
        examples = listOf("You should abstain from smoking for your health."),
        similarItems = listOf(
            PrepositionSimilarItem(
                expression = "Refrain from",
                meaningEn = "Stop oneself from doing something",
            ),
            PrepositionSimilarItem(
                expression = "Desist from",
                meaningEn = "Cease or abstain from an action",
            ),
        ),
        sources = listOf("Curated Appropriate Prepositions"),
        reviewStatus = "imported",
        isBookmarked = false,
    )

    @Test
    fun `resources, developer contact strings, and authentic brand drawables resolve properly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Lexora", context.getString(R.string.app_name))
        assertEquals("Abir Arafat Chawdhury", context.getString(R.string.dev_profile_name))
        assertEquals("Developed By : Abir Arafat Chawdhury", context.getString(R.string.developer_credit))
        assertTrue(context.getString(R.string.dev_profile_bio).isNotBlank())
        assertEquals("Prepositions", context.getString(R.string.filter_preposition))
        assertEquals("abirxdhackz.info.me@gmail.com", context.getString(R.string.dev_profile_email))
        assertEquals("01963818285", context.getString(R.string.dev_profile_phone))
        assertEquals("https://github.com/abirxdhack", context.getString(R.string.dev_profile_github_url))
        assertEquals("https://youtube.com/@abirxdhackz", context.getString(R.string.dev_profile_youtube_url))
        assertEquals("https://facebook.com/abirxdhackz", context.getString(R.string.dev_profile_facebook_url))
        assertEquals("https://x.com/abirxdhackz", context.getString(R.string.dev_profile_x_url))
        assertEquals("https://linkedin.com/in/abirxdhacks", context.getString(R.string.dev_profile_linkedin_url))
        assertEquals("https://abirxdhack.github.io/autobiography", context.getString(R.string.dev_profile_website_url))
        assertNotNull(context.getDrawable(R.drawable.dev_profile_photo))
        assertNotNull(context.getDrawable(R.drawable.ic_brand_github))
        assertNotNull(context.getDrawable(R.drawable.ic_brand_youtube))
        assertNotNull(context.getDrawable(R.drawable.ic_brand_facebook))
        assertNotNull(context.getDrawable(R.drawable.ic_brand_x))
        assertNotNull(context.getDrawable(R.drawable.ic_brand_linkedin))
        assertNotNull(context.getDrawable(R.drawable.ic_brand_email))
        assertNotNull(context.getDrawable(R.drawable.ic_brand_phone))
        assertNotNull(context.getDrawable(R.drawable.ic_brand_website))
    }

    @Test
    fun `word json parser handles complete and sparse payloads without crashes`() {
        val fullJson = """
            {
              "id": 42,
              "word": "FOOLISH",
              "normalized_word": "foolish",
              "pronunciation": {
                "ipa": "/ˈfuːlɪʃ/",
                "syllables": "fool·ish",
                "syllable_count": 2
              },
              "parts_of_speech": ["Adjective"],
              "meanings": [
                {
                  "id": 1,
                  "part_of_speech": "Adjective",
                  "bangla_meanings": ["বোকা", "নির্বোধ"],
                  "english_definition": "Lacking good sense.",
                  "examples": [{"english": "A foolish decision.", "bangla": "একটি বোকা সিদ্ধান্ত।"}],
                  "synonyms": ["Silly"],
                  "antonyms": ["Wise"]
                }
              ],
              "word_forms": {"base": "foolish", "related_forms": ["Foolishly"]},
              "phrasal_verbs": ["look foolish"],
              "idioms": [],
              "etymology": {},
              "audio": {}
            }
        """.trimIndent()
        val parsed = WordJsonParser.parse(fullJson, isBookmarked = true)
        assertEquals("FOOLISH", parsed.word)
        assertEquals("fool·ish", parsed.pronunciation.syllables)
        assertEquals(2, parsed.pronunciation.syllableCount)
        assertEquals(listOf("Silly"), parsed.allSynonyms)
        assertEquals(listOf("Wise"), parsed.allAntonyms)
        assertTrue(parsed.isBookmarked)

        val sparseJson = """{"id": 99, "word": "TEST"}"""
        val sparse = WordJsonParser.parse(sparseJson, isBookmarked = false)
        assertEquals("TEST", sparse.word)
        assertNull(sparse.pronunciation.ipa)
        assertNull(sparse.pronunciation.syllableCount)
        assertTrue(sparse.meanings.isEmpty())
    }

    @Test
    fun `repository loads 332567 words, 3053 lexora entries, and 717 prepositions with bundled FTS5 Bengali search`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = LexoraRepository(context)
        val stats = repo.initialize()

        assertEquals("Expected exact 332,567 words in dictionary.db", 332_567, stats.dictionaryWordsCount)
        assertEquals("Expected exact 3,053 entries in lexora.db", 3_053, stats.idiomDbCount)
        assertEquals("Expected exact 2,227 phrasal verbs in lexora.db", 2_227, stats.phrasalVerbsCount)
        assertEquals("Expected exact 717 entries in prepositions.db", 717, stats.prepositionsCount)
        assertEquals("Expected combined total 336,337 entries", 336_337, stats.totalEntries)

        val letters = repo.getAvailableLetters(EntryTypeFilter.WORD)
        assertEquals("Expected all 26 A-Z letters", 26, letters.size)

        val prepLetters = repo.getAvailableLetters(EntryTypeFilter.PREPOSITION)
        assertTrue("Expected preposition A-Z letters", prepLetters.size >= 20)

        val enSearch = repo.searchEntries("foolish", direction = SearchDirection.EN_TO_BN)
        assertTrue("Expected English lookup hit for foolish", enSearch.entries.any { it.headword.equals("Foolish", ignoreCase = true) })

        val lateSearch = repo.searchEntries("zygote", direction = SearchDirection.EN_TO_BN)
        assertTrue("Expected late-alphabet word zygote from full 332k DB", lateSearch.entries.any { it.headword.equals("Zygote", ignoreCase = true) })

        // Verify Bengali FTS5 whole-token matching with M* mark tokenization
        for (bnTerm in listOf("সুন্দর", "বিরত", "নির্বোধ", "সৌন্দর্য", "অভিজ্ঞতা")) {
            val bnRes = repo.searchEntries(bnTerm, direction = SearchDirection.BN_TO_EN, limit = 100)
            assertTrue("Expected Bengali FTS5 search hits for $bnTerm", bnRes.entries.isNotEmpty())
        }
        val murkhoRes = repo.searchEntries("মূর্খ", direction = SearchDirection.BN_TO_EN, limit = 200)
        assertTrue("Expected Foolish in মূর্খ search results", murkhoRes.entries.any { it.headword.equals("Foolish", ignoreCase = true) })
        val bokaRes = repo.searchEntries("বোকা", direction = SearchDirection.BN_TO_EN, limit = 200)
        assertTrue("Expected Bengali FTS5 hits for বোকা", bokaRes.entries.isNotEmpty())
        assertTrue(
            "Expected genuine বোকা dictionary entries (Dum / Dumby / Fool Duck)",
            bokaRes.entries.any { it.headword.equals("Dum", ignoreCase = true) || it.headword.equals("Dumby", ignoreCase = true) || it.headword.equals("Fool Duck", ignoreCase = true) },
        )

        // Verify multi-sense phrasal verb lookup from lexora.db
        val pvSearch = repo.searchEntries("break down", typeFilter = EntryTypeFilter.PHRASAL_VERB, limit = 20)
        assertTrue("Expected phrasal verb hit for break down", pvSearch.entries.isNotEmpty())
        val pvEntry = pvSearch.entries.first { it.headword.equals("Break down", ignoreCase = true) }
        val pvDetail = repo.getEntryDetail(pvEntry.id, recordInHistory = true)
        assertNotNull(pvDetail)
        assertTrue("Expected multi-sense phrasal verb detail for Break down", pvDetail!!.senses.size >= 2)

        // Verify idioms pagination
        val idiomsPage1 = repo.searchEntries("", typeFilter = EntryTypeFilter.IDIOM, limit = 60, offset = 0)
        assertEquals(60, idiomsPage1.entries.size)
        assertTrue("Expected idioms pagination hasMore=true", idiomsPage1.hasMore)
        val idiomsPage2 = repo.searchEntries("", typeFilter = EntryTypeFilter.IDIOM, limit = 60, offset = 60)
        assertTrue("Expected second page of idioms to load cleanly", idiomsPage2.entries.isNotEmpty())
        assertTrue(idiomsPage1.entries.none { it.uniqueKey == idiomsPage2.entries.first().uniqueKey })

        // Verify prepositions search, subtype filters, detail, and bookmarking
        val prepAppropriate = repo.searchEntries(
            query = "",
            typeFilter = EntryTypeFilter.PREPOSITION,
            prepositionSubFilter = PrepositionSubFilter.APPROPRIATE,
            limit = 60,
        )
        assertEquals(60, prepAppropriate.entries.size)
        assertTrue(prepAppropriate.entries.all { it.entryType == "appropriate_preposition" })
        val prepPhrase = repo.searchEntries(
            query = "",
            typeFilter = EntryTypeFilter.PREPOSITION,
            prepositionSubFilter = PrepositionSubFilter.PHRASE,
            limit = 60,
        )
        assertTrue(prepPhrase.entries.isNotEmpty())
        assertTrue(prepPhrase.entries.all { it.entryType == "phrase_preposition" })

        val firstPrep = prepAppropriate.entries.first()
        val prepDetail = repo.getPrepositionDetail(firstPrep.id, recordInHistory = true)
        assertNotNull(prepDetail)
        assertTrue(prepDetail!!.meaningBn.isNotBlank())

        val prepSaved = repo.toggleBookmark(firstPrep.source, firstPrep.id)
        assertTrue(prepSaved)
        assertTrue(repo.getBookmarkedEntries().any { it.ref == firstPrep.ref })

        val firstWord = enSearch.entries.first { it.source == EntrySource.WORD }
        val detail = repo.getWordDetail(firstWord.id)
        assertNotNull(detail)
        assertTrue(repo.getHistoryCount() >= 1)

        val savedState = repo.toggleBookmark(firstWord.source, firstWord.id)
        assertTrue(savedState)
        assertTrue(repo.getBookmarkedEntries().any { it.ref == firstWord.ref })
    }

    @Test
    fun `word detail screen renders reference layout in Light Mode and triggers callbacks`() {
        var backClicked = false
        var bookmarkClicked = false
        var relatedSelected: String? = null
        var exploreClicked = false

        composeTestRule.setContent {
            LexoraTheme(themeMode = ThemeMode.LIGHT) {
                WordDetailScreen(
                    word = sampleWordDetail(),
                    defaultAccent = AudioAccent.UK,
                    onBack = { backClicked = true },
                    onToggleBookmark = { bookmarkClicked = true },
                    onRelatedClick = { relatedSelected = it },
                    onExploreMore = { exploreClicked = true },
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Foolish").assertIsDisplayed()
        composeTestRule.onNodeWithText("Meanings").assertIsDisplayed()
        composeTestRule.onNodeWithText("2 Senses").assertIsDisplayed()
        composeTestRule.onNodeWithTag("word_uk_audio_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("word_us_audio_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("word_detail_back_button").performClick()
        composeTestRule.onNodeWithTag("word_detail_bookmark_button").performClick()

        val listNode = composeTestRule.onAllNodes(hasScrollToNodeAction()).onFirst()
        listNode.performScrollToNode(hasTestTag("synonym_chip"))
        composeTestRule.onAllNodesWithTag("synonym_chip").onFirst().performClick()
        listNode.performScrollToNode(hasTestTag("explore_more_banner"))
        composeTestRule.onNodeWithTag("explore_more_banner").performClick()

        composeTestRule.waitForIdle()
        assertTrue(backClicked)
        assertTrue(bookmarkClicked)
        assertEquals("Silly", relatedSelected)
        assertTrue(exploreClicked)
    }

    @Test
    fun `word detail screen renders cleanly in Dark Mode and with sparse optional fields`() {
        val sparse = WordDetail(
            id = 500,
            word = "QUIXOTIC",
            normalizedWord = "quixotic",
            pronunciation = WordPronunciation(),
            partsOfSpeech = emptyList(),
            meanings = listOf(
                WordMeaning(
                    id = 1,
                    banglaMeanings = listOf("অবাস্তব কল্পনাপ্রবণ"),
                )
            ),
            wordForms = WordForms(),
            phrasalVerbs = emptyList(),
            idioms = emptyList(),
            etymology = WordEtymology(),
            audio = WordAudio(),
            isBookmarked = true,
        )

        composeTestRule.setContent {
            LexoraTheme(themeMode = ThemeMode.DARK) {
                WordDetailScreen(
                    word = sparse,
                    defaultAccent = AudioAccent.US,
                    onBack = {},
                    onToggleBookmark = {},
                    onRelatedClick = {},
                    onExploreMore = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Quixotic").assertIsDisplayed()
        composeTestRule.onNodeWithText("অবাস্তব কল্পনাপ্রবণ").assertIsDisplayed()
        composeTestRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasTestTag("explore_more_banner"))
        composeTestRule.onNodeWithTag("explore_more_banner").assertIsDisplayed()
    }

    @Test
    fun `entry detail screen renders dark theme and similar expressions`() {
        var relatedTapped: String? = null
        composeTestRule.setContent {
            LexoraTheme(themeMode = ThemeMode.DARK) {
                EntryDetailScreen(
                    entry = sampleEntryDetail(),
                    defaultAccent = AudioAccent.US,
                    onBack = {},
                    onToggleBookmark = {},
                    onRelatedClick = { relatedTapped = it },
                    onExploreMore = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Break the ice").assertIsDisplayed()
        composeTestRule.onNodeWithTag("detail_uk_audio_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("detail_us_audio_button").assertIsDisplayed()
        composeTestRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasText("Break new ground"))
        composeTestRule.onNodeWithText("Break new ground").performClick()
        composeTestRule.waitForIdle()
        assertEquals("Break new ground", relatedTapped)
    }

    @Test
    fun `entry detail screen renders multi-sense phrasal verb cleanly`() {
        val multiSensePv = DictionaryEntryDetail(
            id = 2001,
            headword = "Break down",
            entryType = "phrasal_verb",
            meaningEn = "Stop functioning; fail",
            meaningBn = "বিকল হয়ে যাওয়া",
            otherMeanings = emptyList(),
            examples = emptyList(),
            similarExpressions = listOf("Give out"),
            sources = listOf("Phrasal Verbs Dataset"),
            pdfNumbers = listOf(18),
            reviewStatus = "imported",
            isBookmarked = false,
            senses = listOf(
                EntrySense(
                    senseOrder = 0,
                    meaningEn = "Stop functioning; fail",
                    meaningBn = "বিকল হয়ে যাওয়া",
                    example = "The car broke down on the highway.",
                    page = 18,
                ),
                EntrySense(
                    senseOrder = 1,
                    meaningEn = "Lose emotional control",
                    meaningBn = "মানসিকভাবে ভেঙে পড়া",
                    example = "She broke down in tears.",
                    page = 19,
                ),
            ),
            pvPages = listOf(18, 19),
        )

        composeTestRule.setContent {
            LexoraTheme(themeMode = ThemeMode.LIGHT) {
                EntryDetailScreen(
                    entry = multiSensePv,
                    defaultAccent = AudioAccent.UK,
                    onBack = {},
                    onToggleBookmark = {},
                    onRelatedClick = {},
                    onExploreMore = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Break down").assertIsDisplayed()
        composeTestRule.onNodeWithText("2 Senses").assertIsDisplayed()
        composeTestRule.onNodeWithText("বিকল হয়ে যাওয়া").assertIsDisplayed()
        composeTestRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasText("মানসিকভাবে ভেঙে পড়া"))
        composeTestRule.onNodeWithText("মানসিকভাবে ভেঙে পড়া").assertIsDisplayed()
    }

    @Test
    fun `preposition detail screen renders Light Mode and triggers similar preposition callback`() {
        var relatedTapped: String? = null
        var backTapped = false
        composeTestRule.setContent {
            LexoraTheme(themeMode = ThemeMode.LIGHT) {
                PrepositionDetailScreen(
                    preposition = samplePrepositionDetail(),
                    defaultAccent = AudioAccent.UK,
                    onBack = { backTapped = true },
                    onToggleBookmark = {},
                    onRelatedClick = { relatedTapped = it },
                    onExploreMore = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Abstain from").assertIsDisplayed()
        composeTestRule.onNodeWithText("কোনো কিছু থেকে বিরত থাকা").assertIsDisplayed()
        composeTestRule.onNodeWithTag("prep_uk_audio_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("prep_us_audio_button").assertIsDisplayed()
        composeTestRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasTestTag("prep_similar_item_0"))
        composeTestRule.onNodeWithTag("prep_similar_item_0").performClick()
        composeTestRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasTestTag("prep_detail_back_button"))
        composeTestRule.onNodeWithTag("prep_detail_back_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals("Refrain from", relatedTapped)
        assertTrue(backTapped)
    }

    @Test
    fun `home screen renders cleanly with Prepositions category card in Light Mode`() {
        var clickedFilter: EntryTypeFilter? = null
        val sampleSummary = DictionaryEntrySummary(
            id = 1,
            headword = "Foolish",
            entryType = "word",
            meaningEn = "Lacking good sense",
            meaningBn = "বোকা",
            firstLetter = "F",
            source = EntrySource.WORD,
            posLabel = "Adjective",
        )
        val uiState = LexoraUiState(
            isLoadingSplash = false,
            stats = DatabaseStats(
                totalEntries = 336337,
                dictionaryWordsCount = 332567,
                idiomDbCount = 3053,
                prepositionsCount = 717,
            ),
            expressionOfTheDay = sampleSummary.copy(id = 2, entryType = "idiom", source = EntrySource.IDIOM, headword = "Break the ice"),
            wordOfTheDay = sampleSummary,
            searchResults = listOf(sampleSummary),
            bookmarks = listOf(sampleSummary),
        )

        composeTestRule.setContent {
            LexoraTheme(themeMode = ThemeMode.LIGHT, textScale = ReadingSize.NORMAL.scale) {
                HomeScreen(
                    state = uiState,
                    onHomeQueryChange = {},
                    onHomeSearchActiveChange = {},
                    onClearHomeSearch = {},
                    onSubmitHomeSearch = {},
                    onSelectSearchDirection = {},
                    onCategoryClick = { clickedFilter = it },
                    onEntryClick = { _, _ -> },
                    onToggleBookmark = {},
                    onOpenBookmarks = {},
                    onApplyRecentSearch = {},
                    onDeleteRecentSearch = {},
                    onClearRecentSearches = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_search_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("eotd_card").assertIsDisplayed()
        val listNode = composeTestRule.onAllNodes(hasScrollToNodeAction()).onFirst()
        listNode.performScrollToNode(hasTestTag("wotd_card"))
        composeTestRule.onNodeWithTag("wotd_card").assertIsDisplayed()
        listNode.performScrollToNode(hasTestTag("category_preposition"))
        composeTestRule.onNodeWithTag("category_preposition").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(EntryTypeFilter.PREPOSITION, clickedFilter)
    }

    @Test
    fun `search screen renders interactively with Preposition subfilters in Dark Mode`() {
        var selectedSub: PrepositionSubFilter? = null
        val sampleSummary = DictionaryEntrySummary(
            id = 1,
            headword = "Abstain from",
            entryType = "appropriate_preposition",
            meaningEn = "To restrain oneself",
            meaningBn = "বিরত থাকা",
            firstLetter = "A",
            source = EntrySource.PREPOSITION,
            posLabel = "Appropriate Preposition",
        )
        val uiState = LexoraUiState(
            isLoadingSplash = false,
            searchQuery = "abs",
            selectedTypeFilter = EntryTypeFilter.PREPOSITION,
            selectedPrepositionSubFilter = PrepositionSubFilter.ALL,
            searchResults = listOf(sampleSummary),
            bookmarks = listOf(sampleSummary),
        )

        composeTestRule.setContent {
            LexoraTheme(themeMode = ThemeMode.DARK) {
                SearchScreen(
                    state = uiState,
                    onQueryChange = {},
                    onSelectSearchDirection = {},
                    onTypeFilterSelect = {},
                    onPrepositionSubFilterSelect = { selectedSub = it },
                    onLetterSelect = {},
                    onLoadMore = {},
                    onEntryClick = { _, _ -> },
                    onToggleBookmark = {},
                    onApplyRecentSearch = {},
                    onDeleteRecentSearch = {},
                    onClearRecentSearches = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("search_input_field").assertIsDisplayed()
        composeTestRule.onNodeWithTag("entry_card_preposition_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("prep_subfilter_appropriate").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(PrepositionSubFilter.APPROPRIATE, selectedSub)
    }

    @Test
    fun `settings screen opens developer profile cleanly`() {
        var openedProfile = false
        val stats = DatabaseStats(dictionaryWordsCount = 332567, idiomDbCount = 3053, prepositionsCount = 717, totalEntries = 336337)

        composeTestRule.setContent {
            LexoraTheme(themeMode = ThemeMode.LIGHT) {
                SettingsScreen(
                    state = LexoraUiState(isLoadingSplash = false, stats = stats),
                    onSelectTheme = {},
                    onSelectReadingSize = {},
                    onSelectAudioAccent = {},
                    onClearHistory = {},
                    onClearSearchHistory = {},
                    onOpenDeveloperProfile = { openedProfile = true },
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasTestTag("open_developer_profile_button"))
        composeTestRule.onNodeWithTag("open_developer_profile_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(openedProfile)
    }

    @Test
    fun `developer profile screen renders bio with inline Bangladesh flag and fires all authentic contact and social intents in Dark Mode`() {
        var backTapped = false
        val stats = DatabaseStats(dictionaryWordsCount = 332567, idiomDbCount = 3053, prepositionsCount = 717, totalEntries = 336337)
        val app = ApplicationProvider.getApplicationContext<Application>()
        val shadowApp = Shadows.shadowOf(app)

        composeTestRule.setContent {
            LexoraTheme(themeMode = ThemeMode.DARK) {
                DeveloperProfileScreen(
                    stats = stats,
                    onBack = { backTapped = true },
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dev_profile_avatar").assertIsDisplayed()
        composeTestRule.onNodeWithText("Abir Arafat Chawdhury").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dev_profile_verified_badge").assertIsDisplayed()

        val listNode = composeTestRule.onAllNodes(hasScrollToNodeAction()).onFirst()

        // Biography text must appear first, followed immediately inline by Bangladesh national flag
        listNode.performScrollToNode(hasTestTag("dev_profile_bio_text"))
        val bioNode = composeTestRule.onNodeWithTag("dev_profile_bio_text")
        bioNode.assertIsDisplayed()
        val bioSemanticsText = bioNode.fetchSemanticsNode().config[SemanticsProperties.Text]
            .joinToString("") { it.text }
        assertTrue(
            "Biography must end with inline Bangladesh flag right after bio text",
            bioSemanticsText.endsWith("\uD83C\uDDE7\uD83C\uDDE9"),
        )
        composeTestRule.onNodeWithTag("dev_profile_bd_flag", useUnmergedTree = true).assertIsDisplayed()

        // Verify all 8 contact & social links dispatch exact intents
        val expectedIntents = listOf(
            Triple("dev_email_link", Intent.ACTION_SENDTO, "mailto:abirxdhackz.info.me@gmail.com"),
            Triple("dev_phone_link", Intent.ACTION_DIAL, "tel:01963818285"),
            Triple("dev_website_link", Intent.ACTION_VIEW, "https://abirxdhack.github.io/autobiography"),
            Triple("dev_github_link", Intent.ACTION_VIEW, "https://github.com/abirxdhack"),
            Triple("dev_youtube_link", Intent.ACTION_VIEW, "https://youtube.com/@abirxdhackz"),
            Triple("dev_facebook_link", Intent.ACTION_VIEW, "https://facebook.com/abirxdhackz"),
            Triple("dev_x_link", Intent.ACTION_VIEW, "https://x.com/abirxdhackz"),
            Triple("dev_linkedin_link", Intent.ACTION_VIEW, "https://linkedin.com/in/abirxdhacks"),
        )

        expectedIntents.forEach { (tag, expectedAction, expectedUri) ->
            listNode.performScrollToNode(hasTestTag(tag))
            composeTestRule.onNodeWithTag(tag).assertIsDisplayed().performClick()
            composeTestRule.waitForIdle()
            val launched = shadowApp.nextStartedActivity
            assertNotNull("Expected Intent to be started for $tag", launched)
            assertEquals("Intent action mismatch for $tag", expectedAction, launched.action)
            assertEquals("Intent URI mismatch for $tag", expectedUri, launched.dataString)
        }

        listNode.performScrollToNode(hasTestTag("dev_profile_back_button"))
        composeTestRule.onNodeWithTag("dev_profile_back_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(backTapped)
    }

    @Test
    fun `developer profile screen renders cleanly in Light Mode without private repo links`() {
        val stats = DatabaseStats(dictionaryWordsCount = 332567, idiomDbCount = 3053, prepositionsCount = 717, totalEntries = 336337)

        composeTestRule.setContent {
            LexoraTheme(themeMode = ThemeMode.LIGHT) {
                DeveloperProfileScreen(
                    stats = stats,
                    onBack = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dev_profile_avatar").assertIsDisplayed()
        composeTestRule.onNodeWithText("Abir Arafat Chawdhury").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dev_profile_verified_badge").assertIsDisplayed()
        val listNode = composeTestRule.onAllNodes(hasScrollToNodeAction()).onFirst()
        listNode.performScrollToNode(hasTestTag("dev_website_link"))
        composeTestRule.onNodeWithText("https://abirxdhack.github.io/autobiography").assertIsDisplayed()
        listNode.performScrollToNode(hasTestTag("dev_github_link"))
        composeTestRule.onNodeWithText("https://github.com/abirxdhack").assertIsDisplayed()
    }

    @Test
    fun `bookmarks screen shows saved entry and confirmation dialog`() {
        val sampleSummary = DictionaryEntrySummary(
            id = 5,
            headword = "Wisdom",
            entryType = "word",
            meaningEn = "The quality of having experience and good judgment.",
            meaningBn = "প্রজ্ঞা",
            firstLetter = "W",
            isBookmarked = true,
            source = EntrySource.WORD,
        )
        var cleared = false

        composeTestRule.setContent {
            LexoraTheme(themeMode = ThemeMode.LIGHT) {
                BookmarksScreen(
                    state = LexoraUiState(isLoadingSplash = false, bookmarks = listOf(sampleSummary)),
                    onEntryClick = {},
                    onToggleBookmark = {},
                    onClearAllBookmarks = { cleared = true },
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("entry_card_word_5").assertIsDisplayed()
        composeTestRule.onNodeWithTag("clear_bookmarks_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("confirm_clear_bookmarks").performClick()
        composeTestRule.waitForIdle()
        assertTrue(cleared)
    }

    @Test
    fun `saved entries screen renders empty state, explores dictionary, and clears only active tab`() {
        var explored = false
        var clearedBookmarks = false
        var clearedHistory = false
        var clearedFavorites = false
        val historyEntry = DictionaryEntrySummary(
            id = 21,
            headword = "Serendipity",
            entryType = "word",
            meaningEn = "Finding good things without looking for them.",
            meaningBn = "সৌভাগ্যজনক প্রাপ্তি",
            firstLetter = "S",
            source = EntrySource.WORD,
        )
        val favEntry = DictionaryEntrySummary(
            id = 22,
            headword = "Break the ice",
            entryType = "idiom",
            meaningEn = "Ease tension in a social setting.",
            meaningBn = "জড়তা কাটানো",
            firstLetter = "B",
            source = EntrySource.IDIOM,
            isFavorite = true,
        )

        var currentTab = SavedTab.BOOKMARKS
        val tabState = androidx.compose.runtime.mutableStateOf(SavedTab.BOOKMARKS)
        composeTestRule.setContent {
            LexoraTheme(themeMode = ThemeMode.DARK) {
                BookmarksScreen(
                    state = LexoraUiState(
                        isLoadingSplash = false,
                        activeSavedTab = tabState.value,
                        bookmarks = emptyList(),
                        recentHistory = listOf(HistoryItem(historyEntry, System.currentTimeMillis())),
                        favorites = listOf(favEntry),
                    ),
                    onEntryClick = {},
                    onToggleBookmark = {},
                    onClearAllBookmarks = { clearedBookmarks = true },
                    onSelectTab = {
                        currentTab = it
                        tabState.value = it
                    },
                    onClearHistory = { clearedHistory = true },
                    onClearFavorites = { clearedFavorites = true },
                    onExploreDictionary = { explored = true },
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Nothing saved yet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("explore_dictionary_cta").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(explored)

        // Switch to History tab & clear only History
        composeTestRule.onNodeWithTag("saved_tab_history").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("clear_bookmarks_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("confirm_clear_bookmarks").performClick()
        composeTestRule.waitForIdle()
        assertTrue(clearedHistory)
        assertTrue(!clearedBookmarks && !clearedFavorites)
    }

    @Test
    fun `settings screen renders all redesigned sections in Dark Mode without Community or Contributions`() {
        var selectedTheme: ThemeMode? = null
        var autoPronValue: Boolean? = null
        var verifyClicked = false
        var aboutClicked = false

        val stats = DatabaseStats(
            dictionaryWordsCount = 332_567,
            idiomsCount = 789,
            phrasalVerbsCount = 2_227,
            proverbsCount = 20,
            phrasesCount = 17,
            prepositionsCount = 717,
            totalEntries = 336_337,
            builtAtUtc = "2026-05-01T12:00:00Z",
        )

        composeTestRule.setContent {
            LexoraTheme(themeMode = ThemeMode.DARK) {
                SettingsScreen(
                    state = LexoraUiState(
                        isLoadingSplash = false,
                        themeMode = ThemeMode.DARK,
                        historyCount = 14,
                        studyTimeSeconds = 780L,
                        stats = stats,
                    ),
                    onSelectTheme = { selectedTheme = it },
                    onSelectReadingSize = {},
                    onSelectAudioAccent = {},
                    onClearHistory = {},
                    onClearSearchHistory = {},
                    onOpenDeveloperProfile = { aboutClicked = true },
                    onToggleAutoPronunciation = { autoPronValue = it },
                    onVerifyDatabases = { verifyClicked = true },
                )
            }
        }
        composeTestRule.waitForIdle()

        // Confirm NO Community / Contributions / Lexora Pro paywall badge
        assertTrue(composeTestRule.onAllNodes(hasText("Community", substring = true, ignoreCase = true)).fetchSemanticsNodes().isEmpty())
        assertTrue(composeTestRule.onAllNodes(hasText("Contributions", substring = true, ignoreCase = true)).fetchSemanticsNodes().isEmpty())
        assertTrue(composeTestRule.onAllNodes(hasText("Lexora Pro", substring = true, ignoreCase = true)).fetchSemanticsNodes().isEmpty())

        composeTestRule.onNodeWithTag("theme_light").performClick()
        assertEquals(ThemeMode.LIGHT, selectedTheme)

        val listNode = composeTestRule.onAllNodes(hasScrollToNodeAction()).onFirst()
        listNode.performScrollToNode(hasTestTag("toggle_auto_pronunciation"))
        composeTestRule.onNodeWithTag("toggle_auto_pronunciation").performClick()
        assertEquals(true, autoPronValue)

        listNode.performScrollToNode(hasTestTag("check_updates_button"))
        composeTestRule.onNodeWithTag("check_updates_button").performClick()
        assertTrue(verifyClicked)

        listNode.performScrollToNode(hasTestTag("open_developer_profile_button"))
        composeTestRule.onNodeWithTag("open_developer_profile_button").performClick()
        assertTrue(aboutClicked)
    }

    @Test
    fun `user database migrates cleanly from v3 to v4 preserving bookmarks and adding favorites`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbFile = context.getDatabasePath("lexora_user.db")
        if (dbFile.exists()) dbFile.delete()
        dbFile.parentFile?.mkdirs()

        // Create legacy v3 schema manually with existing bookmark & history rows
        val legacyDb = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        legacyDb.execSQL(
            """
            CREATE TABLE bookmarks (
                source TEXT NOT NULL DEFAULT 'idiom',
                entry_id INTEGER NOT NULL,
                created_at INTEGER NOT NULL,
                PRIMARY KEY (source, entry_id)
            )
            """.trimIndent()
        )
        legacyDb.execSQL(
            """
            CREATE TABLE history (
                source TEXT NOT NULL DEFAULT 'idiom',
                entry_id INTEGER NOT NULL,
                viewed_at INTEGER NOT NULL,
                PRIMARY KEY (source, entry_id)
            )
            """.trimIndent()
        )
        legacyDb.execSQL(
            """
            CREATE TABLE search_history (
                query TEXT PRIMARY KEY,
                searched_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        legacyDb.execSQL("INSERT INTO bookmarks (source, entry_id, created_at) VALUES ('word', 42, 1000)")
        legacyDb.execSQL("INSERT INTO history (source, entry_id, viewed_at) VALUES ('idiom', 7, 2000)")
        legacyDb.version = 3
        legacyDb.close()

        val helper = UserDataDatabaseHelper(context)
        assertTrue(helper.isBookmarked(EntrySource.WORD, 42))
        assertEquals(1, helper.getHistoryCount())
        assertTrue(helper.toggleFavorite(EntrySource.WORD, 42))
        assertTrue(helper.isFavorite(EntrySource.WORD, 42))
        assertEquals(1, helper.getFavoriteRefsOrdered().size)
        helper.clearFavorites()
        assertEquals(0, helper.getFavoriteRefsOrdered().size)
        assertTrue("Clearing favorites must preserve bookmarks", helper.isBookmarked(EntrySource.WORD, 42))
        helper.close()
    }

    @Test
    fun `database storage guard detects low space and displays clear error on splash screen`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val targetDir = File(context.cacheDir, "storage_guard_test").apply { mkdirs() }

        var caught: InsufficientStorageException? = null
        try {
            DatabaseStorageGuard.ensureSpaceAvailable(
                targetDir = targetDir,
                requiredBytes = 460_000_000L,
                databaseLabel = "Lexora's offline dictionary",
                availableBytesProvider = { 100L * 1024L * 1024L },
            )
        } catch (e: InsufficientStorageException) {
            caught = e
        }
        assertNotNull("Expected InsufficientStorageException when free space is too low", caught)
        assertTrue(caught!!.message!!.contains("Not enough storage space"))

        val wrappedIo = DatabaseStorageGuard.wrapIfStorageError(
            IOException("ENOSPC: No space left on device"),
            "Lexora's offline dictionary",
        )
        assertTrue(wrappedIo is InsufficientStorageException)

        val wrappedSqlite = DatabaseStorageGuard.wrapIfStorageError(
            SQLiteFullException("database or disk is full"),
            "Lexora's offline dictionary",
        )
        assertTrue(wrappedSqlite is InsufficientStorageException)

        composeTestRule.setContent {
            LexoraTheme(themeMode = ThemeMode.DARK) {
                SplashScreen(errorMessage = caught.message)
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText(caught.message!!).assertIsDisplayed()
    }

    @Test
    fun `splash screen renders first-time dictionary preparation progress and hides it on later launches`() {
        composeTestRule.setContent {
            LexoraTheme(themeMode = ThemeMode.DARK) {
                SplashScreen(
                    isPreparingDictionary = true,
                    prepProgress = 42,
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Loading dictionary…").assertIsDisplayed()
        composeTestRule.onNodeWithText("42%").assertIsDisplayed()
        composeTestRule.onNodeWithText("First time only. Please keep the app open.").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dictionary_prep_progress").assertIsDisplayed()
    }

    @Test
    fun `fts field extractor matches python rebuild_dictionary_fts5 logic`() {
        val raw = """
            {
              "meanings": [
                {
                  "bangla_meanings": ["বোকা", " বোকা ", null, "নির্বোধ"],
                  "english_definition": "Lacking good sense.",
                  "synonyms": ["Silly", "Stupid", "Silly"],
                  "antonyms": ["Wise"]
                },
                {
                  "bangla_meanings": ["মূর্খ"],
                  "english_definition": ["Very unwise.", " ", null],
                  "synonyms": ["Unwise"],
                  "antonyms": ["Wise", "Prudent"]
                }
              ]
            }
        """.trimIndent()
        val fields = com.abirxdhack.lexora.data.DictionaryDatabaseHelper.extractFtsFieldsFromRaw(
            wordId = 101L,
            wordCol = "FOOLISH",
            rawJson = raw,
        )
        assertEquals(101L, fields.wordId)
        assertEquals("FOOLISH", fields.word)
        assertEquals("বোকা | নির্বোধ | মূর্খ", fields.banglaMeanings)
        assertEquals("Lacking good sense. | Very unwise.", fields.englishDefinitions)
        assertEquals("Silly | Stupid | Unwise", fields.synonyms)
        assertEquals("Wise | Prudent", fields.antonyms)
    }

    @Test
    fun `520 MB storage check detects insufficient space for first-launch dictionary setup`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val targetDir = File(context.cacheDir, "storage_guard_520_test").apply { mkdirs() }
        var caught: InsufficientStorageException? = null
        try {
            DatabaseStorageGuard.ensureSpaceAvailable(
                targetDir = targetDir,
                requiredBytes = 520L * 1024L * 1024L,
                databaseLabel = "Lexora's offline dictionary",
                safetyMarginBytes = 0L,
                availableBytesProvider = { 519L * 1024L * 1024L },
            )
        } catch (e: InsufficientStorageException) {
            caught = e
        }
        assertNotNull("Expected InsufficientStorageException below 520 MB free", caught)
        assertTrue(caught!!.message!!.contains("520 MB"))

        // Exactly 520 MB must pass
        DatabaseStorageGuard.ensureSpaceAvailable(
            targetDir = targetDir,
            requiredBytes = 520L * 1024L * 1024L,
            databaseLabel = "Lexora's offline dictionary",
            safetyMarginBytes = 0L,
            availableBytesProvider = { 520L * 1024L * 1024L },
        )
    }

    @Test
    fun `splash screen skips first-time setup UI on later launches`() {
        composeTestRule.setContent {
            LexoraTheme(themeMode = ThemeMode.DARK) {
                SplashScreen(
                    isPreparingDictionary = false,
                    prepProgress = null,
                )
            }
        }
        composeTestRule.waitForIdle()
        assertTrue(composeTestRule.onAllNodes(hasText("Loading dictionary…")).fetchSemanticsNodes().isEmpty())
        assertTrue(
            composeTestRule.onAllNodes(hasText("First time only. Please keep the app open.")).fetchSemanticsNodes().isEmpty()
        )
    }
}
