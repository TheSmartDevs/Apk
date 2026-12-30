package com.example.ui.screens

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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Shield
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
import com.example.R
import com.example.ui.components.PremiumIconBadge
import com.example.ui.theme.DisplaySerifFamily
import com.example.ui.theme.LedgerTheme
import com.example.ui.theme.MonoFamily

private const val DEV_EMAIL = "abirxdhackz.info.me@gmail.com"
private const val DEV_PHONE_DISPLAY = "+880 1963 818285"
private const val DEV_PHONE_DIAL = "+8801963818285"
private const val DEV_LOCATION = "Khalilpur Bazar, Faridpur Sadar, Faridpur, Dhaka Division, Bangladesh"

private data class SocialProfile(
    val name: String,
    val handle: String,
    val url: String,
    @param:DrawableRes val iconRes: Int,
    val brandBrush: Brush,
    val testTag: String
)

private val SocialProfiles = listOf(
    SocialProfile(
        name = "GitHub",
        handle = "@abirxdhack",
        url = "https://github.com/abirxdhack",
        iconRes = R.drawable.ic_social_github,
        brandBrush = Brush.linearGradient(listOf(Color(0xFF24292F), Color(0xFF3E4651))),
        testTag = "social_github"
    ),
    SocialProfile(
        name = "Facebook",
        handle = "@abirxdhackz",
        url = "https://facebook.com/abirxdhackz",
        iconRes = R.drawable.ic_social_facebook,
        brandBrush = Brush.linearGradient(listOf(Color(0xFF1877F2), Color(0xFF0C58BD))),
        testTag = "social_facebook"
    ),
    SocialProfile(
        name = "Instagram",
        handle = "@abirxdhackz",
        url = "https://instagram.com/abirxdhackz",
        iconRes = R.drawable.ic_social_instagram,
        brandBrush = Brush.linearGradient(
            listOf(Color(0xFFF58529), Color(0xFFDD2A7B), Color(0xFF8134AF))
        ),
        testTag = "social_instagram"
    ),
    SocialProfile(
        name = "X (Twitter)",
        handle = "@abirxdhacks",
        url = "https://x.com/abirxdhacks",
        iconRes = R.drawable.ic_social_x,
        brandBrush = Brush.linearGradient(listOf(Color(0xFF0F1419), Color(0xFF272C30))),
        testTag = "social_x"
    ),
    SocialProfile(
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
fun AboutCreditsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val bannerPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_about_banner_1798627024722)
    } else null
    val photoPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_developer_abir)
    } else null
    val logoPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_official_logo)
    } else null

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = { Text("Developer & About") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("about_credits_list"),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // === 1. HERO DEVELOPER PORTFOLIO CARD WITH OVERLAPPING CIRCULAR AVATAR ===
            item {
                Surface(
                    shape = RoundedCornerShape(32.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, LedgerTheme.colors.cardBorder),
                    shadowElevation = if (LedgerTheme.colors.isDark) 0.dp else 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Layered editorial backdrop with circular portrait peeking gracefully over bottom edge
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 56.dp)
                                    .aspectRatio(16f / 7.8f)
                                    .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                            ) {
                                AsyncImage(
                                    model = R.drawable.img_about_banner_1798627024722,
                                    contentDescription = "Quiet study desk banner",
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
                                                    Color.Black.copy(alpha = 0.08f),
                                                    Color.Black.copy(alpha = 0.32f)
                                                )
                                            )
                                        )
                                )
                            }

                            // Premium Circular Profile Avatar with gradient halo & soft shadow
                            val avatarInteraction = remember { MutableInteractionSource() }
                            val avatarPressed by avatarInteraction.collectIsPressedAsState()
                            val avatarScale by animateFloatAsState(
                                targetValue = if (avatarPressed) 0.96f else 1f,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "avatar_scale"
                            )
                            Box(
                                modifier = Modifier
                                    .graphicsLayer {
                                        scaleX = avatarScale
                                        scaleY = avatarScale
                                    }
                                    .size(134.dp)
                                    .shadow(
                                        elevation = 14.dp,
                                        shape = CircleShape,
                                        ambientColor = LedgerTheme.colors.heroStart,
                                        spotColor = LedgerTheme.colors.heroStart
                                    )
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                LedgerTheme.colors.coral,
                                                LedgerTheme.colors.heroStart,
                                                LedgerTheme.colors.coral
                                            )
                                        )
                                    )
                                    .clickable(
                                        interactionSource = avatarInteraction,
                                        indication = null,
                                        onClick = {}
                                    )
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

                        // Name, Flag, Designation & Identity Pills
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
                        ) {
                            Text(
                                text = "DEVELOPER PROFILE",
                                fontFamily = MonoFamily,
                                fontSize = 10.sp,
                                letterSpacing = 1.4.sp,
                                color = LedgerTheme.colors.goldAccent
                            )
                            Text(
                                text = "Abir Arafat Chawdhury 🇧🇩",
                                fontFamily = DisplaySerifFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 27.sp,
                                lineHeight = 32.sp,
                                letterSpacing = (-0.6).sp,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.testTag("developer_name_text")
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IdentityPill(
                                    icon = Icons.Rounded.Code,
                                    text = "Student Developer",
                                    containerColor = LedgerTheme.colors.successContainer,
                                    contentColor = LedgerTheme.colors.onSuccessContainer
                                )
                                IdentityPill(
                                    icon = Icons.Rounded.Psychology,
                                    text = "Introvert Personality",
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(Modifier.height(4.dp))

                            // Richly highlighted personal biography
                            val primaryHighlight = MaterialTheme.colorScheme.primary
                            val goldHighlight = LedgerTheme.colors.warning
                            val bioAnnotated = buildAnnotatedString {
                                append("I'm ")
                                withStyle(SpanStyle(color = primaryHighlight, fontWeight = FontWeight.Bold)) {
                                    append("Abir Arafat Chawdhury")
                                }
                                append(", a visionary entrepreneur and tech enthusiast leading the charge as ")
                                withStyle(SpanStyle(color = goldHighlight, fontWeight = FontWeight.Bold)) {
                                    append("CEO and Founder")
                                }
                                append(" of ")
                                withStyle(SpanStyle(color = primaryHighlight, fontWeight = FontWeight.SemiBold)) {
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
                                withStyle(SpanStyle(color = primaryHighlight, fontWeight = FontWeight.SemiBold)) {
                                    append("passion for coding")
                                }
                                append(" fuels my mission to create smarter, cutting-edge solutions that redefine the digital landscape.")
                            }

                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, LedgerTheme.colors.hairline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = bioAnnotated,
                                    style = MaterialTheme.typography.bodyMedium,
                                    lineHeight = 22.sp,
                                    color = LedgerTheme.colors.mutedText,
                                    textAlign = TextAlign.Start,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                }
            }

            // === 2. GET IN TOUCH SECTION (INTERACTIVE NATIVE ACTIONS) ===
            item {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, LedgerTheme.colors.cardBorder),
                    shadowElevation = if (LedgerTheme.colors.isDark) 0.dp else 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Get In Touch",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Tap email, phone, or address for direct action",
                                style = MaterialTheme.typography.bodySmall,
                                color = LedgerTheme.colors.mutedText
                            )
                        }

                        ContactActionRow(
                            icon = Icons.Rounded.Email,
                            label = "Email",
                            value = DEV_EMAIL,
                            tintBg = LedgerTheme.colors.successContainer,
                            tintFg = MaterialTheme.colorScheme.primary,
                            testTag = "contact_email_row",
                            onClick = {
                                launchSafeIntent(
                                    context,
                                    Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$DEV_EMAIL")),
                                    "No email app found"
                                )
                            }
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(LedgerTheme.colors.hairline)
                        )

                        ContactActionRow(
                            icon = Icons.Rounded.Phone,
                            label = "Phone",
                            value = DEV_PHONE_DISPLAY,
                            tintBg = LedgerTheme.colors.warningContainer,
                            tintFg = LedgerTheme.colors.warning,
                            testTag = "contact_phone_row",
                            onClick = {
                                launchSafeIntent(
                                    context,
                                    Intent(Intent.ACTION_DIAL, Uri.parse("tel:$DEV_PHONE_DIAL")),
                                    "Unable to open phone dialer"
                                )
                            }
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(LedgerTheme.colors.hairline)
                        )

                        ContactActionRow(
                            icon = Icons.Rounded.LocationOn,
                            label = "Location",
                            value = DEV_LOCATION,
                            tintBg = LedgerTheme.colors.infoContainer,
                            tintFg = LedgerTheme.colors.info,
                            testTag = "contact_location_row",
                            onClick = {
                                val geoUri = Uri.parse("geo:0,0?q=${Uri.encode(DEV_LOCATION)}")
                                launchSafeIntent(
                                    context,
                                    Intent(Intent.ACTION_VIEW, geoUri),
                                    "Unable to open maps"
                                )
                            }
                        )
                    }
                }
            }

            // === 3. SOCIAL MEDIA PROFILES SECTION ===
            item {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, LedgerTheme.colors.cardBorder),
                    shadowElevation = if (LedgerTheme.colors.isDark) 0.dp else 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Social Profiles",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Connect across platforms and community channels",
                                style = MaterialTheme.typography.bodySmall,
                                color = LedgerTheme.colors.mutedText
                            )
                        }

                        SocialProfiles.forEach { profile ->
                            SocialProfileTile(
                                profile = profile,
                                onClick = {
                                    launchSafeIntent(
                                        context,
                                        Intent(Intent.ACTION_VIEW, Uri.parse(profile.url)),
                                        "Unable to open ${profile.name}"
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // === 4. APP BRANDING & ENGINEERING PRINCIPLES ===
            item {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, LedgerTheme.colors.cardBorder),
                    shadowElevation = if (LedgerTheme.colors.isDark) 0.dp else 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color(0xFF010105),
                                border = BorderStroke(1.dp, LedgerTheme.colors.hairline),
                                modifier = Modifier
                                    .size(58.dp)
                                    .testTag("about_official_logo")
                            ) {
                                AsyncImage(
                                    model = R.drawable.img_official_logo,
                                    contentDescription = "Official Tutor Pay logo",
                                    placeholder = logoPreview,
                                    error = logoPreview,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Column {
                                Text(
                                    text = "Tutor Pay",
                                    fontFamily = DisplaySerifFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 25.sp,
                                    letterSpacing = (-0.6).sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "VERSION 1.0 · OFFLINE-FIRST EDITION",
                                    fontFamily = MonoFamily,
                                    fontSize = 10.sp,
                                    letterSpacing = 0.9.sp,
                                    color = LedgerTheme.colors.mutedText
                                )
                            }
                        }

                        PrincipleRow(
                            icon = Icons.Rounded.Loop,
                            title = "Continuous Cross-Month Engine",
                            subtitle = "Exact half-day integer math ensures cycles never reset at month-end."
                        )
                        PrincipleRow(
                            icon = Icons.Rounded.Shield,
                            title = "Offline-First SQLite Storage",
                            subtitle = "Persistent Room database with JSON backup, restore, and CSV export."
                        )
                        PrincipleRow(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "Honest Financial PDF Reporting",
                            subtitle = "Incomplete cycles stay clearly separated from fully payable cycles."
                        )

                        Text(
                            text = "“Built thoughtfully in quiet hours — where clean math, calm design, and dependable software speak louder than noise.”",
                            style = MaterialTheme.typography.bodySmall,
                            fontStyle = FontStyle.Italic,
                            color = LedgerTheme.colors.mutedText,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun IdentityPill(
    icon: ImageVector,
    text: String,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(14.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = contentColor
            )
        }
    }
}

@Composable
private fun ContactActionRow(
    icon: ImageVector,
    label: String,
    value: String,
    tintBg: Color,
    tintFg: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.985f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "contact_press"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            )
            .padding(vertical = 8.dp, horizontal = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PremiumIconBadge(
            icon = icon,
            tint = tintFg,
            containerStart = tintBg,
            size = 44.dp,
            cornerRadius = 15.dp,
            iconSize = 21.dp
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label.uppercase(),
                fontFamily = MonoFamily,
                fontSize = 10.sp,
                letterSpacing = 0.8.sp,
                color = LedgerTheme.colors.mutedText
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = "Open $label",
            tint = LedgerTheme.colors.mutedText,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SocialProfileTile(
    profile: SocialProfile,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.975f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "social_press_${profile.name}"
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, LedgerTheme.colors.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(22.dp))
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            )
            .testTag(profile.testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(profile.brandBrush),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(profile.iconRes),
                    contentDescription = "${profile.name} logo",
                    tint = Color.Unspecified,
                    modifier = Modifier.size(21.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = profile.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = profile.handle,
                    fontFamily = MonoFamily,
                    fontSize = 11.sp,
                    color = LedgerTheme.colors.mutedText
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = "Visit ${profile.name}",
                tint = LedgerTheme.colors.mutedText,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun PrincipleRow(icon: ImageVector, title: String, subtitle: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        PremiumIconBadge(
            icon = icon,
            tint = LedgerTheme.colors.coralText,
            containerStart = LedgerTheme.colors.coralContainer,
            size = 38.dp,
            cornerRadius = 13.dp,
            iconSize = 19.dp
        )
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = LedgerTheme.colors.mutedText)
        }
    }
}

private fun launchSafeIntent(context: Context, intent: Intent, fallbackMessage: String) {
    runCatching {
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(context, fallbackMessage, Toast.LENGTH_SHORT).show()
    }
}
