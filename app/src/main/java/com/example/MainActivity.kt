package com.example

import android.content.Intent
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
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
import com.example.data.repository.FullBackupPayload
import com.example.domain.AttendanceRecord
import com.example.domain.LedgerDate
import com.example.domain.PaymentTransaction
import com.example.domain.ReportScope
import com.example.domain.ReportType
import com.example.domain.Teacher
import com.example.domain.ThemeMode
import com.example.ui.components.AttendanceEntrySheet
import com.example.ui.components.DockNavItem
import com.example.ui.components.PaymentEntrySheet
import com.example.ui.components.ReferenceBottomDock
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
import com.example.ui.theme.TutorLedgerTheme
import com.example.ui.viewmodel.TutorLedgerViewModel
import com.example.ui.viewmodel.UiEvent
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

private data class BottomNavDest(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val TopDestinations = listOf(
    BottomNavDest(ROUTE_DASHBOARD, "Home", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    BottomNavDest(ROUTE_TEACHERS, "Tutors", Icons.Rounded.Group, Icons.Outlined.Group),
    BottomNavDest(ROUTE_ATTENDANCE, "Calendar", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
    BottomNavDest(ROUTE_REPORTS, "Analytics", Icons.Rounded.Assessment, Icons.Outlined.Assessment),
    BottomNavDest(ROUTE_SETTINGS, "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings)
)

private val DockDestinations = listOf(
    DockNavItem(ROUTE_DASHBOARD, "Home", R.drawable.ic_nav_home),
    DockNavItem(ROUTE_TEACHERS, "Tutors", R.drawable.ic_nav_tutors),
    DockNavItem(ROUTE_ATTENDANCE, "Calendar", R.drawable.ic_nav_track, isCenterPrimary = true),
    DockNavItem(ROUTE_REPORTS, "Analytics", R.drawable.ic_nav_reports),
    DockNavItem(ROUTE_SETTINGS, "Settings", R.drawable.ic_nav_settings)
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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: TutorLedgerViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val hasShownSplash by viewModel.hasShownSplash.collectAsStateWithLifecycle()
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

            TutorLedgerTheme(themeMode = uiState.preferences.themeMode) {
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
                                onPickPhoto = { uri, cb -> viewModel.copyAvatarImageFromUri(uri, cb) },
                                onCompleteRegistration = { profile -> viewModel.completeOnboarding(profile) }
                            )
                        }
                        else -> {
                            Surface(
                                modifier = Modifier.fillMaxSize(),
                                color = MaterialTheme.colorScheme.background
                            ) {
                                TutorLedgerApp(viewModel = viewModel)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TutorLedgerApp(viewModel: TutorLedgerViewModel) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showChrome = currentRoute in TopDestinations.map { it.route }

    var attendanceSheet by remember { mutableStateOf<ActiveAttendanceSheet?>(null) }
    var paymentSheet by remember { mutableStateOf<ActivePaymentSheet?>(null) }
    var pendingPdfToSave by remember { mutableStateOf<File?>(null) }
    var pendingBackupToRestore by remember { mutableStateOf<FullBackupPayload?>(null) }
    var preselectedReportTeacherId by remember { mutableStateOf<Long?>(null) }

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
                        context.startActivity(Intent.createChooser(shareIntent, "Share PDF Report"))
                    }.onFailure {
                        snackbarHostState.showSnackbar("Unable to share PDF: ${it.message}")
                    }
                }
                is UiEvent.PdfReadyToSave -> {
                    pendingPdfToSave = event.file
                    savePdfLauncher.launch(event.file.name)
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
                        items = DockDestinations,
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
                        TopDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTop(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label, maxLines = 1) }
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
                        enterTransition = { fadeIn(tween(220)) },
                        exitTransition = { fadeOut(tween(180)) },
                        popEnterTransition = { fadeIn(tween(220)) },
                        popExitTransition = { fadeOut(tween(180)) }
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
                                onGeneratePdf = { req, share -> viewModel.generatePdf(req, share) },
                                onDeleteSnapshot = { id -> viewModel.deleteSnapshot(id) }
                            )
                        }

                        composable(ROUTE_SETTINGS) {
                            SettingsScreen(
                                uiState = uiState,
                                onSetTheme = viewModel::setThemeMode,
                                onSetCurrency = viewModel::setCurrencySymbol,
                                onSetDefaultDays = viewModel::setDefaultRequiredDays,
                                onSetReminders = viewModel::setRemindersEnabled,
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
                                onOpenAbout = { navController.navigate(ROUTE_ABOUT) }
                            )
                        }

                        composable(
                            route = ROUTE_TEACHER_DETAIL,
                            arguments = listOf(navArgument("teacherId") { type = NavType.LongType }),
                            enterTransition = {
                                slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(260)) + fadeIn()
                            },
                            popExitTransition = {
                                slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(240)) + fadeOut()
                            }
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
                                    viewModel.generatePdf(
                                        ReportRequest(
                                            scope = ReportScope.INDIVIDUAL,
                                            type = ReportType.COMPLETE_SUMMARY,
                                            selectedTeacherId = teacher.id,
                                            currencySymbol = uiState.preferences.currencySymbol
                                        ),
                                        shareImmediately = true
                                    )
                                },
                                onSaveSnapshot = { teacher ->
                                    viewModel.saveSnapshotForTeacher(teacher)
                                }
                            )
                        }

                        composable(
                            route = ROUTE_TEACHER_FORM,
                            arguments = listOf(navArgument("teacherId") { type = NavType.LongType }),
                            enterTransition = {
                                slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Up, tween(260)) + fadeIn()
                            },
                            popExitTransition = {
                                slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Down, tween(240)) + fadeOut()
                            }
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
                            enterTransition = {
                                slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(260)) + fadeIn()
                            },
                            popExitTransition = {
                                slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(240)) + fadeOut()
                            }
                        ) {
                            AboutCreditsScreen(onBack = { navController.popBackStack() })
                        }

                        composable(
                            route = ROUTE_PROFILE,
                            enterTransition = {
                                slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(260)) + fadeIn()
                            },
                            popExitTransition = {
                                slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(240)) + fadeOut()
                            }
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
                    }
                }
            }
        }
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
        AlertDialog(
            onDismissRequest = { pendingBackupToRestore = null },
            title = { Text("Restore Backup?") },
            text = {
                Text(
                    "Found ${payload.teachers.size} tutor(s), ${payload.attendanceRecords.size} attendance record(s), and ${payload.paymentTransactions.size} payment transaction(s). Choose whether to replace existing data or merge."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.restoreBackup(payload, replaceExisting = true)
                        pendingBackupToRestore = null
                    }
                ) {
                    Text("Replace All")
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { pendingBackupToRestore = null }) {
                        Text("Cancel")
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.restoreBackup(payload, replaceExisting = false)
                            pendingBackupToRestore = null
                        }
                    ) {
                        Text("Merge")
                    }
                }
            }
        )
    }
}
