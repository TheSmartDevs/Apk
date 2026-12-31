package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.export.ReportRequest
import com.example.data.export.launchNativePdfPrint
import com.example.data.repository.FullBackupPayload
import com.example.domain.AttendanceRecord
import com.example.domain.LedgerDate
import com.example.domain.PaymentTransaction
import com.example.domain.ReportScope
import com.example.domain.ReportType
import com.example.domain.Teacher
import com.example.domain.ThemeMode
import com.example.notifications.PaymentReminderManager
import com.example.notifications.SmartNotificationEngine
import com.example.ui.components.AppIcons
import com.example.ui.components.AttendanceEntrySheet
import com.example.ui.components.DockNavItem
import com.example.ui.components.PaymentEntrySheet
import com.example.ui.components.PdfLanguageDialog
import com.example.ui.components.ReferenceBottomDock
import com.example.ui.i18n.LocalStrings
import com.example.ui.i18n.localizedDigits
import com.example.ui.motion.BrandLoadingOverlay
import com.example.ui.motion.MotionSystem
import com.example.ui.motion.rememberReducedMotion
import com.example.ui.screens.AboutCreditsScreen
import com.example.ui.screens.AttendanceScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileEditScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.TeacherDetailScreen
import com.example.ui.screens.TeacherFormScreen
import com.example.ui.screens.TeachersScreen
import com.example.ui.screens.notifications.MissingEntriesScreen
import com.example.ui.screens.notifications.NotificationControlCenterScreen
import com.example.ui.screens.notifications.NotificationHistoryScreen
import com.example.ui.screens.notifications.TutorNotificationSettingsScreen
import com.example.ui.theme.LedgerTheme
import com.example.ui.theme.TutorLedgerTheme
import com.example.ui.viewmodel.TutorLedgerViewModel
import com.example.ui.viewmodel.UiEvent
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File

private const val ROUTE_DASHBOARD = "dashboard"
private const val ROUTE_TEACHERS = "teachers"
private const val ROUTE_ATTENDANCE = "attendance"
private const val ROUTE_REPORTS = "reports"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_TEACHER_DETAIL = "teacher_detail/{teacherId}"
private const val ROUTE_TEACHER_FORM = "teacher_form/{teacherId}"
private const val ROUTE_ABOUT = "about"
private const val ROUTE_PROFILE = "profile_edit"
private const val ROUTE_NOTIFICATION_CENTER = "notification_center"
private const val ROUTE_NOTIFICATION_HISTORY = "notification_history"
private const val ROUTE_MISSING_ENTRIES = "missing_entries"
private const val ROUTE_TUTOR_NOTIFICATIONS = "tutor_notifications/{teacherId}"

private val TopRouteSet = setOf(
    ROUTE_DASHBOARD,
    ROUTE_TEACHERS,
    ROUTE_ATTENDANCE,
    ROUTE_REPORTS,
    ROUTE_SETTINGS
)

