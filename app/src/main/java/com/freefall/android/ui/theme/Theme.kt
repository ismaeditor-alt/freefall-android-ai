package com.freefall.android.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.freefall.android.data.model.AppThemeMode

// Futuristic Jarvis Cyber-Navy & Electric Cyan palette
val JarvisCyan = Color(0xFF00E5FF)
val JarvisBlue = Color(0xFF2979FF)
val JarvisViolet = Color(0xFF7C4DFF)
val JarvisEmerald = Color(0xFF00E676)
val JarvisAmber = Color(0xFFFFB300)
val JarvisCrimson = Color(0xFFFF1744)

val DarkBg = Color(0xFF060D1A)
val DarkSurface = Color(0xFF0D1B2E)
val DarkSurfaceVariant = Color(0xFF162844)

val LightBg = Color(0xFFF4F7FC)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE7EFFA)

private val DarkColors = darkColorScheme(
    primary = JarvisCyan,
    onPrimary = Color(0xFF001F26),
    primaryContainer = Color(0xFF003B4A),
    onPrimaryContainer = Color(0xFFA6F4FF),
    secondary = JarvisViolet,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF271A52),
    onSecondaryContainer = Color(0xFFE2D7FF),
    tertiary = JarvisEmerald,
    background = DarkBg,
    onBackground = Color(0xFFE8F1FF),
    surface = DarkSurface,
    onSurface = Color(0xFFE8F1FF),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFA2B8D4),
    error = JarvisCrimson,
    onError = Color.White
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF00677D),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC3F0FF),
    onPrimaryContainer = Color(0xFF001F26),
    secondary = Color(0xFF5B3CE0),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE6DEFF),
    onSecondaryContainer = Color(0xFF190066),
    tertiary = Color(0xFF008744),
    background = LightBg,
    onBackground = Color(0xFF0C1829),
    surface = LightSurface,
    onSurface = Color(0xFF0C1829),
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = Color(0xFF475B75),
    error = Color(0xFFD5002A),
    onError = Color.White
)

private val FreefallTypography = Typography(
    headlineLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 34.sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 19.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp)
)

@Composable
fun FreefallTheme(
    themeMode: AppThemeMode,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (useDark) DarkColors else LightColors,
        typography = FreefallTypography,
        content = content
    )
}
