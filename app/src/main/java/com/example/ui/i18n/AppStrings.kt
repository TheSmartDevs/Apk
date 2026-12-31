package com.example.ui.i18n

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.example.domain.AppLanguage
import com.example.domain.AttendanceStatus
import com.example.domain.CompletionStatus
import com.example.domain.CycleStatus
import com.example.domain.LedgerDate
import com.example.domain.PaymentMethod
import com.example.domain.PaymentType
import com.example.domain.SalaryCalculator
import com.example.domain.SalaryMethod
import com.example.domain.ScheduleType
import com.example.domain.TeacherFilterOption
import com.example.domain.ThemeMode
import com.example.ui.theme.NotoSansBengaliFontFamily

@Immutable
data class AppStrings(
    val language: AppLanguage,
    // Brand & Navigation
    val appTagline: String,
    val navHome: String,
    val navTutors: String,
    val navCalendar: String,
    val navAnalytics: String,
    val navSettings: String,
    // Dashboard
    val heyPrefix: String,
    val welcomeFallback: String,
    val readyToday: String,
    val totalPaid: String,
    val goalSuffix: String,
    val activeTutors: String,
    val teachingDays: String,
    val cyclesDone: String,
    val dueShort: String,
    val unlocked: String,
    val allTime: String,
    val addTutor: String,
    val monthlyProgress: String,
    val remainingPrefix: String,
    val bannerStartTitle: String,
    val bannerStartSub: String,
    val bannerDueTitleSuffix: String,
    val bannerDueSub: String,
    val bannerTrackTitle: String,
    val bannerTrackSub: String,
    val bannerKeepGoingTitle: String,
    val bannerKeepGoingSub: String,
    val emptyTutorsTitle: String,
    val emptyTutorsSub: String,
    val addFirstTutor: String,
    val activeRoster: String,
    val seeAll: String,
    val upcomingClasses: String,
    val upcomingClassesSub: String,
    val paymentDue: String,
    val paymentDueSub: String,
    val payNow: String,
    val duePrefix: String,
    val payableDue: String,
    val ofCycleSuffix: String,
    val daysLabel: String,
    val cyclesLabel: String,
    val paidLabel: String,
    val today: String,
    val tomorrow: String,
    val teachingActivity: String,
    val last6Months: String,
    val earnedVsPaid: String,
    val completedVsAccruing: String,
    // Tutors Screen
    val tutorsTitle: String,
    val searchTutorsHint: String,
    val noMatchingTutors: String,
    val noMatchingTutorsSub: String,
    // Calendar / Attendance
    val calendarTitle: String,
    val calendarSubtitle: String,
    val markAttendance: String,
    val quickMarkPresent: String,
    val bulkUpdate: String,
    // Analytics / Reports
    val analyticsTitle: String,
    val analyticsSubtitle: String,
    val generatePdf: String,
    val sharePdf: String,
    val savePdf: String,
    val savedSnapshots: String,
    // Settings
    val settingsTitle: String,
    val personalProfile: String,
    val editProfile: String,
    val appearance: String,
    val languageSection: String,
    val chooseLanguage: String,
    val currencySymbol: String,
    val defaultCycleDays: String,
    val notificationsTitle: String,
    val enableReminders: String,
    val upcomingReminders: String,
    val upcomingRemindersSub: String,
    val overdueReminders: String,
    val overdueRemindersSub: String,
    val testReminder: String,
    val dataBackup: String,
    val exportJson: String,
    val importJson: String,
    val exportCsv: String,
    val clearAllData: String,
    val loadSampleData: String,
    val aboutDeveloper: String,
    // Onboarding & Profile (5-step flow + Phone + Custom DOB Calendar)
    val onboardingHeading: String,
    val onboardingSub: String,
    val stepWelcomeTitle: String,
    val stepWelcomeSub: String,
    val stepPersonalTitle: String,
    val stepPersonalSub: String,
    val stepAcademicTitle: String,
    val stepAcademicSub: String,
    val stepDobTitle: String,
    val stepDobSub: String,
    val stepReviewTitle: String,
    val stepReviewSub: String,
    val fullNameLabel: String,
    val fullNameHint: String,
    val fullNameError: String,
    val phoneLabel: String,
    val phoneHint: String,
    val phoneError: String,
    val phoneHelper: String,
    val notProvided: String,
    val classLabel: String,
    val classHint: String,
    val classError: String,
    val dobLabel: String,
    val dobHint: String,
    val dobError: String,
    val yourBirthday: String,
    val changeDate: String,
    val confirmAndContinue: String,
    val selectYear: String,
    val uploadPhoto: String,
    val changePhoto: String,
    val removePhoto: String,
    val photoOptional: String,
    val skipForNow: String,
    val getStarted: String,
    val continueBtn: String,
    val createMyProfile: String,
    val allSetPrefix: String,
    val allSetSub: String,
    val saveProfile: String,
    val editProfileTitle: String,
    val privateOnDeviceNote: String,
    // PDF Language Picker & Print
    val exportPdf: String,
    val choosePdfLanguage: String,
    val choosePdfLanguageSub: String,
    val pdfEnglishSub: String,
    val pdfBanglaSub: String,
    val generatingPdfTitle: String,
    val generatingPdfSub: String,
    val pdfPrintError: String,
    val pdfShareError: String,
    // Notifications Dialog
    val notifDialogTitle: String,
    val notifDialogBody: String,
    val enableNotifications: String,
    val maybeLater: String,
    val notifPermissionDenied: String,
    val notifEnabledMsg: String,
    val notifTestSent: String,
    // Common Buttons & Dialogs
    val cancel: String,
    val save: String,
    val delete: String,
    val confirm: String,
    val edit: String,
    val close: String,
    val back: String,
    val restoreBackupTitle: String,
    val replaceAll: String,
    val merge: String,
    val clearDataTitle: String,
    val clearDataBody: String,
    val recordPayment: String,
    val logClass: String,
    // Units
    val moShort: String
)

