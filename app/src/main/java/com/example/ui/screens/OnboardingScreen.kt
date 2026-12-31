package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.AcademicClassOptions
import com.example.domain.AppLanguage
import com.example.domain.LedgerDate
import com.example.domain.UserProfile
import com.example.ui.i18n.LocalStrings
import com.example.ui.i18n.localizedClassOption
import com.example.ui.i18n.localizedDigits
import com.example.ui.theme.JakartaFontFamily
import com.example.ui.theme.LedgerTheme
import com.example.ui.theme.ManropeFontFamily
import com.example.ui.theme.NotoSansBengaliFontFamily
import java.io.File
import java.util.Calendar
import java.util.TimeZone

/**
 * Reusable circular avatar rendering the user's chosen photo or a crisp branded initials monogram.
 */
@Composable
fun UserProfileAvatar(
    profile: UserProfile,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
    overrideNameForInitials: String? = null,
    borderColor: Color = LedgerTheme.colors.goldAccent.copy(alpha = 0.7f),
    borderWidth: Dp = 1.5.dp
) {
    val hasPhoto = !profile.avatarPath.isNullOrBlank() && File(profile.avatarPath).exists()
    val initials = if (overrideNameForInitials != null) {
        overrideNameForInitials.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "TP" }
    } else {
        profile.initials
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(LedgerTheme.colors.heroStart, LedgerTheme.colors.coral)
                )
            )
            .border(borderWidth, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (hasPhoto) {
            AsyncImage(
                model = File(profile.avatarPath!!),
                contentDescription = "${profile.fullName.ifBlank { "User" }} profile photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initials,
                fontFamily = JakartaFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = (size.value * 0.36f).sp,
                color = Color.White,
                letterSpacing = 0.5.sp
            )
        }
    }
}

/**
 * First-time onboarding & registration screen shown ONLY before initial profile setup is complete.
 */
@Composable
fun OnboardingScreen(
    currentLanguage: AppLanguage = AppLanguage.ENGLISH,
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onPickPhoto: (Uri, (String?) -> Unit) -> Unit,
    onCompleteRegistration: (UserProfile) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val isDark = LedgerTheme.colors.isDark
    val logoPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_official_logo)
    } else null

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Subtle atmospheric brand glow behind header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .background(
                    Brush.verticalGradient(
                        if (isDark) {
                            listOf(
                                LedgerTheme.colors.heroStart.copy(alpha = 0.55f),
                                LedgerTheme.colors.coral.copy(alpha = 0.10f),
                                Color.Transparent
                            )
                        } else {
                            listOf(
                                LedgerTheme.colors.goldAccent.copy(alpha = 0.22f),
                                LedgerTheme.colors.coral.copy(alpha = 0.08f),
                                Color.Transparent
                            )
                        }
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Brand header matching demo image + quick EN/বাংলা switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF060B18),
                        border = BorderStroke(1.dp, LedgerTheme.colors.goldAccent.copy(alpha = 0.45f)),
                        shadowElevation = 6.dp,
                        modifier = Modifier.size(48.dp)
                    ) {
                        AsyncImage(
                            model = R.drawable.img_official_logo,
                            contentDescription = "Tutor Pay",
                            placeholder = logoPreview,
                            error = logoPreview,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Column {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.ExtraBold)) {
                                    append("Tutor ")
                                }
                                withStyle(SpanStyle(color = LedgerTheme.colors.goldText, fontWeight = FontWeight.ExtraBold)) {
                                    append("Pay")
                                }
                            },
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = JakartaFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 22.sp,
                                letterSpacing = (-0.5).sp
                            )
                        )
                        Text(
                            text = strings.appTagline,
                            style = MaterialTheme.typography.labelSmall,
                            color = LedgerTheme.colors.mutedText
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, LedgerTheme.colors.cardBorder),
                    modifier = Modifier.clickable {
                        onSelectLanguage(if (currentLanguage == AppLanguage.ENGLISH) AppLanguage.BANGLA else AppLanguage.ENGLISH)
                    }
                ) {
                    Text(
                        text = if (currentLanguage == AppLanguage.ENGLISH) "বাংলা" else "EN",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = if (currentLanguage == AppLanguage.ENGLISH) NotoSansBengaliFontFamily else JakartaFontFamily
                        ),
                        color = LedgerTheme.colors.coralText,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            // Welcoming hero headline
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = strings.onboardingHeading,
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.testTag("onboarding_title")
                )
                Text(
                    text = strings.onboardingSub,
                    style = MaterialTheme.typography.bodyLarge,
                    color = LedgerTheme.colors.mutedText
                )
            }

            // Registration Form Card
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, LedgerTheme.colors.cardBorder),
                shadowElevation = if (isDark) 0.dp else 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                UserProfileFormContent(
                    initialProfile = UserProfile(),
                    submitLabel = strings.getStarted,
                    onPickPhoto = onPickPhoto,
                    onSubmit = onCompleteRegistration,
                    modifier = Modifier.padding(20.dp)
                )
            }

            Text(
                text = "Your profile stays private and saved directly on this device.",
                style = MaterialTheme.typography.bodySmall,
                color = LedgerTheme.colors.mutedText,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = 12.dp)
            )
        }
    }
}

