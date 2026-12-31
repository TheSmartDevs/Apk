package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.export.BackupManager
import com.example.data.export.PdfReportGenerator
import com.example.data.export.ReportRequest
import com.example.data.local.AppDatabase
import com.example.data.preferences.NotificationSettingsRepository
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.TutorRepository
import com.example.domain.AppLanguage
import com.example.domain.AppPreferences
import com.example.domain.AttendanceRecord
import com.example.domain.AttendanceStatus
import com.example.domain.CalculationSnapshot
import com.example.domain.CompletionStatus
import com.example.domain.DashboardOverview
import com.example.domain.LedgerDate
import com.example.domain.PaymentTransaction
import com.example.domain.SalaryCalculator
import com.example.domain.Teacher
import com.example.domain.TeacherFinancialSummary
import com.example.domain.ThemeMode
import com.example.domain.UserProfile
import com.example.domain.notifications.GlobalNotificationSettings
import com.example.domain.notifications.MissingEntryItem
import com.example.domain.notifications.NotificationCategory
import com.example.domain.notifications.NotificationHistoryEntry
import com.example.domain.notifications.SmartReminderEvaluator
import com.example.domain.notifications.TutorNotificationOverride
import com.example.notifications.PaymentReminderManager
import com.example.notifications.SmartNotificationEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class TutorLedgerUiState(
    val isLoading: Boolean = true,
    val teachers: List<Teacher> = emptyList(),
    val attendanceRecords: List<AttendanceRecord> = emptyList(),
    val payments: List<PaymentTransaction> = emptyList(),
    val snapshots: List<CalculationSnapshot> = emptyList(),
    val summariesByTeacherId: Map<Long, TeacherFinancialSummary> = emptyMap(),
    val dashboard: DashboardOverview = SalaryCalculator.calculateDashboard(emptyList(), emptyList(), emptyList()),
    val preferences: AppPreferences = AppPreferences(),
    val isGeneratingPdf: Boolean = false
)

sealed interface UiEvent {
    data class ShowMessage(val message: String, val isError: Boolean = false) : UiEvent
    data class PdfReadyToShare(val file: File) : UiEvent
    data class PdfReadyToSave(val file: File) : UiEvent
    data class PdfReadyToPrint(val file: File, val pageCount: Int, val jobName: String) : UiEvent
}

class TutorLedgerViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val preferencesRepo = UserPreferencesRepository(application)
    private val repository = TutorRepository(database, preferencesRepo)
    private val notificationRepo = NotificationSettingsRepository(application, database)

    val notificationSettings: StateFlow<GlobalNotificationSettings> = notificationRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GlobalNotificationSettings())

    val tutorNotificationOverrides: StateFlow<Map<Long, TutorNotificationOverride>> = notificationRepo.overridesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val notificationHistory: StateFlow<List<NotificationHistoryEntry>> = notificationRepo.historyFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val unreadNotificationCount: StateFlow<Int> = notificationRepo.unreadCountFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _isGeneratingPdf = MutableStateFlow(false)
    private val _hasShownSplash = MutableStateFlow(false)
    val hasShownSplash: StateFlow<Boolean> = _hasShownSplash
    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    fun markSplashFinished() {
        _hasShownSplash.value = true
    }

    init {
        viewModelScope.launch {
            repository.ensureStarterDataIfFirstLaunch()
        }
    }

    val uiState: StateFlow<TutorLedgerUiState> = combine(
        repository.teachersFlow,
        repository.attendanceFlow,
        repository.paymentsFlow,
        repository.snapshotsFlow,
        repository.preferencesFlow,
        _isGeneratingPdf
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val teachers = values[0] as List<Teacher>
        @Suppress("UNCHECKED_CAST")
        val attendance = values[1] as List<AttendanceRecord>
        @Suppress("UNCHECKED_CAST")
        val payments = values[2] as List<PaymentTransaction>
        @Suppress("UNCHECKED_CAST")
        val snapshots = values[3] as List<CalculationSnapshot>
        val prefs = values[4] as AppPreferences
        val generatingPdf = values[5] as Boolean

        val summaries = teachers.associate { teacher ->
            teacher.id to SalaryCalculator.calculateTeacherSummary(teacher, attendance, payments)
        }
        val dashboard = SalaryCalculator.calculateDashboard(teachers, attendance, payments)

        TutorLedgerUiState(
            isLoading = false,
            teachers = teachers,
            attendanceRecords = attendance,
            payments = payments,
            snapshots = snapshots,
            summariesByTeacherId = summaries,
            dashboard = dashboard,
            preferences = prefs,
            isGeneratingPdf = generatingPdf
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TutorLedgerUiState(isLoading = true)
    )

    // --- Teachers ---
    fun saveTeacher(teacher: Teacher, onSaved: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repository.saveTeacher(teacher)
            emitMessage(if (teacher.id == 0L) "Added ${teacher.displayTitle}" else "Updated ${teacher.displayTitle}")
            onSaved(id)
        }
    }

    fun toggleTeacherArchived(teacher: Teacher) {
        viewModelScope.launch {
            val nextActive = !teacher.isActive
            repository.setTeacherActive(teacher, nextActive)
            emitMessage(if (nextActive) "${teacher.displayTitle} restored" else "${teacher.displayTitle} archived")
        }
    }

    fun deleteTeacher(teacher: Teacher, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteTeacher(teacher.id)
            emitMessage("Removed ${teacher.displayTitle}")
            onDeleted()
        }
    }

    fun copyAvatarImageFromUri(uri: Uri, onCopied: (String?) -> Unit) {
        viewModelScope.launch {
            val path = withContext(Dispatchers.IO) {
                runCatching {
                    val context = getApplication<Application>()
                    val dir = File(context.filesDir, "avatars").apply { mkdirs() }
                    val file = File(dir, "avatar_${System.currentTimeMillis()}.jpg")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(file).use { output -> input.copyTo(output) }
                    }
                    file.absolutePath
                }.getOrNull()
            }
            onCopied(path)
        }
    }

    // --- Attendance ---
    fun saveAttendance(record: AttendanceRecord) {
        viewModelScope.launch {
            repository.upsertAttendance(record)
            SmartNotificationEngine.reconcileAfterDataChange(getApplication(), record.teacherId, record.dateEpochDay)
            emitMessage("Attendance saved for ${record.date.shortLabel()}")
        }
    }

    fun quickToggleTodayAttendance(teacher: Teacher, date: LedgerDate = LedgerDate.today()) {
        viewModelScope.launch {
            val existing = uiState.value.attendanceRecords.firstOrNull {
                it.teacherId == teacher.id && it.dateEpochDay == date.epochDay
            }
            if (existing != null) {
                repository.deleteAttendance(existing.id)
                SmartNotificationEngine.reconcileAfterDataChange(getApplication(), teacher.id, date.epochDay)
                emitMessage("Unmarked ${teacher.displayTitle} for ${date.shortLabel()}")
            } else {
                val record = AttendanceRecord(
                    teacherId = teacher.id,
                    dateEpochDay = date.epochDay,
                    subject = teacher.subjects.firstOrNull() ?: "General",
                    attendanceStatus = AttendanceStatus.PRESENT,
                    completionStatus = CompletionStatus.COMPLETED,
                    countsTowardCycle = true,
                    dayWeight = 1.0,
                    notes = ""
                )
                repository.upsertAttendance(record)
                SmartNotificationEngine.reconcileAfterDataChange(getApplication(), teacher.id, date.epochDay)
                emitMessage("Marked ${teacher.displayTitle} present (+1 day)")
            }
        }
    }

    fun bulkSaveAttendance(
        teacher: Teacher,
        dates: List<LedgerDate>,
        subject: String,
        attendanceStatus: AttendanceStatus,
        completionStatus: CompletionStatus,
        countsTowardCycle: Boolean,
        dayWeight: Double,
        notes: String
    ) {
        if (dates.isEmpty()) return
        viewModelScope.launch {
            val records = dates.distinctBy { it.epochDay }.map { d ->
                AttendanceRecord(
                    teacherId = teacher.id,
                    dateEpochDay = d.epochDay,
                    subject = subject,
                    attendanceStatus = attendanceStatus,
                    completionStatus = completionStatus,
                    countsTowardCycle = countsTowardCycle,
                    dayWeight = dayWeight,
                    notes = notes
                )
            }
            repository.bulkUpsertAttendance(records)
            val todayEpoch = LedgerDate.today().epochDay
            if (records.any { it.dateEpochDay == todayEpoch }) {
                SmartNotificationEngine.reconcileAfterDataChange(getApplication(), teacher.id, todayEpoch)
            }
            emitMessage("Updated ${records.size} teaching day(s) for ${teacher.displayTitle}")
        }
    }

    fun deleteAttendance(record: AttendanceRecord) {
        viewModelScope.launch {
            repository.deleteAttendance(record.id)
            SmartNotificationEngine.reconcileAfterDataChange(getApplication(), record.teacherId, record.dateEpochDay)
            emitMessage("Removed record for ${record.date.shortLabel()}")
        }
    }

    // --- Payments ---
    fun savePayment(transaction: PaymentTransaction) {
        viewModelScope.launch {
            repository.savePayment(transaction)
            val teacher = uiState.value.teachers.firstOrNull { it.id == transaction.teacherId }
            if (teacher != null) {
                val prefs = uiState.value.preferences
                val amtStr = SalaryCalculator.formatMoney(transaction.amount, prefs.currencySymbol)
                repository.saveCalculationSnapshot(
                    teacher = teacher,
                    note = "After ${transaction.paymentType.label}: $amtStr"
                )
                SmartNotificationEngine.sendPaymentRecordedAlert(
                    context = getApplication(),
                    teacherId = teacher.id,
                    teacherTitle = teacher.displayTitle,
                    amountFormatted = amtStr,
                    appLanguage = prefs.appLanguage
                )
            }
            emitMessage("Recorded ${transaction.paymentType.label}")
        }
    }

    fun deletePayment(transaction: PaymentTransaction) {
        viewModelScope.launch {
            repository.deletePayment(transaction.id)
            emitMessage("Payment deleted — balance recalculated")
        }
    }

    fun saveSnapshotForTeacher(teacher: Teacher, note: String = "Manual calculation snapshot") {
        viewModelScope.launch {
            repository.saveCalculationSnapshot(teacher, note)
            emitMessage("Calculation snapshot saved")
        }
    }

    fun deleteSnapshot(snapshotId: Long) {
        viewModelScope.launch {
            repository.deleteSnapshot(snapshotId)
        }
    }

    // --- PDF Export ---
    fun generatePdf(
        request: ReportRequest,
        language: AppLanguage = uiState.value.preferences.lastPdfLanguage,
        shareImmediately: Boolean = false,
        openPrintPreview: Boolean = true
    ) {
        if (_isGeneratingPdf.value) return
        viewModelScope.launch {
            _isGeneratingPdf.value = true
            repository.setLastPdfLanguage(language)
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val state = uiState.value
                    PdfReportGenerator.generateReportPdf(
                        context = getApplication(),
                        request = request.copy(
                            currencySymbol = state.preferences.currencySymbol,
                            language = language,
                            studentProfile = state.preferences.userProfile
                        ),
                        teachers = state.teachers,
                        allAttendance = state.attendanceRecords,
                        allPayments = state.payments
                    )
                }
            }
            _isGeneratingPdf.value = false
            result.onSuccess { generated ->
                when {
                    openPrintPreview -> _events.tryEmit(
                        UiEvent.PdfReadyToPrint(generated.file, generated.pageCount, generated.jobName)
                    )
                    shareImmediately -> _events.tryEmit(UiEvent.PdfReadyToShare(generated.file))
                    else -> _events.tryEmit(UiEvent.PdfReadyToSave(generated.file))
                }
            }.onFailure { err ->
                emitMessage("PDF generation failed: ${err.message}", isError = true)
            }
        }
    }

    fun writeFileToUri(source: File, targetUri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openOutputStream(targetUri)?.use { out ->
                        source.inputStream().use { input -> input.copyTo(out) }
                    } ?: error("Cannot open output destination")
                }
            }
            result.onSuccess {
                emitMessage("Saved PDF to device")
            }.onFailure {
                emitMessage("Failed to save file: ${it.message}", isError = true)
            }
        }
    }

    // --- Backup / Restore / CSV ---
    fun exportJsonBackupToUri(targetUri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val payload = repository.createBackupPayload()
                    val json = BackupManager.serializeToJson(payload)
                    getApplication<Application>().contentResolver.openOutputStream(targetUri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Cannot open backup destination")
                }
            }
            result.onSuccess {
                emitMessage("Backup exported successfully")
            }.onFailure {
                emitMessage("Backup failed: ${it.message}", isError = true)
            }
        }
    }

    fun exportCsvToUri(targetUri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val state = uiState.value
                    val csv = BackupManager.exportAttendanceCsv(state.teachers, state.attendanceRecords)
                    getApplication<Application>().contentResolver.openOutputStream(targetUri)?.use { out ->
                        out.write(csv.toByteArray(Charsets.UTF_8))
                    } ?: error("Cannot open CSV destination")
                }
            }
            result.onSuccess {
                emitMessage("Attendance CSV exported")
            }.onFailure {
                emitMessage("CSV export failed: ${it.message}", isError = true)
            }
        }
    }

    fun parseBackupFromUri(sourceUri: Uri, onParsed: (com.example.data.repository.FullBackupPayload) -> Unit) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val json = getApplication<Application>().contentResolver.openInputStream(sourceUri)
                        ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                        ?: error("Cannot read selected file")
                    BackupManager.parseFromJson(json).getOrThrow()
                }
            }
            result.onSuccess { payload ->
                onParsed(payload)
            }.onFailure {
                emitMessage("Invalid backup file: ${it.message}", isError = true)
            }
        }
    }

    fun restoreBackup(payload: com.example.data.repository.FullBackupPayload, replaceExisting: Boolean) {
        viewModelScope.launch {
            runCatching {
                repository.restoreBackupPayload(payload, replaceExisting)
            }.onSuccess {
                emitMessage("Restored ${payload.teachers.size} tutors & ${payload.attendanceRecords.size} records")
            }.onFailure {
                emitMessage("Restore failed: ${it.message}", isError = true)
            }
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllData()
            emitMessage("All data cleared")
        }
    }

    fun reloadStarterDemoData() {
        viewModelScope.launch {
            repository.loadDemoDataAgain()
            emitMessage("Sample 4 tutors loaded")
        }
    }

    // --- Preferences ---
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setAppLanguage(language: AppLanguage) {
        viewModelScope.launch {
            repository.setAppLanguage(language)
            PaymentReminderManager.ensureChannels(getApplication(), language)
        }
    }

    fun setCurrencySymbol(symbol: String) {
        viewModelScope.launch { repository.setCurrencySymbol(symbol) }
    }

    fun setDefaultRequiredDays(days: Int) {
        viewModelScope.launch { repository.setDefaultRequiredDays(days) }
    }

    fun setRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setRemindersEnabled(enabled)
            notificationRepo.updateSettings { it.copy(masterEnabled = enabled) }
            val app = getApplication<Application>()
            if (enabled) {
                SmartNotificationEngine.scheduleBackgroundChecks(app, 5L)
                PaymentReminderManager.cancelDailyReminderCheck(app)
            } else {
                SmartNotificationEngine.cancelBackgroundChecks(app)
                PaymentReminderManager.cancelDailyReminderCheck(app)
            }
        }
    }

    fun setUpcomingRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setUpcomingRemindersEnabled(enabled)
            notificationRepo.updateSettings { cur ->
                val cat = cur.categoryConfig(NotificationCategory.SALARY_CYCLE).copy(enabled = enabled)
                cur.copy(categories = cur.categories + (NotificationCategory.SALARY_CYCLE to cat))
            }
        }
    }

    fun setOverdueRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setOverdueRemindersEnabled(enabled)
            notificationRepo.updateSettings { cur ->
                val cat = cur.categoryConfig(NotificationCategory.PAYMENT).copy(enabled = enabled)
                cur.copy(categories = cur.categories + (NotificationCategory.PAYMENT to cat))
            }
        }
    }

    fun updateNotificationSettings(transform: (GlobalNotificationSettings) -> GlobalNotificationSettings) {
        viewModelScope.launch {
            val updated = notificationRepo.updateSettings(transform)
            repository.setRemindersEnabled(updated.masterEnabled)
            val app = getApplication<Application>()
            if (updated.masterEnabled) {
                SmartNotificationEngine.scheduleBackgroundChecks(app, 5L)
            } else {
                SmartNotificationEngine.cancelBackgroundChecks(app)
            }
        }
    }

    fun saveTutorNotificationOverride(override: TutorNotificationOverride) {
        viewModelScope.launch {
            notificationRepo.saveTutorOverride(override)
            SmartNotificationEngine.scheduleNextTargetedCheck(getApplication(), 5L)
            emitMessage("Tutor reminder preferences saved")
        }
    }

    fun resetTutorNotificationOverride(teacherId: Long) {
        viewModelScope.launch {
            notificationRepo.resetTutorOverride(teacherId)
            SmartNotificationEngine.scheduleNextTargetedCheck(getApplication(), 5L)
            emitMessage("Restored global defaults for tutor")
        }
    }

    fun resetNotificationSchedulesOnly() {
        viewModelScope.launch {
            notificationRepo.resetSchedulesOnly()
            SmartNotificationEngine.scheduleNextTargetedCheck(getApplication(), 5L)
            emitMessage("Reminder schedules reset to defaults")
        }
    }

    fun resetNotificationMessagesOnly() {
        viewModelScope.launch {
            notificationRepo.resetMessagesOnly()
            emitMessage("Notification messages reset to defaults")
        }
    }

    fun resetAllNotificationSettings() {
        viewModelScope.launch {
            notificationRepo.resetAllNotificationSettings()
            SmartNotificationEngine.scheduleBackgroundChecks(getApplication(), 15L)
            emitMessage("All notification settings reset (tutor data untouched)")
        }
    }

    fun markNotificationHistoryRead(id: Long) {
        viewModelScope.launch { notificationRepo.markHistoryRead(id) }
    }

    fun toggleNotificationHistoryRead(id: Long, currentlyRead: Boolean) {
        viewModelScope.launch { notificationRepo.setHistoryRead(id, !currentlyRead) }
    }

    fun markAllNotificationHistoryRead() {
        viewModelScope.launch {
            notificationRepo.markAllHistoryRead()
            emitMessage("All notifications marked read")
        }
    }

    fun deleteNotificationHistoryItem(id: Long) {
        viewModelScope.launch { notificationRepo.deleteHistoryItem(id) }
    }

    fun clearNotificationHistory() {
        viewModelScope.launch {
            notificationRepo.clearHistory()
            emitMessage("Notification history cleared")
        }
    }

    fun computeMissingEntriesToday(): List<MissingEntryItem> {
        val state = uiState.value
        return SmartReminderEvaluator.detectMissingEntries(
            teachers = state.teachers,
            attendanceRecords = state.attendanceRecords,
            today = LedgerDate.today(),
            settings = notificationSettings.value,
            overridesByTeacherId = tutorNotificationOverrides.value,
            dispatchStates = emptyList()
        )
    }

    fun markNotificationPromptShown() {
        viewModelScope.launch { repository.markNotificationPromptShown() }
    }

    fun triggerImmediateReminderCheck() {
        viewModelScope.launch(Dispatchers.IO) {
            SmartNotificationEngine.runEvaluationAndPost(getApplication())
        }
    }

    fun sendTestReminder(): Boolean {
        val state = uiState.value
        val settings = notificationSettings.value
        return SmartNotificationEngine.sendTestNotification(
            context = getApplication(),
            title = if (state.preferences.appLanguage == AppLanguage.BANGLA) "টিউটর পে স্মার্ট রিমাইন্ডার সক্রিয়" else "Tutor Pay Smart Reminders Active",
            body = if (state.preferences.appLanguage == AppLanguage.BANGLA) {
                "বাদ পড়া ক্লাস, বেতন চক্র এবং বকেয়া পেমেন্টের সময় আপনার কাস্টম নিয়মে জানানো হবে।"
            } else {
                "Your custom schedule, templates, quiet hours, and grouping rules are ready."
            },
            category = NotificationCategory.MISSING_ENTRY,
            settings = settings,
            appLanguage = state.preferences.appLanguage
        )
    }

    fun sendLivePreviewTestNotification(
        title: String,
        body: String,
        category: NotificationCategory
    ): Boolean {
        return SmartNotificationEngine.sendTestNotification(
            context = getApplication(),
            title = title,
            body = body,
            category = category,
            settings = notificationSettings.value,
            appLanguage = uiState.value.preferences.appLanguage
        )
    }

    fun completeOnboarding(profile: UserProfile, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveUserProfile(profile, markOnboardingComplete = true)
            emitMessage("Welcome, ${profile.firstName}!")
            onDone()
        }
    }

    fun updateUserProfile(profile: UserProfile, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveUserProfile(profile, markOnboardingComplete = true)
            emitMessage("Profile updated")
            onDone()
        }
    }

    private fun emitMessage(message: String, isError: Boolean = false) {
        _events.tryEmit(UiEvent.ShowMessage(message, isError))
    }
}
