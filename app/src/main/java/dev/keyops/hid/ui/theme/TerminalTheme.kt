package dev.keyops.hid.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.keyops.hid.model.TerminalThemeMode

@Immutable
data class TerminalPalette(
    val mode: TerminalThemeMode,
    val voidBlack: Color,
    val panelBg: Color,
    val surfaceElevated: Color,
    val accent: Color,
    val accentDim: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val border: Color,
    val borderBright: Color,
    val warning: Color,
    val danger: Color,
    val success: Color
)

private val MatrixPalette = TerminalPalette(
    mode = TerminalThemeMode.MATRIX_GREEN,
    voidBlack = Color(0xFF040705),
    panelBg = Color(0xFF08110C),
    surfaceElevated = Color(0xFF0D1D14),
    accent = Color(0xFF00FF66),
    accentDim = Color(0xFF00B84B),
    textPrimary = Color(0xFFD9FFE7),
    textMuted = Color(0xFF5D9E76),
    border = Color(0xFF154228),
    borderBright = Color(0xFF00CC55),
    warning = Color(0xFFFFD166),
    danger = Color(0xFFFF3355),
    success = Color(0xFF00FF66)
)

private val CyberCyanPalette = TerminalPalette(
    mode = TerminalThemeMode.CYBER_CYAN,
    voidBlack = Color(0xFF04080E),
    panelBg = Color(0xFF08121E),
    surfaceElevated = Color(0xFF0D1D30),
    accent = Color(0xFF00F0FF),
    accentDim = Color(0xFF00ACC1),
    textPrimary = Color(0xFFE0F8FF),
    textMuted = Color(0xFF608BAA),
    border = Color(0xFF163D5B),
    borderBright = Color(0xFF00C4D4),
    warning = Color(0xFFFFB020),
    danger = Color(0xFFFF3B6B),
    success = Color(0xFF2EE6A6)
)

private val AmberRetroPalette = TerminalPalette(
    mode = TerminalThemeMode.AMBER_RETRO,
    voidBlack = Color(0xFF090602),
    panelBg = Color(0xFF120C04),
    surfaceElevated = Color(0xFF1E1406),
    accent = Color(0xFFFFB000),
    accentDim = Color(0xFFCC8400),
    textPrimary = Color(0xFFFFE7B3),
    textMuted = Color(0xFF9C7235),
    border = Color(0xFF47300D),
    borderBright = Color(0xFFD99100),
    warning = Color(0xFFFFDF6B),
    danger = Color(0xFFFF4545),
    success = Color(0xFFFFB000)
)

val LocalTerminalPalette = staticCompositionLocalOf { MatrixPalette }

fun paletteFor(mode: TerminalThemeMode): TerminalPalette = when (mode) {
    TerminalThemeMode.MATRIX_GREEN -> MatrixPalette
    TerminalThemeMode.CYBER_CYAN -> CyberCyanPalette
    TerminalThemeMode.AMBER_RETRO -> AmberRetroPalette
}

private val TerminalTypography = Typography(
    titleLarge = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        letterSpacing = 0.6.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        letterSpacing = 0.4.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 15.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        letterSpacing = 0.5.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        letterSpacing = 0.4.sp
    )
)

@Composable
fun KeyOpsTerminalTheme(
    mode: TerminalThemeMode,
    content: @Composable () -> Unit
) {
    val palette = paletteFor(mode)
    val colorScheme = darkColorScheme(
        primary = palette.accent,
        onPrimary = palette.voidBlack,
        secondary = palette.accentDim,
        onSecondary = palette.voidBlack,
        background = palette.voidBlack,
        onBackground = palette.textPrimary,
        surface = palette.panelBg,
        onSurface = palette.textPrimary,
        surfaceVariant = palette.surfaceElevated,
        onSurfaceVariant = palette.textMuted,
        outline = palette.border,
        error = palette.danger,
        onError = Color.White
    )

    CompositionLocalProvider(LocalTerminalPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TerminalTypography,
            content = content
        )
    }
}
