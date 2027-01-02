package com.abirxdhack.lexora.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContactMail
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import com.abirxdhack.lexora.BuildConfig
import com.abirxdhack.lexora.R
import com.abirxdhack.lexora.data.DatabaseStats
import com.abirxdhack.lexora.ui.components.LexoraCompanionFooter
import com.abirxdhack.lexora.ui.theme.LexoraEmerald
import com.abirxdhack.lexora.ui.theme.LexoraPurple
import com.abirxdhack.lexora.ui.theme.LexoraPurpleBright
import com.abirxdhack.lexora.ui.theme.LocalLexoraMeta

private data class DeveloperLinkItem(
    val label: String,
    val subtitle: String,
    val url: String,
    @DrawableRes val iconRes: Int,
    val badgeBackground: Color?,
    val iconPaddingDp: Int,
    val testTag: String,
)

@Composable
fun DeveloperProfileScreen(
    stats: DatabaseStats,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val meta = LocalLexoraMeta.current

    val email = stringResource(R.string.dev_profile_email)
    val phone = stringResource(R.string.dev_profile_phone)
    val githubUrl = stringResource(R.string.dev_profile_github_url)
    val youtubeUrl = stringResource(R.string.dev_profile_youtube_url)
    val facebookUrl = stringResource(R.string.dev_profile_facebook_url)
    val xUrl = stringResource(R.string.dev_profile_x_url)
    val linkedinUrl = stringResource(R.string.dev_profile_linkedin_url)
    val websiteUrl = stringResource(R.string.dev_profile_website_url)
    val bioText = stringResource(R.string.dev_profile_bio)

    fun launchIntent(intent: Intent, failureMessage: String) {
        runCatching {
            if (context !is Activity) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            Toast.makeText(context, failureMessage, Toast.LENGTH_SHORT).show()
        }
    }

    fun openExternalUrl(url: String) {
        launchIntent(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)),
            "Unable to open link on this device",
        )
    }

    fun openEmailClient(address: String) {
        launchIntent(
            Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$address")),
            "No email app available on this device",
        )
    }

    fun openPhoneDialer(number: String) {
        launchIntent(
            Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")),
            "No dialer app available on this device",
        )
    }

    val socialLinks = listOf(
        DeveloperLinkItem(
            label = "GitHub",
            subtitle = githubUrl,
            url = githubUrl,
            iconRes = R.drawable.ic_brand_github,
            badgeBackground = Color(0xFF181717),
            iconPaddingDp = 9,
            testTag = "dev_github_link",
        ),
        DeveloperLinkItem(
            label = "YouTube",
            subtitle = youtubeUrl,
            url = youtubeUrl,
            iconRes = R.drawable.ic_brand_youtube,
            badgeBackground = null,
            iconPaddingDp = 5,
            testTag = "dev_youtube_link",
        ),
        DeveloperLinkItem(
            label = "Facebook",
            subtitle = facebookUrl,
            url = facebookUrl,
            iconRes = R.drawable.ic_brand_facebook,
            badgeBackground = null,
            iconPaddingDp = 6,
            testTag = "dev_facebook_link",
        ),
        DeveloperLinkItem(
            label = "X (Twitter)",
            subtitle = xUrl,
            url = xUrl,
            iconRes = R.drawable.ic_brand_x,
            badgeBackground = Color(0xFF0F1419),
            iconPaddingDp = 9,
            testTag = "dev_x_link",
        ),
        DeveloperLinkItem(
            label = "LinkedIn",
            subtitle = linkedinUrl,
            url = linkedinUrl,
            iconRes = R.drawable.ic_brand_linkedin,
            badgeBackground = null,
            iconPaddingDp = 6,
            testTag = "dev_linkedin_link",
        ),
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Atmospheric Profile Hero Header
        item(key = "dev_header") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            0.0f to meta.headerTop,
                            0.60f to meta.headerMid,
                            1.0f to meta.headerBottom,
                        )
                    ),
                contentAlignment = Alignment.TopCenter,
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                (if (meta.isDark) LexoraPurpleBright else LexoraPurple).copy(
                                    alpha = if (meta.isDark) 0.22f else 0.14f
                                ),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.85f, size.height * 0.18f),
                            radius = size.width * 0.65f,
                        ),
                        center = Offset(size.width * 0.85f, size.height * 0.18f),
                        radius = size.width * 0.65f,
                    )
                }

                Column(
                    modifier = Modifier
                        .statusBarsPadding()
                        .widthIn(max = 840.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("dev_profile_back_button")
                                .clip(CircleShape)
                                .clickable(onClick = onBack)
                                .padding(4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Surface(
                                modifier = Modifier.size(38.dp),
                                shape = CircleShape,
                                color = meta.circleButtonBg,
                                border = BorderStroke(1.dp, meta.circleButtonBorder),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = stringResource(R.string.detail_back),
                                        tint = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.dev_profile_title),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = stringResource(R.string.dev_profile_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Real Developer Photograph in Circular Frame with Purple Halo
                    Box(
                        modifier = Modifier
                            .size(126.dp)
                            .shadow(
                                elevation = if (meta.isDark) 16.dp else 14.dp,
                                shape = CircleShape,
                                ambientColor = LexoraPurple.copy(alpha = 0.35f),
                                spotColor = LexoraPurpleBright.copy(alpha = 0.38f),
                            )
                            .border(
                                width = 3.dp,
                                brush = Brush.linearGradient(
                                    listOf(MaterialTheme.colorScheme.primary, LexoraPurpleBright)
                                ),
                                shape = CircleShape,
                            )
                            .padding(4.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.dev_profile_photo),
                            contentDescription = "${stringResource(R.string.dev_profile_name)} photograph",
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.TopCenter,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .testTag("dev_profile_avatar"),
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.dev_profile_name),
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Spacer(modifier = Modifier.width(7.dp))
                        VerifiedDeveloperBadge(
                            size = 23.dp,
                            modifier = Modifier.testTag("dev_profile_verified_badge"),
                        )
                    }

                    Spacer(modifier = Modifier.height(7.dp))

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = meta.chipSurface,
                        border = BorderStroke(1.dp, meta.chipBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = stringResource(R.string.dev_profile_role_label),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = meta.chipText,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }

        // Biography Card with inline Bangladesh national flag immediately after the biography text
        item(key = "dev_bio") {
            ProfileSectionCard(
                title = "Biography",
                icon = Icons.Rounded.Badge,
                iconTint = if (meta.isDark) LexoraPurpleBright else LexoraPurple,
                iconBadgeBg = if (meta.isDark) Color(0xFF281D4B) else Color(0xFFEDE7FE),
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .padding(horizontal = 16.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = meta.softLavender,
                    border = BorderStroke(1.dp, meta.dividerColor),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    val flagId = "bd_flag"
                    val bioAnnotated = buildAnnotatedString {
                        append(bioText)
                        append(" ")
                        appendInlineContent(flagId, "\uD83C\uDDE7\uD83C\uDDE9")
                    }
                    val inlineContent = mapOf(
                        flagId to InlineTextContent(
                            Placeholder(
                                width = 22.sp,
                                height = 14.sp,
                                placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter,
                            )
                        ) {
                            BangladeshInlineFlag(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("dev_profile_bd_flag"),
                            )
                        }
                    )
                    Text(
                        text = bioAnnotated,
                        inlineContent = inlineContent,
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(14.dp)
                            .testTag("dev_profile_bio_text"),
                    )
                }
            }
        }

        // Direct Contact Information (Email & Phone)
        item(key = "dev_contact") {
            ProfileSectionCard(
                title = "Contact Information",
                icon = Icons.Rounded.ContactMail,
                iconTint = if (meta.isDark) Color(0xFF4ADE80) else LexoraEmerald,
                iconBadgeBg = if (meta.isDark) Color(0xFF0F2F22) else Color(0xFFE3F9EE),
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .padding(horizontal = 16.dp),
            ) {
                ActionContactRow(
                    iconRes = R.drawable.ic_brand_email,
                    badgeBackground = Color(0xFFEA4335),
                    iconPaddingDp = 8,
                    label = "Email",
                    value = email,
                    contentDescription = "Send email to $email",
                    testTag = "dev_email_link",
                    onClick = { openEmailClient(email) },
                )
                HorizontalDivider(
                    color = meta.dividerColor,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
                ActionContactRow(
                    iconRes = R.drawable.ic_brand_phone,
                    badgeBackground = Color(0xFF16A34A),
                    iconPaddingDp = 8,
                    label = "Phone",
                    value = phone,
                    contentDescription = "Call $phone",
                    testTag = "dev_phone_link",
                    onClick = { openPhoneDialer(phone) },
                )
            }
        }

        // Dedicated Personal Website Link Card
        item(key = "dev_website") {
            Surface(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .shadow(
                        elevation = if (meta.isDark) 6.dp else 8.dp,
                        shape = RoundedCornerShape(22.dp),
                        ambientColor = LexoraPurple.copy(alpha = 0.16f),
                        spotColor = LexoraPurple.copy(alpha = 0.18f),
                    )
                    .testTag("dev_website_link")
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { openExternalUrl(websiteUrl) },
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, meta.chipBorder),
                color = Color.Transparent,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(meta.exploreStart, meta.exploreEnd)))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BrandIconBadge(
                        iconRes = R.drawable.ic_brand_website,
                        badgeBackground = MaterialTheme.colorScheme.primary,
                        contentDescription = "Personal Website",
                        iconPaddingDp = 9,
                        sizeDp = 42,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Personal Website",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = websiteUrl,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = meta.circleButtonBg,
                        border = BorderStroke(1.dp, meta.circleButtonBorder),
                        modifier = Modifier.size(34.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Visit Personal Website",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                }
            }
        }

        // Individual Social Media & Developer Profiles
        item(key = "dev_social") {
            ProfileSectionCard(
                title = "Social Profiles",
                icon = Icons.Rounded.Hub,
                iconTint = if (meta.isDark) Color(0xFF60A5FA) else Color(0xFF2563EB),
                iconBadgeBg = if (meta.isDark) Color(0xFF142442) else Color(0xFFE6F0FF),
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .padding(horizontal = 16.dp),
            ) {
                socialLinks.forEachIndexed { index, item ->
                    ActionContactRow(
                        iconRes = item.iconRes,
                        badgeBackground = item.badgeBackground,
                        iconPaddingDp = item.iconPaddingDp,
                        label = item.label,
                        value = item.subtitle,
                        contentDescription = "Open ${item.label}: ${item.url}",
                        testTag = item.testTag,
                        onClick = { openExternalUrl(item.url) },
                    )
                    if (index < socialLinks.lastIndex) {
                        HorizontalDivider(
                            color = meta.dividerColor,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    }
                }
            }
        }

        // App Version & Credits
        item(key = "dev_credits") {
            ProfileSectionCard(
                title = "App Version & Credits",
                icon = Icons.Rounded.WorkspacePremium,
                iconTint = if (meta.isDark) Color(0xFFFBBF24) else Color(0xFFD97706),
                iconBadgeBg = if (meta.isDark) Color(0xFF33250B) else Color(0xFFFEF3C7),
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .padding(horizontal = 16.dp),
            ) {
                CreditRow(Icons.Rounded.Apps, "Application", "${stringResource(R.string.app_name)} v${BuildConfig.VERSION_NAME}")
                CreditRow(Icons.Rounded.Translate, "Language Pair", stringResource(R.string.app_direction))
                CreditRow(Icons.AutoMirrored.Rounded.MenuBook, "Dictionary Entries", String.format("%,d words", stats.dictionaryWordsCount))
                CreditRow(Icons.Rounded.AutoAwesome, "Idioms & Phrasal Verbs", String.format("%,d entries", stats.idiomDbCount))
                CreditRow(Icons.Rounded.Link, "Prepositions", String.format("%,d entries", stats.prepositionsCount))
                CreditRow(
                    Icons.Rounded.Bolt,
                    "Search Engine",
                    if (stats.usingBundledSqlite) "Bundled SQLite + FTS5" else "SQLite + FTS5",
                )
                CreditRow(Icons.Rounded.Layers, "Sources", "Innovative Software, GSCE, Gupta Classes & Curated Datasets")
                CreditRow(Icons.Rounded.FontDownload, "Typography", "Inter & Noto Sans Bengali")
                CreditRow(Icons.Rounded.Code, "Credit", stringResource(R.string.developer_credit))
            }
        }

        item(key = "dev_footer") {
            LexoraCompanionFooter(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .padding(horizontal = 16.dp),
            )
        }
    }
}

@Composable
private fun BangladeshInlineFlag(modifier: Modifier = Modifier) {
    val meta = LocalLexoraMeta.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(3.dp))
            .border(
                width = 0.6.dp,
                color = if (meta.isDark) Color.White.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.14f),
                shape = RoundedCornerShape(3.dp),
            ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(color = Color(0xFF006A4E))
            drawCircle(
                color = Color(0xFFF42A41),
                radius = size.minDimension * 0.31f,
                center = Offset(size.width * 0.45f, size.height * 0.50f),
            )
        }
    }
}

