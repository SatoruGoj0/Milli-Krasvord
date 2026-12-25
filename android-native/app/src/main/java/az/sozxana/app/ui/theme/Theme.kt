package az.sozxana.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import az.sozxana.app.R
import az.sozxana.app.domain.model.ThemePreference

@Immutable
data class SoxzanaPalette(
    val isDark: Boolean,
    val bg: Color,
    val bgGlowA: Color,
    val bgGlowB: Color,
    val bgGlowC: Color,
    val panelStart: Color,
    val panelEnd: Color,
    val panelBorder: Color,
    val surface: Color,
    val surfaceMuted: Color,
    val ink: Color,
    val textSecondary: Color,
    val borderSubtle: Color,
    val accentCyan: Color,
    val accentCyanBright: Color,
    val accentViolet: Color,
    val accentVioletBright: Color,
    val ctaStart: Color,
    val ctaMid: Color,
    val ctaEnd: Color,
    val ctaBorder: Color,
    val success: Color,
    val successBg: Color,
    val error: Color,
    val errorBg: Color,
    val coinBg: Color,
    val coinBorder: Color,
    val coinText: Color,
    val streakText: Color,
    // Board tokens
    val boardBgStart: Color,
    val boardBgEnd: Color,
    val boardBorder: Color,
    val boardGlow: Color,
    val gridLine: Color,
    val blockedCell: Color,
    val blockedSheen: Color,
    val clueCell: Color,
    val clueText: Color,
    val answerStart: Color,
    val answerEnd: Color,
    val answerBorder: Color,
    val wordStart: Color,
    val wordEnd: Color,
    val wordBorder: Color,
    val currentStart: Color,
    val currentEnd: Color,
    val currentBorder: Color,
    val currentRing: Color,
    val currentText: Color,
    val revealedBg: Color,
    val revealedText: Color,
    // Keyboard tokens
    val kbBg: Color,
    val kbKeyTop: Color,
    val kbKeyBottom: Color,
    val kbKeyBorder: Color,
    val kbKeyShadow: Color,
    val kbSpecialBg: Color,
    // Nav / Chrome
    val navBg: Color,
    val navBorder: Color,
    val activeClueStart: Color,
    val activeClueEnd: Color,
    val activeClueBorder: Color,
    val heroStart: Color,
    val heroMid: Color,
    val heroEnd: Color,
    val heroBorder: Color,
    val heroGlowA: Color,
    val heroGlowB: Color
) {
    val gold: Color get() = accentCyan
    val goldDeep: Color get() = accentViolet
    val activeWord: Color get() = activeClueStart
}

/**
 * NEON GLASS — electric violet & cyan dark theme (from Söz Neon HTML reference).
 */
val NeonDarkPalette = SoxzanaPalette(
    isDark = true,
    bg = Color(0xFF080B19),
    bgGlowA = Color(0xCC2C1457),
    bgGlowB = Color(0xBF122C64),
    bgGlowC = Color(0x401D1446),
    panelStart = Color(0xD9222644),
    panelEnd = Color(0xE011162D),
    panelBorder = Color(0x38A2A5FF),
    surface = Color(0xFF151932),
    surfaceMuted = Color(0xB30B1025),
    ink = Color(0xFFF3F5FF),
    textSecondary = Color(0xFFA4AFCA),
    borderSubtle = Color(0x28FFFFFF),
    accentCyan = Color(0xFF65E8FF),
    accentCyanBright = Color(0xFF8BF1FF),
    accentViolet = Color(0xFFA68AFF),
    accentVioletBright = Color(0xFF9864FF),
    ctaStart = Color(0xFF9864FF),
    ctaMid = Color(0xFF5F5DEC),
    ctaEnd = Color(0xFF317FD5),
    ctaBorder = Color(0x88B7A3FF),
    success = Color(0xFF64F1B7),
    successBg = Color(0x2446E8B8),
    error = Color(0xFFFF9AB2),
    errorBg = Color(0x36FF5C8A),
    coinBg = Color(0xFF1B4561),
    coinBorder = Color(0x8066E7FF),
    coinText = Color(0xFF8CECFF),
    streakText = Color(0xFFD8A1FF),
    boardBgStart = Color(0xFF29234D),
    boardBgEnd = Color(0xFF0A1023),
    boardBorder = Color(0x55A18AFF),
    boardGlow = Color(0x2E895BFF),
    gridLine = Color(0x4D7D91C9),
    blockedCell = Color(0xFF0B1024),
    blockedSheen = Color(0x167789DF),
    clueCell = Color(0xFF1D2442),
    clueText = Color(0xFFDDE3FA),
    answerStart = Color(0xFF394562),
    answerEnd = Color(0xFF28324E),
    answerBorder = Color(0x557D91C9),
    wordStart = Color(0xFF7B5ADE),
    wordEnd = Color(0xFF4E3899),
    wordBorder = Color(0x99A98AFF),
    currentStart = Color(0xFFB59CFF),
    currentEnd = Color(0xFF7357EC),
    currentBorder = Color(0xFF8BF1FF),
    currentRing = Color(0xFF8BF1FF),
    currentText = Color(0xFFFFFFFF),
    revealedBg = Color(0xFF183F38),
    revealedText = Color(0xFF81FFD0),
    kbBg = Color(0xF20D1124),
    kbKeyTop = Color(0xFF303B5D),
    kbKeyBottom = Color(0xFF232B47),
    kbKeyBorder = Color(0x507B8FC3),
    kbKeyShadow = Color(0xFF070B1A),
    kbSpecialBg = Color(0xFF3B3563),
    navBg = Color(0xEB12182C),
    navBorder = Color(0x40A18AFF),
    activeClueStart = Color(0x556D4EC8),
    activeClueEnd = Color(0x48263C66),
    activeClueBorder = Color(0x66AA86FF),
    heroStart = Color(0xFF1B1A43),
    heroMid = Color(0xFF171B3B),
    heroEnd = Color(0xFF241952),
    heroBorder = Color(0x66A18BFF),
    heroGlowA = Color(0x9C6F3FE8),
    heroGlowB = Color(0x660BAFFB)
)

