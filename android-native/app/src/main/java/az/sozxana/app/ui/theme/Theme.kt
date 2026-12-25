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
    val surface: Color,
    val surfaceMuted: Color,
    val ink: Color,
    val textSecondary: Color,
    val borderSubtle: Color,
    val gridBorder: Color,
    val answerCell: Color,
    val clueCell: Color,
    val clueText: Color,
    val blockedCell: Color,
    val activeWord: Color,
    val activeWordText: Color,
    val activeCell: Color,
    val activeCellText: Color,
    val revealedBg: Color,
    val revealedText: Color,
    val success: Color,
    val successBg: Color,
    val error: Color,
    val errorBg: Color,
    val gold: Color,
    val goldDeep: Color,
    val kbBg: Color,
    val kbKey: Color,
    val kbKeyBorder: Color,
    val kbKeyShadow: Color,
    val kbSpecialKey: Color
)

val LightPalette = SoxzanaPalette(
    isDark = false,
    bg = Color(0xFFF8F5EE),
    surface = Color(0xFFFFFFFF),
    surfaceMuted = Color(0xFFF1EDE4),
    ink = Color(0xFF0E1A2E),
    textSecondary = Color(0xFF5D6B82),
    borderSubtle = Color(0xFFE3DDD0),
    gridBorder = Color(0xFF1F2C42),
    answerCell = Color(0xFFFFFFFF),
    clueCell = Color(0xFFDFE3E8),
    clueText = Color(0xFF1A2538),
    blockedCell = Color(0xFF162033),
    activeWord = Color(0xFFFFF1B8),
    activeWordText = Color(0xFF0E1A2E),
    activeCell = Color(0xFFFFD000),
    activeCellText = Color(0xFF0E1A2E),
    revealedBg = Color(0xFFE9F6F0),
    revealedText = Color(0xFF08734F),
    success = Color(0xFF0A7A54),
    successBg = Color(0xFFE6F4EE),
    error = Color(0xFFD93838),
    errorBg = Color(0xFFFCEAEA),
    gold = Color(0xFFFFD000),
    goldDeep = Color(0xFFC49800),
    kbBg = Color(0xFFE6E4DD),
    kbKey = Color(0xFFFFFFFF),
    kbKeyBorder = Color(0xFFCFCBC2),
    kbKeyShadow = Color(0x28101D32),
    kbSpecialKey = Color(0xFFD5D7DC)
)

val DarkPalette = SoxzanaPalette(
    isDark = true,
    bg = Color(0xFF0E121A),
    surface = Color(0xFF171E2B),
    surfaceMuted = Color(0xFF1F2838),
    ink = Color(0xFFF8FAFC),
    textSecondary = Color(0xFF94A3B8),
    borderSubtle = Color(0xFF283347),
    gridBorder = Color(0xFF5D6E87),
    answerCell = Color(0xFF1D2534),
    clueCell = Color(0xFF2F3A4E),
    clueText = Color(0xFFE2E8F0),
    blockedCell = Color(0xFF090C12),
    activeWord = Color(0xFF574810),
    activeWordText = Color(0xFFFFF6CC),
    activeCell = Color(0xFFFFD000),
    activeCellText = Color(0xFF0E1A2E),
    revealedBg = Color(0xFF113026),
    revealedText = Color(0xFF43C995),
    success = Color(0xFF43C995),
    successBg = Color(0xFF122C24),
    error = Color(0xFFFF6B6B),
    errorBg = Color(0xFF3A1D22),
    gold = Color(0xFFFFD000),
    goldDeep = Color(0xFFFFD942),
    kbBg = Color(0xFF111620),
    kbKey = Color(0xFF232D3F),
    kbKeyBorder = Color(0xFF334157),
    kbKeyShadow = Color(0x45000000),
    kbSpecialKey = Color(0xFF2E3A4F)
)

val LocalSoxzanaColors = staticCompositionLocalOf { LightPalette }
val LocalFontScale = staticCompositionLocalOf { 1f }

@OptIn(ExperimentalTextApi::class)
val NotoSerifFamily = FontFamily(
    Font(
        resId = R.font.noto_serif,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400))
    ),
    Font(
        resId = R.font.noto_serif,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600))
    ),
    Font(
        resId = R.font.noto_serif,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700))
    )
)

@OptIn(ExperimentalTextApi::class)
val NotoSansFamily = FontFamily(
    Font(
        resId = R.font.noto_sans,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400))
    ),
    Font(
        resId = R.font.noto_sans,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500))
    ),
    Font(
        resId = R.font.noto_sans,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600))
    ),
    Font(
        resId = R.font.noto_sans,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700))
    )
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
    val palette = if (dark) DarkPalette else LightPalette
    val scale = if (largeFont) 1.12f else 1f

    val m3Scheme = if (dark) {
        darkColorScheme(
            primary = palette.gold,
            onPrimary = Color(0xFF0E1A2E),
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
            primary = palette.gold,
            onPrimary = Color(0xFF0E1A2E),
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
        headlineLarge = TextStyle(fontFamily = NotoSerifFamily, fontWeight = FontWeight.Bold, fontSize = (28 * scale).sp),
        headlineMedium = TextStyle(fontFamily = NotoSerifFamily, fontWeight = FontWeight.Bold, fontSize = (23 * scale).sp),
        titleLarge = TextStyle(fontFamily = NotoSerifFamily, fontWeight = FontWeight.Bold, fontSize = (20 * scale).sp),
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
