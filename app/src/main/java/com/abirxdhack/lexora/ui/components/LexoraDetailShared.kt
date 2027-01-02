package com.abirxdhack.lexora.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abirxdhack.lexora.R
import com.abirxdhack.lexora.ui.theme.InterFontFamily
import com.abirxdhack.lexora.ui.theme.LexoraGold
import com.abirxdhack.lexora.ui.theme.LexoraPurple
import com.abirxdhack.lexora.ui.theme.LexoraPurpleBright
import com.abirxdhack.lexora.ui.theme.LocalLexoraMeta
import com.abirxdhack.lexora.ui.theme.banglaTextStyle
import java.util.regex.Pattern

/**
 * Atmospheric purple/lavender header matching the Light & Dark Word Details reference.
 */
@Composable
fun LexoraDetailHeader(
    isBookmarked: Boolean,
    onBack: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onToggleBookmark: () -> Unit,
    backTestTag: String,
    copyTestTag: String,
    shareTestTag: String,
    bookmarkTestTag: String,
    modifier: Modifier = Modifier,
    headerContent: @Composable ColumnScope.() -> Unit,
) {
    val meta = LocalLexoraMeta.current
    val isDark = meta.isDark

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    0.0f to meta.headerTop,
                    0.55f to meta.headerMid,
                    1.0f to meta.headerBottom,
                )
            ),
        contentAlignment = Alignment.TopCenter,
    ) {
        // Sweeping ambient violet curves + stylized open-book art on the bottom right
        Canvas(
            modifier = Modifier
                .matchParentSize(),
        ) {
            val w = size.width
            val h = size.height

            // Top-right soft radial aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (isDark) LexoraPurpleBright else LexoraPurple).copy(alpha = if (isDark) 0.24f else 0.16f),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.85f, h * 0.22f),
                    radius = w * 0.65f,
                ),
                center = Offset(w * 0.85f, h * 0.22f),
                radius = w * 0.65f,
            )

            // Subtle ribbon wave behind the open book
            val wavePath = Path().apply {
                moveTo(w * 0.35f, h * 0.92f)
                cubicTo(w * 0.52f, h * 0.62f, w * 0.78f, h * 0.78f, w * 1.05f, h * 0.42f)
                lineTo(w * 1.05f, h)
                lineTo(w * 0.35f, h)
                close()
            }
            drawPath(
                path = wavePath,
                brush = Brush.horizontalGradient(
                    listOf(
                        Color.Transparent,
                        (if (isDark) LexoraPurpleBright else LexoraPurple).copy(alpha = if (isDark) 0.14f else 0.10f),
                    ),
                ),
            )
        }

        // Stylized Open-Book Vector Art positioned cleanly on the bottom-right edge
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 10.dp),
        ) {
            StylizedOpenBookArt(
                size = 108.dp,
                coverPrimary = meta.bookCoverPrimary,
                coverSecondary = meta.bookCoverSecondary,
                pagesColor = meta.bookPages,
                isDark = isDark,
            )
        }

        Column(
            modifier = Modifier
                .statusBarsPadding()
                .widthIn(max = 840.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            // Top Brand & Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HeaderCircleButton(
                    onClick = onBack,
                    contentDescription = stringResource(R.string.detail_back),
                    testTag = backTestTag,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Lexora Mini Brand Lockup
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LexoraMiniBookBadge(size = 32.dp)
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            lineHeight = 19.sp,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = stringResource(R.string.word_detail_dictionary_subtitle),
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.5.sp,
                            lineHeight = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                HeaderCircleButton(
                    onClick = onCopy,
                    contentDescription = stringResource(R.string.detail_copy),
                    testTag = copyTestTag,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(18.dp),
                    )
                }

                HeaderCircleButton(
                    onClick = onShare,
                    contentDescription = stringResource(R.string.detail_share),
                    testTag = shareTestTag,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(18.dp),
                    )
                }

                HeaderCircleButton(
                    onClick = onToggleBookmark,
                    contentDescription = if (isBookmarked) {
                        stringResource(R.string.detail_bookmark_remove)
                    } else {
                        stringResource(R.string.detail_bookmark_add)
                    },
                    testTag = bookmarkTestTag,
                    highlighted = isBookmarked,
                ) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = null,
                        tint = if (isBookmarked) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onBackground
                        },
                        modifier = Modifier.size(19.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 96.dp, bottom = 10.dp),
                content = headerContent,
            )
        }
    }
}

@Composable
private fun HeaderCircleButton(
    onClick: () -> Unit,
    contentDescription: String,
    testTag: String,
    highlighted: Boolean = false,
    content: @Composable () -> Unit,
) {
    val meta = LocalLexoraMeta.current
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .padding(4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.size(38.dp),
            shape = CircleShape,
            color = if (highlighted) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                meta.circleButtonBg
            },
            border = BorderStroke(
                width = 1.dp,
                color = if (highlighted) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                } else {
                    meta.circleButtonBorder
                },
            ),
            shadowElevation = if (meta.isDark) 0.dp else 2.dp,
        ) {
            Box(contentAlignment = Alignment.Center) {
                content()
            }
        }
    }
}

