package com.tutionpay

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tutionpay.domain.ReportType
import com.tutionpay.domain.ThemeMode
import com.tutionpay.ui.PendingPdfRequest
import com.tutionpay.ui.TutionPayViewModel
import com.tutionpay.ui.components.BrandLogoImage
import com.tutionpay.ui.components.PdfLanguageDialog
import com.tutionpay.ui.components.TutionDockItem
import com.tutionpay.ui.components.TutionFloatingDock
import com.tutionpay.ui.components.TutionIcons
import com.tutionpay.data.notifications.TutionPayNotificationManager
import com.tutionpay.ui.screens.AboutScreen
import com.tutionpay.ui.screens.AcademyEditorScreen
import com.tutionpay.ui.screens.AttendanceScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.tutionpay.ui.screens.BatchDetailScreen
import com.tutionpay.ui.screens.BatchesScreen
import com.tutionpay.ui.screens.CategoriesScreen
import com.tutionpay.ui.screens.DashboardScreen
import com.tutionpay.ui.screens.NotificationsScreen
import com.tutionpay.ui.screens.OnboardingScreen
import com.tutionpay.ui.screens.PaymentsScreen
import com.tutionpay.ui.screens.ProfileSettingsScreen
import com.tutionpay.ui.screens.ReportsScreen
import com.tutionpay.ui.screens.StudentDetailScreen
import com.tutionpay.ui.screens.StudentFormScreen
import com.tutionpay.ui.screens.StudentsDirectoryScreen
import com.tutionpay.ui.screens.TeacherEditorScreen
import com.tutionpay.ui.strings.LocalTutionStrings
import com.tutionpay.ui.strings.stringsFor
import com.tutionpay.ui.theme.TutionMotion
import com.tutionpay.ui.theme.TutionPayTheme
import com.tutionpay.ui.theme.TutionTheme
import com.tutionpay.ui.theme.rememberReducedMotion

enum class RootTab(val icon: ImageVector, val tag: String) {
    HOME(TutionIcons.Home, "nav_home"),
    STUDENTS(TutionIcons.Students, "nav_students"),
    PAYMENTS(TutionIcons.Wallet, "nav_payments"),
    REPORTS(TutionIcons.Analytics, "nav_reports"),
    PROFILE(TutionIcons.User, "nav_profile")
}

sealed interface SubScreen {
    data class StudentForm(val editingStudentId: Long? = null) : SubScreen
    data class StudentDetail(val studentId: Long) : SubScreen
    data object Categories : SubScreen
    data object Batches : SubScreen
    data class BatchDetail(val batchId: Long) : SubScreen
    data class Attendance(val batchId: Long? = null) : SubScreen
    data object TeacherEditor : SubScreen
    data object AcademyEditor : SubScreen
    data object Notifications : SubScreen
    data object About : SubScreen
}

class MainActivity : ComponentActivity() {
    private val viewModel: TutionPayViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val pendingPdf by viewModel.pendingPdf.collectAsStateWithLifecycle()
            val toast by viewModel.toastMessage.collectAsStateWithLifecycle()
            val context = LocalContext.current
            val reducedMotion = rememberReducedMotion()

