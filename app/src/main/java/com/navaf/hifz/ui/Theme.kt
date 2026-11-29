package com.navaf.hifz.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.navaf.hifz.R

val Emerald = Color(0xFF0F4C3A)
val EmeraldLight = Color(0xFFE3F0EA)
val Gold = Color(0xFFC9A227)
val Cream = Color(0xFFFBF8F1)
val Ink = Color(0xFF1E2A26)
val Muted = Color(0xFF66736E)
val PlayingTint = Color(0xFFFFF4D6)

/** Amiri Quran (SIL Open Font License) — bundled for proper Uthmani rendering. */
val QuranFont = FontFamily(Font(R.font.amiri_quran))

@Composable
fun HifzTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Emerald,
            onPrimary = Color.White,
            primaryContainer = EmeraldLight,
            onPrimaryContainer = Emerald,
            secondary = Gold,
            onSecondary = Color.White,
            background = Cream,
            surface = Color.White,
            onSurface = Ink,
            surfaceVariant = Color(0xFFF1EEE5),
        ),
        content = content,
    )
}
