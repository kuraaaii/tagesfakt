package de.tagesfakt.app.ui

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import de.tagesfakt.app.R

object Palette {
    val Background = Color(0xFF0D0E11)
    val Surface = Color(0xFF16181D)
    val Border = Color(0xFF23262D)
    val BorderStrong = Color(0xFF2A2D35)
    val Text = Color(0xFFEDEDEA)
    val TextBody = Color(0xFFD6D7D3)
    val TextLead = Color(0xFFB9BBC1)
    val Muted = Color(0xFFA0A3AB)
    val Accent = Color(0xFFF2B84B)
    val AccentChip = Color(0xFF1C1A15)
    val DotIdle = Color(0xFF3A3D45)
}

val Inter = FontFamily(
    Font(R.font.inter_400, FontWeight.Normal),
    Font(R.font.inter_500, FontWeight.Medium),
    Font(R.font.inter_600, FontWeight.SemiBold),
)

val Grotesk = FontFamily(
    Font(R.font.space_grotesk_500, FontWeight.Medium),
    Font(R.font.space_grotesk_600, FontWeight.SemiBold),
    Font(R.font.space_grotesk_700, FontWeight.Bold),
)

/** Material-3-Kurven: schnell rein, weich auslaufen bzw. umgekehrt. */
val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

@Composable
fun TagesfaktTheme(content: @Composable () -> Unit) {
    val colors = darkColorScheme(
        primary = Palette.Accent,
        onPrimary = Palette.Background,
        background = Palette.Background,
        onBackground = Palette.Text,
        surface = Palette.Surface,
        onSurface = Palette.Text,
    )
    MaterialTheme(colorScheme = colors) {
        ProvideTextStyle(TextStyle(fontFamily = Inter, color = Palette.Text), content)
    }
}
