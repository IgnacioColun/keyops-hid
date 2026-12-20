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
    val keyCapBg: Color,
    val keyCapSpecialBg: Color,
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

private val PureWhite = Color(0xFFFFFFFF)
private val MutedGray = Color(0xFF8B949E)
private val BlackVoid = Color(0xFF020304)
private val DarkPanel = Color(0xFF0A0C0F)
private val ElevatedPanel = Color(0xFF13161B)
private val KeyBg = Color(0xFF15181D)
private val SpecialKeyBg = Color(0xFF0F1216)
private val NeutralBorder = Color(0xFF262B33)

private val MatrixPalette = TerminalPalette(
    mode = TerminalThemeMode.MATRIX_GREEN,
    voidBlack = BlackVoid,
    panelBg = DarkPanel,
    surfaceElevated = ElevatedPanel,
    keyCapBg = KeyBg,
    keyCapSpecialBg = SpecialKeyBg,
    accent = Color(0xFF00FF66),
    accentDim = Color(0xFF00C24E),
    textPrimary = PureWhite,
    textMuted = MutedGray,
    border = NeutralBorder,
    borderBright = Color(0xFF00FF66),
    warning = Color(0xFFFFD166),
    danger = Color(0xFFFF4057),
    success = Color(0xFF00FF66)
)

private val CyberCyanPalette = TerminalPalette(
    mode = TerminalThemeMode.CYBER_CYAN,
    voidBlack = BlackVoid,
    panelBg = DarkPanel,
    surfaceElevated = ElevatedPanel,
    keyCapBg = KeyBg,
    keyCapSpecialBg = SpecialKeyBg,
    accent = Color(0xFF00E5FF),
    accentDim = Color(0xFF00ACC1),
    textPrimary = PureWhite,
    textMuted = MutedGray,
    border = NeutralBorder,
    borderBright = Color(0xFF00E5FF),
    warning = Color(0xFFFFB020),
    danger = Color(0xFFFF4567),
    success = Color(0xFF2EE6A6)
)

private val AmberRetroPalette = TerminalPalette(
    mode = TerminalThemeMode.AMBER_RETRO,
    voidBlack = BlackVoid,
    panelBg = DarkPanel,
    surfaceElevated = ElevatedPanel,
    keyCapBg = KeyBg,
    keyCapSpecialBg = SpecialKeyBg,
    accent = Color(0xFFFFB000),
    accentDim = Color(0xFFD48E00),
    textPrimary = PureWhite,
    textMuted = MutedGray,
    border = NeutralBorder,
    borderBright = Color(0xFFFFB000),
    warning = Color(0xFFFFDF6B),
    danger = Color(0xFFFF4B4B),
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
        fontSize = 16.sp,
        color = PureWhite
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        color = PureWhite
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = PureWhite
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        color = PureWhite
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        color = PureWhite
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        color = PureWhite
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
