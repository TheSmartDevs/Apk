package com.tutionpay.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tutionpay.data.TutionPayRepository
import com.tutionpay.data.db.AttendanceEntity
import com.tutionpay.data.db.BatchEntity
import com.tutionpay.data.db.CategoryEntity
import com.tutionpay.data.db.FeeObligationEntity
import com.tutionpay.data.db.NotificationLogEntity
import com.tutionpay.data.db.PaymentReceiptEntity
import com.tutionpay.data.db.PaymentTransactionEntity
import com.tutionpay.data.db.ScheduleSlotEntity
import com.tutionpay.data.db.StudentEntity
import com.tutionpay.data.db.TutionPayDatabase
import com.tutionpay.data.export.PdfExportRequest
import com.tutionpay.data.export.TutionPayPdfEngine
import com.tutionpay.data.export.TutionPayPrintHelper
import com.tutionpay.data.prefs.PreferencesRepository
import com.tutionpay.data.storage.AvatarStorage
import com.tutionpay.domain.AcademyProfile
import com.tutionpay.domain.AppLanguage
import com.tutionpay.domain.AppPreferences
import com.tutionpay.domain.AttendanceStatus
import com.tutionpay.domain.DashboardMetrics
import com.tutionpay.domain.LedgerDate
import com.tutionpay.domain.NotificationPreferences
import com.tutionpay.domain.PaymentMethod
import com.tutionpay.domain.ReportType
import com.tutionpay.domain.StudentLifecycleStatus
import com.tutionpay.domain.StudentMonthlySnapshot
import com.tutionpay.domain.TeacherProfile
import com.tutionpay.domain.ThemeMode
import com.tutionpay.domain.TuitionFinanceCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TutionUiState(
    val isReady: Boolean = false,
    val preferences: AppPreferences = AppPreferences(),
    val selectedYearMonthKey: Int = LedgerDate.today().yearMonthKey,
    val categories: List<CategoryEntity> = emptyList(),
    val batches: List<BatchEntity> = emptyList(),
    val scheduleSlots: List<ScheduleSlotEntity> = emptyList(),
    val students: List<StudentEntity> = emptyList(),
    val obligations: List<FeeObligationEntity> = emptyList(),
    val payments: List<PaymentTransactionEntity> = emptyList(),
    val receipts: List<PaymentReceiptEntity> = emptyList(),
    val attendance: List<AttendanceEntity> = emptyList(),
    val notifications: List<NotificationLogEntity> = emptyList(),
    val unreadCount: Int = 0,
    val snapshots: List<StudentMonthlySnapshot> = emptyList(),
    val dashboard: DashboardMetrics = DashboardMetrics(
        totalStudents = 0,
        activeStudents = 0,
        inactiveStudents = 0,
        archivedStudents = 0,
        currentMonth = TuitionFinanceCalculator.summarizeMonth(LedgerDate.today().yearMonthKey, emptyList()),
        previousMonth = TuitionFinanceCalculator.summarizeMonth(LedgerDate.nextMonthKey(LedgerDate.today().yearMonthKey, -1), emptyList()),
        totalCollectedAllTime = 0L,
        totalOutstandingAllTime = 0L,
        monthlyTrend = emptyList(),
        subjectDistribution = emptyList(),
        classDistribution = emptyList(),
        batchCollections = emptyList(),
        recentPayments = emptyList()
    )
)

data class PendingPdfRequest(
    val type: ReportType,
    val selectedStudent: StudentMonthlySnapshot? = null,
    val selectedReceipt: PaymentReceiptEntity? = null,
    val dateRangeStartIso: String = LedgerDate.today().startOfMonth().numericLabel(),
    val dateRangeEndIso: String = LedgerDate.today().numericLabel()
)