val EnglishStrings = AppStrings(
    language = AppLanguage.ENGLISH,
    appTagline = "Learn • Teach • Pay",
    navHome = "Home",
    navTutors = "Tutors",
    navCalendar = "Calendar",
    navAnalytics = "Analytics",
    navSettings = "Settings",
    heyPrefix = "Hey,",
    welcomeFallback = "Welcome!",
    readyToday = "Ready to make today productive?",
    totalPaid = "Total Paid",
    goalSuffix = "goal",
    activeTutors = "Active Tutors",
    teachingDays = "Teaching Days",
    cyclesDone = "Cycles Done",
    dueShort = "due",
    unlocked = "Unlocked",
    allTime = "All time",
    addTutor = "Add Tutor",
    monthlyProgress = "Monthly Progress",
    remainingPrefix = "Remaining:",
    bannerStartTitle = "Start your journey!",
    bannerStartSub = "Add your first tutor to begin tracking.",
    bannerDueTitleSuffix = "payment(s) due",
    bannerDueSub = "Review completed salary cycles ready to pay.",
    bannerTrackTitle = "You're on track!",
    bannerTrackSub = "Great progress toward your monthly goal.",
    bannerKeepGoingTitle = "Keep going strong!",
    bannerKeepGoingSub = "Log teaching days to keep cycles accurate.",
    emptyTutorsTitle = "No Tutors Added Yet",
    emptyTutorsSub = "All balances start cleanly at 0. Add your first tutor to track classes, cross-month cycles, and payments.",
    addFirstTutor = "Add First Tutor",
    activeRoster = "Active Roster",
    seeAll = "See All",
    upcomingClasses = "Upcoming Classes",
    upcomingClassesSub = "Tap checkmark to log today quickly",
    paymentDue = "Payment Due",
    paymentDueSub = "Completed cycles ready for payout",
    payNow = "Pay",
    duePrefix = "Due",
    payableDue = "Payable due",
    ofCycleSuffix = "of cycle",
    daysLabel = "Days",
    cyclesLabel = "Cycles",
    paidLabel = "Paid",
    today = "Today",
    tomorrow = "Tomorrow",
    teachingActivity = "Teaching Activity",
    last6Months = "Last 6 months",
    earnedVsPaid = "Earned vs Paid",
    completedVsAccruing = "Completed vs accruing cycles",
    tutorsTitle = "Tutors",
    searchTutorsHint = "Search tutor or subject...",
    noMatchingTutors = "No matching tutors",
    noMatchingTutorsSub = "Try a different filter or add a new tutor.",
    calendarTitle = "Calendar",
    calendarSubtitle = "Log daily classes & track cross-month cycles",
    markAttendance = "Mark Attendance",
    quickMarkPresent = "Present",
    bulkUpdate = "Bulk Update",
    analyticsTitle = "Analytics & PDF",
    analyticsSubtitle = "Monthly totals, salary breakdown & printable reports",
    generatePdf = "Generate PDF",
    sharePdf = "Share PDF",
    savePdf = "Save PDF",
    savedSnapshots = "Saved Snapshots",
    settingsTitle = "Settings",
    personalProfile = "Personal Profile",
    editProfile = "Edit Profile",
    appearance = "Appearance",
    languageSection = "Language",
    chooseLanguage = "App Language",
    currencySymbol = "Currency Symbol",
    defaultCycleDays = "Default Cycle Days",
    notificationsTitle = "Smart Notifications",
    enableReminders = "Payment Reminders",
    upcomingReminders = "Upcoming Cycle Alerts",
    upcomingRemindersSub = "Notify when 1–2 classes remain in a cycle",
    overdueReminders = "Overdue Payment Alerts",
    overdueRemindersSub = "Remind when completed cycles are unpaid",
    testReminder = "Send Test Alert",
    dataBackup = "Data & Backup",
    exportJson = "Export JSON Backup",
    importJson = "Restore JSON Backup",
    exportCsv = "Export Attendance CSV",
    clearAllData = "Reset All Data",
    loadSampleData = "Load Sample Data",
    aboutDeveloper = "About & Developer",
    onboardingHeading = "Let's get you started!",
    onboardingSub = "Create your profile to personalize your Tutor Pay experience.",
    stepWelcomeTitle = "Welcome to Tutor Pay",
    stepWelcomeSub = "Your tutoring journey, beautifully organized.",
    stepPersonalTitle = "First, let's get to know you.",
    stepPersonalSub = "Add your name, contact number, and an optional photo.",
    stepAcademicTitle = "Tell us about your studies.",
    stepAcademicSub = "Select your current class for personalized reports.",
    stepDobTitle = "What's your date of birth?",
    stepDobSub = "Choose your birthdate to complete your profile.",
    stepReviewTitle = "Review your profile",
    stepReviewSub = "Everything looks great! You can edit any detail anytime.",
    fullNameLabel = "Full Name",
    fullNameHint = "Enter your full name",
    fullNameError = "Please enter your full name (at least 2 characters)",
    phoneLabel = "Phone Number",
    phoneHint = "1701 234567",
    phoneError = "Enter a valid phone number (e.g., +880 1701-234567)",
    phoneHelper = "Bangladesh (+880) or international format supported",
    notProvided = "Not provided",
    classLabel = "Class",
    classHint = "Select your current class",
    classError = "Please select your class",
    dobLabel = "Date of Birth",
    dobHint = "Select your date of birth",
    dobError = "Please select a valid birth date (no future dates)",
    yourBirthday = "Your birthday",
    changeDate = "Change Date",
    confirmAndContinue = "Confirm & Continue",
    selectYear = "Select Year",
    uploadPhoto = "Add Photo",
    changePhoto = "Change",
    removePhoto = "Remove",
    photoOptional = "Profile photo is optional",
    skipForNow = "Skip photo",
    getStarted = "Get Started",
    continueBtn = "Continue",
    createMyProfile = "Create My Profile",
    allSetPrefix = "You're all set,",
    allSetSub = "Taking you to your dashboard...",
    saveProfile = "Save Changes",
    editProfileTitle = "Edit Profile",
    privateOnDeviceNote = "Your profile stays private and saved directly on this device.",
    exportPdf = "Export PDF",
    choosePdfLanguage = "Choose PDF Language",
    choosePdfLanguageSub = "Select your preferred language for the financial report.",
    pdfEnglishSub = "Professional English financial report.",
    pdfBanglaSub = "সম্পূর্ণ বাংলা ভাষায় আর্থিক প্রতিবেদন।",
    generatingPdfTitle = "Preparing your report…",
    generatingPdfSub = "Building crisp A4 vector PDF with your live ledger",
    pdfPrintError = "Unable to open print preview",
    pdfShareError = "Unable to share PDF",
    notifDialogTitle = "Stay on top of payments",
    notifDialogBody = "Get gentle reminders when a tutor's salary cycle is almost complete or a payment is due. You can change this anytime in Settings.",
    enableNotifications = "Enable Notifications",
    maybeLater = "Maybe Later",
    notifPermissionDenied = "Notifications are blocked. Enable them in system settings anytime.",
    notifEnabledMsg = "Smart payment reminders enabled!",
    notifTestSent = "Test reminder sent!",
    cancel = "Cancel",
    save = "Save",
    delete = "Delete",
    confirm = "Confirm",
    edit = "Edit",
    close = "Close",
    back = "Back",
    restoreBackupTitle = "Restore Backup?",
    replaceAll = "Replace All",
    merge = "Merge",
    clearDataTitle = "Reset all tutor data?",
    clearDataBody = "This will remove all tutors, attendance logs, payments, and snapshots from this device. Your profile will remain safe.",
    recordPayment = "Record Payment",
    logClass = "Log Class",
    moShort = "mo"
)

