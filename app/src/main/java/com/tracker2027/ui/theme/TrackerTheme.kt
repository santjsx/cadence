package com.tracker2027.ui.theme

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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.tracker2027.core.domain.GradeTone
import com.tracker2027.core.domain.Pillar
import com.tracker2027.core.domain.ThemeMode

@Immutable
data class TrackerColors(
    val isDark: Boolean,
    val canvas: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceHover: Color,
    val fill: Color,
    val fillSubtle: Color,
    val fillStrong: Color,
    val separator: Color,
    val separatorSubtle: Color,
    val rimHighlight: Color,
    val ink: Color,
    val inkSecondary: Color,
    val inkTertiary: Color,
    val inkQuaternary: Color,
    val green: Color,
    val greenInk: Color,
    val greenSoft: Color,
    val greenLine: Color,
    val greenWash: Color,
    val teal: Color,
    val tealSoft: Color,
    val tealLine: Color,
    val indigo: Color,
    val indigoSoft: Color,
    val indigoLine: Color,
    val amber: Color,
    val amberSoft: Color,
    val amberLine: Color,
    val red: Color,
    val redSoft: Color,
    val redLine: Color,
    val glassHeader: Color,
    val glassTab: Color,
    val glassBorder: Color,
    val tabPill: Color,
    val toastBg: Color,
    val toastInk: Color,
    val scrim: Color
) {
    fun colorFor(tone: GradeTone): Color = when (tone) {
        GradeTone.GREEN -> greenInk
        GradeTone.TEAL -> teal
        GradeTone.INDIGO -> indigo
        GradeTone.AMBER -> amber
        GradeTone.RED -> red
        GradeTone.MUTED -> inkTertiary
    }

    fun softFor(tone: GradeTone): Color = when (tone) {
        GradeTone.GREEN -> greenSoft
        GradeTone.TEAL -> tealSoft
        GradeTone.INDIGO -> indigoSoft
        GradeTone.AMBER -> amberSoft
        GradeTone.RED -> redSoft
        GradeTone.MUTED -> fillSubtle
    }

    fun borderFor(tone: GradeTone): Color = when (tone) {
        GradeTone.GREEN -> greenLine
        GradeTone.TEAL -> tealLine
        GradeTone.INDIGO -> indigoLine
        GradeTone.AMBER -> amberLine
        GradeTone.RED -> redLine
        GradeTone.MUTED -> separator
    }

    fun colorFor(pillar: Pillar): Color = when (pillar) {
        Pillar.MIND -> teal
        Pillar.BODY -> green
        Pillar.CAREER -> ink
        Pillar.AI -> indigo
    }
}

val DarkTrackerColors = TrackerColors(
    isDark = true,
    canvas = Color(0xFF000000),
    surface = Color(0xFF141416),
    surfaceElevated = Color(0xFF1C1C1F),
    surfaceHover = Color(0xFF1A1A1E),
    fill = Color(0x17FFFFFF),
    fillSubtle = Color(0x0DFFFFFF),
    fillStrong = Color(0x24FFFFFF),
    separator = Color(0x1AFFFFFF),
    separatorSubtle = Color(0x11FFFFFF),
    rimHighlight = Color(0x14FFFFFF),
    ink = Color(0xFFF5F5F7),
    inkSecondary = Color(0xB8F5F5F7), // ~72% alpha
    inkTertiary = Color(0x85F5F5F7),  // ~52% alpha
    inkQuaternary = Color(0x38F5F5F7),
    green = Color(0xFF30D158),
    greenInk = Color(0xFF34D960),
    greenSoft = Color(0x2430D158),
    greenLine = Color(0x4D30D158),
    greenWash = Color(0x0F30D158),
    teal = Color(0xFF5AC8FA),
    tealSoft = Color(0x215AC8FA),
    tealLine = Color(0x475AC8FA),
    indigo = Color(0xFF8E8DFF),
    indigoSoft = Color(0x268E8DFF),
    indigoLine = Color(0x528E8DFF),
    amber = Color(0xFFFFB020),
    amberSoft = Color(0x24FFB020),
    amberLine = Color(0x4DFFB020),
    red = Color(0xFFFF554A),
    redSoft = Color(0x24FF554A),
    redLine = Color(0x4DFF554A),
    glassHeader = Color(0xCC0A0A0C),
    glassTab = Color(0xD116161A),
    glassBorder = Color(0x1CFFFFFF),
    tabPill = Color(0x1FFFFFFF),
    toastBg = Color(0xF7222227),
    toastInk = Color(0xFFF5F5F7),
    scrim = Color(0x94000000)
)

