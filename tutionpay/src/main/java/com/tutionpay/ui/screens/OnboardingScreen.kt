package com.tutionpay.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tutionpay.domain.AcademyProfile
import com.tutionpay.domain.AppLanguage
import com.tutionpay.domain.PhoneUtils
import com.tutionpay.domain.TeacherProfile
import com.tutionpay.ui.components.BrandLogoImage
import com.tutionpay.ui.components.GradientPrimaryButton
import com.tutionpay.ui.components.PersonAvatar
import com.tutionpay.ui.components.PremiumIconBadge
import com.tutionpay.ui.components.SoftCard
import com.tutionpay.ui.components.TutionIcons
import com.tutionpay.ui.components.TutionOutlineButton
import com.tutionpay.ui.components.TutionTextField
import com.tutionpay.ui.theme.BengaliFontFamily
import com.tutionpay.ui.theme.JakartaFontFamily
import com.tutionpay.ui.theme.TutionMotion
import com.tutionpay.ui.theme.TutionTheme
import com.tutionpay.ui.theme.pressScaleClickable
import com.tutionpay.ui.theme.rememberReducedMotion

@Composable
fun OnboardingScreen(
    initialLanguage: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    onPickPhoto: (android.net.Uri, String, (String) -> Unit) -> Unit,
    onComplete: (TeacherProfile, AcademyProfile?) -> Unit
) {
    val bn = initialLanguage.isBengali
    val c = TutionTheme.colors
    val reduced = rememberReducedMotion()
    var step by remember { mutableIntStateOf(0) }
    var lastStep by remember { mutableIntStateOf(0) }

    // Teacher fields
    var fullName by remember { mutableStateOf("") }
    var photoPath by remember { mutableStateOf("") }
    var qualification by remember { mutableStateOf("") }
    var primarySubject by remember { mutableStateOf("") }
    var additionalSubjects by remember { mutableStateOf("") }
    var section by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("+880 ") }
    var batchName by remember { mutableStateOf("") }
    var batchTime by remember { mutableStateOf("") }
    var batchSchedule by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var experience by remember { mutableStateOf("") }
    var designation by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    // Academy fields (optional)
    var academyName by remember { mutableStateOf("") }
    var academyLogo by remember { mutableStateOf("") }
    var oath by remember { mutableStateOf("") }
    var established by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var academyPhone by remember { mutableStateOf("") }
    var mentorName by remember { mutableStateOf("") }

    val teacherPhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickPhoto(uri, "teacher") { saved -> photoPath = saved }
    }
    val academyLogoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickPhoto(uri, "academy") { saved -> academyLogo = saved }
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
        AnimatedContent(
            targetState = step,
            transitionSpec = { TutionMotion.stepTransition(forward = targetState >= initialState, reducedMotion = reduced) },
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            label = "onboarding_step_anim"
        ) { currentStep ->
            when (currentStep) {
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
                            .statusBarsPadding()
                            .padding(horizontal = 24.dp, vertical = 34.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            BrandLogoImage(size = 102.dp)
                            Spacer(Modifier.height(16.dp))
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
                                text = if (bn) "শিক্ষার্থী পরিচালনা করুন। পেমেন্ট ট্র্যাক করুন। আপনার টিউশন বাড়ান।"
                                else "Manage Students. Track Payments. Grow Your Teaching.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.92f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            listOf(AppLanguage.ENGLISH to "English", AppLanguage.BENGALI to "বাংলা").forEach { (lang, label) ->
                                val selected = initialLanguage == lang
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .pressScaleClickable(pressedScale = 0.96f) { onLanguageChange(lang) },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (selected) c.heroStart else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) c.gold.copy(alpha = 0.7f) else c.cardBorder)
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

                        FeatureBullet(
                            TutionIcons.Students, c.paid, c.paidSoft,
                            if (bn) "সম্পূর্ণ শিক্ষার্থী প্রোফাইল ও কাস্টম ক্যাটাগরি" else "Complete Student Profiles & Custom Categories",
                            if (bn) "ব্যক্তিগত, একাডেমিক, ভর্তি ও ব্যাচের সব তথ্য এক জায়গায়।" else "Personal, academic, admission, guardian & batch records organized."
                        )
                        FeatureBullet(
                            TutionIcons.Wallet, c.upcoming, c.upcomingSoft,
                            if (bn) "বাস্তব পেমেন্ট ট্র্যাকিং ও রসিদ" else "Real Payment Tracking & Receipts",
                            if (bn) "আংশিক, অগ্রিম ও বকেয়া হিসাব স্বয়ংক্রিয়ভাবে গণনা হয়।" else "Partial, advance, overdue & reversals calculated strictly from records."
                        )
                        FeatureBullet(
                            TutionIcons.FilePdf, c.violet, c.violetSoft,
                            if (bn) "প্রফেশনাল A4 PDF রিপোর্ট (English / বাংলা)" else "Professional A4 PDF Reports (English / বাংলা)",
                            if (bn) "শিক্ষক ও একাডেমি প্রোফাইলসহ ২-কলামের শিক্ষার্থী ডেটা রিপোর্ট।" else "Signature 2-column Student Data Report plus 9 printable reports."
                        )

                        Spacer(Modifier.height(6.dp))
                        GradientPrimaryButton(
                            text = if (bn) "শিক্ষক রেজিস্ট্রেশন শুরু করুন" else "Set Up Teacher Profile",
                            trailingIcon = TutionIcons.ChevronRight,
                            onClick = { lastStep = step; step = 1 },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "onboarding_get_started"
                        )
                    }
                }

                1 -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (bn) "শিক্ষকের প্রোফাইল" else "Teacher Registration",
                        style = MaterialTheme.typography.displayMedium.copy(fontSize = 26.sp, lineHeight = if (bn) 36.sp else 32.sp)
                    )
                    Text(
                        text = if (bn) "এই তথ্য ড্যাশবোর্ড এবং PDF রিপোর্টে ব্যবহার করা হবে।"
                        else "Your profile personalizes the dashboard and appears on exported PDF reports.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.mutedText
                    )

                    SoftCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            PersonAvatar(name = fullName.ifBlank { "T" }, photoPath = photoPath, size = 70.dp)
                            TutionOutlineButton(
                                text = if (bn) "ছবি নির্বাচন করুন" else "Upload Photo",
                                leadingIcon = TutionIcons.Camera,
                                height = 46.dp,
                                onClick = { teacherPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                            )
                        }
                    }

                    errorMsg?.let {
                        Box(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.dueSoft).padding(12.dp)
                        ) {
                            Text(it, color = c.due, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        }
                    }

                    SoftCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            TutionTextField(fullName, { fullName = it; errorMsg = null }, label = if (bn) "পূর্ণ নাম *" else "Full Name *", leadingIcon = TutionIcons.User, modifier = Modifier.fillMaxWidth().testTag("teacher_name_input"))
                            TutionTextField(qualification, { qualification = it }, label = if (bn) "শিক্ষাগত যোগ্যতা" else "Qualification", modifier = Modifier.fillMaxWidth())
                            TutionTextField(primarySubject, { primarySubject = it }, label = if (bn) "প্রধান বিষয়" else "Primary Subject", modifier = Modifier.fillMaxWidth())
                            TutionTextField(additionalSubjects, { additionalSubjects = it }, label = if (bn) "অতিরিক্ত বিষয় (ঐচ্ছিক)" else "Additional Subjects (optional)", modifier = Modifier.fillMaxWidth())
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                TutionTextField(section, { section = it }, label = if (bn) "সেকশন" else "Section", modifier = Modifier.weight(1f))
                                TutionTextField(designation, { designation = it }, label = if (bn) "পদবী" else "Designation", modifier = Modifier.weight(1f))
                            }
                            TutionTextField(phone, { phone = it; errorMsg = null }, label = if (bn) "ফোন (+880)" else "Phone (+880)", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                            TutionTextField(batchName, { batchName = it }, label = if (bn) "ব্যাচের নাম" else "Default Batch Name", modifier = Modifier.fillMaxWidth())
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                TutionTextField(batchTime, { batchTime = it }, label = if (bn) "ব্যাচ সময়" else "Batch Time", modifier = Modifier.weight(1f))
                                TutionTextField(batchSchedule, { batchSchedule = it }, label = if (bn) "দিনসমূহ" else "Schedule Days", modifier = Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                TutionTextField(email, { email = it }, label = if (bn) "ইমেইল" else "Email", modifier = Modifier.weight(1f))
                                TutionTextField(experience, { experience = it }, label = if (bn) "অভিজ্ঞতা" else "Experience", modifier = Modifier.weight(1f))
                            }
                            TutionTextField(address, { address = it }, label = if (bn) "ঠিকানা" else "Address", modifier = Modifier.fillMaxWidth())
                            TutionTextField(notes, { notes = it }, label = if (bn) "নোট" else "Notes", singleLine = false, maxLines = 2, modifier = Modifier.fillMaxWidth())
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        TutionOutlineButton(
                            text = if (bn) "পিছনে" else "Back",
                            onClick = { lastStep = step; step = 0 },
                            modifier = Modifier.weight(1f)
                        )
                        GradientPrimaryButton(
                            text = if (bn) "পরবর্তী ধাপ" else "Continue",
                            trailingIcon = TutionIcons.ChevronRight,
                            onClick = {
                                if (fullName.trim().isEmpty()) {
                                    errorMsg = if (bn) "দয়া করে আপনার পূর্ণ নাম লিখুন।" else "Please enter your full name."
                                    return@GradientPrimaryButton
                                }
                                if (phone.filter { it.isDigit() }.length > 3 && !PhoneUtils.isValid(phone)) {
                                    errorMsg = if (bn) "সঠিক ফোন নম্বর দিন (+880 1XXXXXXXXX)।" else "Enter a valid phone number (+880 1XXXXXXXXX)."
                                    return@GradientPrimaryButton
                                }
                                lastStep = step
                                step = 2
                            },
                            modifier = Modifier.weight(1.5f),
                            testTag = "onboarding_next_academy"
                        )
                    }
                    Spacer(Modifier.height(24.dp))
                }

                else -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        PremiumIconBadge(TutionIcons.Building, c.teal, c.tealSoft, size = 44.dp, cornerRadius = 14.dp)
                        Text(
                            if (bn) "একাডেমি প্রোফাইল (ঐচ্ছিক)" else "Academy Profile (Optional)",
                            style = MaterialTheme.typography.headlineSmall
                        )
                    }
                    Text(
                        text = if (bn) "আপনি স্বতন্ত্র শিক্ষক হলে এই ধাপ এড়িয়ে যেতে পারেন। পরে প্রোফাইল থেকেও যোগ করা যাবে।"
                        else "Skip if you teach independently. You can add or edit academy details anytime from Profile.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.mutedText
                    )

                    SoftCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            PersonAvatar(name = academyName.ifBlank { "AC" }, photoPath = academyLogo, size = 64.dp)
                            TutionOutlineButton(
                                text = if (bn) "লোগো আপলোড" else "Upload Logo",
                                leadingIcon = TutionIcons.Camera,
                                height = 46.dp,
                                onClick = { academyLogoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                            )
                        }
                    }

                    SoftCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            TutionTextField(academyName, { academyName = it }, label = if (bn) "একাডেমির নাম" else "Academy / Coaching Name", modifier = Modifier.fillMaxWidth())
                            TutionTextField(oath, { oath = it }, label = if (bn) "মূলমন্ত্র / শপথ" else "Oath / Motto", modifier = Modifier.fillMaxWidth())
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                TutionTextField(established, { established = it }, label = if (bn) "প্রতিষ্ঠিত সন" else "Est. Since", modifier = Modifier.weight(1f))
                                TutionTextField(mentorName, { mentorName = it }, label = if (bn) "মেন্টরের নাম" else "Mentor Name", modifier = Modifier.weight(1f))
                            }
                            TutionTextField(location, { location = it }, label = if (bn) "অবস্থান" else "Location", modifier = Modifier.fillMaxWidth())
                            TutionTextField(academyPhone, { academyPhone = it }, label = if (bn) "একাডেমি ফোন" else "Academy Phone", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                        }
                    }

                    val teacher = TeacherProfile(
                        fullName = fullName.trim(),
                        photoPath = photoPath,
                        qualification = qualification.trim(),
                        primarySubject = primarySubject.trim(),
                        additionalSubjects = additionalSubjects.trim(),
                        teachingSection = section.trim(),
                        phone = if (phone.filter { it.isDigit() }.length > 3) PhoneUtils.normalize(phone) else "",
                        batchName = batchName.trim(),
                        batchTime = batchTime.trim(),
                        batchSchedule = batchSchedule.trim(),
                        email = email.trim(),
                        address = address.trim(),
                        experience = experience.trim(),
                        designation = designation.trim(),
                        notes = notes.trim()
                    )

                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        TutionOutlineButton(
                            text = if (bn) "এড়িয়ে যান" else "Skip for Now",
                            onClick = { onComplete(teacher, null) },
                            modifier = Modifier.weight(1f),
                            testTag = "onboarding_skip_academy"
                        )
                        GradientPrimaryButton(
                            text = if (bn) "শুরু করুন" else "Finish Setup",
                            leadingIcon = TutionIcons.CheckCircle,
                            onClick = {
                                val academy = if (academyName.isNotBlank()) AcademyProfile(
                                    academyName = academyName.trim(),
                                    logoPath = academyLogo,
                                    oathOrMotto = oath.trim(),
                                    establishedSince = established.trim(),
                                    location = location.trim(),
                                    phone = academyPhone.trim(),
                                    mentorName = mentorName.trim()
                                ) else null
                                onComplete(teacher, academy)
                            },
                            modifier = Modifier.weight(1.4f),
                            testTag = "onboarding_finish"
                        )
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun FeatureBullet(
    icon: ImageVector,
    tint: Color,
    softBg: Color,
    title: String,
    subtitle: String
) {
    SoftCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PremiumIconBadge(icon = icon, tint = tint, containerStart = softBg, size = 44.dp, cornerRadius = 14.dp)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TutionTheme.colors.mutedText)
            }
        }
    }
}