val BanglaStrings = AppStrings(
    language = AppLanguage.BANGLA,
    appTagline = "শিখুন • পড়ান • পরিশোধ করুন",
    navHome = "হোম",
    navTutors = "শিক্ষক",
    navCalendar = "ক্যালেন্ডার",
    navAnalytics = "বিশ্লেষণ",
    navSettings = "সেটিংস",
    heyPrefix = "হ্যালো,",
    welcomeFallback = "স্বাগতম!",
    readyToday = "আজকের দিনটি হোক সফল ও গোছানো",
    totalPaid = "মোট পরিশোধিত",
    goalSuffix = "লক্ষ্য",
    activeTutors = "সক্রিয় শিক্ষক",
    teachingDays = "পাঠদানের দিন",
    cyclesDone = "সম্পন্ন চক্র",
    dueShort = "বকেয়া",
    unlocked = "প্রস্তুত",
    allTime = "সর্বমোট",
    addTutor = "শিক্ষক যোগ করুন",
    monthlyProgress = "মাসিক অগ্রগতি",
    remainingPrefix = "বাকি:",
    bannerStartTitle = "যাত্রা শুরু করুন!",
    bannerStartSub = "হিসাব রাখতে আপনার প্রথম শিক্ষক যোগ করুন।",
    bannerDueTitleSuffix = "টি বেতন বকেয়া",
    bannerDueSub = "সম্পন্ন বেতন চক্রগুলো দেখে পরিশোধ করুন।",
    bannerTrackTitle = "দারুণ অগ্রগতি!",
    bannerTrackSub = "আপনার মাসিক লক্ষ্য পূরণের পথে আছেন।",
    bannerKeepGoingTitle = "এগিয়ে চলুন!",
    bannerKeepGoingSub = "সঠিক হিসাবের জন্য নিয়মিত ক্লাস যোগ করুন।",
    emptyTutorsTitle = "এখনও কোনো শিক্ষক যোগ করা হয়নি",
    emptyTutorsSub = "সব হিসাব ০ থেকে শুরু হয়েছে। ক্লাস, বেতন চক্র ও পরিশোধের হিসাব রাখতে শিক্ষক যোগ করুন।",
    addFirstTutor = "প্রথম শিক্ষক যোগ করুন",
    activeRoster = "সক্রিয় শিক্ষক তালিকা",
    seeAll = "সব দেখুন",
    upcomingClasses = "আগামী ক্লাসসমূহ",
    upcomingClassesSub = "আজকের উপস্থিতি দিতে টিক চিহ্নে ট্যাপ করুন",
    paymentDue = "বকেয়া বেতন",
    paymentDueSub = "সম্পন্ন চক্রের বেতন পরিশোধের জন্য প্রস্তুত",
    payNow = "পরিশোধ",
    duePrefix = "বকেয়া",
    payableDue = "বকেয়া আছে",
    ofCycleSuffix = "চক্র সম্পন্ন",
    daysLabel = "দিন",
    cyclesLabel = "চক্র",
    paidLabel = "পরিশোধিত",
    today = "আজ",
    tomorrow = "আগামীকাল",
    teachingActivity = "পাঠদানের কার্যক্রম",
    last6Months = "গত ৬ মাস",
    earnedVsPaid = "আয় বনাম পরিশোধ",
    completedVsAccruing = "সম্পন্ন ও চলমান বেতন চক্র",
    tutorsTitle = "শিক্ষকবৃন্দ",
    searchTutorsHint = "শিক্ষক বা বিষয় খুঁজুন...",
    noMatchingTutors = "কোনো শিক্ষক পাওয়া যায়নি",
    noMatchingTutorsSub = "অন্য ফিল্টার ব্যবহার করুন বা নতুন শিক্ষক যোগ করুন।",
    calendarTitle = "ক্যালেন্ডার",
    calendarSubtitle = "প্রতিদিনের ক্লাস ও বেতন চক্রের হিসাব রাখুন",
    markAttendance = "উপস্থিতি দিন",
    quickMarkPresent = "উপস্থিত",
    bulkUpdate = "একসাথে আপডেট",
    analyticsTitle = "বিশ্লেষণ ও পিডিএফ",
    analyticsSubtitle = "মাসিক হিসাব, বেতন বিবরণী ও প্রিন্টযোগ্য রিপোর্ট",
    generatePdf = "পিডিএফ তৈরি করুন",
    sharePdf = "শেয়ার করুন",
    savePdf = "সংরক্ষণ করুন",
    savedSnapshots = "সংরক্ষিত হিসাব",
    settingsTitle = "সেটিংস",
    personalProfile = "ব্যক্তিগত প্রোফাইল",
    editProfile = "প্রোফাইল সম্পাদনা",
    appearance = "থিম ও ডিজাইন",
    languageSection = "ভাষা",
    chooseLanguage = "অ্যাপের ভাষা",
    currencySymbol = "মুদ্রার চিহ্ন",
    defaultCycleDays = "ডিফল্ট চক্রের দিন",
    notificationsTitle = "স্মার্ট নোটিফিকেশন",
    enableReminders = "বেতন রিমাইন্ডার",
    upcomingReminders = "আসন্ন চক্রের সতর্কতা",
    upcomingRemindersSub = "চক্র শেষ হতে ১–২ দিন বাকি থাকলে জানাবে",
    overdueReminders = "বকেয়া বেতনের সতর্কতা",
    overdueRemindersSub = "সম্পন্ন চক্রের বেতন বাকি থাকলে মনে করাবে",
    testReminder = "টেস্ট অ্যালার্ট পাঠান",
    dataBackup = "ডেটা ও ব্যাকআপ",
    exportJson = "JSON ব্যাকআপ এক্সপোর্ট",
    importJson = "JSON ব্যাকআপ রিস্টোর",
    exportCsv = "উপস্থিতি CSV এক্সপোর্ট",
    clearAllData = "সব ডেটা মুছে ফেলুন",
    loadSampleData = "নমুনা ডেটা লোড করুন",
    aboutDeveloper = "অ্যাপ ও ডেভেলপার",
    onboardingHeading = "চলুন শুরু করা যাক!",
    onboardingSub = "আপনার টিউটর পে অভিজ্ঞতা সাজাতে প্রোফাইল তৈরি করুন।",
    stepWelcomeTitle = "টিউটর পে-তে আপনাকে স্বাগতম",
    stepWelcomeSub = "আপনার টিউশনের সব হিসাব থাকুক এক জায়গায়, সুন্দরভাবে গোছানো।",
    stepPersonalTitle = "প্রথমে আপনার পরিচয় দিন",
    stepPersonalSub = "আপনার নাম, ফোন নম্বর এবং চাইলে একটি ছবি যোগ করুন।",
    stepAcademicTitle = "আপনার পড়াশোনা সম্পর্কে কিছু তথ্য দিন।",
    stepAcademicSub = "রিপোর্টের জন্য আপনার বর্তমান শ্রেণি নির্বাচন করুন।",
    stepDobTitle = "আপনার জন্মতারিখ কত?",
    stepDobSub = "প্রোফাইল সম্পূর্ণ করতে আপনার জন্মতারিখ নির্বাচন করুন।",
    stepReviewTitle = "প্রোফাইল যাচাই করুন",
    stepReviewSub = "সব তথ্য ঠিক আছে কি না দেখে নিন। পরে যেকোনো সময় পরিবর্তন করতে পারবেন।",
    fullNameLabel = "পুরো নাম",
    fullNameHint = "আপনার পুরো নাম লিখুন",
    fullNameError = "দয়া করে আপনার পুরো নাম লিখুন (কমপক্ষে ২ অক্ষর)",
    phoneLabel = "ফোন নম্বর",
    phoneHint = "1701 234567",
    phoneError = "সঠিক ফোন নম্বর লিখুন (যেমন: +880 1701-234567)",
    phoneHelper = "বাংলাদেশ (+880) বা আন্তর্জাতিক নম্বর গ্রহণযোগ্য",
    notProvided = "প্রদান করা হয়নি",
    classLabel = "শ্রেণি",
    classHint = "আপনার বর্তমান শ্রেণি নির্বাচন করুন",
    classError = "দয়া করে আপনার শ্রেণি নির্বাচন করুন",
    dobLabel = "জন্মতারিখ",
    dobHint = "আপনার জন্মতারিখ নির্বাচন করুন",
    dobError = "সঠিক জন্মতারিখ নির্বাচন করুন (ভবিষ্যতের তারিখ নয়)",
    yourBirthday = "আপনার জন্মতারিখ",
    changeDate = "তারিখ পরিবর্তন",
    confirmAndContinue = "নিশ্চিত করে এগিয়ে যান",
    selectYear = "সাল নির্বাচন করুন",
    uploadPhoto = "ছবি যোগ করুন",
    changePhoto = "পরিবর্তন",
    removePhoto = "মুছুন",
    photoOptional = "প্রোফাইল ছবি বাধ্যতামূলক নয়",
    skipForNow = "এখন বাদ দিন",
    getStarted = "শুরু করুন",
    continueBtn = "এগিয়ে যান",
    createMyProfile = "আমার প্রোফাইল তৈরি করুন",
    allSetPrefix = "সবকিছু প্রস্তুত,",
    allSetSub = "আপনার ড্যাশবোর্ডে নিয়ে যাওয়া হচ্ছে...",
    saveProfile = "পরিবর্তন সংরক্ষণ",
    editProfileTitle = "প্রোফাইল সম্পাদনা",
    privateOnDeviceNote = "আপনার সব তথ্য নিরাপদে শুধুমাত্র আপনার ফোনেই সংরক্ষিত থাকবে।",
    exportPdf = "পিডিএফ এক্সপোর্ট",
    choosePdfLanguage = "পিডিএফের ভাষা নির্বাচন করুন",
    choosePdfLanguageSub = "আর্থিক প্রতিবেদনের জন্য আপনার পছন্দের ভাষা বেছে নিন।",
    pdfEnglishSub = "Professional English financial report.",
    pdfBanglaSub = "সম্পূর্ণ বাংলা ভাষায় আর্থিক প্রতিবেদন।",
    generatingPdfTitle = "রিপোর্ট তৈরি হচ্ছে…",
    generatingPdfSub = "আপনার সর্বশেষ হিসাবসহ A4 ভেক্টর পিডিএফ প্রস্তুত করা হচ্ছে",
    pdfPrintError = "প্রিন্ট প্রিভিউ খোলা যায়নি",
    pdfShareError = "পিডিএফ শেয়ার করা যায়নি",
    notifDialogTitle = "সময়মতো বেতন মনে রাখুন",
    notifDialogBody = "শিক্ষকের বেতন চক্র শেষ হওয়ার আগে বা বেতন বকেয়া থাকলে আমরা সুন্দরভাবে মনে করিয়ে দেব। সেটিংস থেকে যেকোনো সময় এটি পরিবর্তন করতে পারবেন।",
    enableNotifications = "নোটিফিকেশন চালু করুন",
    maybeLater = "পরে করব",
    notifPermissionDenied = "নোটিফিকেশন বন্ধ আছে। চাইলে ফোনের সেটিংস থেকে চালু করতে পারেন।",
    notifEnabledMsg = "স্মার্ট বেতন রিমাইন্ডার চালু হয়েছে!",
    notifTestSent = "টেস্ট রিমাইন্ডার পাঠানো হয়েছে!",
    cancel = "বাতিল",
    save = "সংরক্ষণ",
    delete = "মুছুন",
    confirm = "নিশ্চিত করুন",
    edit = "সম্পাদনা",
    close = "বন্ধ",
    back = "ফিরে যান",
    restoreBackupTitle = "ব্যাকআপ রিস্টোর করবেন?",
    replaceAll = "সব প্রতিস্থাপন",
    merge = "একত্রিত করুন",
    clearDataTitle = "সব শিক্ষকের ডেটা মুছে ফেলবেন?",
    clearDataBody = "এটি আপনার ফোনের সব শিক্ষক, উপস্থিতি, পরিশোধ ও হিসাবের রেকর্ড মুছে ফেলবে। আপনার প্রোফাইল নিরাপদ থাকবে।",
    recordPayment = "পেমেন্ট যোগ করুন",
    logClass = "ক্লাস যোগ করুন",
    moShort = "মাস"
)