/**
 * AURORA LIGHT — luminous lavender & cyan light glass theme (from Söz Neon Aurora Light HTML reference).
 */
val AuroraLightPalette = SoxzanaPalette(
    isDark = false,
    bg = Color(0xFFF4F6FF),
    bgGlowA = Color(0xFFE2D4FF),
    bgGlowB = Color(0xFFC6F6FA),
    bgGlowC = Color(0xFFDCE3FF),
    panelStart = Color(0xEDFFFFFF),
    panelEnd = Color(0xCCF5F7FF),
    panelBorder = Color(0xFFFFFFFF),
    surface = Color(0xFFFFFFFF),
    surfaceMuted = Color(0xFFEDF0FF),
    ink = Color(0xFF20264A),
    textSecondary = Color(0xFF626C91),
    borderSubtle = Color(0xFFD8DEF3),
    accentCyan = Color(0xFF086B91),
    accentCyanBright = Color(0xFF24D9EE),
    accentViolet = Color(0xFF7653DD),
    accentVioletBright = Color(0xFF9362EF),
    ctaStart = Color(0xFF9362EF),
    ctaMid = Color(0xFF6C58E9),
    ctaEnd = Color(0xFF258FC7),
    ctaBorder = Color(0xFFA48BF5),
    success = Color(0xFF087B61),
    successBg = Color(0xFFE2FFF4),
    error = Color(0xFFC02A57),
    errorBg = Color(0xFFFCE9F0),
    coinBg = Color(0xFFD4F7FF),
    coinBorder = Color(0xFF8BD9ED),
    coinText = Color(0xFF077294),
    streakText = Color(0xFF7B48BC),
    boardBgStart = Color(0xFFE1DDFF),
    boardBgEnd = Color(0xFFCFDAF5),
    boardBorder = Color(0xFFFFFFFF),
    boardGlow = Color(0x55C4B3FF),
    gridLine = Color(0xFFBDC7E6),
    blockedCell = Color(0xFFCBD2EC),
    blockedSheen = Color(0x40FFFFFF),
    clueCell = Color(0xFFDCE2F7),
    clueText = Color(0xFF2A325C),
    answerStart = Color(0xFFFFFFFF),
    answerEnd = Color(0xFFF0F4FF),
    answerBorder = Color(0xFFFFFFFF),
    wordStart = Color(0xFFF0E7FF),
    wordEnd = Color(0xFFD9CCFF),
    wordBorder = Color(0xFFC1A7FF),
    currentStart = Color(0xFFDFCDFF),
    currentEnd = Color(0xFFB8A1FF),
    currentBorder = Color(0xFF24D9EE),
    currentRing = Color(0xFF24D9EE),
    currentText = Color(0xFF30206D),
    revealedBg = Color(0xFFE2FFF4),
    revealedText = Color(0xFF08765B),
    kbBg = Color(0xF0E6EBFF),
    kbKeyTop = Color(0xFFFFFFFF),
    kbKeyBottom = Color(0xFFECF0FF),
    kbKeyBorder = Color(0xFFD7DEF3),
    kbKeyShadow = Color(0xFFD4DCEF),
    kbSpecialBg = Color(0xFFDBDFF7),
    navBg = Color(0xEDF9FAFF),
    navBorder = Color(0xFFD8DFF4),
    activeClueStart = Color(0xFFE9DFFF),
    activeClueEnd = Color(0xFFE1F7FF),
    activeClueBorder = Color(0xFFD7C5FF),
    heroStart = Color(0xFFFCFAFF),
    heroMid = Color(0xFFE9E4FF),
    heroEnd = Color(0xFFD6E9FF),
    heroBorder = Color(0xFFFFFFFF),
    heroGlowA = Color(0xBBB5A3FF),
    heroGlowB = Color(0x9C85EDFA)
)