private data class RawDataBundle(
    val categories: List<CategoryEntity>,
    val batches: List<BatchEntity>,
    val slots: List<ScheduleSlotEntity>,
    val students: List<StudentEntity>,
    val obligations: List<FeeObligationEntity>,
    val payments: List<PaymentTransactionEntity>,
    val receipts: List<PaymentReceiptEntity>,
    val attendance: List<AttendanceEntity>,
    val notifications: List<NotificationLogEntity>,
    val unread: Int
)

class TutionPayViewModel(application: Application) : AndroidViewModel(application) {

    private val db = TutionPayDatabase.getInstance(application)
    val repository = TutionPayRepository(application, db, PreferencesRepository(application))

    private val _selectedYearMonth = MutableStateFlow(LedgerDate.today().yearMonthKey)
    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _pendingPdf = MutableStateFlow<PendingPdfRequest?>(null)
    val pendingPdf: StateFlow<PendingPdfRequest?> = _pendingPdf.asStateFlow()

    private val firstBundle = combine(
        repository.categories,
        repository.batches,
        repository.scheduleSlots,
        repository.students,
        repository.obligations
    ) { cats, batches, slots, students, obligations ->
        Quint(cats, batches, slots, students, obligations)
    }

    private val secondBundle = combine(
        repository.payments,
        repository.receipts,
        repository.attendance,
        repository.notificationLogs,
        repository.unreadNotifications
    ) { payments, receipts, attendance, logs, unread ->
        Quint(payments, receipts, attendance, logs, unread)
    }

    private val combinedData = combine(firstBundle, secondBundle) { a, b ->
        RawDataBundle(
            categories = a.first,
            batches = a.second,
            slots = a.third,
            students = a.fourth,
            obligations = a.fifth,
            payments = b.first,
            receipts = b.second,
            attendance = b.third,
            notifications = b.fourth,
            unread = b.fifth
        )
    }

    val uiState: StateFlow<TutionUiState> = combine(
        repository.preferences,
        _selectedYearMonth,
        combinedData
    ) { prefs, yearMonthKey, data ->
        val today = LedgerDate.today()
        val batchMap = data.batches.associateBy { it.id }
        val snapshots = data.students.map { student ->
            TuitionFinanceCalculator.deriveStudentMonthlySnapshot(
                student = student,
                batch = student.batchId?.let { batchMap[it] },
                yearMonthKey = yearMonthKey,
                today = today,
                obligations = data.obligations,
                payments = data.payments
            )
        }
        val dashboard = TuitionFinanceCalculator.computeDashboardMetrics(
            students = data.students,
            batches = data.batches,
            obligations = data.obligations,
            payments = data.payments,
            selectedYearMonthKey = yearMonthKey,
            today = today
        )
        TutionUiState(
            isReady = true,
            preferences = prefs,
            selectedYearMonthKey = yearMonthKey,
            categories = data.categories,
            batches = data.batches,
            scheduleSlots = data.slots,
            students = data.students,
            obligations = data.obligations,
            payments = data.payments,
            receipts = data.receipts,
            attendance = data.attendance,
            notifications = data.notifications,
            unreadCount = data.unread,
            snapshots = snapshots,
            dashboard = dashboard
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TutionUiState())

    fun shiftMonth(delta: Int) {
        _selectedYearMonth.value = LedgerDate.nextMonthKey(_selectedYearMonth.value, delta)
    }

    fun clearToast() { _toastMessage.value = null }
    fun showToast(msg: String) { _toastMessage.value = msg }
    private fun showLocalizedToast(en: String, bnText: String) {
        val bn = uiState.value.preferences.language.isBengali
        _toastMessage.value = if (bn) bnText else en
    }

    fun requestPdf(request: PendingPdfRequest) {
        _pendingPdf.value = request
    }

    fun dismissPdfDialog() {
        _pendingPdf.value = null
    }

    fun executePdfExport(context: Context, language: AppLanguage) {
        val pending = _pendingPdf.value ?: return
        _pendingPdf.value = null
        val state = uiState.value
        viewModelScope.launch { repository.setLastPdfLanguage(language) }

        val pdfReq = PdfExportRequest(
            type = pending.type,
            language = language,
            yearMonthKey = state.selectedYearMonthKey,
            currencySymbol = state.preferences.currencySymbol,
            teacher = state.preferences.teacherProfile,
            academy = state.preferences.academyProfile,
            snapshots = state.snapshots,
            allStudents = state.students,
            batches = state.batches,
            payments = state.payments,
            attendance = state.attendance,
            selectedStudent = pending.selectedStudent,
            selectedReceipt = pending.selectedReceipt,
            dateRangeStartIso = pending.dateRangeStartIso,
            dateRangeEndIso = pending.dateRangeEndIso
        )
        val safeName = "TutionPay_${pending.type.key}_${state.selectedYearMonthKey}_${language.code}"
        TutionPayPrintHelper.openPrintDialog(
            context = context,
            jobName = safeName,
            pdfGenerator = { out ->
                val doc = TutionPayPdfEngine.generate(context, pdfReq)
                TutionPayPrintHelper.writeDocumentSafely(doc, out)
            },
            onError = { err -> showToast(err) }
        )
    }

    fun savePickedPhoto(context: Context, uri: Uri, prefix: String, onSaved: (String) -> Unit) {
        viewModelScope.launch {
            val saved = AvatarStorage.savePickedImage(context, uri, prefix)
            if (saved != null) onSaved(saved) else showLocalizedToast("Could not load selected image.", "নির্বাচিত ছবিটি লোড করা যায়নি।")
        }
    }

    // --- Profile & Preferences ---
    fun saveTeacherProfile(profile: TeacherProfile, completeOnboarding: Boolean = true, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveTeacherProfile(profile, completeOnboarding)
            showLocalizedToast("Teacher profile saved", "শিক্ষকের প্রোফাইল সংরক্ষিত হয়েছে")
            onDone()
        }
    }