val LocalStrings = staticCompositionLocalOf { EnglishStrings }

fun stringsFor(language: AppLanguage): AppStrings =
    if (language == AppLanguage.BANGLA) BanglaStrings else EnglishStrings

private val BN_DIGITS = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

fun String.localizedDigits(language: AppLanguage): String {
    if (language != AppLanguage.BANGLA) return this
    val sb = StringBuilder(length)
    for (ch in this) {
        if (ch in '0'..'9') sb.append(BN_DIGITS[ch - '0']) else sb.append(ch)
    }
    return sb.toString()
}

fun formatLocalizedMoney(amount: Double, currencySymbol: String, language: AppLanguage): String =
    SalaryCalculator.formatMoney(amount, currencySymbol).localizedDigits(language)

fun formatLocalizedDays(days: Double, language: AppLanguage): String =
    SalaryCalculator.formatDays(days).localizedDigits(language)

fun localizedMonthName(month: Int, language: AppLanguage): String {
    if (language != AppLanguage.BANGLA) return LedgerDate.monthFullName(month)
    return when (month) {
        1 -> "জানুয়ারি"
        2 -> "ফেব্রুয়ারি"
        3 -> "মার্চ"
        4 -> "এপ্রিল"
        5 -> "মে"
        6 -> "জুন"
        7 -> "জুলাই"
        8 -> "আগস্ট"
        9 -> "সেপ্টেম্বর"
        10 -> "অক্টোবর"
        11 -> "নভেম্বর"
        12 -> "ডিসেম্বর"
        else -> ""
    }
}

