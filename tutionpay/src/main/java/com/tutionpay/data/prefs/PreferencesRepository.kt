package com.tutionpay.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.tutionpay.domain.AcademyProfile
import com.tutionpay.domain.AppLanguage
import com.tutionpay.domain.AppPreferences
import com.tutionpay.domain.NotificationLanguageMode
import com.tutionpay.domain.NotificationPreferences
import com.tutionpay.domain.PaymentMethod
import com.tutionpay.domain.ReminderFrequency
import com.tutionpay.domain.SummaryCadence
import com.tutionpay.domain.TeacherProfile
import com.tutionpay.domain.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.tutionPayDataStore: DataStore<Preferences> by preferencesDataStore(name = "tution_pay_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
        val ONBOARDING_STEP = intPreferencesKey("onboarding_step")
        val LANGUAGE = stringPreferencesKey("language")
        val LAST_PDF_LANGUAGE = stringPreferencesKey("last_pdf_language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CURRENCY = stringPreferencesKey("currency_symbol")
        val ENABLED_METHODS = stringSetPreferencesKey("enabled_payment_methods")

        // Teacher profile
        val T_NAME = stringPreferencesKey("teacher_name")
        val T_PHOTO = stringPreferencesKey("teacher_photo")
        val T_QUAL = stringPreferencesKey("teacher_qualification")
        val T_SUBJECT = stringPreferencesKey("teacher_primary_subject")
        val T_ADD_SUBJECTS = stringPreferencesKey("teacher_additional_subjects")
        val T_SECTION = stringPreferencesKey("teacher_section")
        val T_PHONE = stringPreferencesKey("teacher_phone")
        val T_BATCH_NAME = stringPreferencesKey("teacher_batch_name")
        val T_BATCH_TIME = stringPreferencesKey("teacher_batch_time")
        val T_BATCH_SCHEDULE = stringPreferencesKey("teacher_batch_schedule")
        val T_EMAIL = stringPreferencesKey("teacher_email")
        val T_ADDRESS = stringPreferencesKey("teacher_address")
        val T_EXPERIENCE = stringPreferencesKey("teacher_experience")
        val T_DESIGNATION = stringPreferencesKey("teacher_designation")
        val T_NOTES = stringPreferencesKey("teacher_notes")

        // Academy profile (optional)
        val A_NAME = stringPreferencesKey("academy_name")
        val A_LOGO = stringPreferencesKey("academy_logo")
        val A_OATH = stringPreferencesKey("academy_oath")
        val A_EST = stringPreferencesKey("academy_established")
        val A_LOC = stringPreferencesKey("academy_location")
        val A_PHONE = stringPreferencesKey("academy_phone")
        val A_MENTOR = stringPreferencesKey("academy_mentor")
        val A_DESC = stringPreferencesKey("academy_description")
        val A_INFO = stringPreferencesKey("academy_additional_info")

        // Notifications — all 9 categories + rich customization
        val N_ENABLED = booleanPreferencesKey("notif_enabled")
        val N_MONTHLY_TUITION = booleanPreferencesKey("notif_monthly_tuition")
        val N_DUE = booleanPreferencesKey("notif_due")
        val N_OVERDUE = booleanPreferencesKey("notif_overdue")
        val N_PARTIAL = booleanPreferencesKey("notif_partial")
        val N_BATCH = booleanPreferencesKey("notif_batch")
        val N_CLASS_SCHEDULE = booleanPreferencesKey("notif_class_schedule")
        val N_ATTENDANCE = booleanPreferencesKey("notif_attendance")
        val N_PAYMENT = booleanPreferencesKey("notif_payment")
        val N_SUMMARY = booleanPreferencesKey("notif_summary")
        val N_IMPORTANT = booleanPreferencesKey("notif_important")
        val N_HOUR = intPreferencesKey("notif_hour")
        val N_MINUTE = intPreferencesKey("notif_minute")
        val N_FREQ = stringPreferencesKey("notif_frequency")
        val N_SUMMARY_CADENCE = stringPreferencesKey("notif_summary_cadence")
        val N_LANG_MODE = stringPreferencesKey("notif_lang_mode")
        val N_SOUND = booleanPreferencesKey("notif_sound")
        val N_VIBRATE = booleanPreferencesKey("notif_vibrate")
        val N_QUIET_ON = booleanPreferencesKey("notif_quiet_enabled")
        val N_QUIET_SH = intPreferencesKey("notif_quiet_start_h")
        val N_QUIET_SM = intPreferencesKey("notif_quiet_start_m")
        val N_QUIET_EH = intPreferencesKey("notif_quiet_end_h")
        val N_QUIET_EM = intPreferencesKey("notif_quiet_end_m")
        val N_SENT_KEYS = stringSetPreferencesKey("notif_sent_dedup_keys")
    }

    val preferencesFlow: Flow<AppPreferences> = context.tutionPayDataStore.data.map { p ->
        AppPreferences(
            onboardingComplete = p[Keys.ONBOARDING_COMPLETE] ?: false,
            onboardingStep = (p[Keys.ONBOARDING_STEP] ?: 0).coerceIn(0, 5),
            language = AppLanguage.fromCode(p[Keys.LANGUAGE] ?: "en"),
            lastPdfLanguage = AppLanguage.fromCode(p[Keys.LAST_PDF_LANGUAGE] ?: (p[Keys.LANGUAGE] ?: "en")),
            themeMode = ThemeMode.fromKey(p[Keys.THEME_MODE] ?: "system"),
            currencySymbol = p[Keys.CURRENCY]?.takeIf { it.isNotBlank() } ?: "৳",
            enabledPaymentMethods = p[Keys.ENABLED_METHODS]?.takeIf { it.isNotEmpty() }
                ?: PaymentMethod.entries.map { it.key }.toSet(),
            teacherProfile = TeacherProfile(
                fullName = p[Keys.T_NAME].orEmpty(),
                photoPath = p[Keys.T_PHOTO].orEmpty(),
                qualification = p[Keys.T_QUAL].orEmpty(),
                primarySubject = p[Keys.T_SUBJECT].orEmpty(),
                additionalSubjects = p[Keys.T_ADD_SUBJECTS].orEmpty(),
                teachingSection = p[Keys.T_SECTION].orEmpty(),
                phone = p[Keys.T_PHONE].orEmpty(),
                batchName = p[Keys.T_BATCH_NAME].orEmpty(),
                batchTime = p[Keys.T_BATCH_TIME].orEmpty(),
                batchSchedule = p[Keys.T_BATCH_SCHEDULE].orEmpty(),
                email = p[Keys.T_EMAIL].orEmpty(),
                address = p[Keys.T_ADDRESS].orEmpty(),
                experience = p[Keys.T_EXPERIENCE].orEmpty(),
                designation = p[Keys.T_DESIGNATION].orEmpty(),
                notes = p[Keys.T_NOTES].orEmpty()
            ),
            academyProfile = AcademyProfile(
                academyName = p[Keys.A_NAME].orEmpty(),
                logoPath = p[Keys.A_LOGO].orEmpty(),
                oathOrMotto = p[Keys.A_OATH].orEmpty(),
                establishedSince = p[Keys.A_EST].orEmpty(),
                location = p[Keys.A_LOC].orEmpty(),
                phone = p[Keys.A_PHONE].orEmpty(),
                mentorName = p[Keys.A_MENTOR].orEmpty(),
                description = p[Keys.A_DESC].orEmpty(),
                additionalInfo = p[Keys.A_INFO].orEmpty()
            ),
            notifications = NotificationPreferences(
                enabled = p[Keys.N_ENABLED] ?: true,
                monthlyTuitionReminders = p[Keys.N_MONTHLY_TUITION] ?: true,
                dueReminders = p[Keys.N_DUE] ?: true,
                overdueAlerts = p[Keys.N_OVERDUE] ?: true,
                partialPaymentAlerts = p[Keys.N_PARTIAL] ?: true,
                upcomingBatchAlerts = p[Keys.N_BATCH] ?: true,
                classScheduleAlerts = p[Keys.N_CLASS_SCHEDULE] ?: true,
                attendanceAlerts = p[Keys.N_ATTENDANCE] ?: true,
                paymentReceivedAlerts = p[Keys.N_PAYMENT] ?: true,
                monthlySummaryAlerts = p[Keys.N_SUMMARY] ?: true,
                importantAppAlerts = p[Keys.N_IMPORTANT] ?: true,
                reminderHour = (p[Keys.N_HOUR] ?: 9).coerceIn(0, 23),
                reminderMinute = (p[Keys.N_MINUTE] ?: 0).coerceIn(0, 59),
                frequency = ReminderFrequency.fromKey(p[Keys.N_FREQ] ?: "daily"),
                summaryCadence = SummaryCadence.fromKey(p[Keys.N_SUMMARY_CADENCE] ?: "monthly"),
                languageMode = NotificationLanguageMode.fromKey(p[Keys.N_LANG_MODE] ?: "follow_app"),
                soundEnabled = p[Keys.N_SOUND] ?: true,
                vibrationEnabled = p[Keys.N_VIBRATE] ?: true,
                quietHoursEnabled = p[Keys.N_QUIET_ON] ?: true,
                quietStartHour = (p[Keys.N_QUIET_SH] ?: 22).coerceIn(0, 23),
                quietStartMinute = (p[Keys.N_QUIET_SM] ?: 0).coerceIn(0, 59),
                quietEndHour = (p[Keys.N_QUIET_EH] ?: 7).coerceIn(0, 23),
                quietEndMinute = (p[Keys.N_QUIET_EM] ?: 0).coerceIn(0, 59)
            )
        )
    }

    suspend fun saveTeacherProfile(profile: TeacherProfile, completeOnboarding: Boolean = true) {
        context.tutionPayDataStore.edit { p ->
            if (completeOnboarding) {
                p[Keys.ONBOARDING_COMPLETE] = true
                p[Keys.ONBOARDING_STEP] = 0
            }
            p[Keys.T_NAME] = profile.fullName.trim()
            p[Keys.T_PHOTO] = profile.photoPath
            p[Keys.T_QUAL] = profile.qualification.trim()
            p[Keys.T_SUBJECT] = profile.primarySubject.trim()
            p[Keys.T_ADD_SUBJECTS] = profile.additionalSubjects.trim()
            p[Keys.T_SECTION] = profile.teachingSection.trim()
            p[Keys.T_PHONE] = profile.phone.trim()
            p[Keys.T_BATCH_NAME] = profile.batchName.trim()
            p[Keys.T_BATCH_TIME] = profile.batchTime.trim()
            p[Keys.T_BATCH_SCHEDULE] = profile.batchSchedule.trim()
            p[Keys.T_EMAIL] = profile.email.trim()
            p[Keys.T_ADDRESS] = profile.address.trim()
            p[Keys.T_EXPERIENCE] = profile.experience.trim()
            p[Keys.T_DESIGNATION] = profile.designation.trim()
            p[Keys.T_NOTES] = profile.notes.trim()
        }
    }

    suspend fun saveAcademyProfile(academy: AcademyProfile) {
        context.tutionPayDataStore.edit { p ->
            p[Keys.A_NAME] = academy.academyName.trim()
            p[Keys.A_LOGO] = academy.logoPath
            p[Keys.A_OATH] = academy.oathOrMotto.trim()
            p[Keys.A_EST] = academy.establishedSince.trim()
            p[Keys.A_LOC] = academy.location.trim()
            p[Keys.A_PHONE] = academy.phone.trim()
            p[Keys.A_MENTOR] = academy.mentorName.trim()
            p[Keys.A_DESC] = academy.description.trim()
            p[Keys.A_INFO] = academy.additionalInfo.trim()
        }
    }

    suspend fun saveOnboardingDraft(step: Int, teacher: TeacherProfile, academy: AcademyProfile?) {
        saveTeacherProfile(teacher, completeOnboarding = false)
        if (academy != null) saveAcademyProfile(academy)
        context.tutionPayDataStore.edit { p ->
            p[Keys.ONBOARDING_STEP] = step.coerceIn(0, 4)
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.tutionPayDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setLastPdfLanguage(language: AppLanguage) {
        context.tutionPayDataStore.edit { it[Keys.LAST_PDF_LANGUAGE] = language.code }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.tutionPayDataStore.edit { it[Keys.THEME_MODE] = mode.key }
    }

    suspend fun setCurrencySymbol(symbol: String) {
        val clean = symbol.trim().ifBlank { "৳" }.take(3)
        context.tutionPayDataStore.edit { it[Keys.CURRENCY] = clean }
    }

    suspend fun setEnabledPaymentMethods(methods: Set<String>) {
        if (methods.isEmpty()) return
        context.tutionPayDataStore.edit { it[Keys.ENABLED_METHODS] = methods }
    }

    suspend fun saveNotificationPreferences(prefs: NotificationPreferences) {
        context.tutionPayDataStore.edit { p ->
            p[Keys.N_ENABLED] = prefs.enabled
            p[Keys.N_MONTHLY_TUITION] = prefs.monthlyTuitionReminders
            p[Keys.N_DUE] = prefs.dueReminders
            p[Keys.N_OVERDUE] = prefs.overdueAlerts
            p[Keys.N_PARTIAL] = prefs.partialPaymentAlerts
            p[Keys.N_BATCH] = prefs.upcomingBatchAlerts
            p[Keys.N_CLASS_SCHEDULE] = prefs.classScheduleAlerts
            p[Keys.N_ATTENDANCE] = prefs.attendanceAlerts
            p[Keys.N_PAYMENT] = prefs.paymentReceivedAlerts
            p[Keys.N_SUMMARY] = prefs.monthlySummaryAlerts
            p[Keys.N_IMPORTANT] = prefs.importantAppAlerts
            p[Keys.N_HOUR] = prefs.reminderHour.coerceIn(0, 23)
            p[Keys.N_MINUTE] = prefs.reminderMinute.coerceIn(0, 59)
            p[Keys.N_FREQ] = prefs.frequency.key
            p[Keys.N_SUMMARY_CADENCE] = prefs.summaryCadence.key
            p[Keys.N_LANG_MODE] = prefs.languageMode.key
            p[Keys.N_SOUND] = prefs.soundEnabled
            p[Keys.N_VIBRATE] = prefs.vibrationEnabled
            p[Keys.N_QUIET_ON] = prefs.quietHoursEnabled
            p[Keys.N_QUIET_SH] = prefs.quietStartHour.coerceIn(0, 23)
            p[Keys.N_QUIET_SM] = prefs.quietStartMinute.coerceIn(0, 59)
            p[Keys.N_QUIET_EH] = prefs.quietEndHour.coerceIn(0, 23)
            p[Keys.N_QUIET_EM] = prefs.quietEndMinute.coerceIn(0, 59)
        }
    }

    suspend fun getSentNotificationKeys(): Set<String> =
        context.tutionPayDataStore.data.first()[Keys.N_SENT_KEYS] ?: emptySet()

    suspend fun recordSentNotificationKey(key: String) {
        context.tutionPayDataStore.edit { p ->
            val current = p[Keys.N_SENT_KEYS].orEmpty().toMutableSet()
            current.add(key)
            // Keep bounded to the latest 120 keys so DataStore never grows unbounded
            p[Keys.N_SENT_KEYS] = if (current.size > 120) current.toList().takeLast(120).toSet() else current
        }
    }
}
