package com.calmlauncher.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calmlauncher.data.model.ClockSizeOption
import com.calmlauncher.data.model.DateFormatOption
import com.calmlauncher.data.model.FontSizeOption
import com.calmlauncher.data.model.FontStyleOption
import com.calmlauncher.data.model.IconSize
import com.calmlauncher.data.model.LauncherSettings
import com.calmlauncher.data.model.RowSpacing
import com.calmlauncher.data.model.ThemeMode
import com.calmlauncher.service.WallpaperPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Immutable
data class LauncherThemeData(
    val isDark: Boolean,
    val accent: Color,
    val softAccent: Color,
    val deepTint: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val cardBg: Color,
    val cardBorder: Color,
    val sheetBg: Color,
    val fontFamily: FontFamily,
    val appLabelSize: TextUnit,
    val sectionLabelSize: TextUnit,
    val clockSize: TextUnit,
    val rowVerticalPadding: Dp,
    val iconSizeDp: Dp
)

val LocalLauncherTheme = staticCompositionLocalOf {
    LauncherThemeData(
        isDark = true,
        accent = Color(0xFFC8577A),
        softAccent = Color(0xFFFFD9C2),
        deepTint = Color(0xFF5A2F5E),
        textPrimary = Color(0xFFF4F1F2),
        textSecondary = Color.White.copy(alpha = 0.72f),
        textMuted = Color.White.copy(alpha = 0.50f),
        cardBg = Color.White.copy(alpha = 0.08f),
        cardBorder = Color.White.copy(alpha = 0.16f),
        sheetBg = Color(0xFF1E1228).copy(alpha = 0.94f),
        fontFamily = FontFamily.Default,
        appLabelSize = 14.sp,
        sectionLabelSize = 11.sp,
        clockSize = 46.sp,
        rowVerticalPadding = 6.dp,
        iconSizeDp = 24.dp
    )
}

@Composable
fun ProvideLauncherTheme(
    settings: LauncherSettings,
    palette: WallpaperPalette,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val accent = if (settings.accentAuto) {
        palette.primaryAccent
    } else {
        Color(settings.customAccentArgb)
    }

    val softAccent = if (settings.accentAuto) {
        palette.softAccent
    } else {
        Color(settings.customAccentArgb).copy(alpha = 0.85f)
    }

    val fontFamily = when (settings.fontStyle) {
        FontStyleOption.SYSTEM -> FontFamily.Default
        FontStyleOption.SANS -> FontFamily.SansSerif
        FontStyleOption.SERIF -> FontFamily.Serif
        FontStyleOption.MONO -> FontFamily.Monospace
    }

    val appLabelSize = when (settings.fontSize) {
        FontSizeOption.SMALL -> 14.sp
        FontSizeOption.MEDIUM -> 16.sp
        FontSizeOption.LARGE -> 18.sp
    }

    val sectionLabelSize = when (settings.fontSize) {
        FontSizeOption.SMALL -> 11.sp
        FontSizeOption.MEDIUM -> 12.sp
        FontSizeOption.LARGE -> 13.sp
    }

    val clockSize = when (settings.clockSize) {
        ClockSizeOption.COMPACT -> 36.sp
        ClockSizeOption.MEDIUM -> 42.sp
        ClockSizeOption.LARGE -> 48.sp
    }

    val rowPadding = when (settings.rowSpacing) {
        RowSpacing.COMPACT -> 4.dp
        RowSpacing.NORMAL -> 7.dp
        RowSpacing.ROOMY -> 11.dp
    }

    val iconSizeDp = when (settings.iconSize) {
        IconSize.SMALL -> 24.dp
        IconSize.MEDIUM -> 30.dp
        IconSize.LARGE -> 36.dp
    }

    val themeData = LauncherThemeData(
        isDark = isDark,
        accent = accent,
        softAccent = softAccent,
        deepTint = palette.deepTint,
        textPrimary = if (isDark) Color(0xFFF4F1F2) else Color(0xFF1A1424),
        textSecondary = if (isDark) Color.White.copy(alpha = 0.72f) else Color(0xFF1A1424).copy(alpha = 0.72f),
        textMuted = if (isDark) Color.White.copy(alpha = 0.50f) else Color(0xFF1A1424).copy(alpha = 0.50f),
        cardBg = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f),
        cardBorder = if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.12f),
        sheetBg = if (isDark) Color(0xFF1E1228).copy(alpha = 0.94f) else Color(0xFFF6F2F8).copy(alpha = 0.95f),
        fontFamily = fontFamily,
        appLabelSize = appLabelSize,
        sectionLabelSize = sectionLabelSize,
        clockSize = clockSize,
        rowVerticalPadding = rowPadding,
        iconSizeDp = iconSizeDp
    )

    CompositionLocalProvider(LocalLauncherTheme provides themeData) {
        content()
    }
}

fun formatClock(date: Date, is24Hour: Boolean): String {
    val pattern = if (is24Hour) "HH:mm" else "h:mm"
    return SimpleDateFormat(pattern, Locale.getDefault()).format(date)
}

fun formatDate(date: Date, format: DateFormatOption): String {
    val pattern = when (format) {
        DateFormatOption.FULL -> "EEEE, d MMMM"
        DateFormatOption.SHORT -> "EEE, d MMM"
        DateFormatOption.NUMERIC -> "dd/MM/yyyy"
    }
    return SimpleDateFormat(pattern, Locale.getDefault()).format(date)
}
