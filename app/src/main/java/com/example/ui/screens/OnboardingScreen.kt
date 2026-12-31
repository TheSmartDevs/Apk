package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.AcademicClassOptions
import com.example.domain.AppLanguage
import com.example.domain.LedgerDate
import com.example.domain.PhoneUtils
import com.example.domain.UserProfile
import com.example.ui.components.BirthDateCalendarCard
import com.example.ui.components.BirthDateCalendarDialog
import com.example.ui.i18n.LocalStrings
import com.example.ui.i18n.localizedClassOption
import com.example.ui.i18n.localizedDateLong
import com.example.ui.i18n.localizedDigits
import com.example.ui.motion.MotionSystem
import com.example.ui.motion.SuccessPulseBadge
import com.example.ui.motion.pressScaleClickable
import com.example.ui.motion.rememberReducedMotion
import com.example.ui.theme.JakartaFontFamily
import com.example.ui.theme.LedgerTheme
import com.example.ui.theme.NotoSansBengaliFontFamily
import kotlinx.coroutines.delay
import java.io.File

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
 * 5-Step Premium First-Time Registration Experience:
 * 0. Welcome
 * 1. Personal Info (Full Name + BD +880 Phone + optional Profile Picture)
 * 2. Academic Info (Selectable Class cards)
 * 3. Custom Date of Birth Calendar + Year Picker
 * 4. Review & Complete -> Celebration State -> Dashboard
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
    val lang = strings.language
    val isDark = LedgerTheme.colors.isDark
    val reducedMotion = rememberReducedMotion()
    val today = remember { LedgerDate.today() }

    var step by remember { mutableIntStateOf(0) }
    var movingForward by remember { mutableStateOf(true) }
    var showCelebration by remember { mutableStateOf(false) }

    var fullName by remember { mutableStateOf("") }
    var phoneInput by remember { mutableStateOf("") }
    var academicClass by remember { mutableStateOf("") }
    var dobDate by remember { mutableStateOf<LedgerDate?>(null) }
    var avatarPath by remember { mutableStateOf<String?>(null) }

    var nameError by remember { mutableStateOf<String?>(null) }
    var phoneError by remember { mutableStateOf<String?>(null) }
    var classError by remember { mutableStateOf<String?>(null) }
    var dobError by remember { mutableStateOf<String?>(null) }

    fun goToStep(target: Int) {
        val clamped = target.coerceIn(0, 4)
        movingForward = clamped >= step
        step = clamped
    }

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

    BackHandler(enabled = step > 0 && !showCelebration) {
        goToStep(step - 1)
    }

    val builtProfile = remember(fullName, phoneInput, academicClass, dobDate, avatarPath) {
        UserProfile(
            fullName = fullName.trim(),
            phoneNumber = PhoneUtils.normalize(phoneInput),
            academicClass = academicClass.trim(),
            dateOfBirthEpochDay = dobDate?.epochDay,
            avatarPath = avatarPath
        )
    }

    // Celebrate briefly then complete registration smoothly into Dashboard
    LaunchedEffect(showCelebration) {
        if (showCelebration) {
            delay(if (reducedMotion) 450L else 1350L)
            onCompleteRegistration(builtProfile)
        }
    }

    val logoPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_official_logo)
    } else null

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Atmospheric gradient glow
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .background(
                    Brush.verticalGradient(
                        if (isDark) {
                            listOf(
                                LedgerTheme.colors.heroStart.copy(alpha = 0.62f),
                                LedgerTheme.colors.coral.copy(alpha = 0.12f),
                                Color.Transparent
                            )
                        } else {
                            listOf(
                                LedgerTheme.colors.goldAccent.copy(alpha = 0.24f),
                                LedgerTheme.colors.coral.copy(alpha = 0.08f),
                                Color.Transparent
                            )
                        }
                    )
                )
        )

        if (showCelebration) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SuccessPulseBadge(size = 92.dp)
                Spacer(Modifier.height(18.dp))
                val greetingName = builtProfile.firstName.ifBlank { strings.welcomeFallback }
                Text(
                    text = if (lang == AppLanguage.BANGLA) {
                        "${strings.allSetPrefix} $greetingName!"
                    } else {
                        "${strings.allSetPrefix} $greetingName! 🎉"
                    },
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("onboarding_success_title")
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = strings.allSetSub,
                    style = MaterialTheme.typography.bodyLarge,
                    color = LedgerTheme.colors.mutedText,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                // Top chrome: Back / Logo + Progress Dots + EN/বাংলা toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (step > 0) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, LedgerTheme.colors.cardBorder),
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .pressScaleClickable(pressedScale = 0.92f) { goToStep(step - 1) }
                                .testTag("onboarding_back_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = strings.back,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(13.dp),
                                color = Color(0xFF060B18),
                                border = BorderStroke(1.dp, LedgerTheme.colors.goldAccent.copy(alpha = 0.5f)),
                                shadowElevation = 6.dp,
                                modifier = Modifier.size(44.dp)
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
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.ExtraBold)) {
                                        append("Tutor ")
                                    }
                                    withStyle(SpanStyle(color = LedgerTheme.colors.goldText, fontWeight = FontWeight.ExtraBold)) {
                                        append("Pay")
                                    }
                                },
                                fontFamily = JakartaFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 20.sp,
                                letterSpacing = (-0.5).sp
                            )
                        }
                    }

                    // Step indicator pill (steps 1..4 show progress bar)
                    if (step > 0) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            for (s in 1..4) {
                                val active = s == step
                                val done = s < step
                                val widthFrac by animateFloatAsState(
                                    targetValue = if (active) 1f else 0.35f,
                                    animationSpec = tween(MotionSystem.DURATION_STANDARD),
                                    label = "step_dot_$s"
                                )
                                Box(
                                    modifier = Modifier
                                        .width((10 + 18 * widthFrac).dp)
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                active -> LedgerTheme.colors.coral
                                                done -> LedgerTheme.colors.success
                                                else -> LedgerTheme.colors.sandTrack
                                            }
                                        )
                                )
                            }
                        }
                    }

                    // Language switch pill
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, LedgerTheme.colors.cardBorder),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .pressScaleClickable(pressedScale = 0.94f) {
                                onSelectLanguage(
                                    if (currentLanguage == AppLanguage.ENGLISH) AppLanguage.BANGLA else AppLanguage.ENGLISH
                                )
                            }
                            .testTag("onboarding_lang_toggle")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                            Text(
                                text = if (currentLanguage == AppLanguage.ENGLISH) "বাংলা" else "EN",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = if (currentLanguage == AppLanguage.ENGLISH) NotoSansBengaliFontFamily else JakartaFontFamily
                                ),
                                color = LedgerTheme.colors.coralText
                            )
                        }
                    }
                }

                // Animated step content
                AnimatedContent(
                    targetState = step,
                    transitionSpec = { MotionSystem.stepTransition(movingForward, reducedMotion) },
                    modifier = Modifier.weight(1f),
                    label = "onboarding_steps"
                ) { activeStep ->
                    when (activeStep) {
                        0 -> WelcomeStepContent(
                            onStart = { goToStep(1) },
                            logoPreview = logoPreview
                        )

                        1 -> PersonalInfoStepContent(
                            fullName = fullName,
                            onFullNameChange = {
                                fullName = it
                                if (nameError != null && it.trim().length >= 2) nameError = null
                            },
                            phoneInput = phoneInput,
                            onPhoneChange = {
                                phoneInput = it
                                if (phoneError != null && PhoneUtils.isValid(it)) phoneError = null
                            },
                            previewProfile = builtProfile,
                            nameError = nameError,
                            phoneError = phoneError,
                            onPickPhoto = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onRemovePhoto = { avatarPath = null },
                            onContinue = {
                                val cleanName = fullName.trim()
                                nameError = if (cleanName.length < 2) strings.fullNameError else null
                                phoneError = if (!PhoneUtils.isValid(phoneInput)) strings.phoneError else null
                                if (nameError == null && phoneError == null) {
                                    goToStep(2)
                                }
                            }
                        )

                        2 -> AcademicInfoStepContent(
                            selectedClass = academicClass,
                            errorText = classError,
                            onSelectClass = {
                                academicClass = it
                                classError = null
                            },
                            onContinue = {
                                if (academicClass.isBlank()) {
                                    classError = strings.classError
                                } else {
                                    goToStep(3)
                                }
                            }
                        )

                        3 -> BirthDateStepContent(
                            selectedDate = dobDate,
                            errorText = dobError,
                            onDateSelected = { picked ->
                                dobDate = picked
                                dobError = null
                            },
                            onClearDate = { dobDate = null },
                            onContinue = {
                                val chosen = dobDate
                                if (chosen == null || chosen.epochDay > today.epochDay) {
                                    dobError = strings.dobError
                                } else {
                                    goToStep(4)
                                }
                            }
                        )

                        else -> ReviewProfileStepContent(
                            profile = builtProfile,
                            onEditPersonal = { goToStep(1) },
                            onEditAcademic = { goToStep(2) },
                            onEditDob = { goToStep(3) },
                            onCreateProfile = {
                                val isValid = builtProfile.fullName.length >= 2 &&
                                    PhoneUtils.isValid(builtProfile.phoneNumber) &&
                                    builtProfile.academicClass.isNotBlank() &&
                                    builtProfile.dateOfBirthEpochDay != null &&
                                    builtProfile.dateOfBirthEpochDay <= today.epochDay
                                if (isValid) {
                                    showCelebration = true
                                } else {
                                    goToStep(1)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeStepContent(
    onStart: () -> Unit,
    logoPreview: androidx.compose.ui.graphics.painter.Painter?
) {
    val strings = LocalStrings.current
    val isDark = LedgerTheme.colors.isDark
    val reducedMotion = rememberReducedMotion()
    val floatTransition = rememberInfiniteTransition(label = "welcome_float")
    val floatY by floatTransition.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float_y"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(Modifier.height(12.dp))

        // Hero floating brand emblem
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(168.dp)
                    .graphicsLayer {
                        translationY = if (reducedMotion) 0f else floatY
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(168.dp)
                        .clip(RoundedCornerShape(44.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    LedgerTheme.colors.heroStart.copy(alpha = if (isDark) 0.9f else 0.14f),
                                    LedgerTheme.colors.coral.copy(alpha = if (isDark) 0.3f else 0.14f)
                                )
                            )
                        )
                        .border(
                            1.5.dp,
                            LedgerTheme.colors.goldAccent.copy(alpha = 0.5f),
                            RoundedCornerShape(44.dp)
                        )
                )
                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = Color(0xFF060B18),
                    shadowElevation = 18.dp,
                    border = BorderStroke(2.dp, LedgerTheme.colors.goldAccent.copy(alpha = 0.65f)),
                    modifier = Modifier.size(120.dp)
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
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = strings.stepWelcomeTitle,
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("onboarding_title")
                )
                Text(
                    text = strings.stepWelcomeSub,
                    style = MaterialTheme.typography.bodyLarge,
                    color = LedgerTheme.colors.mutedText,
                    textAlign = TextAlign.Center
                )
            }

            // Feature highlight pills
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 6.dp)
            ) {
                WelcomePill(text = "A4 PDF", accent = LedgerTheme.colors.success)
                WelcomePill(text = "EN / বাংলা", accent = LedgerTheme.colors.goldText)
                WelcomePill(text = "Offline", accent = LedgerTheme.colors.coralText)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 36.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PrimaryCoralButton(
                label = strings.getStarted,
                onClick = onStart,
                testTag = "onboarding_get_started"
            )
            Text(
                text = strings.privateOnDeviceNote,
                style = MaterialTheme.typography.bodySmall,
                color = LedgerTheme.colors.mutedText,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun WelcomePill(text: String, accent: Color) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = accent,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun PersonalInfoStepContent(
    fullName: String,
    onFullNameChange: (String) -> Unit,
    phoneInput: String,
    onPhoneChange: (String) -> Unit,
    previewProfile: UserProfile,
    nameError: String?,
    phoneError: String?,
    onPickPhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    onContinue: () -> Unit
) {
    val strings = LocalStrings.current
    val focusManager = LocalFocusManager.current
    val isDark = LedgerTheme.colors.isDark

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        StepHeader(
            title = strings.stepPersonalTitle,
            subtitle = strings.stepPersonalSub
        )

        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, LedgerTheme.colors.cardBorder),
            shadowElevation = if (isDark) 0.dp else 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Optional Avatar Picker
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .pressScaleClickable(pressedScale = 0.94f, onClick = onPickPhoto)
                            .testTag("profile_avatar_picker")
                    ) {
                        UserProfileAvatar(
                            profile = previewProfile,
                            overrideNameForInitials = fullName,
                            size = 88.dp,
                            borderWidth = 3.dp,
                            borderColor = LedgerTheme.colors.coral
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(LedgerTheme.colors.coralBrush)
                                .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = strings.uploadPhoto,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = onPickPhoto) {
                            Text(
                                text = if (previewProfile.avatarPath != null) strings.changePhoto else strings.uploadPhoto,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        if (previewProfile.avatarPath != null) {
                            TextButton(onClick = onRemovePhoto) {
                                Text(
                                    text = strings.removePhoto,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        } else {
                            Text(
                                text = "• ${strings.photoOptional}",
                                style = MaterialTheme.typography.bodySmall,
                                color = LedgerTheme.colors.mutedText
                            )
                        }
                    }
                }

                // Full Name
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    RequiredFieldLabel(strings.fullNameLabel)
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = onFullNameChange,
                        placeholder = { Text(strings.fullNameHint) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = LedgerTheme.colors.coralText)
                        },
                        singleLine = true,
                        isError = nameError != null,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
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

                // Phone Number (+880 BD support)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    RequiredFieldLabel(strings.phoneLabel)
                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = onPhoneChange,
                        placeholder = { Text("+880 1701-234567") },
                        leadingIcon = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 12.dp, end = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Phone,
                                    contentDescription = null,
                                    tint = LedgerTheme.colors.success,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "🇧🇩",
                                    fontSize = 15.sp
                                )
                            }
                        },
                        singleLine = true,
                        isError = phoneError != null,
                        supportingText = {
                            Text(
                                text = phoneError ?: strings.phoneHelper,
                                color = if (phoneError != null) MaterialTheme.colorScheme.error else LedgerTheme.colors.mutedText,
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = {
                            focusManager.clearFocus()
                            onContinue()
                        }),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LedgerTheme.colors.coral,
                            unfocusedBorderColor = LedgerTheme.colors.cardBorder,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_phone_input")
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        PrimaryCoralButton(
            label = strings.continueBtn,
            onClick = {
                focusManager.clearFocus()
                onContinue()
            },
            testTag = "onboarding_step1_continue"
        )
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun AcademicInfoStepContent(
    selectedClass: String,
    errorText: String?,
    onSelectClass: (String) -> Unit,
    onContinue: () -> Unit
) {
    val strings = LocalStrings.current
    val lang = strings.language

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        StepHeader(
            title = strings.stepAcademicTitle,
            subtitle = strings.stepAcademicSub
        )

        // Responsive 2-column selectable class cards (no plain dropdown!)
        val rows = remember { AcademicClassOptions.chunked(2) }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            rows.forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { option ->
                        val isSelected = selectedClass == option
                        val bg by animateColorAsState(
                            targetValue = if (isSelected) LedgerTheme.colors.coralContainer
                            else MaterialTheme.colorScheme.surface,
                            animationSpec = tween(180),
                            label = "cls_bg_$option"
                        )
                        val borderColor by animateColorAsState(
                            targetValue = if (isSelected) LedgerTheme.colors.coral
                            else LedgerTheme.colors.cardBorder,
                            animationSpec = tween(180),
                            label = "cls_bd_$option"
                        )
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = bg,
                            border = BorderStroke(if (isSelected) 1.6.dp else 1.dp, borderColor),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 56.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .pressScaleClickable(pressedScale = 0.96f) { onSelectClass(option) }
                                .testTag("class_option_${option.lowercase().replace(" ", "_")}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = localizedClassOption(option, lang),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold
                                    ),
                                    color = if (isSelected) LedgerTheme.colors.coralText else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = LedgerTheme.colors.coralText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        AnimatedVisibility(visible = errorText != null) {
            Text(
                text = errorText.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag("profile_class_error")
            )
        }

        Spacer(Modifier.height(4.dp))
        PrimaryCoralButton(
            label = strings.continueBtn,
            onClick = onContinue,
            testTag = "onboarding_step2_continue"
        )
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun BirthDateStepContent(
    selectedDate: LedgerDate?,
    errorText: String?,
    onDateSelected: (LedgerDate) -> Unit,
    onClearDate: () -> Unit,
    onContinue: () -> Unit
) {
    val strings = LocalStrings.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        StepHeader(
            title = strings.stepDobTitle,
            subtitle = strings.stepDobSub
        )

        BirthDateCalendarCard(
            selectedDate = selectedDate,
            onDateSelected = onDateSelected
        )

        AnimatedVisibility(visible = errorText != null) {
            Text(
                text = errorText.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag("profile_dob_error")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectedDate != null) {
                OutlinedButton(
                    onClick = onClearDate,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, LedgerTheme.colors.cardBorder),
                    modifier = Modifier.height(56.dp)
                ) {
                    Text(strings.changeDate, style = MaterialTheme.typography.labelLarge)
                }
            }
            PrimaryCoralButton(
                label = strings.confirmAndContinue,
                onClick = onContinue,
                modifier = Modifier.weight(1f),
                testTag = "onboarding_step3_continue"
            )
        }
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun ReviewProfileStepContent(
    profile: UserProfile,
    onEditPersonal: () -> Unit,
    onEditAcademic: () -> Unit,
    onEditDob: () -> Unit,
    onCreateProfile: () -> Unit
) {
    val strings = LocalStrings.current
    val lang = strings.language
    val isDark = LedgerTheme.colors.isDark

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        StepHeader(
            title = strings.stepReviewTitle,
            subtitle = strings.stepReviewSub
        )

        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, LedgerTheme.colors.cardBorder),
            shadowElevation = if (isDark) 0.dp else 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    UserProfileAvatar(
                        profile = profile,
                        size = 72.dp,
                        borderWidth = 2.5.dp,
                        borderColor = LedgerTheme.colors.goldAccent
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = profile.fullName.ifBlank { strings.notProvided },
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (profile.academicClass.isNotBlank()) localizedClassOption(profile.academicClass, lang) else strings.notProvided,
                            style = MaterialTheme.typography.labelLarge,
                            color = LedgerTheme.colors.coralText
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(LedgerTheme.colors.cardBorder)
                )

                ReviewRow(
                    icon = Icons.Rounded.Person,
                    label = strings.fullNameLabel,
                    value = profile.fullName.ifBlank { strings.notProvided },
                    tint = LedgerTheme.colors.coralText,
                    onEdit = onEditPersonal
                )
                ReviewRow(
                    icon = Icons.Rounded.Phone,
                    label = strings.phoneLabel,
                    value = profile.formattedPhone.ifBlank { strings.notProvided },
                    tint = LedgerTheme.colors.success,
                    onEdit = onEditPersonal
                )
                ReviewRow(
                    icon = Icons.Rounded.School,
                    label = strings.classLabel,
                    value = if (profile.academicClass.isNotBlank()) localizedClassOption(profile.academicClass, lang) else strings.notProvided,
                    tint = LedgerTheme.colors.info,
                    onEdit = onEditAcademic
                )
                ReviewRow(
                    icon = Icons.Rounded.CalendarMonth,
                    label = strings.dobLabel,
                    value = profile.dateOfBirthEpochDay?.let {
                        localizedDateLong(LedgerDate.fromEpochDay(it), lang)
                    } ?: strings.notProvided,
                    tint = LedgerTheme.colors.goldText,
                    onEdit = onEditDob
                )
            }
        }

        Spacer(Modifier.height(4.dp))
        PrimaryCoralButton(
            label = strings.createMyProfile,
            onClick = onCreateProfile,
            testTag = "profile_submit_button"
        )
        Text(
            text = strings.privateOnDeviceNote,
            style = MaterialTheme.typography.bodySmall,
            color = LedgerTheme.colors.mutedText,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun ReviewRow(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color,
    onEdit: () -> Unit
) {
    val strings = LocalStrings.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tint.copy(alpha = 0.13f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = LedgerTheme.colors.mutedText
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        IconButton(onClick = onEdit) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = "${strings.edit} $label",
                tint = LedgerTheme.colors.mutedText,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun StepHeader(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyLarge,
            color = LedgerTheme.colors.mutedText
        )
    }
}

@Composable
private fun PrimaryCoralButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = ""
) {
    Box(
        modifier = modifier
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
            .pressScaleClickable(pressedScale = 0.97f, rippleColor = Color.White.copy(alpha = 0.25f), onClick = onClick)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = label,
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

/**
 * Full-screen Edit Profile destination accessible from Settings and the Dashboard avatar.
 * Now includes Student Phone Number (+880) and uses the custom branded BirthDateCalendarDialog.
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
    val strings = LocalStrings.current
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = {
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
                            contentDescription = strings.back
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
    var phoneInput by remember(initialProfile) { mutableStateOf(initialProfile.formattedPhone.ifBlank { initialProfile.phoneNumber }) }
    var academicClass by remember(initialProfile) { mutableStateOf(initialProfile.academicClass) }
    var dobEpochDay by remember(initialProfile) { mutableStateOf(initialProfile.dateOfBirthEpochDay) }
    var avatarPath by remember(initialProfile) { mutableStateOf(initialProfile.avatarPath) }

    var nameError by remember { mutableStateOf<String?>(null) }
    var phoneError by remember { mutableStateOf<String?>(null) }
    var classError by remember { mutableStateOf<String?>(null) }
    var dobError by remember { mutableStateOf<String?>(null) }

    var showClassSheet by remember { mutableStateOf(false) }
    var showDateDialog by remember { mutableStateOf(false) }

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
        val cleanPhone = phoneInput.trim()
        val dob = dobEpochDay

        nameError = if (cleanName.length < 2) strings.fullNameError else null
        phoneError = if (cleanPhone.isNotEmpty() && !PhoneUtils.isValid(cleanPhone)) strings.phoneError else null
        classError = if (cleanClass.isBlank()) strings.classError else null
        dobError = if (dob == null || dob > todayEpochDay) strings.dobError else null

        if (nameError == null && phoneError == null && classError == null && dobError == null && dob != null) {
            onSubmit(
                UserProfile(
                    fullName = cleanName,
                    phoneNumber = PhoneUtils.normalize(cleanPhone),
                    academicClass = cleanClass,
                    dateOfBirthEpochDay = dob,
                    avatarPath = avatarPath
                )
            )
        }
    }

    val previewProfile = UserProfile(
        fullName = fullName,
        phoneNumber = phoneInput,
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
                    .pressScaleClickable(pressedScale = 0.94f) {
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
                        contentDescription = strings.uploadPhoto,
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

        // 2. Full Name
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
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        // 3. Phone Number (+880 BD support)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = strings.phoneLabel,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            OutlinedTextField(
                value = phoneInput,
                onValueChange = {
                    phoneInput = it
                    if (phoneError != null) phoneError = null
                },
                placeholder = { Text("+880 1701-234567") },
                leadingIcon = {
                    Icon(Icons.Rounded.Phone, contentDescription = null, tint = LedgerTheme.colors.success)
                },
                singleLine = true,
                isError = phoneError != null,
                supportingText = {
                    Text(
                        text = phoneError ?: strings.phoneHelper,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (phoneError != null) MaterialTheme.colorScheme.error else LedgerTheme.colors.mutedText
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LedgerTheme.colors.coral,
                    unfocusedBorderColor = LedgerTheme.colors.cardBorder,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_phone_input")
            )
        }

        // 4. Academic Class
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
                    .pressScaleClickable(pressedScale = 0.985f) { showClassSheet = true }
                    .testTag("profile_class_picker")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.School, contentDescription = null, tint = LedgerTheme.colors.info)
                    Text(
                        text = if (academicClass.isBlank()) strings.classHint else localizedClassOption(academicClass, lang),
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (academicClass.isBlank()) LedgerTheme.colors.mutedText else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = LedgerTheme.colors.mutedText)
                }
            }
            AnimatedVisibility(visible = classError != null) {
                Text(text = classError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        }

        // 5. Date of Birth (Custom Branded Calendar)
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
                    .pressScaleClickable(pressedScale = 0.985f) { showDateDialog = true }
                    .testTag("profile_dob_picker")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = LedgerTheme.colors.goldText)
                    Text(
                        text = dobEpochDay?.let { localizedDateLong(LedgerDate.fromEpochDay(it), lang) } ?: strings.dobHint,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (dobEpochDay == null) LedgerTheme.colors.mutedText else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = LedgerTheme.colors.mutedText)
                }
            }
            AnimatedVisibility(visible = dobError != null) {
                Text(text = dobError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        }

        Spacer(Modifier.height(4.dp))
        PrimaryCoralButton(
            label = submitLabel,
            onClick = ::validateAndSubmit,
            testTag = "profile_submit_button"
        )
    }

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
                                .clip(RoundedCornerShape(16.dp))
                                .pressScaleClickable(pressedScale = 0.97f) {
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

    if (showDateDialog) {
        BirthDateCalendarDialog(
            initialDate = dobEpochDay?.let { LedgerDate.fromEpochDay(it) },
            onConfirm = { picked ->
                dobEpochDay = picked.epochDay
                dobError = null
                showDateDialog = false
            },
            onDismiss = { showDateDialog = false }
        )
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
