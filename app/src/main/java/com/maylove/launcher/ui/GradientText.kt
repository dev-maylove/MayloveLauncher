package com.maylove.launcher.ui

import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit

/** Gradien teks biru → ungu (versi terang agar terbaca di atas latar gelap). */
val GradientTextBrush: Brush = Brush.linearGradient(
    listOf(Color(0xFF7FD4FF), Color(0xFFA9A8FF), Color(0xFFE0A6FF))
)

/** Teks terang diberi gradien (alpha warna asli dipertahankan); teks gelap tetap solid agar kontras di atas tombol terang. */
private fun TextStyle.withGradient(base: Color): TextStyle =
    if (base.luminance() > 0.45f) copy(brush = GradientTextBrush, alpha = base.alpha) else copy(color = base)

/**
 * Pengganti `androidx.compose.material3.Text` dengan tanda tangan yang sama.
 * Semua teks launcher memakai ini agar warna tulisan berupa gradien.
 */
@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    style: TextStyle = LocalTextStyle.current,
    // false untuk konten pengguna/sistem (nama aplikasi, notifikasi, agenda) agar tidak diterjemahkan.
    translate: Boolean = true
) {
    val localizedText = if (translate) translateUiText(text, LocalAppLanguage.current) else text
    val merged = style.merge(
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight,
        fontStyle = fontStyle,
        fontFamily = fontFamily,
        letterSpacing = letterSpacing,
        textDecoration = textDecoration,
        textAlign = textAlign ?: TextAlign.Unspecified,
        lineHeight = lineHeight
    )
    val base = merged.color.takeIf { it != Color.Unspecified } ?: LocalContentColor.current
    BasicText(
        text = localizedText,
        modifier = modifier,
        style = merged.withGradient(base),
        onTextLayout = onTextLayout ?: {},
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        minLines = minLines
    )
}
