package com.tutionpay.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.tutionpay.R
import com.tutionpay.ui.components.BrandLogoImage
import com.tutionpay.ui.components.PremiumIconBadge
import com.tutionpay.ui.components.TutionIcons
import com.tutionpay.ui.strings.LocalTutionStrings
import com.tutionpay.ui.theme.BengaliFontFamily
import com.tutionpay.ui.theme.JakartaFontFamily
import com.tutionpay.ui.theme.TutionTheme

// Authentic developer identity preserved directly from completed Tutor Pay (App 1)
private const val DEV_EMAIL = "abirxdhackz.info.me@gmail.com"
private const val DEV_PHONE_DISPLAY = "+880 1963 818285"
private const val DEV_PHONE_DIAL = "+8801963818285"
private const val DEV_LOCATION = "Khalilpur Bazar, Faridpur Sadar, Faridpur, Dhaka Division, Bangladesh"

private data class TpSocialProfile(
    val name: String,
    val handle: String,
    val url: String,
    @param:DrawableRes val iconRes: Int,
    val brandBrush: Brush,
    val testTag: String
)

private val TpSocialProfiles = listOf(
    TpSocialProfile(
        name = "GitHub",
        handle = "@abirxdhack",
        url = "https://github.com/abirxdhack",
        iconRes = R.drawable.ic_social_github,
        brandBrush = Brush.linearGradient(listOf(Color(0xFF24292F), Color(0xFF3E4651))),
        testTag = "social_github"
    ),
    TpSocialProfile(
        name = "Facebook",
        handle = "@abirxdhackz",
        url = "https://facebook.com/abirxdhackz",
        iconRes = R.drawable.ic_social_facebook,
        brandBrush = Brush.linearGradient(listOf(Color(0xFF1877F2), Color(0xFF0C58BD))),
        testTag = "social_facebook"
    ),
    TpSocialProfile(
        name = "Instagram",
        handle = "@abirxdhackz",
        url = "https://instagram.com/abirxdhackz",
        iconRes = R.drawable.ic_social_instagram,
        brandBrush = Brush.linearGradient(listOf(Color(0xFFF58529), Color(0xFFDD2A7B), Color(0xFF8134AF))),
        testTag = "social_instagram"
    ),
    TpSocialProfile(
        name = "X (Twitter)",
        handle = "@abirxdhacks",
        url = "https://x.com/abirxdhacks",
        iconRes = R.drawable.ic_social_x,
        brandBrush = Brush.linearGradient(listOf(Color(0xFF0F1419), Color(0xFF272C30))),
        testTag = "social_x"
    ),
    TpSocialProfile(
        name = "YouTube",
        handle = "@abirxdhackz",
        url = "https://youtube.com/@abirxdhackz",
        iconRes = R.drawable.ic_social_youtube,
        brandBrush = Brush.linearGradient(listOf(Color(0xFFFF0000), Color(0xFFCC0000))),
        testTag = "social_youtube"
    )
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AboutScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val s = LocalTutionStrings.current
    val c = TutionTheme.colors
    val bn = s.isBengali
    val displayFont = if (bn) BengaliFontFamily else JakartaFontFamily
    val emAccent = if (c.isDark) c.emeraldAccent else MaterialTheme.colorScheme.primary

    val bannerPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_tp_about_banner) else null
    val photoPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_developer_abir) else null

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = {
                    Text(
                        text = s.aboutApp,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("about_back_btn")) {
                        Icon(TutionIcons.ArrowLeft, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("about_screen_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // === 1. HERO DEVELOPER PORTFOLIO CARD WITH OVERLAPPING CIRCULAR AVATAR ===
            item {
                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, c.gold.copy(alpha = if (c.isDark) 0.42f else 0.55f)),
                    shadowElevation = if (c.isDark) 0.dp else 5.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 56.dp)
                                    .aspectRatio(16f / 7.8f)
                                    .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                            ) {
                                AsyncImage(
                                    model = R.drawable.img_tp_about_banner,
                                    contentDescription = "Developer study banner",
                                    placeholder = bannerPreview,
                                    error = bannerPreview,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(
                                                    c.heroStart.copy(alpha = 0.16f),
                                                    c.heroEnd.copy(alpha = 0.52f)
                                                )
                                            )
                                        )
                                )
                            }

                            val avatarInteraction = remember { MutableInteractionSource() }
                            val avatarPressed by avatarInteraction.collectIsPressedAsState()
                            val avatarScale by animateFloatAsState(
                                targetValue = if (avatarPressed) 0.96f else 1f,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "about_avatar_scale"
                            )
                            Box(
                                modifier = Modifier
                                    .graphicsLayer { scaleX = avatarScale; scaleY = avatarScale }
                                    .size(132.dp)
                                    .shadow(
                                        elevation = 14.dp,
                                        shape = CircleShape,
                                        ambientColor = c.heroStart,
                                        spotColor = c.heroStart
                                    )
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(listOf(c.gold, c.heroStart, c.gold))
                                    )
                                    .clickable(interactionSource = avatarInteraction, indication = null, onClick = {})
                                    .padding(4.dp)
                                    .testTag("developer_avatar_circle"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .border(3.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                        .padding(2.dp)
                                        .clip(CircleShape)
                                ) {
                                    AsyncImage(
                                        model = R.drawable.img_developer_abir,
                                        contentDescription = "Abir Arafat Chawdhury portrait",
                                        placeholder = photoPreview,
                                        error = photoPreview,
                                        contentScale = ContentScale.Crop,
                                        alignment = Alignment.Center,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
                        ) {
                            Text(
                                text = s.developerProfileLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JakartaFontFamily,
                                    letterSpacing = 1.4.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = c.goldText
                            )
                            Text(
                                text = "Abir Arafat Chawdhury 🇧🇩",
                                fontFamily = displayFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 26.sp,
                                lineHeight = 32.sp,
                                letterSpacing = (-0.5).sp,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.testTag("developer_name_text")
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AboutIdentityPill(TutionIcons.Edit, "Student Developer", c.emeraldContainer, emAccent)
                                AboutIdentityPill(TutionIcons.User, "Introvert Personality", c.sandSurface, c.mutedText)
                            }

                            Spacer(Modifier.height(2.dp))

                            val bioAnnotated = buildAnnotatedString {
                                append("I'm ")
                                withStyle(SpanStyle(color = emAccent, fontWeight = FontWeight.Bold)) {
                                    append("Abir Arafat Chawdhury")
                                }
                                append(", a visionary entrepreneur and tech enthusiast leading the charge as ")
                                withStyle(SpanStyle(color = c.goldText, fontWeight = FontWeight.Bold)) {
                                    append("CEO and Founder")
                                }
                                append(" of ")
                                withStyle(SpanStyle(color = emAccent, fontWeight = FontWeight.SemiBold)) {
                                    append("Abir X Official Community")
                                }
                                append(". I craft innovative web projects and bring clients' visions to life through freelancing on ")
                                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)) {
                                    append("Upwork")
                                }
                                append(" and ")
                                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)) {
                                    append("Fiverr")
                                }
                                append(". My ")
                                withStyle(SpanStyle(color = emAccent, fontWeight = FontWeight.SemiBold)) {
                                    append("passion for coding")
                                }
                                append(" fuels my mission to create smarter, cutting-edge solutions that redefine the digital landscape.")
                            }

                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = if (c.isDark) c.sandSurface.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, c.hairline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = bioAnnotated,
                                    style = MaterialTheme.typography.bodyMedium,
                                    lineHeight = 22.sp,
                                    color = c.mutedText,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                }
            }

            // === 2. GET IN TOUCH SECTION ===
            item {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, c.cardBorder),
                    shadowElevation = if (c.isDark) 0.dp else 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(s.getInTouch, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                            Text(s.getInTouchSub, style = MaterialTheme.typography.bodySmall, color = c.mutedText)
                        }

                        AboutContactRow(
                            icon = TutionIcons.Message,
                            label = if (bn) "ইমেইল" else "EMAIL",
                            value = DEV_EMAIL,
                            tintBg = c.emeraldContainer,
                            tintFg = emAccent,
                            testTag = "contact_email_row"
                        ) {
                            launchSafeIntent(context, Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$DEV_EMAIL")), "No email app found")
                        }

                        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(c.hairline))

                        AboutContactRow(
                            icon = TutionIcons.Phone,
                            label = if (bn) "ফোন" else "PHONE",
                            value = DEV_PHONE_DISPLAY,
                            tintBg = c.goldContainer,
                            tintFg = c.goldText,
                            testTag = "contact_phone_row"
                        ) {
                            launchSafeIntent(context, Intent(Intent.ACTION_DIAL, Uri.parse("tel:$DEV_PHONE_DIAL")), "Unable to open dialer")
                        }

                        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(c.hairline))

                        AboutContactRow(
                            icon = TutionIcons.Building,
                            label = if (bn) "ঠিকানা" else "LOCATION",
                            value = DEV_LOCATION,
                            tintBg = c.upcomingSoft,
                            tintFg = c.upcoming,
                            testTag = "contact_location_row"
                        ) {
                            launchSafeIntent(context, Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${Uri.encode(DEV_LOCATION)}")), "Unable to open maps")
                        }
                    }
                }
            }

            // === 3. SOCIAL MEDIA PROFILES SECTION ===
            item {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, c.cardBorder),
                    shadowElevation = if (c.isDark) 0.dp else 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(s.socialProfiles, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                            Text(s.socialProfilesSub, style = MaterialTheme.typography.bodySmall, color = c.mutedText)
                        }
                        TpSocialProfiles.forEach { profile ->
                            TpSocialProfileTile(profile) {
                                launchSafeIntent(context, Intent(Intent.ACTION_VIEW, Uri.parse(profile.url)), "Unable to open ${profile.name}")
                            }
                        }
                    }
                }
            }

            // === 4. TUTION PAY BRANDING, VERSION, PRINCIPLES & COPYRIGHT ===
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(if (c.isDark) 0.dp else 4.dp, RoundedCornerShape(28.dp), ambientColor = c.heroStart.copy(alpha = 0.16f))
                        .clip(RoundedCornerShape(28.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    c.heroStart.copy(alpha = if (c.isDark) 0.22f else 0.06f),
                                    MaterialTheme.colorScheme.surface
                                )
                            )
                        )
                        .border(1.dp, c.gold.copy(alpha = if (c.isDark) 0.40f else 0.50f), RoundedCornerShape(28.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            BrandLogoImage(size = 60.dp)
                            Column {
                                Text(
                                    text = "Tution Pay™",
                                    fontFamily = JakartaFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 24.sp,
                                    letterSpacing = (-0.6).sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "VERSION 1.0 · OFFLINE-FIRST TEACHER EDITION",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JakartaFontFamily,
                                        fontSize = 10.sp,
                                        letterSpacing = 0.8.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = c.goldText
                                )
                            }
                        }

                        Text(
                            text = if (bn) {
                                "শিক্ষক, প্রাইভেট টিউটর, কোচিং শিক্ষক ও একাডেমির জন্য একাধিক ব্যাচ, শিক্ষার্থী প্রোফাইল, উপস্থিতি, টিউশন ফি ও দ্বিভাষিক PDF রিপোর্ট ব্যবস্থাপনার আধুনিক অফলাইন সমাধান।"
                            } else {
                                "Complete offline tuition-business management for teachers, private tutors, coaching instructors, and academies — built for multiple batches, students, fees, attendance, and bilingual PDF reports."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = c.mutedText
                        )

                        AboutPrincipleRow(
                            TutionIcons.GraduationCap,
                            if (bn) "একাধিক ব্যাচ ও শিক্ষার্থী ব্যবস্থাপনা" else "Multi-Batch & Student Hub",
                            if (bn) "ব্যাচ সময়সূচি, ভর্তি তথ্য, শ্রেণি ও বিষয় এক জায়গায়।" else "Organize schedules, admissions, classes, and subjects effortlessly."
                        )
                        AboutPrincipleRow(
                            TutionIcons.CheckCircle,
                            if (bn) "সম্পূর্ণ অফলাইন ও গোপনীয়" else "Offline-First Room Database",
                            if (bn) "JSON ব্যাকআপ, রিস্টোর ও CSV রপ্তানিসহ আপনার সব তথ্য ডিভাইসেই সুরক্ষিত।" else "Your records stay private on device with JSON backup, restore & CSV export."
                        )
                        AboutPrincipleRow(
                            TutionIcons.FilePdf,
                            if (bn) "ইংরেজি ও বাংলা PDF রিপোর্ট" else "Bilingual Student Data PDFs",
                            if (bn) "অ্যাপের ভাষা অপরিবর্তিত রেখেই যে কোনো ভাষায় প্রিন্টযোগ্য A4 রিপোর্ট।" else "Generate polished A4 student reports and receipts in English or বাংলা."
                        )

                        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(c.hairline))

                        Text(
                            text = "“Built thoughtfully in quiet hours — where clean math, calm design, and dependable software speak louder than noise.”",
                            style = MaterialTheme.typography.bodySmall,
                            fontStyle = FontStyle.Italic,
                            color = c.mutedText,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = "© 2026 Tution Pay · Developed by Abir Arafat Chawdhury",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = emAccent,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun AboutIdentityPill(icon: ImageVector, text: String, bg: Color, fg: Color) {
    Surface(shape = RoundedCornerShape(999.dp), color = bg) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(14.dp))
            Text(text, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = fg)
        }
    }
}