val LocalSoxzanaColors = staticCompositionLocalOf { NeonDarkPalette }
val LocalFontScale = staticCompositionLocalOf { 1f }

@OptIn(ExperimentalTextApi::class)
val NotoSerifFamily = FontFamily(
    Font(resId = R.font.noto_serif, weight = FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(resId = R.font.noto_serif, weight = FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(resId = R.font.noto_serif, weight = FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700)))
)

@OptIn(ExperimentalTextApi::class)
val NotoSansFamily = FontFamily(
    Font(resId = R.font.noto_sans, weight = FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(resId = R.font.noto_sans, weight = FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
    Font(resId = R.font.noto_sans, weight = FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(resId = R.font.noto_sans, weight = FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700)))
)

object SoxzanaTheme {
    val colors: SoxzanaPalette
        @Composable get() = LocalSoxzanaColors.current
    val fontScale: Float
        @Composable get() = LocalFontScale.current
}

@Composable
fun SoxzanaTheme(
    preference: ThemePreference,
    largeFont: Boolean,
    content: @Composable () -> Unit
) {
    val dark = when (preference) {
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }
    val palette = if (dark) NeonDarkPalette else AuroraLightPalette
    val scale = if (largeFont) 1.11f else 1f

    val m3Scheme = if (dark) {
        darkColorScheme(
            primary = palette.accentVioletBright,
            onPrimary = Color.White,
            secondary = palette.accentCyan,
            background = palette.bg,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = palette.surfaceMuted,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.borderSubtle,
            error = palette.error
        )
    } else {
        lightColorScheme(
            primary = palette.accentViolet,
            onPrimary = Color.White,
            secondary = palette.accentCyan,
            background = palette.bg,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = palette.surfaceMuted,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.borderSubtle,
            error = palette.error
        )
    }

    val typography = Typography(
        headlineLarge = TextStyle(fontFamily = NotoSansFamily, fontWeight = FontWeight.Bold, fontSize = (30 * scale).sp, letterSpacing = (-1.1).sp),
        headlineMedium = TextStyle(fontFamily = NotoSansFamily, fontWeight = FontWeight.Bold, fontSize = (24 * scale).sp, letterSpacing = (-0.7).sp),
        titleLarge = TextStyle(fontFamily = NotoSansFamily, fontWeight = FontWeight.Bold, fontSize = (20 * scale).sp, letterSpacing = (-0.5).sp),
        titleMedium = TextStyle(fontFamily = NotoSansFamily, fontWeight = FontWeight.Bold, fontSize = (15 * scale).sp),
        bodyLarge = TextStyle(fontFamily = NotoSansFamily, fontWeight = FontWeight.Normal, fontSize = (15 * scale).sp),
        bodyMedium = TextStyle(fontFamily = NotoSansFamily, fontWeight = FontWeight.Normal, fontSize = (13.5 * scale).sp),
        labelMedium = TextStyle(fontFamily = NotoSansFamily, fontWeight = FontWeight.SemiBold, fontSize = (12 * scale).sp),
        labelSmall = TextStyle(fontFamily = NotoSansFamily, fontWeight = FontWeight.Medium, fontSize = (11 * scale).sp)
    )

    CompositionLocalProvider(
        LocalSoxzanaColors provides palette,
        LocalFontScale provides scale
    ) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = typography,
            content = content
        )
    }
}