val LightTrackerColors = TrackerColors(
    isDark = false,
    canvas = Color(0xFFF5F5F7),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFFFFFFF),
    surfaceHover = Color(0xFFF7F7FA),
    fill = Color(0x11000000),
    fillSubtle = Color(0x0A000000),
    fillStrong = Color(0x1C000000),
    separator = Color(0x1A000000),
    separatorSubtle = Color(0x0F000000),
    rimHighlight = Color(0xEBFFFFFF),
    ink = Color(0xFF0B0B0D),
    inkSecondary = Color(0xFF48484F), // WCAG >= 4.5:1
    inkTertiary = Color(0xFF63636B),  // WCAG >= 4.5:1
    inkQuaternary = Color(0x290B0B0D),
    green = Color(0xFF0FA958),
    greenInk = Color(0xFF007A3B),
    greenSoft = Color(0x1C0FA958),
    greenLine = Color(0x470FA958),
    greenWash = Color(0x0E0FA958),
    teal = Color(0xFF0071A4),
    tealSoft = Color(0x170071A4),
    tealLine = Color(0x3D0071A4),
    indigo = Color(0xFF4338CA),
    indigoSoft = Color(0x174338CA),
    indigoLine = Color(0x3D4338CA),
    amber = Color(0xFF9A5500),
    amberSoft = Color(0x1FD97706),
    amberLine = Color(0x42D97706),
    red = Color(0xFFC6221D),
    redSoft = Color(0x17D42822),
    redLine = Color(0x3DD42822),
    glassHeader = Color(0xD1F5F5F7),
    glassTab = Color(0xD6FFFFFF),
    glassBorder = Color(0x17000000),
    tabPill = Color(0x12000000),
    toastBg = Color(0xF5141417),
    toastInk = Color(0xFFFFFFFF),
    scrim = Color(0x47000000)
)

val LocalTrackerColors = staticCompositionLocalOf { DarkTrackerColors }

object TrackerTheme {
    val colors: TrackerColors
        @Composable get() = LocalTrackerColors.current

    fun tabular(style: TextStyle): TextStyle = style.copy(fontFeatureSettings = "tnum")

    val HeroNumber = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 46.sp,
        lineHeight = 46.sp,
        letterSpacing = (-2.0).sp,
        fontFeatureSettings = "tnum"
    )
    val LargeTitle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 35.sp,
        letterSpacing = (-1.2).sp
    )
    val PagerTitle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.8).sp
    )
    val SectionHeader = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        letterSpacing = 0.6.sp
    )
    val HabitTitle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 15.5.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.25).sp
    )
    val MonoMeta = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        fontFeatureSettings = "tnum"
    )
}

@Composable
fun Tracker2027Theme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit
) {
    val dark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colors = if (dark) DarkTrackerColors else LightTrackerColors
    val m3Scheme = if (dark) {
        darkColorScheme(
            background = colors.canvas,
            surface = colors.surface,
            primary = colors.green,
            onPrimary = Color.White,
            onBackground = colors.ink,
            onSurface = colors.ink,
            surfaceVariant = colors.surfaceElevated,
            onSurfaceVariant = colors.inkSecondary,
            outline = colors.separator
        )
    } else {
        lightColorScheme(
            background = colors.canvas,
            surface = colors.surface,
            primary = colors.green,
            onPrimary = Color.White,
            onBackground = colors.ink,
            onSurface = colors.ink,
            surfaceVariant = colors.surfaceElevated,
            onSurfaceVariant = colors.inkSecondary,
            outline = colors.separator
        )
    }

    CompositionLocalProvider(LocalTrackerColors provides colors) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = Typography(),
            content = content
        )
    }
}
