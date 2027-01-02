package com.abirxdhack.lexora.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abirxdhack.lexora.R
import com.abirxdhack.lexora.data.DictionaryEntrySummary
import com.abirxdhack.lexora.data.EntryTypeFilter
import com.abirxdhack.lexora.data.SearchDirection
import com.abirxdhack.lexora.ui.LexoraUiState
import com.abirxdhack.lexora.ui.components.EntryTypeBadge
import com.abirxdhack.lexora.ui.components.LexoraAsyncArt
import com.abirxdhack.lexora.ui.components.LexoraCategoryIcon
import com.abirxdhack.lexora.ui.components.SearchSuggestionPanel
import com.abirxdhack.lexora.ui.theme.InterFontFamily
import com.abirxdhack.lexora.ui.theme.LexoraPurple
import com.abirxdhack.lexora.ui.theme.LexoraPurpleBright
import com.abirxdhack.lexora.ui.theme.LexoraPurpleDeep
import com.abirxdhack.lexora.ui.theme.LocalLexoraMeta
import com.abirxdhack.lexora.ui.theme.banglaTextStyle
import java.util.Locale

import com.abirxdhack.lexora.data.EntryRef

@Composable
fun HomeScreen(
    state: LexoraUiState,
    onHomeQueryChange: (String) -> Unit,
    onHomeSearchActiveChange: (Boolean) -> Unit,
    onClearHomeSearch: () -> Unit,
    onSubmitHomeSearch: () -> Unit,
    onSelectSearchDirection: (SearchDirection) -> Unit,
    onCategoryClick: (EntryTypeFilter) -> Unit,
    onEntryClick: (EntryRef, String?) -> Unit,
    onToggleBookmark: (EntryRef) -> Unit,
    onOpenBookmarks: () -> Unit,
    onApplyRecentSearch: (String) -> Unit,
    onDeleteRecentSearch: (String) -> Unit,
    onClearRecentSearches: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val meta = LocalLexoraMeta.current
    val isDark = meta.isDark
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    var showDirectionMenu by remember { mutableStateOf(false) }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                onHomeQueryChange(spoken)
            }
        }
    }

    fun launchVoiceSearch() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE,
                if (state.searchDirection == SearchDirection.BN_TO_EN) "bn-BD" else Locale.getDefault().toLanguageTag(),
            )
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak a word or idiom…")
        }
        runCatching { voiceLauncher.launch(intent) }
            .onFailure {
                Toast.makeText(context, "Voice search is unavailable on this device", Toast.LENGTH_SHORT).show()
            }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding(),
    ) {
        // Subtle sweeping translucent lavender/violet waves behind top-right corner
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp),
        ) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        if (isDark) LexoraPurple.copy(alpha = 0.28f) else Color(0xFFD6C7FF).copy(alpha = 0.55f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.92f, size.height * 0.12f),
                    radius = size.width * 0.65f,
                ),
                center = Offset(size.width * 0.92f, size.height * 0.12f),
                radius = size.width * 0.65f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        if (isDark) LexoraPurpleBright.copy(alpha = 0.16f) else Color(0xFFE7DEFF).copy(alpha = 0.65f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.72f, size.height * 0.35f),
                    radius = size.width * 0.38f,
                ),
                center = Offset(size.width * 0.72f, size.height * 0.35f),
                radius = size.width * 0.38f,
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 1. Header Row
            item {
                Row(
                    modifier = Modifier
                        .statusBarsPadding()
                        .widthIn(max = 840.dp)
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LexoraAsyncArt(
                        resId = R.drawable.img_lexora_purple_icon,
                        contentDescription = stringResource(R.string.app_name),
                        modifier = Modifier
                            .size(54.dp)
                            .shadow(
                                elevation = if (isDark) 12.dp else 10.dp,
                                shape = RoundedCornerShape(16.dp),
                                ambientColor = LexoraPurple.copy(alpha = 0.45f),
                                spotColor = LexoraPurple.copy(alpha = 0.45f),
                            )
                            .clip(RoundedCornerShape(16.dp)),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = stringResource(R.string.app_tagline),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    // Direction switcher pill
                    Box {
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("direction_switcher_pill")
                                .clickable { showDirectionMenu = true },
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, meta.dividerColor),
                            shadowElevation = if (isDark) 2.dp else 4.dp,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapHoriz,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = state.searchDirection.pillLabel,
                                    style = banglaTextStyle(
                                        sizeSp = 12f,
                                        weight = FontWeight.SemiBold,
                                        scale = 1.0f,
                                    ),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Choose search direction",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showDirectionMenu,
                            onDismissRequest = { showDirectionMenu = false },
                        ) {
                            SearchDirection.entries.forEach { dir ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = dir.fullLabel,
                                            fontWeight = if (dir == state.searchDirection) FontWeight.Bold else FontWeight.Normal,
                                            color = if (dir == state.searchDirection) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                        )
                                    },
                                    onClick = {
                                        onSelectSearchDirection(dir)
                                        showDirectionMenu = false
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // 2. Hero Search Bar + Instant Live Word Suggestions Dropdown
            item {
                Column(
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .shadow(
                                elevation = if (isDark) 8.dp else 14.dp,
                                shape = RoundedCornerShape(29.dp),
                                ambientColor = LexoraPurple.copy(alpha = if (isDark) 0.25f else 0.14f),
                                spotColor = LexoraPurple.copy(alpha = if (isDark) 0.25f else 0.18f),
                            )
                            .testTag("home_search_bar"),
                        shape = RoundedCornerShape(29.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (state.isHomeSearchActive || state.homeQuery.isNotEmpty()) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                            } else {
                                meta.dividerColor
                            },
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 18.dp, end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = stringResource(R.string.nav_search),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(23.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                if (state.homeQuery.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.search_hint),
                                        style = banglaTextStyle(sizeSp = 15.5f, scale = meta.textScale),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                BasicTextField(
                                    value = state.homeQuery,
                                    onValueChange = onHomeQueryChange,
                                    singleLine = true,
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    textStyle = TextStyle(
                                        fontFamily = InterFontFamily,
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    ),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(
                                        onSearch = {
                                            focusManager.clearFocus()
                                            onSubmitHomeSearch()
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { focusState ->
                                            if (focusState.isFocused) {
                                                onHomeSearchActiveChange(true)
                                            }
                                        }
                                        .testTag("home_search_input"),
                                )
                            }
                            if (state.homeQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        onClearHomeSearch()
                                        focusManager.clearFocus()
                                    },
                                    modifier = Modifier.testTag("home_search_clear"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.search_clear),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("home_voice_search_button")
                                    .clickable { launchVoiceSearch() },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .background(
                                            brush = Brush.linearGradient(
                                                listOf(LexoraPurpleBright, LexoraPurple, LexoraPurpleDeep)
                                            ),
                                            shape = CircleShape,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Mic,
                                        contentDescription = "Voice search",
                                        tint = Color.White,
                                        modifier = Modifier.size(21.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Dynamic Live Suggestions Dropdown right below search bar
                    AnimatedVisibility(
                        visible = state.searchSuggestions && state.isHomeSearchActive && (state.homeQuery.isNotEmpty() || state.recentSearches.isNotEmpty()),
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        Column {
                            Spacer(modifier = Modifier.height(8.dp))
                            SearchSuggestionPanel(
                                query = state.homeQuery,
                                suggestions = state.homeSuggestions,
                                recentSearches = state.recentSearches,
                                isLoading = state.isFetchingHomeSuggestions,
                                elapsedMs = state.homeSearchMs,
                                onSuggestionClick = { item ->
                                    focusManager.clearFocus()
                                    onEntryClick(item.ref, state.homeQuery)
                                },
                                onRecentClick = onApplyRecentSearch,
                                onDeleteRecent = onDeleteRecentSearch,
                                onClearRecent = onClearRecentSearches,
                                onViewAllResults = {
                                    focusManager.clearFocus()
                                    onSubmitHomeSearch()
                                },
                            )
                        }
                    }
                }
            }

            // 3. Three-Column Stats Strip
            item {
                Row(
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StatMiniCard(
                        label = "Words",
                        value = String.format("%,d", state.stats.dictionaryWordsCount),
                        icon = Icons.AutoMirrored.Rounded.MenuBook,
                        onClick = { onCategoryClick(EntryTypeFilter.WORD) },
                        modifier = Modifier.weight(1f),
                    )
                    StatMiniCard(
                        label = "Idioms & PV",
                        value = String.format("%,d", state.stats.idiomDbCount),
                        icon = Icons.Rounded.Star,
                        onClick = { onCategoryClick(EntryTypeFilter.IDIOM) },
                        modifier = Modifier.weight(1f),
                    )
                    StatMiniCard(
                        label = "Saved",
                        value = String.format("%,d", state.bookmarks.size),
                        icon = Icons.Rounded.Bookmark,
                        onClick = onOpenBookmarks,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // 4. Expression of the Day Card (gated by Daily Vocabulary toggle)
            if (state.dailyVocabulary) {
                state.expressionOfTheDay?.let { eotd ->
                    item {
                        ExpressionOfTheDayCard(
                            entry = eotd,
                            onClick = { onEntryClick(eotd.ref, null) },
                            onToggleBookmark = { onToggleBookmark(eotd.ref) },
                            modifier = Modifier
                                .widthIn(max = 840.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp),
                        )
                    }
                }

                // 4b. Word of the Day Spotlight Card (full English–Bengali dictionary)
                state.wordOfTheDay?.let { wotd ->
                    item {
                        Spacer(modifier = Modifier.height(12.dp))
                        WordOfTheDayCard(
                            entry = wotd,
                            onClick = { onEntryClick(wotd.ref, null) },
                            onToggleBookmark = { onToggleBookmark(wotd.ref) },
                            modifier = Modifier
                                .widthIn(max = 840.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp),
                        )
                    }
                }
            }

            // 5. Browse Categories Header
            item {
                SectionHeaderRow(
                    icon = Icons.Rounded.GridView,
                    title = stringResource(R.string.explore_categories),
                    onViewAll = { onCategoryClick(EntryTypeFilter.ALL) },
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 12.dp, top = 20.dp, bottom = 10.dp),
                )
            }

            // 6. 2×2 Category Cards with custom 3D icons
            item {
                Column(
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CategoryCard(
                            title = "Idioms",
                            subtitle = "বাগধারা",
                            filter = EntryTypeFilter.IDIOM,
                            onClick = { onCategoryClick(EntryTypeFilter.IDIOM) },
                            modifier = Modifier.weight(1f).testTag("category_idiom"),
                        )
                        CategoryCard(
                            title = "Phrasal Verbs",
                            subtitle = "প্রচলিত অর্থ",
                            filter = EntryTypeFilter.PHRASAL_VERB,
                            onClick = { onCategoryClick(EntryTypeFilter.PHRASAL_VERB) },
                            modifier = Modifier.weight(1f).testTag("category_phrasal_verb"),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CategoryCard(
                            title = "Proverbs",
                            subtitle = "প্রবাদ-প্রবচন",
                            filter = EntryTypeFilter.PROVERB,
                            onClick = { onCategoryClick(EntryTypeFilter.PROVERB) },
                            modifier = Modifier.weight(1f).testTag("category_proverb"),
                        )
                        CategoryCard(
                            title = "Phrases",
                            subtitle = "বাক্যাংশ",
                            filter = EntryTypeFilter.PHRASE,
                            onClick = { onCategoryClick(EntryTypeFilter.PHRASE) },
                            modifier = Modifier.weight(1f).testTag("category_phrase"),
                        )
                    }
                    CategoryCard(
                        title = stringResource(R.string.filter_preposition),
                        subtitle = "অব্যয় ও প্রয়োগ",
                        filter = EntryTypeFilter.PREPOSITION,
                        onClick = { onCategoryClick(EntryTypeFilter.PREPOSITION) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("category_preposition"),
                    )
                }
            }

            // 7. Recently Viewed Section with Bird Art Card
            state.recentSpotlightEntry?.let { spotlight ->
                item {
                    SectionHeaderRow(
                        icon = Icons.Rounded.History,
                        title = stringResource(R.string.recent_lookups),
                        onViewAll = { onCategoryClick(EntryTypeFilter.ALL) },
                        modifier = Modifier
                            .widthIn(max = 840.dp)
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 12.dp, top = 20.dp, bottom = 10.dp),
                    )
                }

                item {
                    RecentlyViewedSpotlightCard(
                        entry = spotlight,
                        onClick = { onEntryClick(spotlight.ref, null) },
                        onToggleBookmark = { onToggleBookmark(spotlight.ref) },
                        modifier = Modifier
                            .widthIn(max = 840.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun StatMiniCard(
    label: String,
    value: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalLexoraMeta.current.isDark
    Surface(
        modifier = modifier
            .shadow(
                elevation = if (isDark) 6.dp else 10.dp,
                shape = RoundedCornerShape(18.dp),
                ambientColor = LexoraPurple.copy(alpha = if (isDark) 0.16f else 0.08f),
                spotColor = LexoraPurple.copy(alpha = if (isDark) 0.18f else 0.10f),
            )
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(21.dp),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ExpressionOfTheDayCard(
    entry: DictionaryEntrySummary,
    onClick: () -> Unit,
    onToggleBookmark: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val meta = LocalLexoraMeta.current
    val isDark = meta.isDark
    val artRes = if (isDark) R.drawable.img_eotd_bulb_dark else R.drawable.img_eotd_target_light
    val leftScrim = if (isDark) meta.exampleSurface else meta.softLavender

    Surface(
        modifier = modifier
            .shadow(
                elevation = if (isDark) 12.dp else 14.dp,
                shape = RoundedCornerShape(24.dp),
                ambientColor = LexoraPurple.copy(alpha = if (isDark) 0.30f else 0.14f),
                spotColor = LexoraPurple.copy(alpha = if (isDark) 0.32f else 0.18f),
            )
            .testTag("eotd_card")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        color = leftScrim,
        border = BorderStroke(1.dp, meta.dividerColor),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 186.dp),
        ) {
            LexoraAsyncArt(
                resId = artRes,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxWidth(0.76f)
                    .height(198.dp),
            )

            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to leftScrim,
                            0.42f to leftScrim.copy(alpha = if (isDark) 0.90f else 0.88f),
                            0.68f to leftScrim.copy(alpha = if (isDark) 0.25f else 0.22f),
                            1.0f to Color.Transparent,
                        )
                    ),
            )

            IconButton(
                onClick = onToggleBookmark,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .testTag("eotd_bookmark_button"),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(
                            color = if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.72f),
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (entry.isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = if (entry.isBookmarked) "Remove bookmark" else "Save expression",
                        tint = if (isDark) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, top = 16.dp, bottom = 16.dp, end = 64.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = meta.chipSurface.copy(alpha = 0.95f),
                    border = BorderStroke(1.dp, meta.chipBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 5.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .background(MaterialTheme.colorScheme.primary, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                        Text(
                            text = stringResource(R.string.idiom_of_the_day),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = meta.chipText,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = entry.headword,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = entry.meaningBn,
                    style = banglaTextStyle(sizeSp = 17f, weight = FontWeight.SemiBold, scale = meta.textScale),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = entry.meaningEn,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    EntryTypeBadge(entryType = entry.entryType)
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(14.dp)
                            .background(meta.dividerColor),
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Tap for examples & audio →",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun WordOfTheDayCard(
    entry: DictionaryEntrySummary,
    onClick: () -> Unit,
    onToggleBookmark: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val meta = LocalLexoraMeta.current
    Surface(
        modifier = modifier
            .shadow(
                elevation = if (meta.isDark) 8.dp else 10.dp,
                shape = RoundedCornerShape(22.dp),
                ambientColor = LexoraPurple.copy(alpha = if (meta.isDark) 0.22f else 0.10f),
                spotColor = LexoraPurple.copy(alpha = if (meta.isDark) 0.24f else 0.12f),
            )
            .testTag("wotd_card")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, meta.dividerColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = meta.chipSurface,
                        border = BorderStroke(1.dp, meta.chipBorder),
                    ) {
                        Text(
                            text = "Word Spotlight",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = meta.chipText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    if (entry.posLabel.isNotBlank()) {
                        Text(
                            text = entry.posLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = entry.headword,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (entry.meaningBn.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = entry.meaningBn,
                        style = banglaTextStyle(sizeSp = 15.5f, weight = FontWeight.SemiBold, scale = meta.textScale),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (entry.meaningEn.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = entry.meaningEn,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(
                onClick = onToggleBookmark,
                modifier = Modifier.testTag("wotd_bookmark_button"),
            ) {
                Icon(
                    imageVector = if (entry.isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = if (entry.isBookmarked) "Remove bookmark" else "Save word",
                    tint = if (entry.isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(21.dp),
                )
            }
        }
    }
}

@Composable
private fun SectionHeaderRow(
    icon: ImageVector,
    title: String,
    onViewAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(21.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onViewAll)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = stringResource(R.string.view_all),
                style = MaterialTheme.typography.labelLarge.copy(
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                ),
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(15.dp),
            )
        }
    }
}

@Composable
private fun CategoryCard(
    title: String,
    subtitle: String,
    filter: EntryTypeFilter,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val meta = LocalLexoraMeta.current
    val isDark = meta.isDark
    Surface(
        modifier = modifier
            .shadow(
                elevation = if (isDark) 6.dp else 10.dp,
                shape = RoundedCornerShape(20.dp),
                ambientColor = LexoraPurple.copy(alpha = if (isDark) 0.14f else 0.08f),
                spotColor = LexoraPurple.copy(alpha = if (isDark) 0.18f else 0.10f),
            )
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, meta.dividerColor),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LexoraCategoryIcon(filter = filter, size = 40.dp)
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = banglaTextStyle(sizeSp = 12f, scale = meta.textScale),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(
                        color = meta.chipSurface,
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Browse $title",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun RecentlyViewedSpotlightCard(
    entry: DictionaryEntrySummary,
    onClick: () -> Unit,
    onToggleBookmark: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val meta = LocalLexoraMeta.current
    val isDark = meta.isDark
    val artRes = if (isDark) R.drawable.img_recent_birds_dark else R.drawable.img_recent_birds_light
    val leftScrim = MaterialTheme.colorScheme.surface

    Surface(
        modifier = modifier
            .shadow(
                elevation = if (isDark) 8.dp else 12.dp,
                shape = RoundedCornerShape(22.dp),
                ambientColor = LexoraPurple.copy(alpha = if (isDark) 0.22f else 0.10f),
                spotColor = LexoraPurple.copy(alpha = if (isDark) 0.24f else 0.12f),
            )
            .testTag("recent_spotlight_card")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = leftScrim,
        border = BorderStroke(1.dp, meta.dividerColor),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 128.dp),
        ) {
            LexoraAsyncArt(
                resId = artRes,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxWidth(0.75f)
                    .height(136.dp),
            )

            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to leftScrim,
                            0.38f to leftScrim.copy(alpha = if (isDark) 0.88f else 0.85f),
                            0.65f to leftScrim.copy(alpha = if (isDark) 0.20f else 0.16f),
                            1.0f to Color.Transparent,
                        )
                    ),
            )

            IconButton(
                onClick = onToggleBookmark,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .testTag("recent_spotlight_bookmark"),
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(
                            color = Color.Black.copy(alpha = if (isDark) 0.35f else 0.18f),
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (entry.isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = if (entry.isBookmarked) "Remove bookmark" else "Save expression",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth(0.68f)
                    .padding(16.dp),
            ) {
                EntryTypeBadge(entryType = entry.entryType)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = entry.headword,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = entry.meaningBn,
                    style = banglaTextStyle(sizeSp = 15f, weight = FontWeight.SemiBold, scale = meta.textScale),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (entry.meaningEn.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = entry.meaningEn,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
