package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.EntryTypeFilter
import com.example.ui.LexoraTab
import com.example.ui.LexoraViewModel
import com.example.ui.screens.BookmarksScreen
import com.example.ui.screens.EntryDetailScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.LexoraTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LexoraApp()
        }
    }
}

private data class NavDestination(
    val tab: LexoraTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val lexoraDestinations = listOf(
    NavDestination(LexoraTab.HOME, R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home),
    NavDestination(LexoraTab.SEARCH, R.string.nav_search, Icons.Filled.Search, Icons.Outlined.Search),
    NavDestination(LexoraTab.BOOKMARKS, R.string.nav_bookmarks, Icons.Filled.Bookmark, Icons.Outlined.BookmarkBorder),
    NavDestination(LexoraTab.SETTINGS, R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings),
)

@Composable
private fun LexoraApp(viewModel: LexoraViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LexoraTheme(
        themeMode = state.themeMode,
        textScale = state.readingSize.scale,
    ) {
        when {
            state.isLoadingSplash || state.initError != null -> {
                SplashScreen(errorMessage = state.initError)
            }

            state.selectedEntry != null -> {
                val entry = state.selectedEntry ?: return@LexoraTheme
                EntryDetailScreen(
                    entry = entry,
                    onBack = viewModel::closeEntryDetail,
                    onToggleBookmark = { viewModel.toggleBookmark(entry.id) },
                    onRelatedClick = viewModel::searchRelatedExpression,
                )
            }

            else -> {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useNavRail = maxWidth >= 600.dp

                    if (useNavRail) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface,
                            ) {
                                Spacer(modifier = Modifier.weight(1f))
                                lexoraDestinations.forEach { dest ->
                                    val selected = state.activeTab == dest.tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(dest.tab) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = stringResource(dest.labelRes),
                                            )
                                        },
                                        label = { Text(stringResource(dest.labelRes)) },
                                        modifier = Modifier.testTag("nav_${dest.tab.route}"),
                                    )
                                }
                                Spacer(modifier = Modifier.weight(1f))
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                LexoraTabContent(viewModel, state)
                            }
                        }
                    } else {
                        Scaffold(
                            contentWindowInsets = WindowInsets(0, 0, 0, 0),
                            bottomBar = {
                                NavigationBar(
                                    windowInsets = WindowInsets.navigationBars,
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 3.dp,
                                ) {
                                    lexoraDestinations.forEach { dest ->
                                        val selected = state.activeTab == dest.tab
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { viewModel.selectTab(dest.tab) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                    contentDescription = stringResource(dest.labelRes),
                                                )
                                            },
                                            label = { Text(stringResource(dest.labelRes)) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                            ),
                                            modifier = Modifier.testTag("nav_${dest.tab.route}"),
                                        )
                                    }
                                }
                            },
                        ) { innerPadding ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding),
                            ) {
                                LexoraTabContent(viewModel, state)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LexoraTabContent(
    viewModel: LexoraViewModel,
    state: com.example.ui.LexoraUiState,
) {
    AnimatedContent(
        targetState = state.activeTab,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "lexora_tab_transition",
    ) { tab ->
        when (tab) {
            LexoraTab.HOME -> HomeScreen(
                state = state,
                onSearchBarClick = { viewModel.openCategoryInSearch(EntryTypeFilter.ALL) },
                onCategoryClick = viewModel::openCategoryInSearch,
                onEntryClick = viewModel::openEntryDetail,
                onToggleBookmark = viewModel::toggleBookmark,
                onOpenBookmarks = { viewModel.selectTab(LexoraTab.BOOKMARKS) },
            )

            LexoraTab.SEARCH -> SearchScreen(
                state = state,
                onQueryChange = viewModel::updateSearchQuery,
                onTypeFilterSelect = viewModel::selectTypeFilter,
                onLetterSelect = viewModel::selectLetter,
                onEntryClick = viewModel::openEntryDetail,
                onToggleBookmark = viewModel::toggleBookmark,
            )

            LexoraTab.BOOKMARKS -> BookmarksScreen(
                state = state,
                onEntryClick = viewModel::openEntryDetail,
                onToggleBookmark = viewModel::toggleBookmark,
                onClearAllBookmarks = viewModel::clearAllBookmarks,
            )

            LexoraTab.SETTINGS -> SettingsScreen(
                state = state,
                onSelectTheme = viewModel::setThemeMode,
                onSelectReadingSize = viewModel::setReadingSize,
                onClearHistory = viewModel::clearHistory,
            )
        }
    }
}
