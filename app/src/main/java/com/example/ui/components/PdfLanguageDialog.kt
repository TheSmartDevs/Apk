package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.AppLanguage
import com.example.ui.i18n.LocalStrings
import com.example.ui.motion.pressScaleClickable
import com.example.ui.theme.JakartaFontFamily
import com.example.ui.theme.LedgerTheme
import com.example.ui.theme.NotoSansBengaliFontFamily

/**
 * Mandatory language selection modal shown BEFORE every PDF export (print/save/share).
 * Allows choosing English or বাংলা independently of the active app language.
 */
@Composable
fun PdfLanguageDialog(
    initialLanguage: AppLanguage,
    onConfirm: (AppLanguage) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    var selected by remember(initialLanguage) { mutableStateOf(initialLanguage) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, LedgerTheme.colors.cardBorder),
            shadowElevation = 24.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("pdf_language_dialog")
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF0A3B22), Color(0xFF1F8F4F))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PictureAsPdf,
                            contentDescription = null,
                            tint = Color(0xFFF5B942),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = strings.choosePdfLanguage,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = strings.choosePdfLanguageSub,
                            style = MaterialTheme.typography.bodySmall,
                            color = LedgerTheme.colors.mutedText
                        )
                    }
                }

                // English Option Card
                PdfLanguageOptionCard(
                    badge = "EN",
                    title = "English",
                    subtitle = strings.pdfEnglishSub,
                    selected = selected == AppLanguage.ENGLISH,
                    isBanglaTitle = false,
                    onClick = { selected = AppLanguage.ENGLISH },
                    testTag = "pdf_lang_english"
                )

                // Bangla Option Card
                PdfLanguageOptionCard(
                    badge = "বাং",
                    title = "বাংলা",
                    subtitle = strings.pdfBanglaSub,
                    selected = selected == AppLanguage.BANGLA,
                    isBanglaTitle = true,
                    onClick = { selected = AppLanguage.BANGLA },
                    testTag = "pdf_lang_bangla"
                )

                Spacer(Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("pdf_lang_cancel")
                    ) {
                        Text(strings.cancel, style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onConfirm(selected) },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF0B4A2C),
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("pdf_lang_continue")
                    ) {
                        Text(
                            text = strings.continueBtn,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfLanguageOptionCard(
    badge: String,
    title: String,
    subtitle: String,
    selected: Boolean,
    isBanglaTitle: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val emerald = Color(0xFF0F5A35)
    val bg by animateColorAsState(
        targetValue = if (selected) emerald.copy(alpha = if (LedgerTheme.colors.isDark) 0.24f else 0.10f)
        else MaterialTheme.colorScheme.surfaceContainerLow,
        animationSpec = tween(180),
        label = "pdf_card_bg"
    )
    val border by animateColorAsState(
        targetValue = if (selected) Color(0xFF1F8F4F) else LedgerTheme.colors.cardBorder,
        animationSpec = tween(180),
        label = "pdf_card_border"
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = bg,
        border = BorderStroke(if (selected) 2.dp else 1.dp, border),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .pressScaleClickable(pressedScale = 0.97f, onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (selected) Color(0xFF0B4A2C) else LedgerTheme.colors.sandTrack),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = badge,
                    fontFamily = if (isBanglaTitle) NotoSansBengaliFontFamily else JakartaFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = if (selected) Color(0xFFF5B942) else MaterialTheme.colorScheme.onSurface
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    fontFamily = if (isBanglaTitle) NotoSansBengaliFontFamily else JakartaFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    fontFamily = if (isBanglaTitle) NotoSansBengaliFontFamily else JakartaFontFamily,
                    style = MaterialTheme.typography.bodySmall,
                    color = LedgerTheme.colors.mutedText
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFF1F8F4F),
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}
