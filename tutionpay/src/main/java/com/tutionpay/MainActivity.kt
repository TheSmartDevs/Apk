package com.tutionpay

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.tutionpay.ui.components.PdfLanguageDialog
import com.tutionpay.ui.screens.AcademyEditorScreen
import com.tutionpay.ui.screens.AttendanceScreen
import com.tutionpay.ui.screens.BatchesScreen
import com.tutionpay.ui.screens.CategoriesScreen
import com.tutionpay.ui.screens.DashboardScreen
import com.tutionpay.ui.screens.NotificationsScreen
import com.tutionpay.ui.screens.OnboardingScreen
import com.tutionpay.ui.screens.PaymentsScreen
import com.tutionpay.ui.screens.ProfileSettingsScreen
import com.tutionpay.ui.screens.ReportsScreen
import com.tutionpay.ui.screens.StudentDetailScreen
import com.tutionpay.ui.screens.BatchDetailScreen
import com.tutionpay.ui.screens.StudentFormScreen
import com.tutionpay.ui.screens.StudentsDirectoryScreen
import com.tutionpay.ui.screens.TeacherEditorScreen
import com.tutionpay.ui.strings.LocalTutionStrings
import com.tutionpay.ui.strings.stringsFor
import com.tutionpay.ui.theme.TutionPayTheme
import com.tutionpay.ui.theme.TutionTheme

enum class RootTab(val icon: ImageVector, val tag: String) {
    HOME(Icons.Rounded.Home, "nav_home"),
    STUDENTS(Icons.Rounded.Group, "nav_students"),
    PAYMENTS(Icons.Rounded.Payments, "nav_payments"),
    REPORTS(Icons.Rounded.Assessment, "nav_reports"),
    PROFILE(Icons.Rounded.Person, "nav_profile")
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

            val darkTheme = when (state.preferences.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            val strings = stringsFor(state.preferences.language)

            TutionPayTheme(darkTheme = darkTheme, bengali = strings.isBengali) {
                CompositionLocalProvider(LocalTutionStrings provides strings) {
                    val snackbarHostState = remember { SnackbarHostState() }
                    LaunchedEffect(toast) {
                        toast?.let {
                            snackbarHostState.showSnackbar(it)
                            viewModel.clearToast()
                        }
                    }

                    if (!state.isReady) {
                        Box(
                            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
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
                            BackHandler { subScreen = null }
                        }

                        Scaffold(
                            containerColor = MaterialTheme.colorScheme.background,
                            snackbarHost = { SnackbarHost(snackbarHostState) }
                        ) { _ ->
                            val bn = strings.isBengali
                            val activeSub = subScreen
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
                                            subScreen = SubScreen.Batches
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
                                }
                            } else {
                                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                                    val isWide = maxWidth >= 600.dp
                                    Row(modifier = Modifier.fillMaxSize()) {
                                        if (isWide) {
                                            NavigationRail(
                                                containerColor = TutionTheme.colors.dockSurface,
                                                modifier = Modifier.fillMaxHeight()
                                            ) {
                                                Spacer(Modifier.height(16.dp))
                                                RootTab.entries.forEach { tab ->
                                                    val label = tabLabel(tab)
                                                    NavigationRailItem(
                                                        selected = currentTab == tab,
                                                        onClick = { currentTab = tab; paymentsPayStudentId = null },
                                                        icon = { Icon(tab.icon, contentDescription = label) },
                                                        label = { Text(label) },
                                                        modifier = Modifier.testTag(tab.tag)
                                                    )
                                                }
                                            }
                                        }

                                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                            when (currentTab) {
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
                                                    onOpenAttendance = { subScreen = SubScreen.Attendance(null) }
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
                                                    onRestoreJson = viewModel::restoreBackupJson
                                                )
                                            }

                                            if (!isWide) {
                                                TutionBottomDock(
                                                    currentTab = currentTab,
                                                    onSelect = { tab ->
                                                        currentTab = tab
                                                        paymentsPayStudentId = null
                                                    },
                                                    modifier = Modifier
                                                        .align(Alignment.BottomCenter)
                                                        .navigationBarsPadding()
                                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                                )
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

@Composable
private fun TutionBottomDock(
    currentTab: RootTab,
    onSelect: (RootTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = TutionTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = c.dockSurface,
        border = BorderStroke(1.dp, c.cardBorder),
        shadowElevation = if (c.isDark) 2.dp else 8.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            RootTab.entries.forEach { tab ->
                val selected = tab == currentTab
                val label = tabLabel(tab)
                val bg = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                val fg = if (selected) MaterialTheme.colorScheme.onPrimary else c.subtleText

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(bg)
                        .clickable { onSelect(tab) }
                        .testTag(tab.tag),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(tab.icon, contentDescription = label, tint = fg, modifier = Modifier.size(22.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = fg,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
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