fun localizedThemeLabel(mode: ThemeMode, language: AppLanguage): String =
    if (language == AppLanguage.BANGLA) {
        when (mode) {
            ThemeMode.SYSTEM -> "সিস্টেম"
            ThemeMode.LIGHT -> "লাইট"
            ThemeMode.DARK -> "ডার্ক"
        }
    } else mode.label

fun localizedFilterLabel(option: TeacherFilterOption, language: AppLanguage): String =
    if (language == AppLanguage.BANGLA) {
        when (option) {
            TeacherFilterOption.ALL -> "সক্রিয়"
            TeacherFilterOption.DUE -> "বকেয়া"
            TeacherFilterOption.APPROACHING -> "আসন্ন"
            TeacherFilterOption.INCOMPLETE -> "অসম্পূর্ণ"
            TeacherFilterOption.SETTLED -> "পরিশোধিত"
            TeacherFilterOption.ARCHIVED -> "সংরক্ষিত"
        }
    } else option.label

fun localizedSalaryMethodLabel(method: SalaryMethod, language: AppLanguage): String =
    if (language == AppLanguage.BANGLA) {
        when (method) {
            SalaryMethod.FIXED_DAYS -> "নির্দিষ্ট দিন"
            SalaryMethod.CUSTOM_DAYS -> "কাস্টম দিন"
            SalaryMethod.PER_CLASS -> "প্রতি ক্লাস"
        }
    } else method.label