@Composable
fun LexoraMiniBookBadge(
    size: Dp = 32.dp,
    modifier: Modifier = Modifier,
) {
    val meta = LocalLexoraMeta.current
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Left page cover
        val leftCover = Path().apply {
            moveTo(w * 0.12f, h * 0.18f)
            lineTo(w * 0.48f, h * 0.30f)
            lineTo(w * 0.48f, h * 0.86f)
            lineTo(w * 0.12f, h * 0.72f)
            close()
        }
        drawPath(leftCover, color = meta.bookCoverPrimary)

        // Right page cover
        val rightCover = Path().apply {
            moveTo(w * 0.88f, h * 0.18f)
            lineTo(w * 0.52f, h * 0.30f)
            lineTo(w * 0.52f, h * 0.86f)
            lineTo(w * 0.88f, h * 0.72f)
            close()
        }
        drawPath(rightCover, color = meta.bookCoverSecondary)

        // Inner white highlights
        drawLine(
            color = Color.White.copy(alpha = 0.85f),
            start = Offset(w * 0.22f, h * 0.35f),
            end = Offset(w * 0.40f, h * 0.41f),
            strokeWidth = w * 0.06f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = Color.White.copy(alpha = 0.85f),
            start = Offset(w * 0.22f, h * 0.51f),
            end = Offset(w * 0.40f, h * 0.57f),
            strokeWidth = w * 0.06f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = Color.White.copy(alpha = 0.85f),
            start = Offset(w * 0.60f, h * 0.41f),
            end = Offset(w * 0.78f, h * 0.35f),
            strokeWidth = w * 0.06f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = Color.White.copy(alpha = 0.85f),
            start = Offset(w * 0.60f, h * 0.57f),
            end = Offset(w * 0.78f, h * 0.51f),
            strokeWidth = w * 0.06f,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun StylizedOpenBookArt(
    size: Dp,
    coverPrimary: Color,
    coverSecondary: Color,
    pagesColor: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        rotate(-8f) {
            // Soft drop shadow
            drawOval(
                color = coverPrimary.copy(alpha = if (isDark) 0.30f else 0.18f),
                topLeft = Offset(w * 0.12f, h * 0.76f),
                size = Size(w * 0.78f, h * 0.18f),
            )

            // Back purple cover
            val cover = Path().apply {
                moveTo(w * 0.08f, h * 0.50f)
                lineTo(w * 0.50f, h * 0.80f)
                lineTo(w * 0.94f, h * 0.50f)
                lineTo(w * 0.90f, h * 0.42f)
                lineTo(w * 0.50f, h * 0.70f)
                lineTo(w * 0.12f, h * 0.42f)
                close()
            }
            drawPath(
                path = cover,
                brush = Brush.linearGradient(listOf(coverPrimary, coverSecondary)),
            )

            // Left open pages
            val leftPage = Path().apply {
                moveTo(w * 0.14f, h * 0.40f)
                cubicTo(w * 0.28f, h * 0.28f, w * 0.42f, h * 0.30f, w * 0.50f, h * 0.44f)
                lineTo(w * 0.50f, h * 0.71f)
                cubicTo(w * 0.40f, h * 0.58f, w * 0.26f, h * 0.54f, w * 0.12f, h * 0.45f)
                close()
            }
            drawPath(path = leftPage, color = pagesColor)

            // Right open pages
            val rightPage = Path().apply {
                moveTo(w * 0.88f, h * 0.40f)
                cubicTo(w * 0.74f, h * 0.28f, w * 0.58f, h * 0.30f, w * 0.50f, h * 0.44f)
                lineTo(w * 0.50f, h * 0.71f)
                cubicTo(w * 0.62f, h * 0.58f, w * 0.76f, h * 0.54f, w * 0.90f, h * 0.45f)
                close()
            }
            drawPath(
                path = rightPage,
                color = if (isDark) pagesColor.copy(alpha = 0.90f) else Color(0xFFF1EBFE),
            )

            // Subtle page lines
            val lineColor = coverPrimary.copy(alpha = 0.28f)
            listOf(0.42f, 0.50f, 0.58f).forEach { yFactor ->
                drawLine(
                    color = lineColor,
                    start = Offset(w * 0.22f, h * yFactor),
                    end = Offset(w * 0.43f, h * (yFactor + 0.05f)),
                    strokeWidth = w * 0.018f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = lineColor,
                    start = Offset(w * 0.57f, h * (yFactor + 0.05f)),
                    end = Offset(w * 0.78f, h * yFactor),
                    strokeWidth = w * 0.018f,
                    cap = StrokeCap.Round,
                )
            }

            // Spine crease
            drawLine(
                color = coverPrimary.copy(alpha = 0.45f),
                start = Offset(w * 0.50f, h * 0.44f),
                end = Offset(w * 0.50f, h * 0.72f),
                strokeWidth = w * 0.022f,
            )
        }
    }
}

/**
 * Primary (filled purple) and Secondary (crisp outlined) pronunciation pills matching the reference.
 */
@Composable
fun LexoraAudioPill(
    label: String,
    isPrimary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val meta = LocalLexoraMeta.current
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = if (isPrimary) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = if (isPrimary) {
            null
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        },
        shadowElevation = if (isPrimary) 4.dp else 1.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = label,
                tint = if (isPrimary) Color.White else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = if (isPrimary) {
                        Color.White
                    } else if (meta.isDark) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                ),
                maxLines = 1,
            )
        }
    }
}