@Composable
private fun AboutContactRow(
    icon: ImageVector,
    label: String,
    value: String,
    tintBg: Color,
    tintFg: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val c = TutionTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PremiumIconBadge(icon = icon, tint = tintFg, containerStart = tintBg, size = 44.dp, cornerRadius = 15.dp, iconSize = 20.dp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.8.sp), color = c.mutedText)
            Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurface)
        }
        Icon(TutionIcons.ChevronRight, contentDescription = null, tint = c.mutedText, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun TpSocialProfileTile(profile: TpSocialProfile, onClick: () -> Unit) {
    val c = TutionTheme.colors
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (c.isDark) c.sandSurface.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, c.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag(profile.testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(44.dp).clip(CircleShape).background(profile.brandBrush),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(profile.iconRes),
                    contentDescription = "${profile.name} icon",
                    tint = Color.Unspecified,
                    modifier = Modifier.size(21.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(profile.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                Text(profile.handle, style = MaterialTheme.typography.labelSmall, color = c.mutedText)
            }
            Icon(TutionIcons.ChevronRight, contentDescription = "Open ${profile.name}", tint = c.mutedText, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun AboutPrincipleRow(icon: ImageVector, title: String, subtitle: String) {
    val c = TutionTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        PremiumIconBadge(
            icon = icon,
            tint = if (c.isDark) c.emeraldAccent else MaterialTheme.colorScheme.primary,
            containerStart = c.emeraldContainer,
            size = 38.dp,
            cornerRadius = 13.dp,
            iconSize = 19.dp
        )
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.mutedText)
        }
    }
}

private fun launchSafeIntent(context: Context, intent: Intent, fallbackMessage: String) {
    runCatching { context.startActivity(intent) }.onFailure {
        Toast.makeText(context, fallbackMessage, Toast.LENGTH_SHORT).show()
    }
}
