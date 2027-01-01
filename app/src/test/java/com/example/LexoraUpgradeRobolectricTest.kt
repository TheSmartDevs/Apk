package com.example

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
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.AudioAccent
import com.example.data.DatabaseStats
import com.example.data.DictionaryEntryDetail
import com.example.data.DictionaryEntrySummary
import com.example.data.EntrySource
import com.example.data.LexoraRepository
import com.example.data.ReadingSize
import com.example.data.SearchDirection
import com.example.data.ThemeMode
import com.example.data.WordAudio
import com.example.data.WordDetail
import com.example.data.WordEtymology
import com.example.data.WordExample
import com.example.data.WordForms
import com.example.data.WordJsonParser
import com.example.data.WordMeaning
import com.example.data.WordPronunciation
import com.example.ui.LexoraUiState
import com.example.ui.screens.BookmarksScreen
import com.example.ui.screens.DeveloperProfileScreen
import com.example.ui.screens.EntryDetailScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WordDetailScreen
import com.example.ui.theme.LexoraTheme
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

    @Test
    fun `resources, developer contact strings, and authentic brand drawables resolve properly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Lexora", context.getString(R.string.app_name))
        assertEquals("Abir 360", context.getString(R.string.dev_profile_name))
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
    fun `repository loads complete 332567 dictionary and 932 idiom databases, searches A-Z and Bengali, and paginates`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = LexoraRepository(context)
        val stats = repo.initialize()

        assertEquals("Expected exact 332,567 words in dictionary.db", 332_567, stats.dictionaryWordsCount)
        assertEquals("Expected exact 932 entries in lexora.db", 932, stats.idiomDbCount)
        assertEquals("Expected combined total 333,499 entries", 333_499, stats.totalEntries)

        val letters = repo.getAvailableLetters(com.example.data.EntryTypeFilter.WORD)
        assertEquals("Expected all 26 A-Z letters", 26, letters.size)

        val enSearch = repo.searchEntries("foolish", direction = SearchDirection.EN_TO_BN)
        assertTrue("Expected English lookup hit for foolish", enSearch.entries.any { it.headword.equals("Foolish", ignoreCase = true) })

        val lateSearch = repo.searchEntries("zygote", direction = SearchDirection.EN_TO_BN)
        assertTrue("Expected late-alphabet word zygote from full 332k DB", lateSearch.entries.any { it.headword.equals("Zygote", ignoreCase = true) })

        val bnSearch = repo.searchEntries("সুন্দর", direction = SearchDirection.BN_TO_EN)
        assertTrue("Expected Bengali FTS search hits", bnSearch.entries.isNotEmpty())

        val idiomsPage1 = repo.searchEntries("", typeFilter = com.example.data.EntryTypeFilter.IDIOM, limit = 60, offset = 0)
        assertEquals(60, idiomsPage1.entries.size)
        assertTrue("Expected idioms pagination hasMore=true", idiomsPage1.hasMore)
        val idiomsPage2 = repo.searchEntries("", typeFilter = com.example.data.EntryTypeFilter.IDIOM, limit = 60, offset = 60)
        assertTrue("Expected second page of idioms to load cleanly", idiomsPage2.entries.isNotEmpty())
        assertTrue(idiomsPage1.entries.none { it.uniqueKey == idiomsPage2.entries.first().uniqueKey })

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
    fun `home screen renders cleanly in Light Mode`() {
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
            stats = DatabaseStats(totalEntries = 333499, dictionaryWordsCount = 332567, idiomDbCount = 932),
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
                    onCategoryClick = {},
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
        composeTestRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasTestTag("wotd_card"))
        composeTestRule.onNodeWithTag("wotd_card").assertIsDisplayed()
    }

    @Test
    fun `search screen renders interactively in Dark Mode`() {
        val sampleSummary = DictionaryEntrySummary(
            id = 1,
            headword = "Serendipity",
            entryType = "word",
            meaningEn = "Fortunate discovery",
            meaningBn = "সৌভাগ্যক্রমে প্রাপ্তি",
            firstLetter = "S",
            source = EntrySource.WORD,
            posLabel = "Noun",
        )
        val uiState = LexoraUiState(
            isLoadingSplash = false,
            searchQuery = "ser",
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
        composeTestRule.onNodeWithTag("entry_card_word_1").assertIsDisplayed()
    }

    @Test
    fun `settings screen opens developer profile cleanly`() {
        var openedProfile = false
        val stats = DatabaseStats(dictionaryWordsCount = 332567, idiomDbCount = 932)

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
        val stats = DatabaseStats(dictionaryWordsCount = 332567, idiomDbCount = 932)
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
        composeTestRule.onNodeWithText("Abir 360").assertIsDisplayed()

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
        val stats = DatabaseStats(dictionaryWordsCount = 332567, idiomDbCount = 932)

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
        composeTestRule.onNodeWithText("Abir 360").assertIsDisplayed()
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
}