fun localizedScheduleTypeLabel(type: ScheduleType, language: AppLanguage): String =
    if (language == AppLanguage.BANGLA) {
        when (type) {
            ScheduleType.EVERY_DAY -> "প্রতিদিন"
            ScheduleType.ALTERNATE_DAY -> "একদিন পরপর"
            ScheduleType.SPECIFIC_WEEKDAYS -> "নির্দিষ্ট বার"
            ScheduleType.FLEXIBLE -> "নমনীয় সময়সূচি"
        }
    } else type.label

fun localizedAttendanceLabel(status: AttendanceStatus, language: AppLanguage): String =
    if (language == AppLanguage.BANGLA) {
        when (status) {
            AttendanceStatus.PRESENT -> "উপস্থিত"
            AttendanceStatus.MAKEUP -> "মেকআপ ক্লাস"
            AttendanceStatus.ABSENT -> "অনুপস্থিত"
            AttendanceStatus.CANCELLED -> "বাতিল"
        }
    } else status.label

fun localizedCompletionLabel(status: CompletionStatus, language: AppLanguage): String =
    if (language == AppLanguage.BANGLA) {
        when (status) {
            CompletionStatus.COMPLETED -> "সম্পন্ন"
            CompletionStatus.PARTIAL -> "আংশিক (০.৫ দিন)"
            CompletionStatus.INCOMPLETE -> "অসম্পূর্ণ"
            CompletionStatus.SCHEDULED -> "নির্ধারিত"
        }
    } else status.label