            val darkTheme = when (state.preferences.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            val strings = stringsFor(state.preferences.language)

            TutionPayTheme(darkTheme = darkTheme, bengali = strings.isBengali) {
                CompositionLocalProvider(LocalTutionStrings provides strings) {
                    val c = TutionTheme.colors
                    val snackbarHostState = remember { SnackbarHostState() }
                    LaunchedEffect(toast) {
                        toast?.let {
                            snackbarHostState.showSnackbar(it)
                            viewModel.clearToast()
                        }
                    }
                    LaunchedEffect(state.isReady, state.preferences.onboardingComplete) {
                        if (state.isReady && state.preferences.onboardingComplete) {
                            withContext(Dispatchers.IO) {
                                runCatching { TutionPayNotificationManager.runSmartEvaluation(context) }
                            }
                        }
                    }

                    if (!state.isReady) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(c.heroBrush),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(18.dp)
                            ) {
                                BrandLogoImage(size = 82.dp)
                                CircularProgressIndicator(
                                    color = c.gold,
                                    trackColor = Color.White.copy(alpha = 0.22f),
                                    strokeWidth = 3.5.dp,
                                    strokeCap = StrokeCap.Round,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    } else if (!state.preferences.onboardingComplete) {
                        OnboardingScreen(
                            initialLanguage = state.preferences.language,
                            onLanguageChange = { viewModel.setLanguage(it) },
                            onPickPhoto = { uri, prefix, onSaved -> viewModel.savePickedPhoto(context, uri, prefix, onSaved) },
                            onComplete = { teacher, academy ->
                                if (academy != null) viewModel.saveAcademyProfile(academy)
                                viewModel.saveTeacherProfile(teacher, completeOnboarding = true)
                            }
                        )
                    } else {
                        var currentTab by remember { mutableStateOf(RootTab.HOME) }
                        var subScreen by remember { mutableStateOf<SubScreen?>(null) }
                        var paymentsInitialTab by remember { mutableIntStateOf(0) }
                        var paymentsPayStudentId by remember { mutableStateOf<Long?>(null) }

                        if (subScreen != null) {
                            BackHandler {
                                subScreen = if (subScreen is SubScreen.BatchDetail) SubScreen.Batches else null
                            }
                        }

                        Scaffold(
                            containerColor = MaterialTheme.colorScheme.background,
                            snackbarHost = {
                                SnackbarHost(
                                    hostState = snackbarHostState,
                                    modifier = Modifier
                                        .navigationBarsPadding()
                                        .padding(
                                            start = 16.dp,
                                            end = 16.dp,
                                            bottom = if (subScreen == null) 88.dp else 16.dp
                                        )
                                ) { data ->
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = if (c.isDark) c.sandSurface else c.heroStart,
                                        border = BorderStroke(
                                            1.dp,
                                            if (c.isDark) c.cardBorder else c.gold.copy(alpha = 0.45f)
                                        ),
                                        shadowElevation = 10.dp
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = TutionIcons.SparkleCheck,
                                                contentDescription = null,
                                                tint = c.gold,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = data.visuals.message,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                            }
                        ) { _ ->
                            val bn = strings.isBengali

                            AnimatedContent(
                                targetState = subScreen,
                                transitionSpec = {
                                    val enteringSub = targetState != null && initialState == null
                                    val exitingToRoot = targetState == null && initialState != null
                                    val drillingIn = targetState is SubScreen.BatchDetail || targetState is SubScreen.StudentDetail || targetState is SubScreen.StudentForm
                                    when {
                                        enteringSub || (targetState != null && initialState != null && drillingIn) ->
                                            TutionMotion.forwardEnter(reducedMotion) togetherWith
                                                TutionMotion.forwardExit(reducedMotion)
                                        exitingToRoot || (targetState != null && initialState != null) ->
                                            TutionMotion.popEnter(reducedMotion) togetherWith
                                                TutionMotion.popExit(reducedMotion)
                                        else -> fadeIn() togetherWith fadeOut()
                                    }
                                },
                                label = "subscreen_transition"
                            ) { activeSub ->
                                if (activeSub != null) {
                                    when (activeSub) {
                                        is SubScreen.StudentForm -> {
                                            val existing = activeSub.editingStudentId?.let { id -> state.students.firstOrNull { it.id == id } }
                                            StudentFormScreen(
                                                existing = existing,
                                                categories = state.categories,
                                                batches = state.batches,
                                                bn = bn,
                                                onPickPhoto = { uri, prefix, cb -> viewModel.savePickedPhoto(context, uri, prefix, cb) },
                                                onBack = { subScreen = null },
                                                onSave = { entity, recordInitial ->
                                                    viewModel.saveStudent(entity, recordInitial) { subScreen = null }
                                                }
                                            )
                                        }
                                        is SubScreen.StudentDetail -> StudentDetailScreen(
                                            state = state,
                                            studentId = activeSub.studentId,
                                            onBack = { subScreen = null },
                                            onEdit = { subScreen = SubScreen.StudentForm(activeSub.studentId) },
                                            onRecordPayment = {
                                                paymentsInitialTab = 0
                                                paymentsPayStudentId = activeSub.studentId
                                                subScreen = null
                                                currentTab = RootTab.PAYMENTS
                                            },
                                            onGeneratePdf = { snap ->
                                                viewModel.requestPdf(PendingPdfRequest(ReportType.INDIVIDUAL_STUDENT, selectedStudent = snap))
                                            },
                                            onOpenReceipt = { receipt ->
                                                viewModel.requestPdf(PendingPdfRequest(ReportType.PAYMENT_RECEIPT, selectedReceipt = receipt))
                                            },
                                            onSetLifecycle = { status -> viewModel.setStudentLifecycle(activeSub.studentId, status) }
                                        )
                                        SubScreen.Categories -> CategoriesScreen(
                                            categories = state.categories,
                                            bn = bn,
                                            onBack = { subScreen = null },
                                            onAdd = viewModel::addCategory,
                                            onRename = viewModel::renameCategory,
                                            onReorder = viewModel::reorderCategory,
                                            onDelete = viewModel::deleteCategory
                                        )
                                        SubScreen.Batches -> BatchesScreen(
                                            batches = state.batches,
                                            slots = state.scheduleSlots,
                                            snapshots = state.snapshots,
                                            yearMonthKey = state.selectedYearMonthKey,
                                            currencySymbol = state.preferences.currencySymbol,
                                            bn = bn,
                                            onBack = { subScreen = null },
                                            onShiftMonth = viewModel::shiftMonth,
                                            onOpenBatch = { bId -> subScreen = SubScreen.BatchDetail(bId) },
                                            onSaveBatch = { b, days -> viewModel.saveBatch(b, days) },
                                            onDeleteBatch = viewModel::deleteBatch
                                        )
                                        is SubScreen.BatchDetail -> {
                                            val batch = state.batches.firstOrNull { it.id == activeSub.batchId }
                                            if (batch != null) {
                                                BatchDetailScreen(
                                                    batch = batch,
                                                    snapshots = state.snapshots,
                                                    yearMonthKey = state.selectedYearMonthKey,
                                                    currencySymbol = state.preferences.currencySymbol,
                                                    bn = bn,
                                                    onBack = { subScreen = SubScreen.Batches },
                                                    onShiftMonth = viewModel::shiftMonth,
                                                    onOpenStudent = { sId -> subScreen = SubScreen.StudentDetail(sId) },
                                                    onOpenAttendance = { subScreen = SubScreen.Attendance(batch.id) },
                                                    onRecordPayment = { sId, ym, amt, date, method, isAdv, note ->
                                                        viewModel.recordPayment(sId, ym, amt, date, method, isAdv, note)
                                                    }
                                                )
                                            } else {
                                                LaunchedEffect(activeSub.batchId) {
                                                    subScreen = SubScreen.Batches
                                                }
                                            }
                                        }
                                        is SubScreen.Attendance -> AttendanceScreen(
                                            students = state.students,
                                            batches = state.batches,
                                            initialBatchId = activeSub.batchId,
                                            attendance = state.attendance,
                                            bn = bn,
                                            onBack = { subScreen = null },
                                            onMark = { sId, bId, subj, date, status ->
                                                viewModel.markAttendance(sId, bId, subj, date, status)
                                            }
                                        )
                                        SubScreen.TeacherEditor -> TeacherEditorScreen(
                                            initial = state.preferences.teacherProfile,
                                            bn = bn,
                                            onPickPhoto = { uri, prefix, cb -> viewModel.savePickedPhoto(context, uri, prefix, cb) },
                                            onBack = { subScreen = null },
                                            onSave = { p -> viewModel.saveTeacherProfile(p, true) { subScreen = null } }
                                        )
                                        SubScreen.AcademyEditor -> AcademyEditorScreen(
                                            initial = state.preferences.academyProfile,
                                            bn = bn,
                                            onPickPhoto = { uri, prefix, cb -> viewModel.savePickedPhoto(context, uri, prefix, cb) },
                                            onBack = { subScreen = null },
                                            onSave = { a -> viewModel.saveAcademyProfile(a) { subScreen = null } }
                                        )
                                        SubScreen.Notifications -> NotificationsScreen(
                                            state = state,
                                            onBack = { subScreen = null },
                                            onSavePrefs = viewModel::saveNotificationPreferences,
                                            onMarkAllRead = viewModel::markAllNotificationsRead,
                                            onClearAll = viewModel::clearNotifications
                                        )
                                        SubScreen.About -> AboutScreen(
                                            onBack = { subScreen = null }
                                        )
                                    }
                                } else {
                                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                                        val isWide = maxWidth >= 600.dp
                                        val dockItems = remember(strings) {
                                            listOf(
                                                TutionDockItem(RootTab.HOME.name, strings.navHome, RootTab.HOME.icon, RootTab.HOME.tag),
                                                TutionDockItem(RootTab.STUDENTS.name, strings.navStudents, RootTab.STUDENTS.icon, RootTab.STUDENTS.tag),
                                                TutionDockItem(RootTab.PAYMENTS.name, strings.navPayments, RootTab.PAYMENTS.icon, RootTab.PAYMENTS.tag, isCenterPrimary = true),
                                                TutionDockItem(RootTab.REPORTS.name, strings.navReports, RootTab.REPORTS.icon, RootTab.REPORTS.tag),
                                                TutionDockItem(RootTab.PROFILE.name, strings.navProfile, RootTab.PROFILE.icon, RootTab.PROFILE.tag)
                                            )
                                        }
                                        val activeRailAccent = if (c.isDark) c.emeraldAccent else MaterialTheme.colorScheme.primary

                                        Row(modifier = Modifier.fillMaxSize()) {
                                            if (isWide) {
                                                NavigationRail(
                                                    containerColor = c.dockSurface,
                                                    modifier = Modifier.fillMaxHeight(),
                                                    header = {
                                                        Box(modifier = Modifier.padding(top = 14.dp, bottom = 8.dp)) {
                                                            BrandLogoImage(size = 44.dp)
                                                        }
                                                    }
                                                ) {
                                                    Spacer(Modifier.height(8.dp))
                                                    RootTab.entries.forEach { tab ->
                                                        val label = tabLabel(tab)
                                                        NavigationRailItem(
                                                            selected = currentTab == tab,
                                                            onClick = { currentTab = tab; paymentsPayStudentId = null },
                                                            icon = { Icon(tab.icon, contentDescription = label, modifier = Modifier.size(22.dp)) },
                                                            label = {
                                                                Text(
                                                                    text = label,
                                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                                        fontWeight = if (currentTab == tab) FontWeight.Bold else FontWeight.SemiBold
                                                                    ),
                                                                    maxLines = 1
                                                                )
                                                            },
                                                            colors = NavigationRailItemDefaults.colors(
                                                                selectedIconColor = if (c.isDark) Color(0xFF071A10) else Color.White,
                                                                selectedTextColor = activeRailAccent,
                                                                indicatorColor = activeRailAccent,
                                                                unselectedIconColor = c.dockIcon,
                                                                unselectedTextColor = c.dockIcon
                                                            ),
                                                            modifier = Modifier.testTag(tab.tag)
                                                        )
                                                    }
                                                }
                                            }

                                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                                AnimatedContent(
                                                    targetState = currentTab,
                                                    transitionSpec = {
                                                        TutionMotion.tabEnter(reducedMotion) togetherWith
                                                            TutionMotion.tabExit(reducedMotion)
                                                    },
                                                    label = "root_tab_transition"
                                                ) { tab ->
                                                    when (tab) {
                                                        RootTab.HOME -> DashboardScreen(
                                                            state = state,
                                                            onAddStudent = { subScreen = SubScreen.StudentForm(null) },
                                                            onOpenStudents = { currentTab = RootTab.STUDENTS },
                                                            onRecordPayment = {
                                                                paymentsInitialTab = 0
                                                                paymentsPayStudentId = state.snapshots.firstOrNull { it.student.lifecycleStatus == "active" }?.student?.id
                                                                currentTab = RootTab.PAYMENTS
                                                            },
                                                            onOpenPaymentHistory = { paymentsInitialTab = 1; currentTab = RootTab.PAYMENTS },
                                                            onGenerateStudentPdf = { viewModel.requestPdf(PendingPdfRequest(ReportType.STUDENT_DATA)) },
                                                            onGenerateFinancialPdf = { viewModel.requestPdf(PendingPdfRequest(ReportType.MONTHLY_PAYMENT)) },
                                                            onOpenAcademy = { subScreen = SubScreen.AcademyEditor },
                                                            onOpenCategories = { subScreen = SubScreen.Categories },
                                                            onOpenNotifications = { subScreen = SubScreen.Notifications },
                                                            onOpenBatches = { subScreen = SubScreen.Batches },
                                                            onOpenBatch = { bId -> subScreen = SubScreen.BatchDetail(bId) },
                                                            onOpenAttendance = { subScreen = SubScreen.Attendance(null) },
                                                            onToggleTheme = {
                                                                viewModel.setThemeMode(if (darkTheme) ThemeMode.LIGHT else ThemeMode.DARK)
                                                            },
                                                            onOpenProfile = { currentTab = RootTab.PROFILE }
                                                        )
                                                        RootTab.STUDENTS -> StudentsDirectoryScreen(
                                                            state = state,
                                                            onAddStudent = { subScreen = SubScreen.StudentForm(null) },
                                                            onOpenStudent = { id -> subScreen = SubScreen.StudentDetail(id) }
                                                        )
                                                        RootTab.PAYMENTS -> PaymentsScreen(
                                                            state = state,
                                                            initialTab = paymentsInitialTab,
                                                            initialPayStudentId = paymentsPayStudentId,
                                                            onShiftMonth = viewModel::shiftMonth,
                                                            onRecordPayment = { sId, ym, amt, date, method, isAdv, note ->
                                                                viewModel.recordPayment(sId, ym, amt, date, method, isAdv, note)
                                                                paymentsPayStudentId = null
                                                            },
                                                            onReversePayment = viewModel::reversePayment,
                                                            onWaiveMonth = { snap, reason -> viewModel.waiveMonth(snap.student, state.selectedYearMonthKey, reason) },
                                                            onPrintReceipt = { receipt ->
                                                                viewModel.requestPdf(PendingPdfRequest(ReportType.PAYMENT_RECEIPT, selectedReceipt = receipt))
                                                            }
                                                        )
                                                        RootTab.REPORTS -> ReportsScreen(
                                                            state = state,
                                                            onShiftMonth = viewModel::shiftMonth,
                                                            onRequestPdf = viewModel::requestPdf
                                                        )
                                                        RootTab.PROFILE -> ProfileSettingsScreen(
                                                            state = state,
                                                            onEditTeacher = { subScreen = SubScreen.TeacherEditor },
                                                            onEditAcademy = { subScreen = SubScreen.AcademyEditor },
                                                            onOpenCategories = { subScreen = SubScreen.Categories },
                                                            onOpenBatches = { subScreen = SubScreen.Batches },
                                                            onOpenNotifications = { subScreen = SubScreen.Notifications },
                                                            onLanguageChange = viewModel::setLanguage,
                                                            onThemeChange = viewModel::setThemeMode,
                                                            onCurrencyChange = viewModel::setCurrencySymbol,
                                                            onMethodsChange = viewModel::setEnabledPaymentMethods,
                                                            onExportJson = {
                                                                viewModel.exportBackupJson { json ->
                                                                    shareText(context, "Tution Pay Backup JSON", json)
                                                                }
                                                            },
                                                            onExportCsv = {
                                                                viewModel.exportStudentsCsv { csv ->
                                                                    shareText(context, "Tution Pay Students CSV", csv)
                                                                }
                                                            },
                                                            onRestoreJson = viewModel::restoreBackupJson,
                                                            onOpenAbout = { subScreen = SubScreen.About }
                                                        )
                                                    }
                                                }

                                                if (!isWide) {
                                                    TutionFloatingDock(
                                                        items = dockItems,
                                                        selectedKey = currentTab.name,
                                                        onSelect = { key ->
                                                            currentTab = RootTab.valueOf(key)
                                                            paymentsPayStudentId = null
                                                        },
                                                        modifier = Modifier.align(Alignment.BottomCenter)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Global Independent PDF Language Selector Dialog
                        pendingPdf?.let { req ->
                            PdfLanguageDialog(
                                initialLanguage = state.preferences.lastPdfLanguage,
                                reportTitle = req.type.title(strings.isBengali),
                                onDismiss = { viewModel.dismissPdfDialog() },
                                onConfirm = { chosenLang -> viewModel.executePdfExport(context, chosenLang) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun tabLabel(tab: RootTab): String {
    val s = LocalTutionStrings.current
    return when (tab) {
        RootTab.HOME -> s.navHome
        RootTab.STUDENTS -> s.navStudents
        RootTab.PAYMENTS -> s.navPayments
        RootTab.REPORTS -> s.navReports
        RootTab.PROFILE -> s.navProfile
    }
}

private fun shareText(context: android.content.Context, subject: String, body: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
    }
    runCatching { context.startActivity(Intent.createChooser(intent, subject)) }
}