/**
 * Full-screen Edit Profile destination accessible from Settings and the Dashboard avatar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileEditScreen(
    currentProfile: UserProfile,
    onPickPhoto: (Uri, (String?) -> Unit) -> Unit,
    onSave: (UserProfile) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LedgerTheme.colors.isDark
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = {
                    val strings = LocalStrings.current
                    Text(
                        text = strings.editProfileTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, LedgerTheme.colors.cardBorder),
                shadowElevation = if (isDark) 0.dp else 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                val strings = LocalStrings.current
                UserProfileFormContent(
                    initialProfile = currentProfile,
                    submitLabel = strings.saveProfile,
                    onPickPhoto = onPickPhoto,
                    onSubmit = onSave,
                    modifier = Modifier.padding(20.dp)
                )
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UserProfileFormContent(
    initialProfile: UserProfile,
    submitLabel: String,
    onPickPhoto: (Uri, (String?) -> Unit) -> Unit,
    onSubmit: (UserProfile) -> Unit,
    modifier: Modifier = Modifier
) {
    var fullName by remember(initialProfile) { mutableStateOf(initialProfile.fullName) }
    var academicClass by remember(initialProfile) { mutableStateOf(initialProfile.academicClass) }
    var dobEpochDay by remember(initialProfile) { mutableStateOf(initialProfile.dateOfBirthEpochDay) }
    var avatarPath by remember(initialProfile) { mutableStateOf(initialProfile.avatarPath) }

    var nameError by remember { mutableStateOf<String?>(null) }
    var classError by remember { mutableStateOf<String?>(null) }
    var dobError by remember { mutableStateOf<String?>(null) }

    var showClassSheet by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    val strings = LocalStrings.current
    val lang = strings.language
    val todayEpochDay = remember { LedgerDate.today().epochDay }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickPhoto(uri) { savedPath ->
                if (!savedPath.isNullOrBlank()) {
                    avatarPath = savedPath
                }
            }
        }
    }

    fun validateAndSubmit() {
        val cleanName = fullName.trim()
        val cleanClass = academicClass.trim()
        val dob = dobEpochDay

        nameError = when {
            cleanName.isBlank() -> strings.fullNameError
            cleanName.length < 2 -> strings.fullNameError
            else -> null
        }
        classError = if (cleanClass.isBlank()) strings.classError else null
        dobError = when {
            dob == null -> strings.dobError
            dob > todayEpochDay -> strings.dobError
            else -> null
        }

        if (nameError == null && classError == null && dobError == null && dob != null) {
            onSubmit(
                UserProfile(
                    fullName = cleanName,
                    academicClass = cleanClass,
                    dateOfBirthEpochDay = dob,
                    avatarPath = avatarPath
                )
            )
        }
    }

    val previewProfile = UserProfile(
        fullName = fullName,
        academicClass = academicClass,
        dateOfBirthEpochDay = dobEpochDay,
        avatarPath = avatarPath
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. Optional Profile Picture Picker
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .clickable {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                    .testTag("profile_avatar_picker")
            ) {
                UserProfileAvatar(
                    profile = previewProfile,
                    overrideNameForInitials = fullName,
                    size = 96.dp,
                    borderWidth = 3.dp,
                    borderColor = LedgerTheme.colors.coral
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(LedgerTheme.colors.coralBrush)
                        .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = "Choose profile photo",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = strings.photoOptional,
                style = MaterialTheme.typography.labelMedium,
                color = LedgerTheme.colors.mutedText
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, LedgerTheme.colors.cardBorder),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (avatarPath != null) strings.changePhoto else strings.uploadPhoto,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                if (avatarPath != null) {
                    TextButton(
                        onClick = { avatarPath = null },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.removePhoto,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = strings.removePhoto,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        // 2. Full Name (REQUIRED)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            RequiredFieldLabel(strings.fullNameLabel)
            OutlinedTextField(
                value = fullName,
                onValueChange = {
                    fullName = it
                    if (nameError != null) nameError = null
                },
                placeholder = { Text(strings.fullNameHint) },
                leadingIcon = {
                    Icon(Icons.Rounded.Person, contentDescription = null, tint = LedgerTheme.colors.coralText)
                },
                singleLine = true,
                isError = nameError != null,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LedgerTheme.colors.coral,
                    unfocusedBorderColor = LedgerTheme.colors.cardBorder,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_name_input")
            )
            AnimatedVisibility(visible = nameError != null) {
                Text(
                    text = nameError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("profile_name_error")
                )
            }
        }

        // 3. Academic Class (REQUIRED)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            RequiredFieldLabel(strings.classLabel)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (classError != null) MaterialTheme.colorScheme.error else LedgerTheme.colors.cardBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { showClassSheet = true }
                    .testTag("profile_class_picker")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.School,
                        contentDescription = null,
                        tint = LedgerTheme.colors.info
                    )
                    Text(
                        text = if (academicClass.isBlank()) strings.classHint else localizedClassOption(academicClass, lang),
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (academicClass.isBlank()) LedgerTheme.colors.mutedText else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = LedgerTheme.colors.mutedText
                    )
                }
            }
            AnimatedVisibility(visible = classError != null) {
                Text(
                    text = classError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("profile_class_error")
                )
            }
        }

        // 4. Date of Birth (REQUIRED)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            RequiredFieldLabel(strings.dobLabel)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (dobError != null) MaterialTheme.colorScheme.error else LedgerTheme.colors.cardBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { showDatePicker = true }
                    .testTag("profile_dob_picker")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = LedgerTheme.colors.goldText
                    )
                    Text(
                        text = dobEpochDay?.let { LedgerDate.fromEpochDay(it).fullLabel().localizedDigits(lang) } ?: strings.dobHint,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (dobEpochDay == null) LedgerTheme.colors.mutedText else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = LedgerTheme.colors.mutedText
                    )
                }
            }
            AnimatedVisibility(visible = dobError != null) {
                Text(
                    text = dobError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("profile_dob_error")
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        // Coral Gradient Primary CTA
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .shadow(
                    elevation = 10.dp,
                    shape = RoundedCornerShape(999.dp),
                    ambientColor = LedgerTheme.colors.coral,
                    spotColor = LedgerTheme.colors.coral
                )
                .clip(RoundedCornerShape(999.dp))
                .background(LedgerTheme.colors.coralBrush)
                .clickable(onClick = ::validateAndSubmit)
                .testTag("profile_submit_button"),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = submitLabel,
                    fontFamily = JakartaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = Color.White
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }

    // Class Selector Modal Bottom Sheet
    if (showClassSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showClassSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text(
                    text = strings.classLabel,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = strings.classHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = LedgerTheme.colors.mutedText,
                    modifier = Modifier.padding(top = 2.dp, bottom = 14.dp)
                )
                LazyColumn(
                    modifier = Modifier.height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(AcademicClassOptions) { option ->
                        val selected = option == academicClass
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) LedgerTheme.colors.coralContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (selected) LedgerTheme.colors.coral else LedgerTheme.colors.cardBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    academicClass = option
                                    classError = null
                                    showClassSheet = false
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = localizedClassOption(option, lang),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (selected) LedgerTheme.colors.coralText else MaterialTheme.colorScheme.onSurface
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = LedgerTheme.colors.coralText,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Modern Date Picker rejecting future dates
    if (showDatePicker) {
        val todayUtcMillis = remember(todayEpochDay) { todayEpochDay * 86_400_000L }
        val currentSelectionMillis = remember(dobEpochDay) {
            dobEpochDay?.times(86_400_000L)
        }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = currentSelectionMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    return utcTimeMillis <= todayUtcMillis
                }

                override fun isSelectableYear(year: Int): Boolean {
                    return year in 1920..LedgerDate.today().year
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                Button(
                    onClick = {
                        val millis = datePickerState.selectedDateMillis
                        if (millis != null) {
                            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = millis
                            }
                            val picked = LedgerDate(
                                year = cal.get(Calendar.YEAR),
                                month = cal.get(Calendar.MONTH) + 1,
                                day = cal.get(Calendar.DAY_OF_MONTH)
                            )
                            if (picked.epochDay <= todayEpochDay) {
                                dobEpochDay = picked.epochDay
                                dobError = null
                            } else {
                                dobError = strings.dobError
                            }
                        }
                        showDatePicker = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LedgerTheme.colors.coral)
                ) {
                    Text(strings.confirm, color = Color.White, style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(strings.cancel, style = MaterialTheme.typography.labelLarge)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun RequiredFieldLabel(label: String) {
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)) {
                append(label)
            }
            withStyle(SpanStyle(color = LedgerTheme.colors.coralText, fontWeight = FontWeight.Bold)) {
                append(" *")
            }
        },
        style = MaterialTheme.typography.labelLarge
    )
}
