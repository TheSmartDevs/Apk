package com.tutionpay.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.tutionpay.R
import com.tutionpay.domain.AcademyProfile
import com.tutionpay.domain.AppLanguage
import com.tutionpay.domain.BatchTimeValue
import com.tutionpay.domain.LedgerDate
import com.tutionpay.domain.PhoneUtils
import com.tutionpay.domain.TeacherProfile
import com.tutionpay.ui.components.AnimatedLinearBar
import com.tutionpay.ui.components.BrandLogoImage
import com.tutionpay.ui.components.GradientPrimaryButton
import com.tutionpay.ui.components.PersonAvatar
import com.tutionpay.ui.components.PremiumIconBadge
import com.tutionpay.ui.components.RichTintedCard
import com.tutionpay.ui.components.SoftCard
import com.tutionpay.ui.components.TutionFilterChip
import com.tutionpay.ui.components.TutionIcons
import com.tutionpay.ui.components.TutionOutlineButton
import com.tutionpay.ui.components.TutionTextField
import com.tutionpay.ui.components.TutionTimePickerField
import com.tutionpay.ui.theme.BengaliFontFamily
import com.tutionpay.ui.theme.JakartaFontFamily
import com.tutionpay.ui.theme.TutionMotion
import com.tutionpay.ui.theme.TutionTheme
import com.tutionpay.ui.theme.pressScaleClickable
import com.tutionpay.ui.theme.rememberReducedMotion

/**
 * Flagship 6-step guided onboarding for Tution Pay (App 2):
 *  0 — Welcome / Get Started hero
 *  1 — Step 1/4: Identity & Photo (Name required, rest optional)
 *  2 — Step 2/4: Teaching & Contact (Subject, Phone, Email — all friendly & optional)
 *  3 — Step 3/4: Schedule & Default Batch (with 12-hour AM/PM Start/End Time Picker)
 *  4 — Step 4/4: Academy Profile (clearly Optional — Skip for independent tutors)
 *  5 — Ready / Completion screen with trophy & summary
 *
 * Draft progress is persisted to DataStore on every step so closing the app never loses input.
 */