fun localizedPaymentTypeLabel(type: PaymentType, language: AppLanguage): String =
    if (language == AppLanguage.BANGLA) {
        when (type) {
            PaymentType.CYCLE_PAYMENT -> "চক্রের বেতন পরিশোধ"
            PaymentType.PARTIAL_PAYMENT -> "আংশিক পরিশোধ"
            PaymentType.ADVANCE_PAYMENT -> "অগ্রিম পরিশোধ"
            PaymentType.ADJUSTMENT_ADD -> "বোনাস / অতিরিক্ত (+)"
            PaymentType.ADJUSTMENT_DEDUCT -> "সমন্বয় / কর্তন (−)"
        }
    } else type.label

fun localizedPaymentMethodLabel(method: PaymentMethod, language: AppLanguage): String =
    if (language == AppLanguage.BANGLA) {
        when (method) {
            PaymentMethod.CASH -> "নগদ"
            PaymentMethod.MOBILE_BANKING -> "মোবাইল ব্যাংকিং"
            PaymentMethod.BANK_TRANSFER -> "ব্যাংক ট্রান্সফার"
            PaymentMethod.OTHER -> "অন্যান্য"
        }
    } else method.label

fun localizedCycleStatusLabel(status: CycleStatus, language: AppLanguage): String =
    if (language == AppLanguage.BANGLA) {
        when (status) {
            CycleStatus.COMPLETED_PAID -> "পরিশোধিত"
            CycleStatus.COMPLETED_PARTIAL -> "আংশিক পরিশোধিত"
            CycleStatus.COMPLETED_UNPAID -> "বকেয়া আছে"
            CycleStatus.INCOMPLETE -> "অসম্পূর্ণ বেতন চক্র"
            CycleStatus.NO_RECORDS -> "এখনও ক্লাস নেই"
        }
    } else status.label

