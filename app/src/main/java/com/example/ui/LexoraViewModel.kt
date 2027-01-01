package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DatabaseStats
import com.example.data.DictionaryEntryDetail
import com.example.data.DictionaryEntrySummary
import com.example.data.EntryTypeFilter
import com.example.data.HistoryItem
import com.example.data.LexoraRepository
import com.example.data.PreferencesManager
import com.example.data.ReadingSize
import com.example.data.ThemeMode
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
    val initError: String? = null,
    val activeTab: LexoraTab = LexoraTab.HOME,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val readingSize: ReadingSize = ReadingSize.NORMAL,
    val stats: DatabaseStats = DatabaseStats(),
    val expressionOfTheDay: DictionaryEntrySummary? = null,
    val recentHistory: List<HistoryItem> = emptyList(),
    val historyCount: Int = 0,
    val bookmarks: List<DictionaryEntrySummary> = emptyList(),
    val searchQuery: String = "",
    val selectedTypeFilter: EntryTypeFilter = EntryTypeFilter.ALL,
    val selectedLetter: String = "All",
    val availableLetters: List<String> = emptyList(),
    val searchResults: List<DictionaryEntrySummary> = emptyList(),
    val lastSearchMs: Double = 0.0,
    val lastSearchUsedFts: Boolean = false,
    val isSearching: Boolean = false,
    val selectedEntry: DictionaryEntryDetail? = null,
    val isLoadingDetail: Boolean = false,
)

class LexoraViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = LexoraRepository(application)
    private val preferences = PreferencesManager(application)

    private val _uiState = MutableStateFlow(LexoraUiState())
    val uiState: StateFlow<LexoraUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null

    init {
        observePreferences()
        bootstrap()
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
    }

    private fun bootstrap() {
        viewModelScope.launch {
            try {
                val startedAt = System.currentTimeMillis()
                val stats = repository.initialize()
                val eotd = repository.getExpressionOfTheDay()
                val bookmarks = repository.getBookmarkedEntries()
                val history = repository.getHistoryEntries(limit = 10)
                val historyCount = repository.getHistoryCount()
                val letters = repository.getAvailableLetters(EntryTypeFilter.ALL)
                val initialBrowse = repository.searchEntries(query = "", typeFilter = EntryTypeFilter.ALL)

                // Keep branded splash visible briefly so the loading animation feels deliberate
                val elapsed = System.currentTimeMillis() - startedAt
                if (elapsed < 1100L) delay(1100L - elapsed)

                _uiState.update {
                    it.copy(
                        isLoadingSplash = false,
                        initError = null,
                        stats = stats,
                        expressionOfTheDay = eotd,
                        bookmarks = bookmarks,
                        recentHistory = history,
                        historyCount = historyCount,
                        availableLetters = listOf("All") + letters,
                        searchResults = initialBrowse.entries,
                        lastSearchMs = initialBrowse.elapsedMs,
                        lastSearchUsedFts = initialBrowse.usedFts,
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingSplash = false,
                        initError = e.localizedMessage ?: "Failed to initialize offline dictionary.",
                    )
                }
            }
        }
    }

    fun selectTab(tab: LexoraTab) {
        _uiState.update { it.copy(activeTab = tab) }
        if (tab == LexoraTab.BOOKMARKS) refreshBookmarks()
        if (tab == LexoraTab.HOME) refreshHomeMeta()
    }

    fun openCategoryInSearch(filter: EntryTypeFilter) {
        _uiState.update {
            it.copy(
                activeTab = LexoraTab.SEARCH,
                searchQuery = "",
                selectedTypeFilter = filter,
                selectedLetter = "All",
            )
        }
        refreshLettersAndSearch(filter, "", "All")
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query, isSearching = true) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(110L)
            val state = _uiState.value
            val result = repository.searchEntries(
                query = query,
                typeFilter = state.selectedTypeFilter,
                letterFilter = if (query.isBlank()) state.selectedLetter else null,
            )
            _uiState.update {
                it.copy(
                    searchResults = result.entries,
                    lastSearchMs = result.elapsedMs,
                    lastSearchUsedFts = result.usedFts,
                    isSearching = false,
                )
            }
        }
    }

    fun selectTypeFilter(filter: EntryTypeFilter) {
        val currentQuery = _uiState.value.searchQuery
        _uiState.update { it.copy(selectedTypeFilter = filter, selectedLetter = "All") }
        refreshLettersAndSearch(filter, currentQuery, "All")
    }

    fun selectLetter(letter: String) {
        _uiState.update { it.copy(selectedLetter = letter) }
        val state = _uiState.value
        runSearchNow(state.searchQuery, state.selectedTypeFilter, letter)
    }

    fun searchRelatedExpression(expression: String) {
        _uiState.update {
            it.copy(
                selectedEntry = null,
                activeTab = LexoraTab.SEARCH,
                searchQuery = expression,
                selectedTypeFilter = EntryTypeFilter.ALL,
                selectedLetter = "All",
            )
        }
        runSearchNow(expression, EntryTypeFilter.ALL, "All")
    }

    private fun refreshLettersAndSearch(filter: EntryTypeFilter, query: String, letter: String) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _uiState.update { it.copy(isSearching = true) }
            val letters = repository.getAvailableLetters(filter)
            val result = repository.searchEntries(
                query = query,
                typeFilter = filter,
                letterFilter = if (query.isBlank()) letter else null,
            )
            _uiState.update {
                it.copy(
                    availableLetters = listOf("All") + letters,
                    searchResults = result.entries,
                    lastSearchMs = result.elapsedMs,
                    lastSearchUsedFts = result.usedFts,
                    isSearching = false,
                )
            }
        }
    }

    private fun runSearchNow(query: String, filter: EntryTypeFilter, letter: String) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _uiState.update { it.copy(isSearching = true) }
            val result = repository.searchEntries(
                query = query,
                typeFilter = filter,
                letterFilter = if (query.isBlank()) letter else null,
            )
            _uiState.update {
                it.copy(
                    searchResults = result.entries,
                    lastSearchMs = result.elapsedMs,
                    lastSearchUsedFts = result.usedFts,
                    isSearching = false,
                )
            }
        }
    }

    fun openEntryDetail(entryId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingDetail = true) }
            val detail = repository.getEntryDetail(entryId, recordInHistory = true)
            val history = repository.getHistoryEntries(limit = 10)
            val historyCount = repository.getHistoryCount()
            _uiState.update {
                it.copy(
                    selectedEntry = detail,
                    isLoadingDetail = false,
                    recentHistory = history,
                    historyCount = historyCount,
                )
            }
        }
    }

    fun closeEntryDetail() {
        _uiState.update { it.copy(selectedEntry = null) }
    }

    fun toggleBookmark(entryId: Int) {
        viewModelScope.launch {
            val nowBookmarked = repository.toggleBookmark(entryId)
            val bookmarks = repository.getBookmarkedEntries()
            _uiState.update { state ->
                state.copy(
                    bookmarks = bookmarks,
                    expressionOfTheDay = state.expressionOfTheDay?.let {
                        if (it.id == entryId) it.copy(isBookmarked = nowBookmarked) else it
                    },
                    searchResults = state.searchResults.map {
                        if (it.id == entryId) it.copy(isBookmarked = nowBookmarked) else it
                    },
                    recentHistory = state.recentHistory.map { item ->
                        if (item.entry.id == entryId) item.copy(entry = item.entry.copy(isBookmarked = nowBookmarked)) else item
                    },
                    selectedEntry = state.selectedEntry?.let {
                        if (it.id == entryId) it.copy(isBookmarked = nowBookmarked) else it
                    },
                )
            }
        }
    }

    fun clearAllBookmarks() {
        viewModelScope.launch {
            repository.clearBookmarks()
            _uiState.update { state ->
                state.copy(
                    bookmarks = emptyList(),
                    expressionOfTheDay = state.expressionOfTheDay?.copy(isBookmarked = false),
                    searchResults = state.searchResults.map { it.copy(isBookmarked = false) },
                    recentHistory = state.recentHistory.map { it.copy(entry = it.entry.copy(isBookmarked = false)) },
                    selectedEntry = state.selectedEntry?.copy(isBookmarked = false),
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

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun setReadingSize(size: ReadingSize) {
        viewModelScope.launch { preferences.setReadingSize(size) }
    }

    private fun refreshBookmarks() {
        viewModelScope.launch {
            val bookmarks = repository.getBookmarkedEntries()
            _uiState.update { it.copy(bookmarks = bookmarks) }
        }
    }

    private fun refreshHomeMeta() {
        viewModelScope.launch {
            val history = repository.getHistoryEntries(limit = 10)
            val historyCount = repository.getHistoryCount()
            val bookmarks = repository.getBookmarkedEntries()
            _uiState.update {
                it.copy(
                    recentHistory = history,
                    historyCount = historyCount,
                    bookmarks = bookmarks,
                )
            }
        }
    }
}
