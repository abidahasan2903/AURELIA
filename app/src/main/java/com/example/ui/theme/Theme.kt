package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.AureliaStrings
import com.example.core.stringsFor

enum class DarkAppearanceMode(val id: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark")
}

val LocalAureliaPalette = staticCompositionLocalOf { paletteFor(AureliaAppTheme.ROYAL_LAVENDER, false) }
val LocalAureliaStrings = staticCompositionLocalOf { stringsFor(AppLanguage.EN) }
val LocalAureliaTheme = staticCompositionLocalOf { AureliaAppTheme.ROYAL_LAVENDER }
val LocalIsDarkTheme = staticCompositionLocalOf { false }
val LocalAppStickersEnabled = staticCompositionLocalOf { true }

val AureliaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun AureliaTheme(
    appTheme: AureliaAppTheme = AureliaAppTheme.ROYAL_LAVENDER,
    darkMode: DarkAppearanceMode = DarkAppearanceMode.LIGHT,
    language: AppLanguage = AppLanguage.EN,
    appStickersEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val isDark = when (darkMode) {
        DarkAppearanceMode.SYSTEM -> isSystemInDarkTheme()
        DarkAppearanceMode.LIGHT -> false
        DarkAppearanceMode.DARK -> true
    }
    val colorScheme = colorSchemeFor(appTheme, isDark)
    val palette = paletteFor(appTheme, isDark)
    val strings = stringsFor(language)

    CompositionLocalProvider(
        LocalAureliaPalette provides palette,
        LocalAureliaStrings provides strings,
        LocalAureliaTheme provides appTheme,
        LocalIsDarkTheme provides isDark,
        LocalAppStickersEnabled provides appStickersEnabled
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AureliaTypography,
            shapes = AureliaShapes,
            content = content
        )
    }
}