    fun saveAcademyProfile(academy: AcademyProfile, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveAcademyProfile(academy)
            showLocalizedToast("Academy profile saved", "একাডেমির প্রোফাইল সংরক্ষিত হয়েছে")
            onDone()
        }
    }

    fun saveOnboardingDraft(step: Int, teacher: TeacherProfile, academy: AcademyProfile?) {
        viewModelScope.launch {
            repository.saveOnboardingDraft(step, teacher, academy)
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { repository.setLanguage(language) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setCurrencySymbol(symbol: String) {
        viewModelScope.launch { repository.setCurrencySymbol(symbol) }
    }

    fun setEnabledPaymentMethods(methods: Set<String>) {
        viewModelScope.launch { repository.setEnabledPaymentMethods(methods) }
    }

    fun saveNotificationPreferences(prefs: NotificationPreferences) {
        viewModelScope.launch {
            repository.saveNotificationPreferences(prefs)
            showLocalizedToast("Reminder settings updated", "অনুস্মারক সেটিংস আপডেট হয়েছে")
        }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch { repository.markAllNotificationsRead() }
    }

    fun clearNotifications() {
        viewModelScope.launch { repository.clearNotifications() }
    }

    // --- Categories ---
    fun addCategory(name: String, type: String) = viewModelScope.launch { repository.addCategory(name, type) }
    fun renameCategory(cat: CategoryEntity, newName: String) = viewModelScope.launch { repository.updateCategory(cat, newName) }
    fun reorderCategory(cat: CategoryEntity, up: Boolean) = viewModelScope.launch { repository.reorderCategory(cat, up) }
    fun deleteCategory(id: Long) = viewModelScope.launch { repository.deleteCategory(id) }

    // --- Batches ---
    fun saveBatch(batch: BatchEntity, days: Set<Int>, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveBatchWithSlots(batch, days)
            showLocalizedToast("Batch saved", "ব্যাচ সংরক্ষিত হয়েছে")
            onDone()
        }
    }

    fun deleteBatch(id: Long) = viewModelScope.launch { repository.deleteBatch(id) }

    // --- Students ---
    fun saveStudent(student: StudentEntity, recordInitial: Boolean, onSaved: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repository.saveStudent(student, recordInitial)
            if (student.id == 0L) {
                showLocalizedToast("Student added", "শিক্ষার্থী যুক্ত হয়েছে")
            } else {
                showLocalizedToast("Student updated", "শিক্ষার্থীর তথ্য আপডেট হয়েছে")
            }
            onSaved(id)
        }
    }

    fun setStudentLifecycle(id: Long, status: StudentLifecycleStatus) {
        viewModelScope.launch {
            repository.setStudentLifecycle(id, status)
            val labelBn = when (status) {
                StudentLifecycleStatus.ACTIVE -> "সক্রিয়"
                StudentLifecycleStatus.INACTIVE -> "নিষ্ক্রিয়"
                StudentLifecycleStatus.ARCHIVED -> "সংরক্ষিত"
            }
            showLocalizedToast("Status updated to ${status.key}", "অবস্থা আপডেট হয়েছে: $labelBn")
        }
    }

    // --- Payments ---
    fun recordPayment(
        studentId: Long,
        yearMonthKey: Int,
        amount: Long,
        paymentDateIso: String,
        method: PaymentMethod,
        isAdvance: Boolean,
        note: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val id = repository.recordPayment(studentId, yearMonthKey, amount, paymentDateIso, method, isAdvance, note)
            if (id != null) {
                showLocalizedToast("Payment recorded & receipt generated", "পেমেন্ট সংরক্ষিত ও রসিদ তৈরি হয়েছে")
                onDone()
            } else {
                showLocalizedToast("Enter a valid payment amount", "সঠিক পেমেন্টের পরিমাণ লিখুন")
            }
        }
    }

    fun reversePayment(txId: Long, reason: String) {
        viewModelScope.launch {
            repository.reversePayment(txId, reason)
            showLocalizedToast("Payment reversed with audit note", "অডিট নোটসহ পেমেন্ট বাতিল করা হয়েছে")
        }
    }

    fun waiveMonth(student: StudentEntity, yearMonthKey: Int, reason: String) {
        viewModelScope.launch {
            repository.waiveMonthFee(student, yearMonthKey, reason)
            showLocalizedToast("Fee marked waived for month", "এই মাসের ফি মওকুফ করা হয়েছে")
        }
    }

    // --- Attendance ---
    fun markAttendance(studentId: Long, batchId: Long?, subject: String, dateIso: String, status: AttendanceStatus, note: String = "") {
        viewModelScope.launch {
            repository.markAttendance(studentId, batchId, subject, dateIso, status, note)
        }
    }

    // --- Backup / Restore / CSV ---
    fun exportBackupJson(onReady: (String) -> Unit) {
        viewModelScope.launch { onReady(repository.exportBackupJson()) }
    }

    fun exportStudentsCsv(onReady: (String) -> Unit) {
        viewModelScope.launch { onReady(repository.exportStudentsCsv()) }
    }

    fun restoreBackupJson(json: String) {
        viewModelScope.launch {
            repository.restoreBackupJson(json)
                .onSuccess { count ->
                    showLocalizedToast(
                        "Backup restored ($count students)",
                        "ব্যাকআপ পুনরুদ্ধার হয়েছে ($count জন শিক্ষার্থী)"
                    )
                }
                .onFailure { err ->
                    showLocalizedToast(
                        "Restore failed: ${err.localizedMessage}",
                        "পুনরুদ্ধার ব্যর্থ: ${err.localizedMessage}"
                    )
                }
        }
    }
}

private data class Quint<A, B, C, D, E>(
    val first: A, val second: B, val third: C, val fourth: D, val fifth: E
)
