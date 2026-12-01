package de.fodrive.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.Typeface
import androidx.compose.ui.unit.sp

// ---- Palette: Rot / Schwarz ----
val Red = Color(0xFFFF1E2D)
val RedDeep = Color(0xFFA8000F)
val RedDark = Color(0xFF3A0508)
val Ember = Color(0xFFFF6A3D)
val Ink = Color(0xFF07070A)
val Surface1 = Color(0xFF111116)
val Surface2 = Color(0xFF1A1A21)
val Surface3 = Color(0xFF24242D)
val TextHi = Color(0xFFF4F4F7)
val TextLo = Color(0xFF8E8E9A)

val Accent = Red
val Good = Color(0xFF2BD67B)
val Warn = Color(0xFFFFB020)
val Bad = Red
val AccelColor = Color(0xFFFF9F1C)
val BrakeColor = Red
val LatColor = Color(0xFFFF4D8D)

/** Schmale, fette Schrift für den Racing-Look */
val RacingFont = FontFamily(
    Typeface(android.graphics.Typeface.create("sans-serif-condensed", android.graphics.Typeface.BOLD))
)

private val Scheme = darkColorScheme(
    primary = Red,
    onPrimary = Color.White,
    primaryContainer = RedDark,
    onPrimaryContainer = Color(0xFFFFDAD6),
    secondary = Ember,
    onSecondary = Color.Black,
    tertiary = Ember,
    background = Ink,
    onBackground = TextHi,
    surface = Ink,
    onSurface = TextHi,
    surfaceVariant = Surface2,
    onSurfaceVariant = TextLo,
    surfaceContainerLowest = Ink,
    surfaceContainerLow = Surface1,
    surfaceContainer = Surface1,
    surfaceContainerHigh = Surface2,
    surfaceContainerHighest = Surface3,
    outline = Color(0xFF3A3A44),
    outlineVariant = Color(0xFF24242C),
    error = Red,
    inverseSurface = TextHi,
    inverseOnSurface = Ink,
)

private val base = Typography()
private val AppTypography = Typography(
    displayLarge = base.displayLarge.copy(fontFamily = RacingFont),
    displayMedium = base.displayMedium.copy(fontFamily = RacingFont),
    displaySmall = base.displaySmall.copy(fontFamily = RacingFont),
    headlineLarge = base.headlineLarge.copy(fontFamily = RacingFont),
    headlineMedium = base.headlineMedium.copy(fontFamily = RacingFont),
    headlineSmall = base.headlineSmall.copy(fontFamily = RacingFont),
    titleLarge = base.titleLarge.copy(fontFamily = RacingFont),
    titleMedium = base.titleMedium.copy(fontFamily = RacingFont, fontWeight = FontWeight.Bold),
    titleSmall = base.titleSmall.copy(fontFamily = RacingFont, fontWeight = FontWeight.Bold),
    labelSmall = base.labelSmall.copy(letterSpacing = 1.sp, fontWeight = FontWeight.Medium),
    labelMedium = base.labelMedium.copy(letterSpacing = 0.8.sp),
)

val TitleStyle = base.headlineMedium.copy(
    fontFamily = RacingFont, fontStyle = FontStyle.Italic, fontSize = 28.sp, letterSpacing = 1.sp,
)

@Composable
fun FoDriveTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, typography = AppTypography, content = content)
}

fun scoreColor(score: Int): Color = when {
    score >= 85 -> Good
    score >= 65 -> Warn
    else -> Red
}