fun localizedClassOption(raw: String, language: AppLanguage): String {
    if (language != AppLanguage.BANGLA) return raw
    return when (raw) {
        "Class 1" -> "১ম শ্রেণি"
        "Class 2" -> "২য় শ্রেণি"
        "Class 3" -> "৩য় শ্রেণি"
        "Class 4" -> "৪র্থ শ্রেণি"
        "Class 5" -> "৫ম শ্রেণি"
        "Class 6" -> "৬ষ্ঠ শ্রেণি"
        "Class 7" -> "৭ম শ্রেণি"
        "Class 8" -> "৮ম শ্রেণি"
        "Class 9" -> "৯ম শ্রেণি"
        "Class 10 (SSC)" -> "১০ম শ্রেণি (এসএসসি)"
        "Class 11 (HSC)" -> "১১শ শ্রেণি (এইচএসসি)"
        "Class 12 (HSC)" -> "১২শ শ্রেণি (এইচএসসি)"
        "O Level" -> "ও লেভেল"
        "A Level" -> "এ লেভেল"
        "Undergraduate" -> "স্নাতক"
        "Postgraduate" -> "স্নাতকোত্তর"
        "Other" -> "অন্যান্য"
        else -> raw
    }
}

/**
 * Ensures Bengali Taka symbol (৳) and any Bengali Unicode codepoint render with our
 * genuine multi-weight Noto Sans Bengali TTF (never a thin system fallback glyph!).
 */
fun currencyAnnotated(text: String, weight: FontWeight = FontWeight.ExtraBold): AnnotatedString =
    buildAnnotatedString {
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            val isBengali = ch in '\u0980'..'\u09FF'
            val start = i
            i++
            while (i < text.length && ((text[i] in '\u0980'..'\u09FF') == isBengali)) {
                i++
            }
            val chunk = text.substring(start, i)
            if (isBengali) {
                withStyle(SpanStyle(fontFamily = NotoSansBengaliFontFamily, fontWeight = weight)) {
                    append(chunk)
                }
            } else {
                append(chunk)
            }
        }
    }

fun localizedMonthShortName(month: Int, language: AppLanguage): String {
    if (language != AppLanguage.BANGLA) return LedgerDate.monthShortName(month)
    return when (month) {
        1 -> "জানু"
        2 -> "ফেব্রু"
        3 -> "মার্চ"
        4 -> "এপ্রিল"
        5 -> "মে"
        6 -> "জুন"
        7 -> "জুলাই"
        8 -> "আগস্ট"
        9 -> "সেপ্টে"
        10 -> "অক্টো"
        11 -> "নভে"
        12 -> "ডিসে"
        else -> ""
    }
}

fun localizedWeekdayShort(isoDay: Int, language: AppLanguage): String {
    if (language != AppLanguage.BANGLA) return LedgerDate.dayOfWeekShort(isoDay)
    return when (isoDay) {
        1 -> "সোম"
        2 -> "মঙ্গ"
        3 -> "বুধ"
        4 -> "বৃহ"
        5 -> "শুক্র"
        6 -> "শনি"
        7 -> "রবি"
        else -> ""
    }
}

/**
 * Formats a date in natural long form, e.g., "15 August 2008" or "১৫ আগস্ট ২০০৮".
 */
fun localizedDateLong(date: LedgerDate, language: AppLanguage): String {
    val dayStr = date.day.toString().localizedDigits(language)
    val monthStr = localizedMonthName(date.month, language)
    val yearStr = date.year.toString().localizedDigits(language)
    return "$dayStr $monthStr $yearStr"
}

/**
 * Formats a date with comma for formal reports, e.g., "31 December, 2026" or "৩১ ডিসেম্বর, ২০২৬".
 */
fun localizedReportDate(date: LedgerDate, language: AppLanguage): String {
    val dayStr = date.day.toString().localizedDigits(language)
    val monthStr = localizedMonthName(date.month, language)
    val yearStr = date.year.toString().localizedDigits(language)
    return "$dayStr $monthStr, $yearStr"
}

