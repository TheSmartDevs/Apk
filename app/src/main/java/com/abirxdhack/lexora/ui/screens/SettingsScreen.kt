package com.abirxdhack.lexora.ui.screens

import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ManageSearch
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PublishedWithChanges
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abirxdhack.lexora.BuildConfig
import com.abirxdhack.lexora.R
import com.abirxdhack.lexora.data.AudioAccent
import com.abirxdhack.lexora.data.ReadingSize
import com.abirxdhack.lexora.data.ThemeMode
import com.abirxdhack.lexora.ui.LexoraUiState
import com.abirxdhack.lexora.ui.theme.LexoraEmerald
import com.abirxdhack.lexora.ui.theme.LexoraPurple
import com.abirxdhack.lexora.ui.theme.LexoraPurpleBright
import com.abirxdhack.lexora.ui.theme.LocalLexoraMeta
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: LexoraUiState,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectReadingSize: (ReadingSize) -> Unit,
    onSelectAudioAccent: (AudioAccent) -> Unit,
    onClearHistory: () -> Unit,
    onClearSearchHistory: () -> Unit,
    onOpenDeveloperProfile: () -> Unit = {},
    onToggleAutoPronunciation: (Boolean) -> Unit = {},
    onToggleHapticFeedback: (Boolean) -> Unit = {},
    onToggleSearchSuggestions: (Boolean) -> Unit = {},
    onToggleKeepScreenAwake: (Boolean) -> Unit = {},
    onToggleExampleHighlighting: (Boolean) -> Unit = {},
    onToggleDailyVocabulary: (Boolean) -> Unit = {},
    onToggleNotifications: (Boolean) -> Unit = {},
    onToggleDailyReminder: (Boolean) -> Unit = {},
    onResetStudyTime: () -> Unit = {},
    onVerifyDatabases: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val meta = LocalLexoraMeta.current
    val isDark = meta.isDark
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current

    var appearanceExpanded by remember { mutableStateOf(true) }
    var studyExpExpanded by remember { mutableStateOf(true) }
    var showStudyDetailsDialog by remember { mutableStateOf(false) }
    var showNotificationsDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showConfirmHistory by remember { mutableStateOf(false) }
    var ttsReady by remember { mutableStateOf(false) }

    val tts = remember(context) {
        var instance: TextToSpeech? = null
        runCatching {
            instance = TextToSpeech(context) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    instance?.language = if (state.audioAccent == AudioAccent.UK) Locale.UK else Locale.US
                    ttsReady = true
                }
            }
        }
        instance
    }

    DisposableEffect(tts) {
        onDispose {
            tts?.stop()
            tts?.shutdown()
        }
    }

    fun performHaptic() {
        if (state.hapticFeedback) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    fun previewPronunciation() {
        performHaptic()
        val engine = tts
        if (engine == null || !ttsReady) {
            Toast.makeText(context, "Speech engine initializing…", Toast.LENGTH_SHORT).show()
            return
        }
        val locale = if (state.audioAccent == AudioAccent.UK) Locale.UK else Locale.US
        engine.setLanguage(locale)
        engine.speak("Lexora dictionary", TextToSpeech.QUEUE_FLUSH, null, "lexora_preview")
    }

    val lastUpdatedText = remember(state.stats.builtAtUtc) {
        formatBuiltDate(state.stats.builtAtUtc)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Atmospheric sweeping purple header gradient matching reference
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp),
        ) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        if (isDark) Color(0xFF6D28D9).copy(alpha = 0.42f) else Color(0xFFD6C4FF).copy(alpha = 0.55f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.78f, size.height * 0.0f),
                    radius = size.width * 0.55f,
                ),
                center = Offset(size.width * 0.78f, size.height * 0.0f),
                radius = size.width * 0.55f,
            )
            val wave = Path().apply {
                moveTo(size.width * 0.25f, 0f)
                cubicTo(
                    size.width * 0.48f, size.height * 0.55f,
                    size.width * 0.78f, size.height * 0.15f,
                    size.width, size.height * 0.42f,
                )
                lineTo(size.width, 0f)
                close()
            }
            drawPath(
                path = wave,
                brush = Brush.linearGradient(
                    colors = listOf(
                        if (isDark) Color(0xFF7C3AED).copy(alpha = 0.22f) else Color(0xFFC4B5FD).copy(alpha = 0.32f),
                        if (isDark) Color(0xFF4C1D95).copy(alpha = 0.08f) else Color(0xFFEDE9FE).copy(alpha = 0.15f),
                    ),
                ),
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top Header: Settings Gear + Title/Subtitle + Version pill (opens About/Developer Profile)
            item(key = "settings_header") {
                Row(
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SettingsIconBadge(
                        icon = Icons.Rounded.Settings,
                        tint = if (isDark) LexoraPurpleBright else LexoraPurple,
                        background = if (isDark) Color(0xFF281D4B) else Color(0xFFEDE7FE),
                        badgeSize = 44.dp,
                        iconSize = 25.dp,
                        cornerRadius = 14.dp,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_title),
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 23.sp,
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = stringResource(R.string.settings_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isDark) Color(0xFF1E1638) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, meta.chipBorder),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(50))
                            .testTag("settings_version_badge")
                            .clickable {
                                performHaptic()
                                onOpenDeveloperProfile()
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Lexora v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // 1. Appearance & Personalization (Collapsible)
            item(key = "appearance_card") {
                PremiumSettingsCard(modifier = Modifier.widthIn(max = 840.dp)) {
                    CollapsibleCardHeader(
                        icon = Icons.Rounded.Palette,
                        title = stringResource(R.string.settings_appearance),
                        subtitle = stringResource(R.string.settings_appearance_subtitle),
                        expanded = appearanceExpanded,
                        onToggle = {
                            performHaptic()
                            appearanceExpanded = !appearanceExpanded
                        },
                        testTag = "toggle_appearance_section",
                    )

                    AnimatedVisibility(
                        visible = appearanceExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        Column(modifier = Modifier.padding(top = 14.dp)) {
                            // 3 Visual Theme Preview Cards (System / Light / Dark)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                ThemePreviewCard(
                                    mode = ThemeMode.SYSTEM,
                                    label = stringResource(R.string.settings_theme_system),
                                    selected = state.themeMode == ThemeMode.SYSTEM,
                                    onClick = {
                                        performHaptic()
                                        onSelectTheme(ThemeMode.SYSTEM)
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                ThemePreviewCard(
                                    mode = ThemeMode.LIGHT,
                                    label = stringResource(R.string.settings_theme_light),
                                    selected = state.themeMode == ThemeMode.LIGHT,
                                    onClick = {
                                        performHaptic()
                                        onSelectTheme(ThemeMode.LIGHT)
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                ThemePreviewCard(
                                    mode = ThemeMode.DARK,
                                    label = stringResource(R.string.settings_theme_dark),
                                    selected = state.themeMode == ThemeMode.DARK,
                                    onClick = {
                                        performHaptic()
                                        onSelectTheme(ThemeMode.DARK)
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            HorizontalDivider(
                                color = meta.dividerColor,
                                modifier = Modifier.padding(vertical = 14.dp),
                            )

                            // Reading Text Size Row (Compact / Normal / Large pills)
                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                val stackControls = maxWidth < 360.dp
                                val labelBlock: @Composable () -> Unit = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        SettingsIconBadge(
                                            icon = Icons.Rounded.FormatSize,
                                            tint = if (isDark) LexoraPurpleBright else LexoraPurple,
                                            background = if (isDark) Color(0xFF281D4B) else meta.chipSurface,
                                            badgeSize = 34.dp,
                                            iconSize = 18.dp,
                                            cornerRadius = 10.dp,
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = stringResource(R.string.settings_reading_size),
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                text = "Adjust text size for better reading",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                                val pillGroup: @Composable () -> Unit = {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(
                                            ReadingSize.COMPACT to stringResource(R.string.settings_size_compact),
                                            ReadingSize.NORMAL to stringResource(R.string.settings_size_normal),
                                            ReadingSize.LARGE to stringResource(R.string.settings_size_large),
                                        ).forEach { (size, label) ->
                                            GradientOptionPill(
                                                label = label,
                                                selected = state.readingSize == size,
                                                onClick = {
                                                    performHaptic()
                                                    onSelectReadingSize(size)
                                                },
                                                testTag = "size_${size.key}",
                                            )
                                        }
                                    }
                                }

                                if (stackControls) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        labelBlock()
                                        pillGroup()
                                    }
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Box(modifier = Modifier.weight(1f)) { labelBlock() }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            listOf(
                                                ReadingSize.COMPACT to stringResource(R.string.settings_size_compact),
                                                ReadingSize.NORMAL to stringResource(R.string.settings_size_normal),
                                                ReadingSize.LARGE to stringResource(R.string.settings_size_large),
                                            ).forEach { (size, label) ->
                                                GradientOptionPill(
                                                    label = label,
                                                    selected = state.readingSize == size,
                                                    onClick = {
                                                        performHaptic()
                                                        onSelectReadingSize(size)
                                                    },
                                                    testTag = "size_${size.key}",
                                                    modifier = Modifier.weight(1f),
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(
                                color = meta.dividerColor,
                                modifier = Modifier.padding(vertical = 14.dp),
                            )

                            // Pronunciation Accent Row (US English / UK English + TTS Play Button)
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    SettingsIconBadge(
                                        icon = Icons.Rounded.RecordVoiceOver,
                                        tint = if (isDark) LexoraPurpleBright else LexoraPurple,
                                        background = if (isDark) Color(0xFF281D4B) else meta.chipSurface,
                                        badgeSize = 34.dp,
                                        iconSize = 18.dp,
                                        cornerRadius = 10.dp,
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Pronunciation Accent",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = "Choose your preferred accent",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    // Real TTS preview Play button (48.dp touch target)
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .testTag("preview_accent_button")
                                            .clickable(onClick = ::previewPronunciation),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .background(
                                                    Brush.linearGradient(listOf(Color(0xFF9333EA), Color(0xFF6B21A8))),
                                                    CircleShape,
                                                ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = "Preview pronunciation",
                                                tint = Color.White,
                                                modifier = Modifier.size(22.dp),
                                            )
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    GradientOptionPill(
                                        label = "US English",
                                        selected = state.audioAccent == AudioAccent.US,
                                        onClick = {
                                            performHaptic()
                                            onSelectAudioAccent(AudioAccent.US)
                                        },
                                        testTag = "accent_us",
                                        modifier = Modifier.weight(1f),
                                    )
                                    GradientOptionPill(
                                        label = "UK English",
                                        selected = state.audioAccent == AudioAccent.UK,
                                        onClick = {
                                            performHaptic()
                                            onSelectAudioAccent(AudioAccent.UK)
                                        },
                                        testTag = "accent_uk",
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Study Experience (Collapsible 2×3 Toggle Grid)
            item(key = "study_experience_card") {
                PremiumSettingsCard(modifier = Modifier.widthIn(max = 840.dp)) {
                    CollapsibleCardHeader(
                        icon = Icons.Rounded.School,
                        title = stringResource(R.string.settings_study_experience),
                        subtitle = stringResource(R.string.settings_study_experience_subtitle),
                        expanded = studyExpExpanded,
                        onToggle = {
                            performHaptic()
                            studyExpExpanded = !studyExpExpanded
                        },
                        testTag = "toggle_study_experience_section",
                    )

                    AnimatedVisibility(
                        visible = studyExpExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        Column(modifier = Modifier.padding(top = 12.dp)) {
                            StudyToggleRow(
                                leftIcon = Icons.Rounded.RecordVoiceOver,
                                leftTitle = "Auto Pronunciation",
                                leftSubtitle = "Play audio automatically",
                                leftChecked = state.autoPronunciation,
                                onLeftChange = {
                                    performHaptic()
                                    onToggleAutoPronunciation(it)
                                },
                                leftTag = "toggle_auto_pronunciation",
                                rightIcon = Icons.Rounded.Vibration,
                                rightTitle = "Haptic Feedback",
                                rightSubtitle = "Vibrate on actions",
                                rightChecked = state.hapticFeedback,
                                onRightChange = {
                                    performHaptic()
                                    onToggleHapticFeedback(it)
                                },
                                rightTag = "toggle_haptic_feedback",
                            )
                            HorizontalDivider(color = meta.dividerColor, modifier = Modifier.padding(vertical = 8.dp))
                            StudyToggleRow(
                                leftIcon = Icons.AutoMirrored.Rounded.ManageSearch,
                                leftTitle = "Search Suggestions",
                                leftSubtitle = "Show while typing",
                                leftChecked = state.searchSuggestions,
                                onLeftChange = {
                                    performHaptic()
                                    onToggleSearchSuggestions(it)
                                },
                                leftTag = "toggle_search_suggestions",
                                rightIcon = Icons.Rounded.LightMode,
                                rightTitle = "Keep Screen Awake",
                                rightSubtitle = "Prevent timeout",
                                rightChecked = state.keepScreenAwake,
                                onRightChange = {
                                    performHaptic()
                                    onToggleKeepScreenAwake(it)
                                },
                                rightTag = "toggle_keep_screen_awake",
                            )
                            HorizontalDivider(color = meta.dividerColor, modifier = Modifier.padding(vertical = 8.dp))
                            StudyToggleRow(
                                leftIcon = Icons.Rounded.AutoAwesome,
                                leftTitle = "Example Highlighting",
                                leftSubtitle = "Highlight target words",
                                leftChecked = state.exampleHighlighting,
                                onLeftChange = {
                                    performHaptic()
                                    onToggleExampleHighlighting(it)
                                },
                                leftTag = "toggle_example_highlighting",
                                rightIcon = Icons.Rounded.Today,
                                rightTitle = "Daily Vocabulary",
                                rightSubtitle = "Daily word spotlight",
                                rightChecked = state.dailyVocabulary,
                                onRightChange = {
                                    performHaptic()
                                    onToggleDailyVocabulary(it)
                                },
                                rightTag = "toggle_daily_vocabulary",
                            )
                        }
                    }
                }
            }

            // 3. Study Data Card (Live Tracked Data — NO hardcoded demo numbers!)
            item(key = "study_data_card") {
                PremiumSettingsCard(modifier = Modifier.widthIn(max = 840.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SettingsIconBadge(
                            icon = Icons.Rounded.Insights,
                            tint = if (isDark) LexoraPurpleBright else LexoraPurple,
                            background = if (isDark) Color(0xFF281D4B) else Color(0xFFEDE7FE),
                            badgeSize = 38.dp,
                            iconSize = 21.dp,
                            cornerRadius = 12.dp,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_data),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.settings_study_data_subtitle),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isDark) Color(0xFF21173C) else meta.chipSurface,
                            border = BorderStroke(1.dp, meta.chipBorder),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(50))
                                .testTag("study_data_view_details")
                                .clickable {
                                    performHaptic()
                                    showStudyDetailsDialog = true
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = "View Details",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StudyMetricTile(
                            icon = Icons.AutoMirrored.Rounded.MenuBook,
                            value = String.format("%,d", state.historyCount),
                            label = "Total Words Viewed",
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(38.dp)
                                .background(meta.dividerColor),
                        )
                        StudyMetricTile(
                            icon = Icons.Rounded.Bookmarks,
                            value = String.format("%,d", state.bookmarks.size),
                            label = "Bookmarked",
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(38.dp)
                                .background(meta.dividerColor),
                        )
                        StudyMetricTile(
                            icon = Icons.Rounded.Timer,
                            value = formatStudyDuration(state.studyTimeSeconds),
                            label = "Study Time",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // 4. Offline Library Card (100% Ring + 2-col Real Counts + Check for Updates integrity verify)
            item(key = "offline_library_card") {
                PremiumSettingsCard(modifier = Modifier.widthIn(max = 840.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SettingsIconBadge(
                            icon = Icons.Rounded.Storage,
                            tint = if (isDark) Color(0xFF4ADE80) else LexoraEmerald,
                            background = if (isDark) Color(0xFF0F2F22) else Color(0xFFE3F9EE),
                            badgeSize = 38.dp,
                            iconSize = 21.dp,
                            cornerRadius = 12.dp,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_offline_library),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.settings_offline_library_subtitle),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isDark) Color(0xFF0E3323) else Color(0xFFE3F9EE),
                            border = BorderStroke(
                                1.dp,
                                if (isDark) Color(0xFF1F6B47) else Color(0xFF9DE6C2),
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = if (isDark) Color(0xFF5CF2A9) else Color(0xFF0F8A56),
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = "Available Offline",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isDark) Color(0xFFB5F9D7) else Color(0xFF0C6B43),
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    val dbReady = state.stats.totalEntries > 0
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Circular ring + Total Offline Entries
                        Box(
                            modifier = Modifier.size(72.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            val ringColor = if (isDark) LexoraPurpleBright else LexoraPurple
                            val trackColor = if (isDark) Color(0xFF2B2246) else meta.chipSurface
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokeWidth = 6.5.dp.toPx()
                                drawArc(
                                    color = trackColor,
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = strokeWidth),
                                    topLeft = Offset(strokeWidth / 2, strokeWidth / 2),
                                    size = Size(size.width - strokeWidth, size.height - strokeWidth),
                                )
                                drawArc(
                                    brush = Brush.sweepGradient(
                                        listOf(ringColor, Color(0xFF6D28D9), ringColor)
                                    ),
                                    startAngle = -90f,
                                    sweepAngle = if (dbReady) 360f else 180f,
                                    useCenter = false,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                                    topLeft = Offset(strokeWidth / 2, strokeWidth / 2),
                                    size = Size(size.width - strokeWidth, size.height - strokeWidth),
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Offline database ready",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.widthIn(min = 104.dp)) {
                            Text(
                                text = String.format("%,d", state.stats.totalEntries),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 21.sp,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                            Text(
                                text = "Total Offline Entries",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 2-Column Bulleted Breakdown
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            LibraryCountRow("Dictionary Words", state.stats.dictionaryWordsCount)
                            LibraryCountRow("Idioms", state.stats.idiomsCount)
                            LibraryCountRow("Phrasal Verbs", state.stats.phrasalVerbsCount)
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(62.dp)
                                .background(meta.dividerColor)
                                .align(Alignment.CenterVertically),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            LibraryCountRow("Prepositions", state.stats.prepositionsCount)
                            LibraryCountRow("Proverbs", state.stats.proverbsCount)
                            LibraryCountRow("Phrases", state.stats.phrasesCount)
                        }
                    }

                    state.verificationReport?.let { report ->
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (report.isHealthy) {
                                if (isDark) Color(0xFF103124) else Color(0xFFE6F9EF)
                            } else {
                                MaterialTheme.colorScheme.errorContainer
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = report.message,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (report.isHealthy) {
                                    if (isDark) Color(0xFFB5F9D7) else Color(0xFF0C6B43)
                                } else {
                                    MaterialTheme.colorScheme.onErrorContainer
                                },
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }

                    HorizontalDivider(
                        color = meta.dividerColor,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Layers,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "Database Version: ${BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EventAvailable,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "Last Updated: $lastUpdatedText",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isDark) Color(0xFF1E1638) else meta.chipSurface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(50))
                                .testTag("check_updates_button")
                                .clickable(enabled = !state.isVerifyingDatabases) {
                                    performHaptic()
                                    onVerifyDatabases()
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (state.isVerifyingDatabases) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.PublishedWithChanges,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                Text(
                                    text = if (state.isVerifyingDatabases) "Checking…" else "Check for Updates",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            // 5. Grouped Utility Rows (Notifications, Privacy & Backup, About Lexora — NO Community!)
            item(key = "utility_group_card") {
                PremiumSettingsCard(
                    modifier = Modifier.widthIn(max = 840.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                ) {
                    SettingsNavRow(
                        icon = Icons.Rounded.NotificationsActive,
                        iconTint = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706),
                        iconBg = if (isDark) Color(0xFF33250B) else Color(0xFFFEF3C7),
                        title = stringResource(R.string.settings_notifications),
                        subtitle = stringResource(R.string.settings_notifications_subtitle),
                        onClick = {
                            performHaptic()
                            showNotificationsDialog = true
                        },
                        testTag = "settings_notifications_row",
                    )
                    HorizontalDivider(
                        color = meta.dividerColor,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    SettingsNavRow(
                        icon = Icons.Rounded.VerifiedUser,
                        iconTint = if (isDark) Color(0xFF4ADE80) else LexoraEmerald,
                        iconBg = if (isDark) Color(0xFF0F2F22) else Color(0xFFE3F9EE),
                        title = stringResource(R.string.settings_privacy_backup),
                        subtitle = stringResource(R.string.settings_privacy_backup_subtitle),
                        onClick = {
                            performHaptic()
                            showPrivacyDialog = true
                        },
                        testTag = "settings_privacy_row",
                    )
                    HorizontalDivider(
                        color = meta.dividerColor,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    SettingsNavRow(
                        icon = Icons.Rounded.Info,
                        iconTint = if (isDark) Color(0xFF60A5FA) else Color(0xFF2563EB),
                        iconBg = if (isDark) Color(0xFF142442) else Color(0xFFE6F0FF),
                        title = stringResource(R.string.settings_about),
                        subtitle = stringResource(R.string.settings_about_subtitle),
                        onClick = {
                            performHaptic()
                            onOpenDeveloperProfile()
                        },
                        testTag = "open_developer_profile_button",
                    )
                }
            }
        }
    }

    if (showStudyDetailsDialog) {
        AlertDialog(
            onDismissRequest = { showStudyDetailsDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text("Study Data Details", fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DetailMetricRow("Total Entries Viewed", String.format("%,d", state.historyCount))
                    DetailMetricRow("Saved Bookmarks", String.format("%,d", state.bookmarks.size))
                    DetailMetricRow("Favorite Entries", String.format("%,d", state.favorites.size))
                    DetailMetricRow("Saved Search Queries", String.format("%,d", state.recentSearches.size))
                    DetailMetricRow("Study Time Recorded", formatStudyDuration(state.studyTimeSeconds))
                    HorizontalDivider(color = meta.dividerColor, modifier = Modifier.padding(vertical = 4.dp))
                    OutlinedButton(
                        onClick = {
                            showStudyDetailsDialog = false
                            showConfirmHistory = true
                        },
                        enabled = state.historyCount > 0,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("clear_history_button"),
                    ) {
                        Text("Clear Viewing History")
                    }
                    OutlinedButton(
                        onClick = {
                            onClearSearchHistory()
                        },
                        enabled = state.recentSearches.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("clear_search_queries_button"),
                    ) {
                        Text("Clear Recent Searches")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showStudyDetailsDialog = false }) {
                    Text("Close")
                }
            },
        )
    }

    if (showNotificationsDialog) {
        AlertDialog(
            onDismissRequest = { showNotificationsDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(stringResource(R.string.settings_notifications), fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Enable Alerts", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium))
                            Text(
                                "Local study & dataset notices",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        LexoraCompactSwitch(
                            checked = state.notificationsEnabled,
                            onCheckedChange = onToggleNotifications,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Daily Word Reminder", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium))
                            Text(
                                "Highlight your daily word spotlight",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        LexoraCompactSwitch(
                            checked = state.dailyReminderEnabled,
                            onCheckedChange = onToggleDailyReminder,
                            enabled = state.notificationsEnabled,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showNotificationsDialog = false }) {
                    Text("Done")
                }
            },
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(stringResource(R.string.settings_privacy_backup), fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Lexora works 100% offline. Your bookmarks, favorites, viewing history, and recent searches are stored locally in an isolated user database (lexora_user.db) so dictionary updates preserve your progress.",
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    HorizontalDivider(color = meta.dividerColor)
                    OutlinedButton(
                        onClick = {
                            showPrivacyDialog = false
                            showConfirmHistory = true
                        },
                        enabled = state.historyCount > 0,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Clear Viewing History (${state.historyCount})")
                    }
                    OutlinedButton(
                        onClick = onClearSearchHistory,
                        enabled = state.recentSearches.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Clear Search History (${state.recentSearches.size})")
                    }
                    OutlinedButton(
                        onClick = onResetStudyTime,
                        enabled = state.studyTimeSeconds > 0L,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Reset Study Timer")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text("Close")
                }
            },
        )
    }

    if (showConfirmHistory) {
        AlertDialog(
            onDismissRequest = { showConfirmHistory = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = stringResource(R.string.settings_clear_history),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.settings_clear_history_confirm),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmHistory = false
                        onClearHistory()
                    },
                    modifier = Modifier.testTag("confirm_clear_history"),
                ) {
                    Text(stringResource(R.string.confirm), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmHistory = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun PremiumSettingsCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable () -> Unit,
) {
    val meta = LocalLexoraMeta.current
    val isDark = meta.isDark
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (isDark) 6.dp else 10.dp,
                shape = RoundedCornerShape(22.dp),
                ambientColor = LexoraPurple.copy(alpha = if (isDark) 0.16f else 0.08f),
                spotColor = LexoraPurple.copy(alpha = if (isDark) 0.20f else 0.10f),
            ),
        shape = RoundedCornerShape(22.dp),
        color = if (isDark) Color(0xFF151026) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, meta.dividerColor),
    ) {
        Column(modifier = Modifier.padding(contentPadding)) {
            content()
        }
    }
}

@Composable
private fun CollapsibleCardHeader(
    icon: ImageVector,
    title: String,
    subtitle: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    testTag: String,
) {
    val meta = LocalLexoraMeta.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .testTag(testTag)
            .clickable(onClick = onToggle),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsIconBadge(
            icon = icon,
            tint = if (meta.isDark) LexoraPurpleBright else LexoraPurple,
            background = if (meta.isDark) Color(0xFF281D4B) else Color(0xFFEDE7FE),
            badgeSize = 38.dp,
            iconSize = 21.dp,
            cornerRadius = 12.dp,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
            contentDescription = if (expanded) "Collapse" else "Expand",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun ThemePreviewCard(
    mode: ThemeMode,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val meta = LocalLexoraMeta.current
    val isDark = meta.isDark
    val borderColor = if (selected) {
        if (isDark) LexoraPurpleBright else LexoraPurple
    } else {
        meta.dividerColor
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .testTag("theme_${mode.key}")
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = borderColor,
                    shape = RoundedCornerShape(14.dp),
                ),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                when (mode) {
                    ThemeMode.SYSTEM -> {
                        drawRect(
                            brush = Brush.verticalGradient(
                                listOf(Color(0xFFEDE9FE), Color(0xFFDCD3FA))
                            ),
                        )
                        // Subtle sun
                        drawCircle(Color(0xFFFFC107), radius = h * 0.14f, center = Offset(w * 0.5f, h * 0.36f))
                        // Back hill
                        val backHill = Path().apply {
                            moveTo(0f, h)
                            lineTo(0f, h * 0.65f)
                            quadraticTo(w * 0.25f, h * 0.42f, w * 0.55f, h * 0.68f)
                            quadraticTo(w * 0.8f, h * 0.46f, w, h * 0.66f)
                            lineTo(w, h)
                            close()
                        }
                        drawPath(backHill, color = Color(0xFFBEB0F2))
                        // Front hill
                        val frontHill = Path().apply {
                            moveTo(0f, h)
                            lineTo(0f, h * 0.80f)
                            quadraticTo(w * 0.35f, h * 0.62f, w * 0.72f, h * 0.80f)
                            quadraticTo(w * 0.9f, h * 0.72f, w, h * 0.78f)
                            lineTo(w, h)
                            close()
                        }
                        drawPath(frontHill, color = Color(0xFF9F89EC))
                    }
                    ThemeMode.LIGHT -> {
                        drawRect(
                            brush = Brush.verticalGradient(
                                listOf(Color(0xFFF6F2FF), Color(0xFFE7DEFC))
                            ),
                        )
                        drawCircle(Color(0xFFFFB300), radius = h * 0.14f, center = Offset(w * 0.5f, h * 0.36f))
                        val backHill = Path().apply {
                            moveTo(0f, h)
                            lineTo(0f, h * 0.68f)
                            quadraticTo(w * 0.28f, h * 0.48f, w * 0.56f, h * 0.70f)
                            quadraticTo(w * 0.82f, h * 0.48f, w, h * 0.68f)
                            lineTo(w, h)
                            close()
                        }
                        drawPath(backHill, color = Color(0xFFCBBFF4))
                        val frontHill = Path().apply {
                            moveTo(0f, h)
                            lineTo(0f, h * 0.82f)
                            quadraticTo(w * 0.38f, h * 0.66f, w * 0.78f, h * 0.84f)
                            lineTo(w, h * 0.78f)
                            lineTo(w, h)
                            close()
                        }
                        drawPath(frontHill, color = Color(0xFFA792EE))
                    }
                    ThemeMode.DARK -> {
                        drawRect(
                            brush = Brush.verticalGradient(
                                listOf(Color(0xFF0A0618), Color(0xFF1A1038))
                            ),
                        )
                        // Crescent moon
                        drawCircle(Color.White, radius = h * 0.16f, center = Offset(w * 0.5f, h * 0.36f))
                        drawCircle(Color(0xFF0F0924), radius = h * 0.13f, center = Offset(w * 0.56f, h * 0.33f))
                        val backHill = Path().apply {
                            moveTo(0f, h)
                            lineTo(0f, h * 0.70f)
                            quadraticTo(w * 0.28f, h * 0.50f, w * 0.58f, h * 0.72f)
                            quadraticTo(w * 0.84f, h * 0.52f, w, h * 0.72f)
                            lineTo(w, h)
                            close()
                        }
                        drawPath(backHill, color = Color(0xFF2B1B54))
                        val frontHill = Path().apply {
                            moveTo(0f, h)
                            lineTo(0f, h * 0.84f)
                            quadraticTo(w * 0.4f, h * 0.68f, w * 0.82f, h * 0.86f)
                            lineTo(w, h * 0.80f)
                            lineTo(w, h)
                            close()
                        }
                        drawPath(frontHill, color = Color(0xFF1D123A))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.heightIn(min = 28.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .border(
                        width = if (selected) 2.dp else 1.5.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .background(MaterialTheme.colorScheme.primary, CircleShape),
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun GradientOptionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val meta = LocalLexoraMeta.current
    val isDark = meta.isDark
    val bgBrush = Brush.horizontalGradient(
        colors = listOf(Color(0xFF8B3DFF), Color(0xFF5D2EC2)),
    )
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(50))
            .then(
                if (selected) {
                    Modifier.background(bgBrush, RoundedCornerShape(50))
                } else {
                    Modifier
                        .background(
                            if (isDark) Color(0xFF1D1634) else MaterialTheme.colorScheme.surface,
                            RoundedCornerShape(50),
                        )
                        .border(1.dp, meta.dividerColor, RoundedCornerShape(50))
                }
            )
            .testTag(testTag)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun StudyToggleRow(
    leftIcon: ImageVector,
    leftTitle: String,
    leftSubtitle: String,
    leftChecked: Boolean,
    onLeftChange: (Boolean) -> Unit,
    leftTag: String,
    rightIcon: ImageVector,
    rightTitle: String,
    rightSubtitle: String,
    rightChecked: Boolean,
    onRightChange: (Boolean) -> Unit,
    rightTag: String,
) {
    val meta = LocalLexoraMeta.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StudyToggleTile(
            icon = leftIcon,
            title = leftTitle,
            subtitle = leftSubtitle,
            checked = leftChecked,
            onCheckedChange = onLeftChange,
            testTag = leftTag,
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .padding(horizontal = 8.dp)
                .width(1.dp)
                .height(44.dp)
                .background(meta.dividerColor),
        )
        StudyToggleTile(
            icon = rightIcon,
            title = rightTitle,
            subtitle = rightSubtitle,
            checked = rightChecked,
            onCheckedChange = onRightChange,
            testTag = rightTag,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun StudyToggleTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val meta = LocalLexoraMeta.current
    val isDark = meta.isDark
    Row(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .testTag(testTag)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (isDark) Color(0xFF281D4B) else meta.chipSurface,
            modifier = Modifier.size(34.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isDark) LexoraPurpleBright else LexoraPurple,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 14.sp,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        LexoraCompactSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Composable
private fun LexoraCompactSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    val meta = LocalLexoraMeta.current
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        modifier = Modifier.scale(0.76f),
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = if (meta.isDark) LexoraPurpleBright else LexoraPurple,
            checkedBorderColor = Color.Transparent,
            uncheckedThumbColor = Color.White,
            uncheckedTrackColor = if (meta.isDark) Color(0xFF332B4D) else Color(0xFFD5CCE8),
            uncheckedBorderColor = Color.Transparent,
        ),
    )
}

@Composable
private fun StudyMetricTile(
    icon: ImageVector,
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    val meta = LocalLexoraMeta.current
    Column(
        modifier = modifier.padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (meta.isDark) LexoraPurpleBright else LexoraPurple,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun LibraryCountRow(label: String, count: Int) {
    val meta = LocalLexoraMeta.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(if (meta.isDark) LexoraPurpleBright else LexoraPurple, CircleShape),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = String.format("%,d", count),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

@Composable
private fun SettingsIconBadge(
    icon: ImageVector,
    tint: Color,
    background: Color,
    badgeSize: androidx.compose.ui.unit.Dp = 38.dp,
    iconSize: androidx.compose.ui.unit.Dp = 20.dp,
    cornerRadius: androidx.compose.ui.unit.Dp = 12.dp,
) {
    val meta = LocalLexoraMeta.current
    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = background,
        border = BorderStroke(1.dp, tint.copy(alpha = if (meta.isDark) 0.28f else 0.18f)),
        modifier = Modifier.size(badgeSize),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
    iconTint: Color = if (LocalLexoraMeta.current.isDark) LexoraPurpleBright else LexoraPurple,
    iconBg: Color = if (LocalLexoraMeta.current.isDark) Color(0xFF281D4B) else LocalLexoraMeta.current.chipSurface,
) {
    val meta = LocalLexoraMeta.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 66.dp)
            .testTag(testTag)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsIconBadge(
            icon = icon,
            tint = iconTint,
            background = iconBg,
            badgeSize = 38.dp,
            iconSize = 20.dp,
            cornerRadius = 12.dp,
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Surface(
            shape = CircleShape,
            color = meta.softLavender,
            border = BorderStroke(1.dp, meta.dividerColor),
            modifier = Modifier.size(30.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun DetailMetricRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

private fun formatStudyDuration(totalSeconds: Long): String {
    if (totalSeconds <= 0L) return "0m"
    val totalMinutes = totalSeconds / 60L
    if (totalMinutes < 1L) return "${totalSeconds}s"
    val hours = totalMinutes / 60L
    val mins = totalMinutes % 60L
    return if (hours > 0L) {
        "${hours}h ${mins.toString().padStart(2, '0')}m"
    } else {
        "${mins}m"
    }
}

private fun formatBuiltDate(rawIso: String): String {
    if (rawIso.isBlank()) return "Bundled Offline"
    val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ssXXX",
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd",
    )
    for (p in patterns) {
        val parsed = runCatching {
            SimpleDateFormat(p, Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.parse(rawIso)
        }.getOrNull()
        if (parsed != null) {
            return SimpleDateFormat("MMM d, yyyy", Locale.US).format(parsed)
        }
    }
    return rawIso.take(10)
}