@Composable
private fun BrandIconBadge(
    @DrawableRes iconRes: Int,
    badgeBackground: Color?,
    contentDescription: String?,
    iconPaddingDp: Int = 8,
    sizeDp: Int = 40,
) {
    val meta = LocalLexoraMeta.current
    val borderColor = if (meta.isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = badgeBackground ?: Color.Transparent,
        border = if (badgeBackground != null) BorderStroke(0.75.dp, borderColor) else null,
        modifier = Modifier.size(sizeDp.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(iconPaddingDp.dp),
        ) {
            Image(
                painter = painterResource(id = iconRes),
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun VerifiedDeveloperBadge(
    size: Dp = 23.dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Verified developer" },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val outerR = this.size.minDimension * 0.49f
            val innerR = outerR * 0.80f
            val lobes = 8
            val steps = lobes * 2
            val sealPath = Path().apply {
                for (i in 0 until steps) {
                    val angle = (i * 2.0 * PI / steps) - (PI / 2.0)
                    val r = if (i % 2 == 0) outerR else innerR
                    val x = cx + (cos(angle) * r).toFloat()
                    val y = cy + (sin(angle) * r).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            // Subtle crisp ring glow
            drawPath(
                path = sealPath,
                color = Color(0xFF1D9BF0).copy(alpha = 0.28f),
                style = Stroke(width = 2.6.dp.toPx(), join = StrokeJoin.Round),
            )
            // Official verified blue seal
            drawPath(
                path = sealPath,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF38BDF8), Color(0xFF1D9BF0), Color(0xFF2563EB)),
                    start = Offset(0f, 0f),
                    end = Offset(this.size.width, this.size.height),
                ),
            )
            // Sharp centered white checkmark
            val check = Path().apply {
                moveTo(cx - outerR * 0.34f, cy + outerR * 0.02f)
                lineTo(cx - outerR * 0.09f, cy + outerR * 0.28f)
                lineTo(cx + outerR * 0.36f, cy - outerR * 0.25f)
            }
            drawPath(
                path = check,
                color = Color.White,
                style = Stroke(
                    width = this.size.minDimension * 0.135f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
        }
    }
}

@Composable
private fun ActionContactRow(
    @DrawableRes iconRes: Int,
    badgeBackground: Color?,
    iconPaddingDp: Int,
    label: String,
    value: String,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit,
) {
    val meta = LocalLexoraMeta.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .testTag(testTag)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BrandIconBadge(
            iconRes = iconRes,
            badgeBackground = badgeBackground,
            contentDescription = null,
            iconPaddingDp = iconPaddingDp,
            sizeDp = 40,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
            shape = CircleShape,
            color = meta.softLavender,
            border = BorderStroke(1.dp, meta.dividerColor),
            modifier = Modifier.size(34.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.ArrowOutward,
                    contentDescription = contentDescription,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(17.dp),
                )
            }
        }
    }
}

@Composable
private fun ProfileSectionCard(
    title: String,
    icon: ImageVector,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    iconBadgeBg: Color = LocalLexoraMeta.current.chipSurface,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val meta = LocalLexoraMeta.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (meta.isDark) 5.dp else 8.dp,
                shape = RoundedCornerShape(22.dp),
                ambientColor = LexoraPurple.copy(alpha = if (meta.isDark) 0.16f else 0.08f),
                spotColor = LexoraPurple.copy(alpha = if (meta.isDark) 0.18f else 0.10f),
            ),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, meta.dividerColor),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(11.dp),
                    color = iconBadgeBg,
                    border = BorderStroke(1.dp, iconTint.copy(alpha = if (meta.isDark) 0.28f else 0.18f)),
                    modifier = Modifier.size(34.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun CreditRow(
    icon: ImageVector,
    label: String,
    value: String,
) {
    val meta = LocalLexoraMeta.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = meta.softLavender,
            modifier = Modifier.size(26.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.45f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.55f),
        )
    }
}
