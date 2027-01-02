package com.abirxdhack.lexora.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.abirxdhack.lexora.data.ActiveDetail
import com.abirxdhack.lexora.data.AudioAccent
import com.abirxdhack.lexora.data.DatabaseStats
import com.abirxdhack.lexora.data.DatabaseStorageGuard
import com.abirxdhack.lexora.data.DatabaseVerificationReport
import com.abirxdhack.lexora.data.DictionaryEntrySummary
import com.abirxdhack.lexora.data.EntryRef
import com.abirxdhack.lexora.data.EntrySource
import com.abirxdhack.lexora.data.EntryTypeFilter
import com.abirxdhack.lexora.data.HistoryItem
import com.abirxdhack.lexora.data.LexoraRepository
import com.abirxdhack.lexora.data.PreferencesManager
import com.abirxdhack.lexora.data.PrepositionSubFilter
import com.abirxdhack.lexora.data.ReadingSize
import com.abirxdhack.lexora.data.SavedTab
import com.abirxdhack.lexora.data.SearchDirection
import com.abirxdhack.lexora.data.ThemeMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class LexoraTab(val route: String) {
    HOME("home"),
    SEARCH("search"),
    BOOKMARKS("bookmarks"),
    SETTINGS("settings"),
}

data class LexoraUiState(
    val isLoadingSplash: Boolean = true,
    val isPreparingDictionary: Boolean = false,
    val dictionaryPrepProgress: Int? = null,
    val initError: String? = null,
    val activeTab: LexoraTab = LexoraTab.HOME,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val readingSize: ReadingSize = ReadingSize.NORMAL,
    val audioAccent: AudioAccent = AudioAccent.US,
    val searchDirection: SearchDirection = SearchDirection.BOTH,
    // Study Experience & notification preferences (persisted in DataStore)
    val autoPronunciation: Boolean = false,
    val hapticFeedback: Boolean = true,
    val searchSuggestions: Boolean = true,
    val keepScreenAwake: Boolean = false,
    val exampleHighlighting: Boolean = true,
    val dailyVocabulary: Boolean = true,
    val notificationsEnabled: Boolean = false,
    val dailyReminderEnabled: Boolean = false,
    val studyTimeSeconds: Long = 0L,
    val isVerifyingDatabases: Boolean = false,
    val verificationReport: DatabaseVerificationReport? = null,
    val activeSavedTab: SavedTab = SavedTab.BOOKMARKS,
    val stats: DatabaseStats = DatabaseStats(),
    val expressionOfTheDay: DictionaryEntrySummary? = null,
    val wordOfTheDay: DictionaryEntrySummary? = null,
    val recentSpotlightEntry: DictionaryEntrySummary? = null,
    val recentHistory: List<HistoryItem> = emptyList(),
    val historyCount: Int = 0,
    val bookmarks: List<DictionaryEntrySummary> = emptyList(),
    val favorites: List<DictionaryEntrySummary> = emptyList(),
    val recentSearches: List<String> = emptyList(),
    // Home inline live search
    val homeQuery: String = "",
    val homeSuggestions: List<DictionaryEntrySummary> = emptyList(),
    val isFetchingHomeSuggestions: Boolean = false,
    val homeSearchMs: Double = 0.0,
    val isHomeSearchActive: Boolean = false,
    // Dedicated Search tab (paginated)
    val searchQuery: String = "",
    val selectedTypeFilter: EntryTypeFilter = EntryTypeFilter.ALL,
    val selectedPrepositionSubFilter: PrepositionSubFilter = PrepositionSubFilter.ALL,
    val selectedLetter: String = "All",
    val availableLetters: List<String> = emptyList(),
    val searchResults: List<DictionaryEntrySummary> = emptyList(),
    val hasMoreResults: Boolean = false,
    val isLoadingMore: Boolean = false,
    val lastSearchMs: Double = 0.0,
    val lastSearchUsedFts: Boolean = false,
    val isSearching: Boolean = false,
    // Detail navigation back stack (supports Word -> Synonym -> Idiom -> Preposition -> Back!)
    val detailStack: List<ActiveDetail> = emptyList(),
    val isLoadingDetail: Boolean = false,
    val showDeveloperProfile: Boolean = false,
    val showExitConfirm: Boolean = false,
) {
    val activeDetail: ActiveDetail? get() = detailStack.lastOrNull()
}

class LexoraViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = LexoraRepository(application)
    private val preferences = PreferencesManager(application)

    private val _uiState = MutableStateFlow(LexoraUiState())
    val uiState: StateFlow<LexoraUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var homeSearchJob: Job? = null
    private val pageSize = 60

    private var isAppActive = true

    init {
        observePreferences()
        startStudyTimeTracker()
        bootstrap()
    }

    fun setAppForeground(active: Boolean) {
        isAppActive = active
    }

    private fun startStudyTimeTracker() {
        viewModelScope.launch {
            while (true) {
                delay(10_000L)
                if (isAppActive && !_uiState.value.isLoadingSplash) {
                    preferences.addStudySeconds(10L)
                }
            }
        }
    }

    private fun observePreferences() {
        viewModelScope.launch {
            preferences.themeMode.collect { mode ->
                _uiState.update { it.copy(themeMode = mode) }
            }
        }
        viewModelScope.launch {
            preferences.readingSize.collect { size ->
                _uiState.update { it.copy(readingSize = size) }
            }
        }
        viewModelScope.launch {
            preferences.audioAccent.collect { accent ->
                _uiState.update { it.copy(audioAccent = accent) }
            }
        }
        viewModelScope.launch {
            preferences.autoPronunciation.collect { enabled ->
                _uiState.update { it.copy(autoPronunciation = enabled) }
            }
        }
        viewModelScope.launch {
            preferences.hapticFeedback.collect { enabled ->
                _uiState.update { it.copy(hapticFeedback = enabled) }
            }
        }
        viewModelScope.launch {
            preferences.searchSuggestions.collect { enabled ->
                _uiState.update { it.copy(searchSuggestions = enabled) }
            }
        }
        viewModelScope.launch {
            preferences.keepScreenAwake.collect { enabled ->
                _uiState.update { it.copy(keepScreenAwake = enabled) }
            }
        }
        viewModelScope.launch {
            preferences.exampleHighlighting.collect { enabled ->
                _uiState.update { it.copy(exampleHighlighting = enabled) }
            }
        }
        viewModelScope.launch {
            preferences.dailyVocabulary.collect { enabled ->
                _uiState.update { it.copy(dailyVocabulary = enabled) }
            }
        }
        viewModelScope.launch {
            preferences.notificationsEnabled.collect { enabled ->
                _uiState.update { it.copy(notificationsEnabled = enabled) }
            }
        }
        viewModelScope.launch {
            preferences.dailyReminderEnabled.collect { enabled ->
                _uiState.update { it.copy(dailyReminderEnabled = enabled) }
            }
        }
        viewModelScope.launch {
            preferences.studyTimeSeconds.collect { seconds ->
                _uiState.update { it.copy(studyTimeSeconds = seconds) }
            }
        }
    }

    private fun bootstrap() {
        viewModelScope.launch {
            try {
                val startedAt = System.currentTimeMillis()
                val stats = repository.initialize { percent ->
                    _uiState.update {
                        it.copy(
                            isPreparingDictionary = true,
                            dictionaryPrepProgress = percent,
                        )
                    }
                }
                val eotd = repository.getExpressionOfTheDay()
                val wotd = repository.getWordOfTheDay()
                val bookmarks = repository.getBookmarkedEntries()
                val favorites = repository.getFavoriteEntries()
                val history = repository.getHistoryEntries(limit = 80)
                val historyCount = repository.getHistoryCount()
                val recentSearches = repository.getRecentSearchQueries(limit = 10)
                val letters = repository.getAvailableLetters(EntryTypeFilter.ALL)
                val initialBrowse = repository.searchEntries(
                    query = "",
                    typeFilter = EntryTypeFilter.ALL,
                    limit = pageSize,
                    offset = 0,
                )

                val spotlight = history.firstOrNull()?.entry
                    ?: repository.searchEntries(query = "birds of a feather", typeFilter = EntryTypeFilter.IDIOM, limit = 1).entries.firstOrNull()
                    ?: wotd
                    ?: initialBrowse.entries.firstOrNull()

                val elapsed = System.currentTimeMillis() - startedAt
                if (elapsed < 750L) delay(750L - elapsed)

                _uiState.update {
                    it.copy(
                        isLoadingSplash = false,
                        isPreparingDictionary = false,
                        dictionaryPrepProgress = null,
                        initError = null,
                        stats = stats,
                        expressionOfTheDay = eotd,
                        wordOfTheDay = wotd,
                        recentSpotlightEntry = spotlight,
                        bookmarks = bookmarks,
                        favorites = favorites,
                        recentHistory = history,
                        historyCount = historyCount,
                        recentSearches = recentSearches,
                        availableLetters = listOf("All") + letters,
                        searchResults = initialBrowse.entries,
                        hasMoreResults = initialBrowse.hasMore,
                        lastSearchMs = initialBrowse.elapsedMs,
                        lastSearchUsedFts = initialBrowse.usedFts,
                    )
                }
            } catch (e: Exception) {
                val friendly = DatabaseStorageGuard.wrapIfStorageError(e, "Lexora's offline dictionary")
                _uiState.update {
                    it.copy(
                        isLoadingSplash = false,
                        isPreparingDictionary = false,
                        initError = friendly.localizedMessage ?: "Failed to initialize offline dictionary.",
                    )
                }
            }
        }
    }

    fun selectTab(tab: LexoraTab) {
        _uiState.update {
            it.copy(
                activeTab = tab,
                isHomeSearchActive = false,
                showDeveloperProfile = false,
            )
        }
        if (tab == LexoraTab.BOOKMARKS) refreshSavedEntries()
        if (tab == LexoraTab.HOME) refreshHomeMeta()
    }

    fun selectSavedTab(tab: SavedTab) {
        _uiState.update { it.copy(activeSavedTab = tab) }
    }

    fun openDeveloperProfile() {
        _uiState.update { it.copy(showDeveloperProfile = true) }
    }

    fun closeDeveloperProfile() {
        _uiState.update { it.copy(showDeveloperProfile = false) }
    }

    fun exploreMoreFromDetail() {
        val currentWord = when (val active = _uiState.value.activeDetail) {
            is ActiveDetail.Word -> active.detail.normalizedWord
            is ActiveDetail.Idiom -> active.detail.headword
            is ActiveDetail.Preposition -> active.detail.expression
            null -> ""
        }
        _uiState.update {
            it.copy(
                detailStack = emptyList(),
                showDeveloperProfile = false,
                activeTab = LexoraTab.SEARCH,
                searchQuery = currentWord,
                selectedTypeFilter = EntryTypeFilter.ALL,
                selectedPrepositionSubFilter = PrepositionSubFilter.ALL,
                selectedLetter = "All",
                isHomeSearchActive = false,
            )
        }
        if (currentWord.isNotBlank()) {
            runSearchNow(
                query = currentWord,
                filter = EntryTypeFilter.ALL,
                subFilter = PrepositionSubFilter.ALL,
                letter = "All",
                direction = SearchDirection.BOTH,
            )
        }
    }

    fun requestExitConfirm(show: Boolean) {
        _uiState.update { it.copy(showExitConfirm = show) }
    }

    fun setSearchDirection(direction: SearchDirection) {
        _uiState.update { it.copy(searchDirection = direction) }
        val state = _uiState.value
        if (state.homeQuery.isNotBlank()) {
            updateHomeQuery(state.homeQuery)
        }
        if (state.searchQuery.isNotBlank()) {
            runSearchNow(
                query = state.searchQuery,
                filter = state.selectedTypeFilter,
                subFilter = state.selectedPrepositionSubFilter,
                letter = state.selectedLetter,
                direction = direction,
            )
        }
    }

    fun openCategoryInSearch(filter: EntryTypeFilter) {
        _uiState.update {
            it.copy(
                activeTab = LexoraTab.SEARCH,
                isHomeSearchActive = false,
                searchQuery = "",
                selectedTypeFilter = filter,
                selectedPrepositionSubFilter = PrepositionSubFilter.ALL,
                selectedLetter = "All",
            )
        }
        refreshLettersAndSearch(filter, PrepositionSubFilter.ALL, "", "All")
    }

    fun setHomeSearchActive(active: Boolean) {
        _uiState.update { it.copy(isHomeSearchActive = active) }
    }

    fun updateHomeQuery(query: String) {
        _uiState.update {
            it.copy(
                homeQuery = query,
                isHomeSearchActive = true,
                isFetchingHomeSuggestions = query.isNotBlank(),
            )
        }
        homeSearchJob?.cancel()
        if (query.isBlank()) {
            _uiState.update {
                it.copy(homeSuggestions = emptyList(), isFetchingHomeSuggestions = false, homeSearchMs = 0.0)
            }
            return
        }
        homeSearchJob = viewModelScope.launch {
            delay(120L)
            val direction = _uiState.value.searchDirection
            val result = repository.searchEntries(
                query = query,
                direction = direction,
                limit = 12,
                offset = 0,
            )
            _uiState.update {
                it.copy(
                    homeSuggestions = result.entries,
                    homeSearchMs = result.elapsedMs,
                    isFetchingHomeSuggestions = false,
                )
            }
        }
    }

    fun clearHomeSearch() {
        homeSearchJob?.cancel()
        _uiState.update {
            it.copy(
                homeQuery = "",
                homeSuggestions = emptyList(),
                isFetchingHomeSuggestions = false,
                homeSearchMs = 0.0,
                isHomeSearchActive = false,
            )
        }
    }

    fun submitHomeSearchToTab() {
        val query = _uiState.value.homeQuery.trim()
        if (query.isEmpty()) return
        recordSearchQuery(query)
        _uiState.update {
            it.copy(
                activeTab = LexoraTab.SEARCH,
                searchQuery = query,
                selectedTypeFilter = EntryTypeFilter.ALL,
                selectedPrepositionSubFilter = PrepositionSubFilter.ALL,
                selectedLetter = "All",
                isHomeSearchActive = false,
            )
        }
        runSearchNow(query, EntryTypeFilter.ALL, PrepositionSubFilter.ALL, "All", _uiState.value.searchDirection)
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query, isSearching = true) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(120L)
            val state = _uiState.value
            val result = repository.searchEntries(
                query = query,
                typeFilter = state.selectedTypeFilter,
                prepositionSubFilter = state.selectedPrepositionSubFilter,
                letterFilter = if (query.isBlank()) state.selectedLetter else null,
                direction = state.searchDirection,
                limit = pageSize,
                offset = 0,
            )
            _uiState.update {
                it.copy(
                    searchResults = result.entries,
                    hasMoreResults = result.hasMore,
                    lastSearchMs = result.elapsedMs,
                    lastSearchUsedFts = result.usedFts,
                    isSearching = false,
                )
            }
        }
    }

    fun loadMoreSearchResults() {
        val state = _uiState.value
        if (state.isLoadingMore || state.isSearching || !state.hasMoreResults) return
        val currentOffset = state.searchResults.size
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            val result = repository.searchEntries(
                query = state.searchQuery,
                typeFilter = state.selectedTypeFilter,
                prepositionSubFilter = state.selectedPrepositionSubFilter,
                letterFilter = if (state.searchQuery.isBlank()) state.selectedLetter else null,
                direction = state.searchDirection,
                limit = pageSize,
                offset = currentOffset,
            )
            _uiState.update { latest ->
                val existingKeys = latest.searchResults.map { it.uniqueKey }.toHashSet()
                val appended = result.entries.filterNot { existingKeys.contains(it.uniqueKey) }
                latest.copy(
                    searchResults = latest.searchResults + appended,
                    hasMoreResults = result.hasMore,
                    isLoadingMore = false,
                )
            }
        }
    }

    fun selectTypeFilter(filter: EntryTypeFilter) {
        val currentQuery = _uiState.value.searchQuery
        val nextSub = if (filter == EntryTypeFilter.PREPOSITION) {
            _uiState.value.selectedPrepositionSubFilter
        } else {
            PrepositionSubFilter.ALL
        }
        _uiState.update {
            it.copy(
                selectedTypeFilter = filter,
                selectedPrepositionSubFilter = nextSub,
                selectedLetter = "All",
            )
        }
        refreshLettersAndSearch(filter, nextSub, currentQuery, "All")
    }

    fun selectPrepositionSubFilter(subFilter: PrepositionSubFilter) {
        val currentQuery = _uiState.value.searchQuery
        _uiState.update {
            it.copy(
                selectedTypeFilter = EntryTypeFilter.PREPOSITION,
                selectedPrepositionSubFilter = subFilter,
                selectedLetter = "All",
            )
        }
        refreshLettersAndSearch(EntryTypeFilter.PREPOSITION, subFilter, currentQuery, "All")
    }

    fun selectLetter(letter: String) {
        _uiState.update { it.copy(selectedLetter = letter) }
        val state = _uiState.value
        runSearchNow(
            query = state.searchQuery,
            filter = state.selectedTypeFilter,
            subFilter = state.selectedPrepositionSubFilter,
            letter = letter,
            direction = state.searchDirection,
        )
    }

    fun resolveAndOpenRelated(expression: String, preferredSource: EntrySource) {
        viewModelScope.launch {
            val target = repository.resolveRelatedTarget(expression, preferredSource)
            if (target != null) {
                openEntry(target, queryToSave = null, pushToStack = true)
            } else {
                recordSearchQuery(expression)
                _uiState.update {
                    it.copy(
                        detailStack = emptyList(),
                        activeTab = LexoraTab.SEARCH,
                        searchQuery = expression,
                        selectedTypeFilter = EntryTypeFilter.ALL,
                        selectedPrepositionSubFilter = PrepositionSubFilter.ALL,
                        selectedLetter = "All",
                        isHomeSearchActive = false,
                    )
                }
                runSearchNow(expression, EntryTypeFilter.ALL, PrepositionSubFilter.ALL, "All", SearchDirection.BOTH)
            }
        }
    }

    fun applyRecentSearch(query: String, onHome: Boolean = false) {
        if (onHome) {
            updateHomeQuery(query)
        } else {
            _uiState.update { it.copy(searchQuery = query) }
            val state = _uiState.value
            runSearchNow(query, state.selectedTypeFilter, state.selectedPrepositionSubFilter, "All", state.searchDirection)
        }
    }

    fun deleteRecentSearch(query: String) {
        viewModelScope.launch {
            repository.deleteSearchQuery(query)
            val updated = repository.getRecentSearchQueries(limit = 10)
            _uiState.update { it.copy(recentSearches = updated) }
        }
    }

    fun clearRecentSearches() {
        viewModelScope.launch {
            repository.clearSearchHistory()
            _uiState.update { it.copy(recentSearches = emptyList()) }
        }
    }

    fun recordSearchQuery(query: String) {
        val cleaned = query.trim()
        if (cleaned.length < 2) return
        viewModelScope.launch {
            repository.recordSearchQuery(cleaned)
            val updated = repository.getRecentSearchQueries(limit = 10)
            _uiState.update { it.copy(recentSearches = updated) }
        }
    }

    private fun refreshLettersAndSearch(
        filter: EntryTypeFilter,
        subFilter: PrepositionSubFilter,
        query: String,
        letter: String,
    ) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _uiState.update { it.copy(isSearching = true) }
            val letters = repository.getAvailableLetters(filter, subFilter)
            val result = repository.searchEntries(
                query = query,
                typeFilter = filter,
                prepositionSubFilter = subFilter,
                letterFilter = if (query.isBlank()) letter else null,
                direction = _uiState.value.searchDirection,
                limit = pageSize,
                offset = 0,
            )
            _uiState.update {
                it.copy(
                    availableLetters = listOf("All") + letters,
                    searchResults = result.entries,
                    hasMoreResults = result.hasMore,
                    lastSearchMs = result.elapsedMs,
                    lastSearchUsedFts = result.usedFts,
                    isSearching = false,
                )
            }
        }
    }

    private fun runSearchNow(
        query: String,
        filter: EntryTypeFilter,
        subFilter: PrepositionSubFilter,
        letter: String,
        direction: SearchDirection,
    ) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _uiState.update { it.copy(isSearching = true) }
            val result = repository.searchEntries(
                query = query,
                typeFilter = filter,
                prepositionSubFilter = subFilter,
                letterFilter = if (query.isBlank()) letter else null,
                direction = direction,
                limit = pageSize,
                offset = 0,
            )
            _uiState.update {
                it.copy(
                    searchResults = result.entries,
                    hasMoreResults = result.hasMore,
                    lastSearchMs = result.elapsedMs,
                    lastSearchUsedFts = result.usedFts,
                    isSearching = false,
                )
            }
        }
    }

    fun openEntry(ref: EntryRef, queryToSave: String? = null, pushToStack: Boolean = false) {
        if (!queryToSave.isNullOrBlank()) {
            recordSearchQuery(queryToSave)
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingDetail = true, isHomeSearchActive = false) }
            val detail: ActiveDetail? = when (ref.source) {
                EntrySource.WORD -> repository.getWordDetail(ref.id, recordInHistory = true)?.let { ActiveDetail.Word(it) }
                EntrySource.IDIOM -> repository.getEntryDetail(ref.id, recordInHistory = true)?.let { ActiveDetail.Idiom(it) }
                EntrySource.PREPOSITION -> repository.getPrepositionDetail(ref.id, recordInHistory = true)?.let { ActiveDetail.Preposition(it) }
            }
            if (detail == null) {
                _uiState.update { it.copy(isLoadingDetail = false) }
                return@launch
            }
            val history = repository.getHistoryEntries(limit = 80)
            val historyCount = repository.getHistoryCount()
            _uiState.update { state ->
                val newStack = if (pushToStack && state.detailStack.isNotEmpty()) {
                    if (state.detailStack.last().ref == ref) state.detailStack else state.detailStack + detail
                } else {
                    listOf(detail)
                }
                state.copy(
                    detailStack = newStack,
                    isLoadingDetail = false,
                    recentHistory = history,
                    historyCount = historyCount,
                    recentSpotlightEntry = history.firstOrNull()?.entry ?: state.recentSpotlightEntry,
                )
            }
        }
    }

    fun navigateBackFromDetail() {
        _uiState.update { state ->
            if (state.detailStack.size > 1) {
                state.copy(detailStack = state.detailStack.dropLast(1))
            } else {
                state.copy(detailStack = emptyList())
            }
        }
    }

    fun toggleBookmark(ref: EntryRef) {
        viewModelScope.launch {
            val nowBookmarked = repository.toggleBookmark(ref.source, ref.id)
            val bookmarks = repository.getBookmarkedEntries()
            val favorites = repository.getFavoriteEntries()
            _uiState.update { state ->
                state.copy(
                    bookmarks = bookmarks,
                    favorites = favorites,
                    expressionOfTheDay = state.expressionOfTheDay?.let {
                        if (it.ref == ref) it.copy(isBookmarked = nowBookmarked) else it
                    },
                    wordOfTheDay = state.wordOfTheDay?.let {
                        if (it.ref == ref) it.copy(isBookmarked = nowBookmarked) else it
                    },
                    recentSpotlightEntry = state.recentSpotlightEntry?.let {
                        if (it.ref == ref) it.copy(isBookmarked = nowBookmarked) else it
                    },
                    homeSuggestions = state.homeSuggestions.map {
                        if (it.ref == ref) it.copy(isBookmarked = nowBookmarked) else it
                    },
                    searchResults = state.searchResults.map {
                        if (it.ref == ref) it.copy(isBookmarked = nowBookmarked) else it
                    },
                    recentHistory = state.recentHistory.map { item ->
                        if (item.entry.ref == ref) item.copy(entry = item.entry.copy(isBookmarked = nowBookmarked)) else item
                    },
                    detailStack = state.detailStack.map { active ->
                        if (active.ref != ref) active
                        else when (active) {
                            is ActiveDetail.Idiom -> ActiveDetail.Idiom(active.detail.copy(isBookmarked = nowBookmarked))
                            is ActiveDetail.Word -> ActiveDetail.Word(active.detail.copy(isBookmarked = nowBookmarked))
                            is ActiveDetail.Preposition -> ActiveDetail.Preposition(active.detail.copy(isBookmarked = nowBookmarked))
                        }
                    },
                )
            }
        }
    }

    fun toggleFavorite(ref: EntryRef) {
        viewModelScope.launch {
            val nowFavorite = repository.toggleFavorite(ref.source, ref.id)
            val favorites = repository.getFavoriteEntries()
            val bookmarks = repository.getBookmarkedEntries()
            _uiState.update { state ->
                state.copy(
                    favorites = favorites,
                    bookmarks = bookmarks,
                    recentHistory = state.recentHistory.map { item ->
                        if (item.entry.ref == ref) item.copy(entry = item.entry.copy(isFavorite = nowFavorite)) else item
                    },
                )
            }
        }
    }

    fun clearAllBookmarks() {
        viewModelScope.launch {
            repository.clearBookmarks()
            val favorites = repository.getFavoriteEntries()
            _uiState.update { state ->
                state.copy(
                    bookmarks = emptyList(),
                    favorites = favorites,
                    expressionOfTheDay = state.expressionOfTheDay?.copy(isBookmarked = false),
                    wordOfTheDay = state.wordOfTheDay?.copy(isBookmarked = false),
                    recentSpotlightEntry = state.recentSpotlightEntry?.copy(isBookmarked = false),
                    homeSuggestions = state.homeSuggestions.map { it.copy(isBookmarked = false) },
                    searchResults = state.searchResults.map { it.copy(isBookmarked = false) },
                    recentHistory = state.recentHistory.map { it.copy(entry = it.entry.copy(isBookmarked = false)) },
                    detailStack = state.detailStack.map { active ->
                        when (active) {
                            is ActiveDetail.Idiom -> ActiveDetail.Idiom(active.detail.copy(isBookmarked = false))
                            is ActiveDetail.Word -> ActiveDetail.Word(active.detail.copy(isBookmarked = false))
                            is ActiveDetail.Preposition -> ActiveDetail.Preposition(active.detail.copy(isBookmarked = false))
                        }
                    },
                )
            }
        }
    }

    fun clearAllFavorites() {
        viewModelScope.launch {
            repository.clearFavorites()
            _uiState.update { state ->
                state.copy(
                    favorites = emptyList(),
                    bookmarks = state.bookmarks.map { it.copy(isFavorite = false) },
                    recentHistory = state.recentHistory.map { it.copy(entry = it.entry.copy(isFavorite = false)) },
                )
            }
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
            _uiState.update { it.copy(recentHistory = emptyList(), historyCount = 0) }
        }
    }

    fun resetStudyTime() {
        viewModelScope.launch { preferences.resetStudyTime() }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun setReadingSize(size: ReadingSize) {
        viewModelScope.launch { preferences.setReadingSize(size) }
    }

    fun setAudioAccent(accent: AudioAccent) {
        viewModelScope.launch { preferences.setAudioAccent(accent) }
    }

    fun setAutoPronunciation(enabled: Boolean) {
        viewModelScope.launch { preferences.setAutoPronunciation(enabled) }
    }

    fun setHapticFeedback(enabled: Boolean) {
        viewModelScope.launch { preferences.setHapticFeedback(enabled) }
    }

    fun setSearchSuggestions(enabled: Boolean) {
        viewModelScope.launch { preferences.setSearchSuggestions(enabled) }
    }

    fun setKeepScreenAwake(enabled: Boolean) {
        viewModelScope.launch { preferences.setKeepScreenAwake(enabled) }
    }

    fun setExampleHighlighting(enabled: Boolean) {
        viewModelScope.launch { preferences.setExampleHighlighting(enabled) }
    }

    fun setDailyVocabulary(enabled: Boolean) {
        viewModelScope.launch { preferences.setDailyVocabulary(enabled) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setNotificationsEnabled(enabled) }
    }

    fun setDailyReminderEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setDailyReminderEnabled(enabled) }
    }

    fun verifyLocalDatabases() {
        viewModelScope.launch {
            _uiState.update { it.copy(isVerifyingDatabases = true) }
            val (stats, report) = repository.verifyOfflineDatabases()
            _uiState.update {
                it.copy(
                    stats = stats,
                    isVerifyingDatabases = false,
                    verificationReport = report,
                )
            }
        }
    }

    private fun refreshSavedEntries() {
        viewModelScope.launch {
            val bookmarks = repository.getBookmarkedEntries()
            val favorites = repository.getFavoriteEntries()
            val history = repository.getHistoryEntries(limit = 80)
            val historyCount = repository.getHistoryCount()
            _uiState.update {
                it.copy(
                    bookmarks = bookmarks,
                    favorites = favorites,
                    recentHistory = history,
                    historyCount = historyCount,
                )
            }
        }
    }

    private fun refreshHomeMeta() {
        viewModelScope.launch {
            val history = repository.getHistoryEntries(limit = 80)
            val historyCount = repository.getHistoryCount()
            val bookmarks = repository.getBookmarkedEntries()
            val favorites = repository.getFavoriteEntries()
            val recentSearches = repository.getRecentSearchQueries(limit = 10)
            _uiState.update {
                it.copy(
                    recentHistory = history,
                    historyCount = historyCount,
                    bookmarks = bookmarks,
                    favorites = favorites,
                    recentSearches = recentSearches,
                    recentSpotlightEntry = history.firstOrNull()?.entry ?: it.recentSpotlightEntry,
                )
            }
        }
    }
}