private data class RailNavDest(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private data class ActiveAttendanceSheet(
    val teacher: Teacher,
    val initialDate: LedgerDate,
    val existingRecord: AttendanceRecord?
)

private data class ActivePaymentSheet(
    val teacher: Teacher,
    val existingPayment: PaymentTransaction?
)

private data class PendingPdfExport(
    val request: ReportRequest,
    val shareImmediately: Boolean,
    val openPrintPreview: Boolean
)

class MainActivity : ComponentActivity() {
    private val pendingDeepLinkRoute = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingDeepLinkRoute.value = intent?.getStringExtra(PaymentReminderManager.EXTRA_OPEN_ROUTE)
        PaymentReminderManager.ensureChannels(this)
        SmartNotificationEngine.ensureBaseChannels(this)

        setContent {
            val viewModel: TutorLedgerViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val hasShownSplash by viewModel.hasShownSplash.collectAsStateWithLifecycle()
            val deepLinkRoute by pendingDeepLinkRoute.collectAsStateWithLifecycle()
            val isDark = when (uiState.preferences.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            val view = LocalView.current
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, view)
                val useLightBars = !isDark && hasShownSplash
                controller.isAppearanceLightStatusBars = useLightBars
                controller.isAppearanceLightNavigationBars = useLightBars
            }

            TutorLedgerTheme(
                themeMode = uiState.preferences.themeMode,
                appLanguage = uiState.preferences.appLanguage
            ) {
                val appPhase = when {
                    !hasShownSplash || uiState.isLoading -> 0
                    !uiState.preferences.onboardingCompleted -> 1
                    else -> 2
                }
                AnimatedContent(
                    targetState = appPhase,
                    transitionSpec = {
                        (fadeIn(tween(400)) + scaleIn(initialScale = 0.985f, animationSpec = tween(400)))
                            .togetherWith(fadeOut(tween(320)))
                    },
                    label = "root_phase"
                ) { phase ->
                    when (phase) {
                        0 -> {
                            if (!hasShownSplash) {
                                SplashScreen(
                                    onFinished = { viewModel.markSplashFinished() }
                                )
                            } else {
                                Surface(
                                    modifier = Modifier.fillMaxSize(),
                                    color = MaterialTheme.colorScheme.background
                                ) {}
                            }
                        }
                        1 -> {
                            OnboardingScreen(
                                currentLanguage = uiState.preferences.appLanguage,
                                onSelectLanguage = viewModel::setAppLanguage,
                                onPickPhoto = { uri, cb -> viewModel.copyAvatarImageFromUri(uri, cb) },
                                onCompleteRegistration = { profile -> viewModel.completeOnboarding(profile) }
                            )
                        }
                        else -> {
                            Surface(
                                modifier = Modifier.fillMaxSize(),
                                color = MaterialTheme.colorScheme.background
                            ) {
                                TutorLedgerApp(
                                    viewModel = viewModel,
                                    deepLinkRoute = deepLinkRoute,
                                    onConsumeDeepLink = { pendingDeepLinkRoute.value = null }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val route = intent.getStringExtra(PaymentReminderManager.EXTRA_OPEN_ROUTE)
        if (!route.isNullOrBlank()) {
            pendingDeepLinkRoute.value = route
        }
    }
}

@Composable
private fun TutorLedgerApp(
    viewModel: TutorLedgerViewModel,
    deepLinkRoute: String?,
    onConsumeDeepLink: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val notificationSettings by viewModel.notificationSettings.collectAsStateWithLifecycle()
    val tutorOverrides by viewModel.tutorNotificationOverrides.collectAsStateWithLifecycle()
    val notificationHistory by viewModel.notificationHistory.collectAsStateWithLifecycle()
    val unreadNotifCount by viewModel.unreadNotificationCount.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showChrome = currentRoute in TopRouteSet

    var attendanceSheet by remember { mutableStateOf<ActiveAttendanceSheet?>(null) }
    var paymentSheet by remember { mutableStateOf<ActivePaymentSheet?>(null) }
    var pendingPdfToSave by remember { mutableStateOf<File?>(null) }
    var pendingPdfExport by remember { mutableStateOf<PendingPdfExport?>(null) }
    var pendingBackupToRestore by remember { mutableStateOf<FullBackupPayload?>(null) }
    var preselectedReportTeacherId by remember { mutableStateOf<Long?>(null) }
    var showNotifExplainDialog by remember { mutableStateOf(false) }
    val reducedMotion = rememberReducedMotion()

    val railDestinations = remember(strings) {
        listOf(
            RailNavDest(ROUTE_DASHBOARD, strings.navHome, AppIcons.Home),
            RailNavDest(ROUTE_TEACHERS, strings.navTutors, AppIcons.Tutors),
            RailNavDest(ROUTE_ATTENDANCE, strings.navCalendar, AppIcons.Calendar),
            RailNavDest(ROUTE_REPORTS, strings.navAnalytics, AppIcons.Analytics),
            RailNavDest(ROUTE_SETTINGS, strings.navSettings, AppIcons.Settings)
        )
    }

    val dockDestinations = remember(strings) {
        listOf(
            DockNavItem(ROUTE_DASHBOARD, strings.navHome, iconVector = AppIcons.Home),
            DockNavItem(ROUTE_TEACHERS, strings.navTutors, iconVector = AppIcons.Tutors),
            DockNavItem(ROUTE_ATTENDANCE, strings.navCalendar, iconVector = AppIcons.Calendar, isCenterPrimary = true),
            DockNavItem(ROUTE_REPORTS, strings.navAnalytics, iconVector = AppIcons.Analytics),
            DockNavItem(ROUTE_SETTINGS, strings.navSettings, iconVector = AppIcons.Settings)
        )
    }

    // Android 13+ POST_NOTIFICATIONS runtime permission launcher
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.setRemindersEnabled(true)
            SmartNotificationEngine.scheduleBackgroundChecks(context, 5L)
            viewModel.triggerImmediateReminderCheck()
        } else {
            viewModel.setRemindersEnabled(false)
        }
    }

    // Show first-time explanation dialog ONCE after onboarding (never nag repeatedly)
    LaunchedEffect(uiState.preferences.onboardingCompleted, uiState.preferences.notificationPromptShown) {
        if (uiState.preferences.onboardingCompleted && !uiState.preferences.notificationPromptShown) {
            if (SmartNotificationEngine.hasNotificationPermission(context)) {
                viewModel.markNotificationPromptShown()
                if (notificationSettings.masterEnabled) {
                    SmartNotificationEngine.scheduleBackgroundChecks(context, 15L)
                }
            } else {
                showNotifExplainDialog = true
            }
        }
    }

    // Schedule smart background checks once data finishes loading when reminders are active
    LaunchedEffect(notificationSettings.masterEnabled, uiState.teachers.size) {
        if (notificationSettings.masterEnabled && SmartNotificationEngine.hasNotificationPermission(context)) {
            SmartNotificationEngine.scheduleBackgroundChecks(context, 15L)
            if (uiState.teachers.isNotEmpty()) {
                viewModel.triggerImmediateReminderCheck()
            }
        }
    }

    // Handle deep link route from notification tap
    LaunchedEffect(deepLinkRoute) {
        if (!deepLinkRoute.isNullOrBlank()) {
            runCatching { navController.navigate(deepLinkRoute) }
            onConsumeDeepLink()
        }
    }

    // Zero-permission SAF launchers
    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val file = pendingPdfToSave
        if (uri != null && file != null) {
            viewModel.writeFileToUri(file, uri)
        }
        pendingPdfToSave = null
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportJsonBackupToUri(uri)
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) viewModel.exportCsvToUri(uri)
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.parseBackupFromUri(uri) { payload ->
                pendingBackupToRestore = payload
            }
        }
    }

    // Collect one-shot UI events
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(
                        message = event.message,
                        duration = SnackbarDuration.Short
                    )
                }
                is UiEvent.PdfReadyToShare -> {
                    runCatching {
                        val authority = "${context.packageName}.fileprovider"
                        val uri = FileProvider.getUriForFile(context, authority, event.file)
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/pdf"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            putExtra(Intent.EXTRA_SUBJECT, "Tutor Pay Salary Report")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, strings.sharePdf))
                    }.onFailure {
                        snackbarHostState.showSnackbar("${strings.pdfShareError}: ${it.message}")
                    }
                }
                is UiEvent.PdfReadyToSave -> {
                    pendingPdfToSave = event.file
                    savePdfLauncher.launch(event.file.name)
                }
                is UiEvent.PdfReadyToPrint -> {
                    val printResult = launchNativePdfPrint(
                        context = context,
                        pdfFile = event.file,
                        jobName = event.jobName,
                        pageCount = event.pageCount
                    )
                    printResult.onFailure {
                        snackbarHostState.showSnackbar("${strings.pdfPrintError}: ${it.message}")
                    }
                }
            }
        }
    }

    fun navigateTop(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun requestOrEnableNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !SmartNotificationEngine.hasNotificationPermission(context)
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.setRemindersEnabled(true)
            SmartNotificationEngine.scheduleBackgroundChecks(context, 5L)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        shape = MaterialTheme.shapes.medium,
                        containerColor = MaterialTheme.colorScheme.inverseSurface,
                        contentColor = MaterialTheme.colorScheme.inverseOnSurface
                    )
                }
            },
            bottomBar = {
                if (showChrome && !useRail) {
                    ReferenceBottomDock(
                        items = dockDestinations,
                        currentRoute = currentRoute,
                        onSelect = { navigateTop(it) }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showChrome && useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.statusBarsPadding()
                    ) {
                        railDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTop(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = dest.icon,
                                        contentDescription = dest.label,
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                                        ),
                                        maxLines = 1
                                    )
                                }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .then(if (showChrome) Modifier.statusBarsPadding() else Modifier)
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_DASHBOARD,
                        enterTransition = { MotionSystem.tabEnter(reducedMotion) },
                        exitTransition = { MotionSystem.tabExit(reducedMotion) },
                        popEnterTransition = { MotionSystem.tabEnter(reducedMotion) },
                        popExitTransition = { MotionSystem.tabExit(reducedMotion) }
                    ) {
                        composable(ROUTE_DASHBOARD) {
                            DashboardScreen(
                                uiState = uiState,
                                onTeacherClick = { id -> navController.navigate("teacher_detail/$id") },
                                onMarkAttendance = { teacher, date ->
                                    val existing = uiState.attendanceRecords.firstOrNull {
                                        it.teacherId == teacher.id && it.dateEpochDay == date.epochDay
                                    }
                                    attendanceSheet = ActiveAttendanceSheet(teacher, date, existing)
                                },
                                onQuickToggleToday = { teacher -> viewModel.quickToggleTodayAttendance(teacher) },
                                onRecordPayment = { teacher -> paymentSheet = ActivePaymentSheet(teacher, null) },
                                onAddTeacher = { navController.navigate("teacher_form/0") },
                                onSeeAllTeachers = { navigateTop(ROUTE_TEACHERS) },
                                onOpenAnalytics = { navigateTop(ROUTE_REPORTS) },
                                onOpenProfile = { navController.navigate(ROUTE_PROFILE) },
                                onOpenNotifications = { navController.navigate(ROUTE_NOTIFICATION_HISTORY) },
                                onToggleTheme = {
                                    val next = when (uiState.preferences.themeMode) {
                                        ThemeMode.DARK -> ThemeMode.LIGHT
                                        else -> ThemeMode.DARK
                                    }
                                    viewModel.setThemeMode(next)
                                }
                            )
                        }

                        composable(ROUTE_TEACHERS) {
                            TeachersScreen(
                                uiState = uiState,
                                onTeacherClick = { id -> navController.navigate("teacher_detail/$id") },
                                onAddTeacher = { navController.navigate("teacher_form/0") },
                                onMarkDay = { teacher, date ->
                                    val existing = uiState.attendanceRecords.firstOrNull {
                                        it.teacherId == teacher.id && it.dateEpochDay == date.epochDay
                                    }
                                    attendanceSheet = ActiveAttendanceSheet(teacher, date, existing)
                                },
                                onRecordPayment = { teacher -> paymentSheet = ActivePaymentSheet(teacher, null) }
                            )
                        }

                        composable(ROUTE_ATTENDANCE) {
                            AttendanceScreen(
                                uiState = uiState,
                                onOpenAttendanceSheet = { teacher, date, existing ->
                                    attendanceSheet = ActiveAttendanceSheet(teacher, date, existing)
                                },
                                onQuickToggleDay = { teacher, date ->
                                    viewModel.quickToggleTodayAttendance(teacher, date)
                                },
                                onBulkSave = { teacher, dates, subject, status, completion, counts, weight, notes ->
                                    viewModel.bulkSaveAttendance(teacher, dates, subject, status, completion, counts, weight, notes)
                                },
                                onAddTeacher = { navController.navigate("teacher_form/0") }
                            )
                        }

                        composable(ROUTE_REPORTS) {
                            ReportsScreen(
                                uiState = uiState,
                                initialTeacherId = preselectedReportTeacherId,
                                onGeneratePdf = { req, share ->
                                    pendingPdfExport = PendingPdfExport(
                                        request = req,
                                        shareImmediately = share,
                                        openPrintPreview = !share
                                    )
                                },
                                onDeleteSnapshot = { id -> viewModel.deleteSnapshot(id) }
                            )
                        }

                        composable(ROUTE_SETTINGS) {
                            SettingsScreen(
                                uiState = uiState,
                                onSetTheme = viewModel::setThemeMode,
                                onSetLanguage = viewModel::setAppLanguage,
                                onSetCurrency = viewModel::setCurrencySymbol,
                                onSetDefaultDays = viewModel::setDefaultRequiredDays,
                                onSetReminders = { enabled ->
                                    if (enabled) requestOrEnableNotifications()
                                    else viewModel.setRemindersEnabled(false)
                                },
                                onSetUpcomingReminders = viewModel::setUpcomingRemindersEnabled,
                                onSetOverdueReminders = viewModel::setOverdueRemindersEnabled,
                                onSendTestReminder = {
                                    if (!PaymentReminderManager.hasNotificationPermission(context)) {
                                        requestOrEnableNotifications()
                                        false
                                    } else {
                                        viewModel.sendTestReminder()
                                    }
                                },
                                onExportJsonBackup = {
                                    exportJsonLauncher.launch("tutor_pay_backup_${LedgerDate.today().numericLabel()}.json")
                                },
                                onImportJsonBackup = {
                                    importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                },
                                onExportCsv = {
                                    exportCsvLauncher.launch("tutor_pay_attendance_${LedgerDate.today().numericLabel()}.csv")
                                },
                                onLoadSampleData = viewModel::reloadStarterDemoData,
                                onClearAllData = viewModel::clearAllData,
                                onOpenProfile = { navController.navigate(ROUTE_PROFILE) },
                                onOpenAbout = { navController.navigate(ROUTE_ABOUT) },
                                unreadNotificationCount = unreadNotifCount,
                                onOpenNotificationCenter = { navController.navigate(ROUTE_NOTIFICATION_CENTER) },
                                onOpenNotificationHistory = { navController.navigate(ROUTE_NOTIFICATION_HISTORY) }
                            )
                        }

                        composable(
                            route = ROUTE_TEACHER_DETAIL,
                            arguments = listOf(navArgument("teacherId") { type = NavType.LongType }),
                            enterTransition = { MotionSystem.forwardEnter(reducedMotion) },
                            exitTransition = { MotionSystem.forwardExit(reducedMotion) },
                            popEnterTransition = { MotionSystem.popEnter(reducedMotion) },
                            popExitTransition = { MotionSystem.popExit(reducedMotion) }
                        ) { entry ->
                            val teacherId = entry.arguments?.getLong("teacherId") ?: 0L
                            TeacherDetailScreen(
                                teacherId = teacherId,
                                uiState = uiState,
                                onBack = { navController.popBackStack() },
                                onEditTeacher = { t -> navController.navigate("teacher_form/${t.id}") },
                                onToggleArchive = viewModel::toggleTeacherArchived,
                                onDeleteTeacher = { t ->
                                    viewModel.deleteTeacher(t) { navController.popBackStack() }
                                },
                                onOpenAttendance = { teacher, date, existing ->
                                    attendanceSheet = ActiveAttendanceSheet(teacher, date, existing)
                                },
                                onOpenPayment = { teacher, existing ->
                                    paymentSheet = ActivePaymentSheet(teacher, existing)
                                },
                                onGeneratePdf = { teacher ->
                                    preselectedReportTeacherId = teacher.id
                                    pendingPdfExport = PendingPdfExport(
                                        request = ReportRequest(
                                            scope = ReportScope.INDIVIDUAL,
                                            type = ReportType.COMPLETE_SUMMARY,
                                            selectedTeacherId = teacher.id,
                                            currencySymbol = uiState.preferences.currencySymbol
                                        ),
                                        shareImmediately = false,
                                        openPrintPreview = true
                                    )
                                },
                                onSaveSnapshot = { teacher ->
                                    viewModel.saveSnapshotForTeacher(teacher)
                                },
                                hasCustomNotificationOverride = tutorOverrides[teacherId]?.useCustomSettings == true,
                                onOpenTutorNotifications = { t ->
                                    navController.navigate("tutor_notifications/${t.id}")
                                }
                            )
                        }

                        composable(
                            route = ROUTE_TEACHER_FORM,
                            arguments = listOf(navArgument("teacherId") { type = NavType.LongType }),
                            enterTransition = { MotionSystem.modalEnter(reducedMotion) },
                            popExitTransition = { MotionSystem.modalExit(reducedMotion) }
                        ) { entry ->
                            val teacherId = entry.arguments?.getLong("teacherId") ?: 0L
                            val existing = if (teacherId > 0L) uiState.teachers.firstOrNull { it.id == teacherId } else null
                            TeacherFormScreen(
                                existingTeacher = existing,
                                defaultRequiredDays = uiState.preferences.defaultRequiredDays,
                                currencySymbol = uiState.preferences.currencySymbol,
                                onPickPhoto = { uri, cb -> viewModel.copyAvatarImageFromUri(uri, cb) },
                                onSave = { teacher ->
                                    viewModel.saveTeacher(teacher) { navController.popBackStack() }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(
                            route = ROUTE_ABOUT,
                            enterTransition = { MotionSystem.forwardEnter(reducedMotion) },
                            popExitTransition = { MotionSystem.popExit(reducedMotion) }
                        ) {
                            AboutCreditsScreen(onBack = { navController.popBackStack() })
                        }

                        composable(
                            route = ROUTE_PROFILE,
                            enterTransition = { MotionSystem.forwardEnter(reducedMotion) },
                            popExitTransition = { MotionSystem.popExit(reducedMotion) }
                        ) {
                            ProfileEditScreen(
                                currentProfile = uiState.preferences.userProfile,
                                onPickPhoto = { uri, cb -> viewModel.copyAvatarImageFromUri(uri, cb) },
                                onSave = { updated ->
                                    viewModel.updateUserProfile(updated) {
                                        navController.popBackStack()
                                    }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(
                            route = ROUTE_NOTIFICATION_CENTER,
                            enterTransition = { MotionSystem.forwardEnter(reducedMotion) },
                            popExitTransition = { MotionSystem.popExit(reducedMotion) }
                        ) {
                            val missingToday = remember(uiState.teachers, uiState.attendanceRecords, notificationSettings, tutorOverrides) {
                                viewModel.computeMissingEntriesToday()
                            }
                            NotificationControlCenterScreen(
                                settings = notificationSettings,
                                teachers = uiState.teachers,
                                overridesByTeacherId = tutorOverrides,
                                unreadHistoryCount = unreadNotifCount,
                                missingEntriesCount = missingToday.size,
                                userProfile = uiState.preferences.userProfile,
                                onUpdateSettings = viewModel::updateNotificationSettings,
                                onOpenTutorOverride = { id -> navController.navigate("tutor_notifications/$id") },
                                onOpenHistory = { navController.navigate(ROUTE_NOTIFICATION_HISTORY) },
                                onOpenMissingEntries = { navController.navigate(ROUTE_MISSING_ENTRIES) },
                                onSendTest = { t, b, cat -> viewModel.sendLivePreviewTestNotification(t, b, cat) },
                                onRequestPermission = { requestOrEnableNotifications() },
                                onResetSchedules = viewModel::resetNotificationSchedulesOnly,
                                onResetMessages = viewModel::resetNotificationMessagesOnly,
                                onResetAll = viewModel::resetAllNotificationSettings,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(
                            route = ROUTE_NOTIFICATION_HISTORY,
                            enterTransition = { MotionSystem.forwardEnter(reducedMotion) },
                            popExitTransition = { MotionSystem.popExit(reducedMotion) }
                        ) {
                            NotificationHistoryScreen(
                                history = notificationHistory,
                                teachers = uiState.teachers,
                                onBack = { navController.popBackStack() },
                                onOpenEntry = { item ->
                                    viewModel.markNotificationHistoryRead(item.id)
                                    if (item.deepLinkRoute.isNotBlank() && item.deepLinkRoute != ROUTE_NOTIFICATION_HISTORY) {
                                        runCatching { navController.navigate(item.deepLinkRoute) }
                                    }
                                },
                                onToggleRead = { item -> viewModel.toggleNotificationHistoryRead(item.id, item.isRead) },
                                onMarkAllRead = viewModel::markAllNotificationHistoryRead,
                                onDeleteItem = viewModel::deleteNotificationHistoryItem,
                                onClearAll = viewModel::clearNotificationHistory
                            )
                        }

                        composable(
                            route = ROUTE_MISSING_ENTRIES,
                            enterTransition = { MotionSystem.forwardEnter(reducedMotion) },
                            popExitTransition = { MotionSystem.popExit(reducedMotion) }
                        ) {
                            val missingToday = remember(uiState.teachers, uiState.attendanceRecords, notificationSettings, tutorOverrides) {
                                viewModel.computeMissingEntriesToday()
                            }
                            MissingEntriesScreen(
                                missingEntries = missingToday,
                                onBack = { navController.popBackStack() },
                                onLogClass = { teacher, date ->
                                    val existing = uiState.attendanceRecords.firstOrNull {
                                        it.teacherId == teacher.id && it.dateEpochDay == date.epochDay
                                    }
                                    attendanceSheet = ActiveAttendanceSheet(teacher, date, existing)
                                },
                                onOpenTeacher = { id -> navController.navigate("teacher_detail/$id") }
                            )
                        }

                        composable(
                            route = ROUTE_TUTOR_NOTIFICATIONS,
                            arguments = listOf(navArgument("teacherId") { type = NavType.LongType }),
                            enterTransition = { MotionSystem.forwardEnter(reducedMotion) },
                            popExitTransition = { MotionSystem.popExit(reducedMotion) }
                        ) { entry ->
                            val teacherId = entry.arguments?.getLong("teacherId") ?: 0L
                            val teacher = uiState.teachers.firstOrNull { it.id == teacherId }
                            if (teacher != null) {
                                TutorNotificationSettingsScreen(
                                    teacher = teacher,
                                    userProfile = uiState.preferences.userProfile,
                                    globalSettings = notificationSettings,
                                    existingOverride = tutorOverrides[teacherId],
                                    onSave = viewModel::saveTutorNotificationOverride,
                                    onResetToGlobal = { viewModel.resetTutorNotificationOverride(teacherId) },
                                    onSendTest = { t, b ->
                                        viewModel.sendLivePreviewTestNotification(t, b, com.example.domain.notifications.NotificationCategory.MISSING_ENTRY)
                                    },
                                    onBack = { navController.popBackStack() }
                                )
                            } else {
                                LaunchedEffect(Unit) { navController.popBackStack() }
                            }
                        }
                    }
                }
            }
        }
    }

    // PDF Language Selection Dialog (shown BEFORE every PDF generation!)
    pendingPdfExport?.let { export ->
        PdfLanguageDialog(
            initialLanguage = uiState.preferences.lastPdfLanguage,
            onConfirm = { chosenLang ->
                pendingPdfExport = null
                viewModel.generatePdf(
                    request = export.request,
                    language = chosenLang,
                    shareImmediately = export.shareImmediately,
                    openPrintPreview = export.openPrintPreview
                )
            },
            onDismiss = { pendingPdfExport = null }
        )
    }

    // Branded Vector PDF Generation Overlay
    BrandLoadingOverlay(
        visible = uiState.isGeneratingPdf,
        title = strings.generatingPdfTitle,
        subtitle = strings.generatingPdfSub
    )

    // One-Time Friendly Smart Notification Explanation Dialog
    if (showNotifExplainDialog) {
        AlertDialog(
            onDismissRequest = {
                showNotifExplainDialog = false
                viewModel.markNotificationPromptShown()
            },
            icon = {
                Icon(
                    imageVector = AppIcons.Bell,
                    contentDescription = null,
                    tint = LedgerTheme.colors.coralText,
                    modifier = Modifier.size(28.dp)
                )
            },
            title = {
                Text(
                    text = strings.notifDialogTitle,
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            text = {
                Text(
                    text = strings.notifDialogBody,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showNotifExplainDialog = false
                        viewModel.markNotificationPromptShown()
                        requestOrEnableNotifications()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LedgerTheme.colors.coral,
                        contentColor = Color.White
                    )
                ) {
                    Text(strings.enableNotifications, style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showNotifExplainDialog = false
                        viewModel.markNotificationPromptShown()
                        viewModel.setRemindersEnabled(false)
                    }
                ) {
                    Text(strings.maybeLater, style = MaterialTheme.typography.labelLarge)
                }
            }
        )
    }

    // Global Attendance Bottom Sheet
    attendanceSheet?.let { sheet ->
        AttendanceEntrySheet(
            teacher = sheet.teacher,
            summary = uiState.summariesByTeacherId[sheet.teacher.id],
            initialDate = sheet.initialDate,
            existingRecord = sheet.existingRecord,
            onSave = viewModel::saveAttendance,
            onDelete = viewModel::deleteAttendance,
            onDismiss = { attendanceSheet = null }
        )
    }

    // Global Payment Bottom Sheet
    paymentSheet?.let { sheet ->
        PaymentEntrySheet(
            teacher = sheet.teacher,
            summary = uiState.summariesByTeacherId[sheet.teacher.id],
            currencySymbol = uiState.preferences.currencySymbol,
            existingPayment = sheet.existingPayment,
            onSave = viewModel::savePayment,
            onDelete = viewModel::deletePayment,
            onDismiss = { paymentSheet = null }
        )
    }

    // Backup Restore Preview & Confirmation Dialog
    pendingBackupToRestore?.let { payload ->
        val lang = strings.language
        AlertDialog(
            onDismissRequest = { pendingBackupToRestore = null },
            title = { Text(strings.restoreBackupTitle, style = MaterialTheme.typography.headlineSmall) },
            text = {
                val tc = payload.teachers.size.toString().localizedDigits(lang)
                val ac = payload.attendanceRecords.size.toString().localizedDigits(lang)
                val pc = payload.paymentTransactions.size.toString().localizedDigits(lang)
                Text(
                    text = if (lang == com.example.domain.AppLanguage.BANGLA) {
                        "$tc জন শিক্ষক, $ac টি উপস্থিতি এবং $pc টি পেমেন্ট পাওয়া গেছে। সব প্রতিস্থাপন করবেন নাকি একত্রিত করবেন?"
                    } else {
                        "Found $tc tutor(s), $ac attendance record(s), and $pc payment transaction(s). Choose whether to replace existing data or merge."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.restoreBackup(payload, replaceExisting = true)
                        pendingBackupToRestore = null
                    }
                ) {
                    Text(strings.replaceAll, style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { pendingBackupToRestore = null }) {
                        Text(strings.cancel, style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.restoreBackup(payload, replaceExisting = false)
                            pendingBackupToRestore = null
                        }
                    ) {
                        Text(strings.merge, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        )
    }
}