/**
 * Reference-style Example callout with vertical left purple accent bar and tinted surface.
 */
@Composable
fun LexoraExampleCallout(
    english: String,
    bangla: String?,
    highlightWord: String? = null,
    modifier: Modifier = Modifier,
) {
    val meta = LocalLexoraMeta.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = meta.exampleSurface,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(meta.exampleAccentBar),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.word_detail_example_label),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                    ),
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = buildKeywordBoldString(english, highlightWord),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        lineHeight = 20.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (!bangla.isNullOrBlank()) {
                    Text(
                        text = bangla,
                        style = banglaTextStyle(
                            sizeSp = 13.5f,
                            weight = FontWeight.Medium,
                            scale = meta.textScale,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private fun buildKeywordBoldString(text: String, keyword: String?): AnnotatedString {
    val cleanKeyword = keyword?.trim().orEmpty()
    if (cleanKeyword.isEmpty()) return AnnotatedString(text)
    val pattern = Pattern.compile("\\b${Pattern.quote(cleanKeyword)}\\w*", Pattern.CASE_INSENSITIVE)
    val matcher = pattern.matcher(text)
    return buildAnnotatedString {
        append(text)
        while (matcher.find()) {
            addStyle(
                style = SpanStyle(fontWeight = FontWeight.Bold),
                start = matcher.start(),
                end = matcher.end(),
            )
        }
    }
}

/**
 * Interactive "Explore More" lavender/violet gradient card matching the reference screenshot.
 */
@Composable
fun LexoraExploreMoreBanner(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val meta = LocalLexoraMeta.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (meta.isDark) 6.dp else 8.dp,
                shape = RoundedCornerShape(20.dp),
                ambientColor = LexoraPurple.copy(alpha = 0.14f),
                spotColor = LexoraPurple.copy(alpha = 0.16f),
            )
            .testTag("explore_more_banner")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, meta.dividerColor),
        color = Color.Transparent,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(meta.exploreStart, meta.exploreEnd))),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = if (meta.isDark) 0.24f else 0.14f),
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.word_detail_explore_more),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(R.string.word_detail_explore_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                StylizedOpenBookArt(
                    size = 46.dp,
                    coverPrimary = meta.bookCoverPrimary,
                    coverSecondary = meta.bookCoverSecondary,
                    pagesColor = meta.bookPages,
                    isDark = meta.isDark,
                )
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
                            contentDescription = stringResource(R.string.word_detail_explore_more),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Full-width "LEXORA • Your Language Companion" purple pill footer matching the reference.
 */
@Composable
fun LexoraCompanionFooter(modifier: Modifier = Modifier) {
    val meta = LocalLexoraMeta.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (meta.isDark) 10.dp else 8.dp,
                shape = RoundedCornerShape(18.dp),
                ambientColor = LexoraPurple.copy(alpha = 0.25f),
                spotColor = LexoraPurple.copy(alpha = 0.28f),
            ),
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(meta.footerStart, meta.footerEnd)))
                .padding(horizontal = 18.dp, vertical = 13.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Canvas(modifier = Modifier.size(18.dp)) {
                val w = size.width
                val h = size.height
                val crown = Path().apply {
                    moveTo(w * 0.12f, h * 0.78f)
                    lineTo(w * 0.10f, h * 0.30f)
                    lineTo(w * 0.32f, h * 0.52f)
                    lineTo(w * 0.50f, h * 0.18f)
                    lineTo(w * 0.68f, h * 0.52f)
                    lineTo(w * 0.90f, h * 0.30f)
                    lineTo(w * 0.88f, h * 0.78f)
                    close()
                }
                drawPath(crown, color = LexoraGold)
                drawRoundRect(
                    color = Color(0xFFFFE082),
                    topLeft = Offset(w * 0.12f, h * 0.78f),
                    size = Size(w * 0.76f, h * 0.12f),
                    cornerRadius = CornerRadius(w * 0.05f),
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.word_detail_companion_footer),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.2.sp,
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