@Composable
fun OnboardingScreen(
    initialLanguage: AppLanguage,
    initialStep: Int = 0,
    initialTeacher: TeacherProfile = TeacherProfile(),
    initialAcademy: AcademyProfile = AcademyProfile(),
    onLanguageChange: (AppLanguage) -> Unit,
    onPickPhoto: (android.net.Uri, String, (String) -> Unit) -> Unit,
    onSaveDraft: (step: Int, teacher: TeacherProfile, academy: AcademyProfile?) -> Unit = { _, _, _ -> },
    onComplete: (TeacherProfile, AcademyProfile?) -> Unit
) {
    val bn = initialLanguage.isBengali
    val c = TutionTheme.colors
    val reduced = rememberReducedMotion()
    val displayFont = if (bn) BengaliFontFamily else JakartaFontFamily
    var step by remember { mutableIntStateOf(initialStep.coerceIn(0, 5)) }
    var goingForward by remember { mutableStateOf(true) }

    // Teacher fields initialized from saved draft
    var fullName by remember { mutableStateOf(initialTeacher.fullName) }
    var photoPath by remember { mutableStateOf(initialTeacher.photoPath) }
    var qualification by remember { mutableStateOf(initialTeacher.qualification) }
    var designation by remember { mutableStateOf(initialTeacher.designation) }
    var primarySubject by remember { mutableStateOf(initialTeacher.primarySubject) }
    var additionalSubjects by remember { mutableStateOf(initialTeacher.additionalSubjects) }
    var section by remember { mutableStateOf(initialTeacher.teachingSection) }
    var phone by remember { mutableStateOf(initialTeacher.phone.ifBlank { "+880 " }) }
    var email by remember { mutableStateOf(initialTeacher.email) }
    var batchName by remember { mutableStateOf(initialTeacher.batchName) }

    val initialTimes = remember(initialTeacher.batchTime) {
        val parts = initialTeacher.batchTime.split(Regex("""\s*[–—-]\s*""")).filter { it.isNotBlank() }
        val s = parts.getOrNull(0)?.let { BatchTimeValue.parse(it)?.formatCanonicalEn() } ?: "5:00 PM"
        val e = parts.getOrNull(1)?.let { BatchTimeValue.parse(it)?.formatCanonicalEn() } ?: "7:00 PM"
        s to e
    }
    var batchStartTime by remember { mutableStateOf(initialTimes.first) }
    var batchEndTime by remember { mutableStateOf(initialTimes.second) }
    var batchDays by remember { mutableStateOf(setOf(1, 3, 5)) }
    var batchSchedule by remember { mutableStateOf(initialTeacher.batchSchedule) }
    var experience by remember { mutableStateOf(initialTeacher.experience) }
    var address by remember { mutableStateOf(initialTeacher.address) }
    var notes by remember { mutableStateOf(initialTeacher.notes) }

    // Academy fields (optional)
    var academyName by remember { mutableStateOf(initialAcademy.academyName) }
    var academyLogo by remember { mutableStateOf(initialAcademy.logoPath) }
    var oath by remember { mutableStateOf(initialAcademy.oathOrMotto) }
    var established by remember { mutableStateOf(initialAcademy.establishedSince) }
    var location by remember { mutableStateOf(initialAcademy.location) }
    var academyPhone by remember { mutableStateOf(initialAcademy.phone) }
    var mentorName by remember { mutableStateOf(initialAcademy.mentorName) }

    // Field-level error states
    var nameError by remember { mutableStateOf<String?>(null) }
    var phoneError by remember { mutableStateOf<String?>(null) }
    var emailError by remember { mutableStateOf<String?>(null) }

    fun currentTeacher(): TeacherProfile {
        val normalizedPhone = if (phone.filter(Char::isDigit).length > 3) PhoneUtils.normalize(phone) else ""
        val combinedTime = if (batchName.isNotBlank() || initialTeacher.batchTime.isNotBlank()) {
            BatchTimeValue.formatRange(batchStartTime, batchEndTime, bengali = false)
        } else ""
        val sched = batchSchedule.ifBlank {
            if (batchName.isNotBlank()) batchDays.sorted().joinToString(", ") { LedgerDate.dayOfWeekShort(it, false) } else ""
        }
        return TeacherProfile(
            fullName = fullName.trim(),
            photoPath = photoPath,
            qualification = qualification.trim(),
            primarySubject = primarySubject.trim(),
            additionalSubjects = additionalSubjects.trim(),
            teachingSection = section.trim(),
            phone = normalizedPhone,
            batchName = batchName.trim(),
            batchTime = combinedTime,
            batchSchedule = sched,
            email = email.trim(),
            address = address.trim(),
            experience = experience.trim(),
            designation = designation.trim(),
            notes = notes.trim()
        )
    }

    fun currentAcademyOrNull(): AcademyProfile? =
        if (academyName.isNotBlank()) AcademyProfile(
            academyName = academyName.trim(),
            logoPath = academyLogo,
            oathOrMotto = oath.trim(),
            establishedSince = established.trim(),
            location = location.trim(),
            phone = if (academyPhone.filter(Char::isDigit).length > 3) PhoneUtils.normalize(academyPhone) else "",
            mentorName = mentorName.trim()
        ) else null

    fun goToStep(next: Int, persistDraft: Boolean = true) {
        val clamped = next.coerceIn(0, 5)
        goingForward = clamped >= step
        step = clamped
        if (persistDraft && clamped <= 4) {
            onSaveDraft(clamped, currentTeacher(), currentAcademyOrNull())
        }
    }

    if (step > 0) {
        BackHandler {
            goToStep(step - 1)
        }
    }

    val teacherPhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickPhoto(uri, "teacher") { saved ->
            photoPath = saved
            onSaveDraft(step, currentTeacher().copy(photoPath = saved), currentAcademyOrNull())
        }
    }
    val academyLogoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickPhoto(uri, "academy") { saved ->
            academyLogo = saved
            onSaveDraft(step, currentTeacher(), currentAcademyOrNull()?.copy(logoPath = saved))
        }
    }

    val heroPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_tp_hero_welcome) else null
    val trophyPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_tp_trophy_gold) else null
    val emAccent = if (c.isDark) c.emeraldAccent else MaterialTheme.colorScheme.primary

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Persistent Step Progress Header for Steps 1..4
            if (step in 1..4) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { goToStep(step - 1) },
                            modifier = Modifier.testTag("onboarding_header_back")
                        ) {
                            Icon(TutionIcons.ArrowLeft, contentDescription = "Back")
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = c.emeraldContainer,
                            border = BorderStroke(1.dp, emAccent.copy(alpha = 0.30f))
                        ) {
                            Text(
                                text = if (bn) "ধাপ ${LedgerDate.toBengaliDigits(step.toString())} / ৪"
                                else "Step $step of 4",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = emAccent,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                        // Progress auto-saved badge
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(TutionIcons.ShieldCheck, contentDescription = null, tint = c.paid, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (bn) "সংরক্ষিত" else "Saved",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = c.paid
                            )
                        }
                    }
                    AnimatedLinearBar(
                        progress = step / 4f,
                        height = 6.dp,
                        brush = c.goldProgressBrush
                    )
                }
            }

            AnimatedContent(
                targetState = step,
                transitionSpec = { TutionMotion.stepTransition(forward = goingForward, reducedMotion = reduced) },
                modifier = Modifier.weight(1f).fillMaxWidth(),
                label = "onboarding_step_anim"
            ) { currentStep ->
                when (currentStep) {
                    // === STEP 0: PREMIUM WELCOME / GET STARTED ===
                    0 -> Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(bottomStart = 34.dp, bottomEnd = 34.dp))
                                .background(c.heroBrush)
                                .border(
                                    width = 1.dp,
                                    color = c.gold.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(bottomStart = 34.dp, bottomEnd = 34.dp)
                                )
                        ) {
                            // Subtle atmospheric emerald hero art behind brand lockup
                            AsyncImage(
                                model = R.drawable.img_tp_hero_welcome,
                                contentDescription = null,
                                placeholder = heroPreview,
                                error = heroPreview,
                                contentScale = ContentScale.Crop,
                                alpha = 0.24f,
                                modifier = Modifier.matchParentSize()
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color(0xFF042614).copy(alpha = 0.55f),
                                                Color(0xFF06301A).copy(alpha = 0.88f)
                                            )
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .statusBarsPadding()
                                    .padding(horizontal = 24.dp, vertical = 34.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                BrandLogoImage(size = 98.dp)
                                Spacer(Modifier.height(14.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Tution ",
                                        fontFamily = JakartaFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 36.sp,
                                        letterSpacing = (-0.8).sp,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Pay",
                                        fontFamily = JakartaFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 36.sp,
                                        letterSpacing = (-0.8).sp,
                                        color = c.gold
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = if (bn) "শিক্ষার্থী পরিচালনা করুন • পেমেন্ট ট্র্যাক করুন • আয় বাড়ান"
                                    else "Manage Students • Track Payments • Grow Your Teaching",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = Color.White.copy(alpha = 0.90f),
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(16.dp))
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.White.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, c.gold.copy(alpha = 0.55f))
                                ) {
                                    Text(
                                        text = if (bn) "আপনার পাঠদান, আমাদের অগ্রাধিকার" else "Your Teaching, Our Priority",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = c.gold,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .widthIn(max = 600.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Language Selector Pill Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                listOf(AppLanguage.ENGLISH to "English", AppLanguage.BENGALI to "বাংলা").forEach { (lang, label) ->
                                    val selected = initialLanguage == lang
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .pressScaleClickable(pressedScale = 0.96f) { onLanguageChange(lang) },
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (selected) c.heroStart else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(
                                            if (selected) 1.5.dp else 1.dp,
                                            if (selected) c.gold.copy(alpha = 0.72f) else c.cardBorder
                                        )
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                label,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (selected) c.gold else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }

                            WelcomeHighlightCard(
                                icon = TutionIcons.Students,
                                tint = c.paid,
                                softBg = c.paidSoft,
                                title = if (bn) "শিক্ষার্থী ও ব্যাচ সহজেই পরিচালনা" else "Students & Batches, Effortlessly Organized",
                                subtitle = if (bn) "সকল শিক্ষার্থী, ব্যাচের সময় ও উপস্থিতি এক জায়গায়।" else "Profiles, AM/PM batch schedules, and attendance in one place."
                            )
                            WelcomeHighlightCard(
                                icon = TutionIcons.Wallet,
                                tint = c.upcoming,
                                softBg = c.upcomingSoft,
                                title = if (bn) "সঠিক ফি ট্র্যাকিং ও রসিদ" else "Smart Fee Tracking & Instant Receipts",
                                subtitle = if (bn) "পরিশোধিত, আংশিক, অগ্রিম ও বকেয়া হিসাব স্বয়ংক্রিয়ভাবে।" else "Paid, partial, advance, overdue & reversals computed accurately."
                            )
                            WelcomeHighlightCard(
                                icon = TutionIcons.FilePdf,
                                tint = c.goldText,
                                softBg = c.goldContainer,
                                title = if (bn) "A4 PDF রিপোর্ট (English / বাংলা)" else "Professional A4 PDF Reports",
                                subtitle = if (bn) "ইংরেজি বা বাংলায় আলাদা করে প্রিন্ট ও শেয়ার করুন।" else "Export & share crisp reports in English or বাংলা anytime."
                            )

                            Spacer(Modifier.height(6.dp))
                            GradientPrimaryButton(
                                text = if (bn) "শুরু করুন" else "Get Started",
                                trailingIcon = TutionIcons.ChevronRight,
                                onClick = { goToStep(1) },
                                modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
                                testTag = "onboarding_get_started"
                            )
                            Text(
                                text = if (bn) "সম্পূর্ণ অফলাইন • আপনার সকল তথ্য শুধুমাত্র আপনার ডিভাইসেই থাকে"
                                else "100% offline & private • All records stay on your device",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.mutedText,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                            )
                        }
                    }

                    // === STEP 1/4: TEACHER IDENTITY & PHOTO ===
                    1 -> StepScaffold(
                        title = if (bn) "আপনার পরিচয়" else "Tell us about you",
                        subtitle = if (bn) "শুধু আপনার নাম আবশ্যক। বাকি তথ্য ঐচ্ছিক এবং পরে পরিবর্তন করা যাবে।"
                        else "Only your name is required. Everything else is optional and can be edited later.",
                        bn = bn,
                        displayFont = displayFont
                    ) {
                        RichTintedCard(accent = emAccent, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                PersonAvatar(
                                    name = fullName.ifBlank { "T" },
                                    photoPath = photoPath,
                                    size = 76.dp,
                                    borderColor = c.gold
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (bn) "প্রোফাইল ছবি (ঐচ্ছিক)" else "Profile Photo (Optional)",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = if (bn) "ড্যাশবোর্ড ও PDF রিপোর্টে দেখাবে" else "Shown on your dashboard & PDF reports",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.mutedText
                                    )
                                    TutionOutlineButton(
                                        text = if (photoPath.isBlank()) (if (bn) "ছবি নির্বাচন" else "Choose Photo")
                                        else (if (bn) "ছবি পরিবর্তন" else "Change Photo"),
                                        leadingIcon = TutionIcons.Camera,
                                        height = 46.dp,
                                        onClick = { teacherPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                                    )
                                }
                            }
                        }

                        SoftCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                TutionTextField(
                                    value = fullName,
                                    onValueChange = { fullName = it; nameError = null },
                                    label = if (bn) "পূর্ণ নাম *" else "Full Name *",
                                    placeholder = if (bn) "যেমন: মো. রাশেদ খান" else "e.g., Rashed Khan",
                                    leadingIcon = TutionIcons.User,
                                    errorText = nameError,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Next
                                    ),
                                    modifier = Modifier.fillMaxWidth().testTag("teacher_name_input")
                                )
                                TutionTextField(
                                    value = designation,
                                    onValueChange = { designation = it },
                                    label = if (bn) "পদবী (ঐচ্ছিক)" else "Designation (Optional)",
                                    placeholder = if (bn) "যেমন: গণিত শিক্ষক" else "e.g., Senior Math Tutor",
                                    leadingIcon = TutionIcons.Award,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Next
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                TutionTextField(
                                    value = qualification,
                                    onValueChange = { qualification = it },
                                    label = if (bn) "শিক্ষাগত যোগ্যতা (ঐচ্ছিক)" else "Qualification (Optional)",
                                    placeholder = if (bn) "যেমন: বি.এসসি / এম.এসসি" else "e.g., B.Sc in Mathematics",
                                    leadingIcon = TutionIcons.GraduationCap,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Done
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        StepFooterButtons(
                            backLabel = if (bn) "পিছনে" else "Back",
                            nextLabel = if (bn) "চালিয়ে যান" else "Continue",
                            onBack = { goToStep(0) },
                            onNext = {
                                if (fullName.trim().isEmpty()) {
                                    nameError = if (bn) "দয়া করে আপনার পূর্ণ নাম লিখুন।" else "Please enter your full name."
                                    return@StepFooterButtons
                                }
                                goToStep(2)
                            },
                            nextTestTag = "onboarding_step1_next"
                        )
                    }

                    // === STEP 2/4: TEACHING & CONTACT ===
                    2 -> StepScaffold(
                        title = if (bn) "বিষয় ও যোগাযোগ" else "Teaching & Contact",
                        subtitle = if (bn) "শিক্ষার্থী ও অভিভাবকদের সাথে সহজ যোগাযোগের জন্য। সব ঘর ঐচ্ছিক।"
                        else "Helps identify your subjects and display contact info on reports. All fields are optional.",
                        bn = bn,
                        displayFont = displayFont
                    ) {
                        SoftCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                TutionTextField(
                                    value = primarySubject,
                                    onValueChange = { primarySubject = it },
                                    label = if (bn) "প্রধান বিষয় (ঐচ্ছিক)" else "Primary Subject (Optional)",
                                    placeholder = if (bn) "যেমন: গণিত, পদার্থবিজ্ঞান" else "e.g., Mathematics",
                                    leadingIcon = TutionIcons.BookOpen,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Next
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                TutionTextField(
                                    value = additionalSubjects,
                                    onValueChange = { additionalSubjects = it },
                                    label = if (bn) "অতিরিক্ত বিষয় (ঐচ্ছিক)" else "Additional Subjects (Optional)",
                                    placeholder = if (bn) "যেমন: উচ্চতর গণিত, রসায়ন" else "e.g., Physics, ICT",
                                    leadingIcon = TutionIcons.Layers,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                TutionTextField(
                                    value = section,
                                    onValueChange = { section = it },
                                    label = if (bn) "বিভাগ / সেকশন (ঐচ্ছিক)" else "Teaching Level / Section (Optional)",
                                    placeholder = if (bn) "যেমন: SSC / HSC" else "e.g., Class 9–12 (Science)",
                                    leadingIcon = TutionIcons.GraduationCap,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                TutionTextField(
                                    value = phone,
                                    onValueChange = { phone = it; phoneError = null },
                                    label = if (bn) "মোবাইল নম্বর (ঐচ্ছিক)" else "Phone Number (Optional)",
                                    placeholder = "+880 17XX-XXXXXX",
                                    leadingIcon = TutionIcons.Phone,
                                    errorText = phoneError,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                TutionTextField(
                                    value = email,
                                    onValueChange = { email = it; emailError = null },
                                    label = if (bn) "ইমেইল (ঐচ্ছিক)" else "Email (Optional)",
                                    placeholder = "teacher@example.com",
                                    leadingIcon = TutionIcons.Mail,
                                    errorText = emailError,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        StepFooterButtons(
                            backLabel = if (bn) "পিছনে" else "Back",
                            nextLabel = if (bn) "চালিয়ে যান" else "Continue",
                            onBack = { goToStep(1) },
                            onNext = {
                                if (phone.filter(Char::isDigit).length > 3 && !PhoneUtils.isValid(phone)) {
                                    phoneError = if (bn) "সঠিক বাংলাদেশি নম্বর দিন (+880 1XXXXXXXXX)" else "Enter a valid phone (+880 1XXXXXXXXX)"
                                    return@StepFooterButtons
                                }
                                if (email.isNotBlank() && !email.contains("@")) {
                                    emailError = if (bn) "সঠিক ইমেইল ঠিকানা লিখুন।" else "Please enter a valid email address."
                                    return@StepFooterButtons
                                }
                                goToStep(3)
                            },
                            nextTestTag = "onboarding_step2_next"
                        )
                    }

                    // === STEP 3/4: SCHEDULE & DEFAULT BATCH (12-HOUR AM/PM PICKER!) ===
                    3 -> StepScaffold(
                        title = if (bn) "ব্যাচ সময়সূচি ও অভিজ্ঞতা" else "Schedule & Defaults",
                        subtitle = if (bn) "ঐচ্ছিক — আপনি পরে যত খুশি ব্যাচ তৈরি ও পরিবর্তন করতে পারবেন।"
                        else "Optional — you can create and customize unlimited batches anytime later.",
                        bn = bn,
                        displayFont = displayFont
                    ) {
                        SoftCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                TutionTextField(
                                    value = batchName,
                                    onValueChange = { batchName = it },
                                    label = if (bn) "প্রথম ব্যাচের নাম (ঐচ্ছিক)" else "Default Batch Name (Optional)",
                                    placeholder = if (bn) "যেমন: বিকেলের গণিত ব্যাচ" else "e.g., Evening Math Batch",
                                    leadingIcon = TutionIcons.Calendar,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    TutionTimePickerField(
                                        label = if (bn) "শুরু (AM/PM)" else "Start Time",
                                        value = batchStartTime,
                                        bn = bn,
                                        onTimePicked = { batchStartTime = it.formatCanonicalEn() },
                                        modifier = Modifier.weight(1f),
                                        testTag = "onboarding_start_time"
                                    )
                                    TutionTimePickerField(
                                        label = if (bn) "শেষ (AM/PM)" else "End Time",
                                        value = batchEndTime,
                                        bn = bn,
                                        onTimePicked = { batchEndTime = it.formatCanonicalEn() },
                                        modifier = Modifier.weight(1f),
                                        testTag = "onboarding_end_time"
                                    )
                                }
                                Text(
                                    text = if (bn) "সপ্তাহের দিনসমূহ (ঐচ্ছিক)" else "Class Days (Optional)",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = c.mutedText
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    (1..7).forEach { day ->
                                        TutionFilterChip(
                                            label = LedgerDate.dayOfWeekShort(day, bn),
                                            selected = day in batchDays,
                                            onClick = {
                                                batchDays = if (day in batchDays) batchDays - day else batchDays + day
                                                batchSchedule = batchDays.sorted().joinToString(", ") { LedgerDate.dayOfWeekShort(it, false) }
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        SoftCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                TutionTextField(
                                    value = experience,
                                    onValueChange = { experience = it },
                                    label = if (bn) "অভিজ্ঞতা (ঐচ্ছিক)" else "Experience (Optional)",
                                    placeholder = if (bn) "যেমন: ৫ বছর" else "e.g., 5 years",
                                    leadingIcon = TutionIcons.Clock,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                TutionTextField(
                                    value = address,
                                    onValueChange = { address = it },
                                    label = if (bn) "ঠিকানা (ঐচ্ছিক)" else "Address (Optional)",
                                    placeholder = if (bn) "শহর / এলাকা" else "City or area",
                                    leadingIcon = TutionIcons.MapPin,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                TutionTextField(
                                    value = notes,
                                    onValueChange = { notes = it },
                                    label = if (bn) "সংক্ষিপ্ত পরিচিতি / নোট (ঐচ্ছিক)" else "Short Bio / Notes (Optional)",
                                    singleLine = false,
                                    maxLines = 2,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        StepFooterButtons(
                            backLabel = if (bn) "পিছনে" else "Back",
                            nextLabel = if (bn) "চালিয়ে যান" else "Continue",
                            onBack = { goToStep(2) },
                            onNext = { goToStep(4) },
                            nextTestTag = "onboarding_step3_next"
                        )
                    }

                    // === STEP 4/4: ACADEMY PROFILE (OPTIONAL) ===
                    4 -> StepScaffold(
                        title = if (bn) "একাডেমি / কোচিং (ঐচ্ছিক)" else "Academy Profile",
                        subtitle = if (bn) "আপনি স্বতন্ত্র শিক্ষক হলে সহজেই এড়িয়ে যেতে পারেন। পরে প্রোফাইল থেকেও যুক্ত করা যাবে।"
                        else "Skip if you teach independently — you can add or update academy details anytime from Profile.",
                        bn = bn,
                        displayFont = displayFont,
                        optionalBadge = if (bn) "ঐচ্ছিক ধাপ" else "Optional Step"
                    ) {
                        RichTintedCard(accent = c.teal, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                PersonAvatar(name = academyName.ifBlank { "AC" }, photoPath = academyLogo, size = 64.dp)
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                                    Text(
                                        if (bn) "একাডেমি লোগো (ঐচ্ছিক)" else "Academy Logo (Optional)",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    TutionOutlineButton(
                                        text = if (bn) "লোগো আপলোড" else "Upload Logo",
                                        leadingIcon = TutionIcons.Camera,
                                        height = 46.dp,
                                        onClick = { academyLogoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                                    )
                                }
                            }
                        }

                        SoftCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                TutionTextField(
                                    academyName, { academyName = it },
                                    label = if (bn) "একাডেমির নাম (ঐচ্ছিক)" else "Academy / Coaching Name",
                                    leadingIcon = TutionIcons.Building,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                TutionTextField(
                                    oath, { oath = it },
                                    label = if (bn) "মূলমন্ত্র / শপথ (ঐচ্ছিক)" else "Oath / Motto",
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    TutionTextField(
                                        established, { established = it },
                                        label = if (bn) "প্রতিষ্ঠিত সন" else "Est. Since",
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f)
                                    )
                                    TutionTextField(
                                        mentorName, { mentorName = it },
                                        label = if (bn) "মেন্টরের নাম" else "Mentor Name",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                TutionTextField(
                                    location, { location = it },
                                    label = if (bn) "অবস্থান" else "Location",
                                    leadingIcon = TutionIcons.MapPin,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                TutionTextField(
                                    academyPhone, { academyPhone = it },
                                    label = if (bn) "একাডেমি ফোন" else "Academy Phone",
                                    leadingIcon = TutionIcons.Phone,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            TutionOutlineButton(
                                text = if (bn) "এড়িয়ে যান" else "Skip for Now",
                                onClick = {
                                    academyName = ""
                                    goToStep(5, persistDraft = false)
                                },
                                modifier = Modifier.weight(1f),
                                testTag = "onboarding_skip_academy"
                            )
                            GradientPrimaryButton(
                                text = if (bn) "সম্পন্ন করুন" else "Review & Finish",
                                trailingIcon = TutionIcons.ChevronRight,
                                onClick = { goToStep(5, persistDraft = false) },
                                modifier = Modifier.weight(1.4f),
                                testTag = "onboarding_next_academy"
                            )
                        }
                    }

                    // === STEP 5: CELEBRATION / COMPLETION SCREEN ===
                    else -> {
                        val firstName = fullName.trim().substringBefore(" ").ifBlank { if (bn) "শিক্ষক" else "Teacher" }
                        val teacher = currentTeacher()
                        val academy = currentAcademyOrNull()

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                                .verticalScroll(rememberScrollState())
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Spacer(Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .size(136.dp)
                                    .clip(RoundedCornerShape(34.dp))
                                    .background(c.heroBrush)
                                    .border(2.dp, c.gold.copy(alpha = 0.72f), RoundedCornerShape(34.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                AsyncImage(
                                    model = R.drawable.img_tp_trophy_gold,
                                    contentDescription = "Setup Complete",
                                    placeholder = trophyPreview,
                                    error = trophyPreview,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(32.dp))
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = c.paidSoft,
                                border = BorderStroke(1.dp, c.paid.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(TutionIcons.CheckCircle, contentDescription = null, tint = c.paid, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = if (bn) "সেটআপ সম্পন্ন!" else "Setup Complete!",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = c.paid
                                    )
                                }
                            }

                            Text(
                                text = if (bn) "স্বাগতম, $firstName!" else "You're all set, $firstName!",
                                fontFamily = displayFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 28.sp,
                                lineHeight = if (bn) 38.sp else 34.sp,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = if (bn) "আপনার Tution Pay প্রোফাইল প্রস্তুত। এখন সহজেই ব্যাচ, শিক্ষার্থী এবং মাসিক ফি পরিচালনা করতে পারবেন।"
                                else "Your Tution Pay workspace is ready. Start adding batches, students, and tracking tuition fees effortlessly.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.mutedText,
                                textAlign = TextAlign.Center
                            )

                            RichTintedCard(accent = emAccent, modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth()) {
                                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        PersonAvatar(name = teacher.fullName.ifBlank { "T" }, photoPath = teacher.photoPath, size = 54.dp, borderColor = c.gold)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(teacher.fullName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                                            Text(
                                                listOf(teacher.designation, teacher.primarySubject)
                                                    .filter { it.isNotBlank() }
                                                    .joinToString(" • ")
                                                    .ifBlank { if (bn) "স্বতন্ত্র শিক্ষক" else "Independent Tutor" },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = c.mutedText
                                            )
                                        }
                                    }
                                    if (teacher.batchTime.isNotBlank()) {
                                        SummaryRow(TutionIcons.Clock, if (bn) "ব্যাচ সময়" else "Batch Time", BatchTimeValue.displayRangeString(teacher.batchTime, bn))
                                    }
                                    if (teacher.phone.isNotBlank()) {
                                        SummaryRow(TutionIcons.Phone, if (bn) "ফোন" else "Phone", PhoneUtils.formatDisplay(teacher.phone))
                                    }
                                    SummaryRow(
                                        TutionIcons.Building,
                                        if (bn) "একাডেমি" else "Mode",
                                        academy?.academyName ?: (if (bn) "স্বতন্ত্র শিক্ষক" else "Independent Tutor")
                                    )
                                }
                            }

                            Spacer(Modifier.height(6.dp))
                            GradientPrimaryButton(
                                text = if (bn) "ড্যাশবোর্ডে যান" else "Go to Dashboard",
                                trailingIcon = TutionIcons.ChevronRight,
                                useGold = true,
                                onClick = { onComplete(teacher, academy) },
                                modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth().navigationBarsPadding(),
                                testTag = "onboarding_finish"
                            )
                            TutionOutlineButton(
                                text = if (bn) "তথ্য পরিবর্তন করুন" else "Go Back & Edit",
                                onClick = { goToStep(1) },
                                modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth()
                            )
                            Spacer(Modifier.height(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepScaffold(
    title: String,
    subtitle: String,
    bn: Boolean,
    displayFont: androidx.compose.ui.text.font.FontFamily,
    optionalBadge: String? = null,
    content: @Composable () -> Unit
) {
    val c = TutionTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (optionalBadge != null) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = c.tealSoft,
                    border = BorderStroke(1.dp, c.teal.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = optionalBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = c.teal,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
            Text(
                text = title,
                fontFamily = displayFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 26.sp,
                lineHeight = if (bn) 36.sp else 32.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = c.mutedText
            )
            content()
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun StepFooterButtons(
    backLabel: String,
    nextLabel: String,
    onBack: () -> Unit,
    onNext: () -> Unit,
    nextTestTag: String
) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
        TutionOutlineButton(
            text = backLabel,
            onClick = onBack,
            modifier = Modifier.weight(1f)
        )
        GradientPrimaryButton(
            text = nextLabel,
            trailingIcon = TutionIcons.ChevronRight,
            onClick = onNext,
            modifier = Modifier.weight(1.5f),
            testTag = nextTestTag
        )
    }
}

@Composable
private fun SummaryRow(icon: ImageVector, label: String, value: String) {
    val c = TutionTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(icon, contentDescription = null, tint = if (c.isDark) c.emeraldAccent else MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = c.mutedText)
        Spacer(Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun WelcomeHighlightCard(
    icon: ImageVector,
    tint: Color,
    softBg: Color,
    title: String,
    subtitle: String
) {
    val c = TutionTheme.colors
    RichTintedCard(accent = tint, tintAlpha = if (c.isDark) 0.13f else 0.08f, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PremiumIconBadge(icon = icon, tint = tint, containerStart = softBg, size = 44.dp, cornerRadius = 14.dp)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.mutedText)
            }
        }
    }
}
