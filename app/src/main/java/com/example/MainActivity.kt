package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.LexoraTab
import com.example.ui.LexoraUiState
import com.example.ui.LexoraViewModel
import com.example.ui.screens.BookmarksScreen
import com.example.ui.screens.EntryDetailScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.LexoraPurple
import com.example.ui.theme.LexoraPurpleBright
import com.example.ui.theme.LexoraTheme
import com.example.ui.theme.LocalLexoraMeta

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
    NavDestination(LexoraTab.HOME, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home),
    NavDestination(LexoraTab.SEARCH, R.string.nav_search, Icons.Rounded.Search, Icons.Outlined.Search),
    NavDestination(LexoraTab.BOOKMARKS, R.string.nav_bookmarks, Icons.Rounded.Bookmark, Icons.Outlined.BookmarkBorder),
    NavDestination(LexoraTab.SETTINGS, R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings),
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
                                LexoraRoundedBottomBar(
                                    activeTab = state.activeTab,
                                    onSelectTab = viewModel::selectTab,
                                )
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

/**
 * Custom rounded-top bottom navigation bar reproducing both Light & Dark Mode
 * reference screenshots (soft lavender pill halo in Light, glowing violet capsule in Dark).
 */
@Composable
private fun LexoraRoundedBottomBar(
    activeTab: LexoraTab,
    onSelectTab: (LexoraTab) -> Unit,
) {
    val isDark = LocalLexoraMeta.current.isDark
    val barShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (isDark) 18.dp else 14.dp,
                shape = barShape,
                ambientColor = LexoraPurple.copy(alpha = if (isDark) 0.30f else 0.14f),
                spotColor = LexoraPurple.copy(alpha = if (isDark) 0.32f else 0.16f),
            ),
        shape = barShape,
        color = if (isDark) Color(0xFF100E1B) else Color.White,
        border = BorderStroke(
            width = 1.dp,
            color = if (isDark) Color(0xFF282142) else Color(0xFFEDE8FB),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            lexoraDestinations.forEach { dest ->
                val selected = activeTab == dest.tab
                val interactionSource = remember { MutableInteractionSource() }
                val activeBrush = if (isDark) {
                    Brush.verticalGradient(
                        listOf(LexoraPurpleBright.copy(alpha = 0.58f), Color(0xFF2E1769).copy(alpha = 0.72f))
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(Color(0xFFE7DDFF), Color(0xFFF0E9FF))
                    )
                }
                val contentColor = when {
                    selected && isDark -> Color.White
                    selected && !isDark -> LexoraPurple
                    isDark -> Color(0xFF9F9CB8)
                    else -> Color(0xFF454865)
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                        .clip(RoundedCornerShape(29.dp))
                        .then(
                            if (selected) {
                                Modifier.background(activeBrush, RoundedCornerShape(29.dp))
                            } else {
                                Modifier
                            }
                        )
                        .testTag("nav_${dest.tab.route}")
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = { onSelectTab(dest.tab) },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                            contentDescription = stringResource(dest.labelRes),
                            tint = contentColor,
                            modifier = Modifier.size(23.dp),
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(dest.labelRes),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = contentColor,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LexoraTabContent(
    viewModel: LexoraViewModel,
    state: LexoraUiState,
) {
    AnimatedContent(
        targetState = state.activeTab,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "lexora_tab_transition",
    ) { tab ->
        when (tab) {
            LexoraTab.HOME -> HomeScreen(
                state = state,
                onHomeQueryChange = viewModel::updateHomeQuery,
                onHomeSearchActiveChange = viewModel::setHomeSearchActive,
                onClearHomeSearch = viewModel::clearHomeSearch,
                onSubmitHomeSearch = viewModel::submitHomeSearchToTab,
                onSelectSearchDirection = viewModel::setSearchDirection,
                onCategoryClick = viewModel::openCategoryInSearch,
                onEntryClick = viewModel::openEntryDetail,
                onToggleBookmark = viewModel::toggleBookmark,
                onOpenBookmarks = { viewModel.selectTab(LexoraTab.BOOKMARKS) },
                onApplyRecentSearch = { viewModel.applyRecentSearch(it, onHome = true) },
                onDeleteRecentSearch = viewModel::deleteRecentSearch,
                onClearRecentSearches = viewModel::clearRecentSearches,
            )

            LexoraTab.SEARCH -> SearchScreen(
                state = state,
                onQueryChange = viewModel::updateSearchQuery,
                onSelectSearchDirection = viewModel::setSearchDirection,
                onTypeFilterSelect = viewModel::selectTypeFilter,
                onLetterSelect = viewModel::selectLetter,
                onEntryClick = viewModel::openEntryDetail,
                onToggleBookmark = viewModel::toggleBookmark,
                onApplyRecentSearch = { viewModel.applyRecentSearch(it, onHome = false) },
                onDeleteRecentSearch = viewModel::deleteRecentSearch,
                onClearRecentSearches = viewModel::clearRecentSearches,
            )

            LexoraTab.BOOKMARKS -> BookmarksScreen(
                state = state,
                onEntryClick = { viewModel.openEntryDetail(it) },
                onToggleBookmark = viewModel::toggleBookmark,
                onClearAllBookmarks = viewModel::clearAllBookmarks,
            )

            LexoraTab.SETTINGS -> SettingsScreen(
                state = state,
                onSelectTheme = viewModel::setThemeMode,
                onSelectReadingSize = viewModel::setReadingSize,
                onClearHistory = viewModel::clearHistory,
                onClearSearchHistory = viewModel::clearRecentSearches,
            )
        }
    }
}
