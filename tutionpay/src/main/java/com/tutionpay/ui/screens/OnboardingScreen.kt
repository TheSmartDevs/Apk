package com.tutionpay.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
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
import com.tutionpay.ui.components.PersonAvatar
import com.tutionpay.ui.components.SoftCard
import com.tutionpay.ui.theme.LobsterBrandFamily
import com.tutionpay.ui.theme.TutionTheme

@Composable
fun OnboardingScreen(
    initialLanguage: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    onPickPhoto: (android.net.Uri, String, (String) -> Unit) -> Unit,
    onComplete: (TeacherProfile, AcademyProfile?) -> Unit
) {
    val bn = initialLanguage.isBengali
    var step by remember { mutableIntStateOf(0) } // 0 = welcome, 1 = teacher registration, 2 = optional academy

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

    val c = TutionTheme.colors
    Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
        when (step) {
            0 -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Emerald hero branding banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                        .background(Brush.verticalGradient(listOf(c.heroStart, c.heroEnd)))
                        .statusBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        BrandLogoImage(size = 96.dp)
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "Tution Pay™",
                            fontFamily = LobsterBrandFamily,
                            fontSize = 38.sp,
                            color = c.gold
                        )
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
                    // Language toggle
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
                                    .clickable { onLanguageChange(lang) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                border = androidx.compose.foundation.BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else c.cardBorder)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        label,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    FeatureBullet(
                        if (bn) "সম্পূর্ণ শিক্ষার্থী প্রোফাইল ও কাস্টম ক্যাটাগরি" else "Complete Student Profiles & Custom Categories",
                        if (bn) "ব্যক্তিগত, একাডেমিক, ভর্তি ও ব্যাচের সব তথ্য এক জায়গায়।" else "Personal, academic, admission, guardian & batch records organized."
                    )
                    FeatureBullet(
                        if (bn) "বাস্তব পেমেন্ট ট্র্যাকিং ও রসিদ" else "Real Payment Tracking & Receipts",
                        if (bn) "আংশিক, অগ্রিম ও বকেয়া হিসাব স্বয়ংক্রিয়ভাবে গণনা হয়।" else "Partial, advance, overdue & reversals calculated strictly from records."
                    )
                    FeatureBullet(
                        if (bn) "প্রফেশনাল A4 PDF রিপোর্ট (English / বাংলা)" else "Professional A4 PDF Reports (English / বাংলা)",
                        if (bn) "শিক্ষক ও একাডেমি প্রোফাইলসহ ২-কলামের শিক্ষার্থী ডেটা রিপোর্ট।" else "Signature 2-column Student Data Report plus 9 printable reports."
                    )

                    Spacer(Modifier.height(6.dp))
                    Button(
                        onClick = { step = 1 },
                        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("onboarding_get_started"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text(
                            if (bn) "শিক্ষক রেজিস্ট্রেশন শুরু করুন" else "Set Up Teacher Profile",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }

            1 -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .statusBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (bn) "শিক্ষকের প্রোফাইল" else "Teacher Registration",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = if (bn) "এই তথ্য ড্যাশবোর্ড এবং PDF রিপোর্টে ব্যবহার করা হবে।"
                    else "Your profile personalizes the dashboard and appears on exported PDF reports.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.subtleText
                )

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    PersonAvatar(name = fullName.ifBlank { "T" }, photoPath = photoPath, size = 72.dp)
                    OutlinedButton(
                        onClick = { teacherPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (bn) "ছবি নির্বাচন করুন" else "Upload Photo")
                    }
                }

                errorMsg?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                }

                OutlinedTextField(fullName, { fullName = it; errorMsg = null }, label = { Text(if (bn) "পূর্ণ নাম *" else "Full Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("teacher_name_input"))
                OutlinedTextField(qualification, { qualification = it }, label = { Text(if (bn) "শিক্ষাগত যোগ্যতা" else "Qualification (e.g., B.Sc, Senior Tutor)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(primarySubject, { primarySubject = it }, label = { Text(if (bn) "প্রধান বিষয়" else "Primary Subject (e.g., Mathematics)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(additionalSubjects, { additionalSubjects = it }, label = { Text(if (bn) "অতিরিক্ত বিষয় (ঐচ্ছিক)" else "Additional Subjects (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(section, { section = it }, label = { Text(if (bn) "সেকশন" else "Section") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(designation, { designation = it }, label = { Text(if (bn) "পদবী" else "Designation") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(
                    phone, { phone = it; errorMsg = null },
                    label = { Text(if (bn) "ফোন নম্বর (+880)" else "Phone Number (+880)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(batchName, { batchName = it }, label = { Text(if (bn) "ব্যাচের নাম" else "Default Batch Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(batchTime, { batchTime = it }, label = { Text(if (bn) "ব্যাচ সময়" else "Batch Time") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(batchSchedule, { batchSchedule = it }, label = { Text(if (bn) "দিনসমূহ" else "Schedule Days") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(email, { email = it }, label = { Text(if (bn) "ইমেইল (ঐচ্ছিক)" else "Email (optional)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(experience, { experience = it }, label = { Text(if (bn) "অভিজ্ঞতা" else "Experience") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(address, { address = it }, label = { Text(if (bn) "ঠিকানা (ঐচ্ছিক)" else "Address (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(notes, { notes = it }, label = { Text(if (bn) "নোট (ঐচ্ছিক)" else "Notes (optional)") }, maxLines = 2, modifier = Modifier.fillMaxWidth())

                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { step = 0 }, modifier = Modifier.weight(1f).height(52.dp)) {
                        Text(if (bn) "পিছনে" else "Back")
                    }
                    Button(
                        onClick = {
                            if (fullName.trim().isEmpty()) {
                                errorMsg = if (bn) "দয়া করে আপনার পূর্ণ নাম লিখুন।" else "Please enter your full name."
                                return@Button
                            }
                            if (phone.filter { it.isDigit() }.length > 3 && !PhoneUtils.isValid(phone)) {
                                errorMsg = if (bn) "সঠিক ফোন নম্বর দিন (+880 1XXXXXXXXX)।" else "Enter a valid phone number (+880 1XXXXXXXXX)."
                                return@Button
                            }
                            step = 2
                        },
                        modifier = Modifier.weight(1.5f).height(52.dp).testTag("onboarding_next_academy")
                    ) {
                        Text(if (bn) "পরবর্তী ধাপ" else "Continue")
                    }
                }
            }

            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .statusBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.AccountBalance, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(if (bn) "একাডেমি প্রোফাইল (ঐচ্ছিক)" else "Academy Profile (Optional)", style = MaterialTheme.typography.headlineSmall)
                }
                Text(
                    text = if (bn) "আপনি স্বতন্ত্র শিক্ষক হলে এই ধাপ এড়িয়ে যেতে পারেন। পরে প্রোফাইল থেকেও যোগ করা যাবে।"
                    else "Skip if you teach independently. You can add or edit academy details anytime from Profile.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.subtleText
                )

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    PersonAvatar(name = academyName.ifBlank { "AC" }, photoPath = academyLogo, size = 64.dp)
                    OutlinedButton(
                        onClick = { academyLogoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (bn) "লোগো আপলোড" else "Upload Logo")
                    }
                }

                OutlinedTextField(academyName, { academyName = it }, label = { Text(if (bn) "একাডেমির নাম" else "Academy / Coaching Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(oath, { oath = it }, label = { Text(if (bn) "মূলমন্ত্র / শপথ" else "Oath / Motto") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(established, { established = it }, label = { Text(if (bn) "প্রতিষ্ঠিত সন" else "Est. Since") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(mentorName, { mentorName = it }, label = { Text(if (bn) "মেন্টরের নাম" else "Mentor Name") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(location, { location = it }, label = { Text(if (bn) "অবস্থান" else "Location") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(academyPhone, { academyPhone = it }, label = { Text(if (bn) "একাডেমি ফোন" else "Academy Phone") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())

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

                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { onComplete(teacher, null) },
                        modifier = Modifier.weight(1f).height(52.dp).testTag("onboarding_skip_academy")
                    ) {
                        Text(if (bn) "এড়িয়ে যান" else "Skip for Now")
                    }
                    Button(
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
                        modifier = Modifier.weight(1.4f).height(52.dp).testTag("onboarding_finish")
                    ) {
                        Text(if (bn) "শুরু করুন" else "Finish Setup")
                    }
                }
            }
        }
    }
}

@Composable
private fun FeatureBullet(title: String, subtitle: String) {
    SoftCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp)
            )
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TutionTheme.colors.subtleText)
            }
        }
    }
}
