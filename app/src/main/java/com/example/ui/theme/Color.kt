package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

enum class AureliaAppTheme(
    val id: String,
    val englishName: String,
    val banglaName: String,
    val previewSwatch: Color,
    val previewAccent: Color
) {
    ROYAL_LAVENDER("royal_lavender", "Royal Lavender", "রয়্যাল ল্যাভেন্ডার", Color(0xFFB388EB), Color(0xFF7B4BB7)),
    BLURRY_MAGENTA("blurry_magenta", "Blurry Magenta", "ব্লারি ম্যাজেন্টা", Color(0xFFF08CAE), Color(0xFFC23B75)),
    MINT_BLOSSOM("mint_blossom", "Mint Blossom", "মিন্ট ব্লসম", Color(0xFF81C7A8), Color(0xFF2E8B67)),
    SOFT_CREAM("soft_cream", "Soft Cream", "সফট ক্রিম", Color(0xFFE7C78C), Color(0xFFA67C37)),
    POWDER_BLUE("powder_blue", "Powder Blue", "পাউডার ব্লু", Color(0xFF8EC5EE), Color(0xFF3A7CA8))
}

data class AureliaPalette(
    val gradientTop: Color,
    val gradientBottom: Color,
    val floralAccent: Color,
    val butterflyAccent: Color,
    val sparkleGold: Color,
    val cardBorder: Color,
    val softChipBg: Color,
    val signaturePinkSurface: Color,
    val signaturePinkAccent: Color,
    val signaturePinkBorder: Color,
    val chartColors: List<Color>,
    val successColor: Color,
    val warningColor: Color
)

fun paletteFor(theme: AureliaAppTheme, isDark: Boolean): AureliaPalette {
    val sigPinkSurface = if (isDark) Color(0xFF3A1E2E) else Color(0xFFFFF0F6)
    val sigPinkAccent = if (isDark) Color(0xFFFF8EC4) else Color(0xFFE05297)
    val sigPinkBorder = if (isDark) Color(0xFF6B3854) else Color(0xFFF7C5DD)
    val success = if (isDark) Color(0xFF7ED9A4) else Color(0xFF2D8A57)
    val warning = if (isDark) Color(0xFFFFCA7A) else Color(0xFFD97706)

    return when (theme) {
        AureliaAppTheme.ROYAL_LAVENDER -> AureliaPalette(
            gradientTop = if (isDark) Color(0xFF221A30) else Color(0xFFF5EEFF),
            gradientBottom = if (isDark) Color(0xFF171220) else Color(0xFFFDFBFF),
            floralAccent = if (isDark) Color(0xFFC7A8F5) else Color(0xFF9C6ADE),
            butterflyAccent = if (isDark) Color(0xFFF0A6CA) else Color(0xFFD884B8),
            sparkleGold = Color(0xFFEAC16C),
            cardBorder = if (isDark) Color(0xFF3C2E54) else Color(0xFFE7DAFA),
            softChipBg = if (isDark) Color(0xFF312447) else Color(0xFFF1E8FF),
            signaturePinkSurface = sigPinkSurface,
            signaturePinkAccent = sigPinkAccent,
            signaturePinkBorder = sigPinkBorder,
            chartColors = listOf(Color(0xFF9C6ADE), Color(0xFFE87EA1), Color(0xFF6EC3B8), Color(0xFFF2C166), Color(0xFF7AA7E9), Color(0xFFB79CED)),
            successColor = success,
            warningColor = warning
        )
        AureliaAppTheme.BLURRY_MAGENTA -> AureliaPalette(
            gradientTop = if (isDark) Color(0xFF2E1724) else Color(0xFFFFEDF4),
            gradientBottom = if (isDark) Color(0xFF1D1017) else Color(0xFFFFFAFC),
            floralAccent = if (isDark) Color(0xFFF49AC1) else Color(0xFFD84E8A),
            butterflyAccent = if (isDark) Color(0xFFD6A8F0) else Color(0xFFB56EC4),
            sparkleGold = Color(0xFFEAC16C),
            cardBorder = if (isDark) Color(0xFF4F283D) else Color(0xFFFAD3E3),
            softChipBg = if (isDark) Color(0xFF401E31) else Color(0xFFFFE5F0),
            signaturePinkSurface = sigPinkSurface,
            signaturePinkAccent = sigPinkAccent,
            signaturePinkBorder = sigPinkBorder,
            chartColors = listOf(Color(0xFFD84E8A), Color(0xFFB56EC4), Color(0xFFF29BB6), Color(0xFFEAC16C), Color(0xFF72B5D3), Color(0xFF81C7A8)),
            successColor = success,
            warningColor = warning
        )
        AureliaAppTheme.MINT_BLOSSOM -> AureliaPalette(
            gradientTop = if (isDark) Color(0xFF142821) else Color(0xFFEBFAF3),
            gradientBottom = if (isDark) Color(0xFF0E1B16) else Color(0xFFFAFEFC),
            floralAccent = if (isDark) Color(0xFF88D9B5) else Color(0xFF3A9D76),
            butterflyAccent = if (isDark) Color(0xFFF2B5C8) else Color(0xFFE07D9E),
            sparkleGold = Color(0xFFEAC16C),
            cardBorder = if (isDark) Color(0xFF26473A) else Color(0xFFCDEEE0),
            softChipBg = if (isDark) Color(0xFF1D392E) else Color(0xFFE0F5EB),
            signaturePinkSurface = sigPinkSurface,
            signaturePinkAccent = sigPinkAccent,
            signaturePinkBorder = sigPinkBorder,
            chartColors = listOf(Color(0xFF3A9D76), Color(0xFF74C9A7), Color(0xFFE88AA8), Color(0xFFE5B962), Color(0xFF69A8D8), Color(0xFF9AC980)),
            successColor = success,
            warningColor = warning
        )
        AureliaAppTheme.SOFT_CREAM -> AureliaPalette(
            gradientTop = if (isDark) Color(0xFF282217) else Color(0xFFFDF5E6),
            gradientBottom = if (isDark) Color(0xFF1B1710) else Color(0xFFFFFCF7),
            floralAccent = if (isDark) Color(0xFFE7C582) else Color(0xFFB68335),
            butterflyAccent = if (isDark) Color(0xFFEBA0B3) else Color(0xFFD17A91),
            sparkleGold = Color(0xFFD9A648),
            cardBorder = if (isDark) Color(0xFF473C27) else Color(0xFFF2E2C2),
            softChipBg = if (isDark) Color(0xFF382F1E) else Color(0xFFFAF0DC),
            signaturePinkSurface = sigPinkSurface,
            signaturePinkAccent = sigPinkAccent,
            signaturePinkBorder = sigPinkBorder,
            chartColors = listOf(Color(0xFFB68335), Color(0xFFD9A648), Color(0xFFD67C92), Color(0xFF6BA892), Color(0xFF7B9CD6), Color(0xFFC4926B)),
            successColor = success,
            warningColor = warning
        )
        AureliaAppTheme.POWDER_BLUE -> AureliaPalette(
            gradientTop = if (isDark) Color(0xFF152330) else Color(0xFFECF6FF),
            gradientBottom = if (isDark) Color(0xFF0E1821) else Color(0xFFF9FCFF),
            floralAccent = if (isDark) Color(0xFF8CC5F2) else Color(0xFF3F84BA),
            butterflyAccent = if (isDark) Color(0xFFC9AEF0) else Color(0xFF8D6BC4),
            sparkleGold = Color(0xFFEAC16C),
            cardBorder = if (isDark) Color(0xFF284259) else Color(0xFFCFE6F9),
            softChipBg = if (isDark) Color(0xFF1F3447) else Color(0xFFE2F1FE),
            signaturePinkSurface = sigPinkSurface,
            signaturePinkAccent = sigPinkAccent,
            signaturePinkBorder = sigPinkBorder,
            chartColors = listOf(Color(0xFF3F84BA), Color(0xFF79B4E3), Color(0xFFE385AA), Color(0xFF65B89A), Color(0xFFE6BD67), Color(0xFF9685D6)),
            successColor = success,
            warningColor = warning
        )
    }
}

fun colorSchemeFor(theme: AureliaAppTheme, isDark: Boolean): ColorScheme = when (theme) {
    AureliaAppTheme.ROYAL_LAVENDER -> if (isDark) darkColorScheme(
        primary = Color(0xFFCDB4FF),
        onPrimary = Color(0xFF2B1452),
        primaryContainer = Color(0xFF472C75),
        onPrimaryContainer = Color(0xFFEDE0FF),
        secondary = Color(0xFFF0A6CA),
        onSecondary = Color(0xFF481731),
        secondaryContainer = Color(0xFF5D2946),
        onSecondaryContainer = Color(0xFFFFD8EA),
        tertiary = Color(0xFFEAC16C),
        background = Color(0xFF171220),
        onBackground = Color(0xFFF4EEFC),
        surface = Color(0xFF1E1729),
        onSurface = Color(0xFFF4EEFC),
        surfaceVariant = Color(0xFF2D233D),
        onSurfaceVariant = Color(0xFFD4C8E8),
        outline = Color(0xFF5D4C78),
        error = Color(0xFFFF8A9B)
    ) else lightColorScheme(
        primary = Color(0xFF7B4BB7),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFEFE4FF),
        onPrimaryContainer = Color(0xFF2E1254),
        secondary = Color(0xFFC95B93),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFFE4F1),
        onSecondaryContainer = Color(0xFF4B1230),
        tertiary = Color(0xFFB5862A),
        background = Color(0xFFFDFBFF),
        onBackground = Color(0xFF231B30),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF231B30),
        surfaceVariant = Color(0xFFF4ECFF),
        onSurfaceVariant = Color(0xFF5A4E6E),
        outline = Color(0xFFD9C9EE),
        error = Color(0xFFC93B54)
    )

    AureliaAppTheme.BLURRY_MAGENTA -> if (isDark) darkColorScheme(
        primary = Color(0xFFFF9EC7),
        onPrimary = Color(0xFF4F102C),
        primaryContainer = Color(0xFF6B2243),
        onPrimaryContainer = Color(0xFFFFDCEB),
        secondary = Color(0xFFDAB6FF),
        onSecondary = Color(0xFF391859),
        secondaryContainer = Color(0xFF502A75),
        onSecondaryContainer = Color(0xFFF0E1FF),
        tertiary = Color(0xFFEAC16C),
        background = Color(0xFF1D1017),
        onBackground = Color(0xFFFCEDF4),
        surface = Color(0xFF26151E),
        onSurface = Color(0xFFFCEDF4),
        surfaceVariant = Color(0xFF39202D),
        onSurfaceVariant = Color(0xFFE8C6D6),
        outline = Color(0xFF6E3F57),
        error = Color(0xFFFF8A9B)
    ) else lightColorScheme(
        primary = Color(0xFFC23B75),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFFFE1EE),
        onPrimaryContainer = Color(0xFF4F0E2B),
        secondary = Color(0xFF9356B5),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFF4E4FF),
        onSecondaryContainer = Color(0xFF38124D),
        tertiary = Color(0xFFB8872C),
        background = Color(0xFFFFFAFC),
        onBackground = Color(0xFF2E1722),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF2E1722),
        surfaceVariant = Color(0xFFFFECF4),
        onSurfaceVariant = Color(0xFF6E4759),
        outline = Color(0xFFF2C4D8),
        error = Color(0xFFC93B54)
    )

    AureliaAppTheme.MINT_BLOSSOM -> if (isDark) darkColorScheme(
        primary = Color(0xFF8BE0B9),
        onPrimary = Color(0xFF0A3825),
        primaryContainer = Color(0xFF1B523B),
        onPrimaryContainer = Color(0xFFD2F9E7),
        secondary = Color(0xFFF4ABC3),
        onSecondary = Color(0xFF491529),
        secondaryContainer = Color(0xFF61253D),
        onSecondaryContainer = Color(0xFFFFDCE7),
        tertiary = Color(0xFFEAC16C),
        background = Color(0xFF0E1B16),
        onBackground = Color(0xFFE8F7F0),
        surface = Color(0xFF14241D),
        onSurface = Color(0xFFE8F7F0),
        surfaceVariant = Color(0xFF1F362C),
        onSurfaceVariant = Color(0xFFBCD9CB),
        outline = Color(0xFF3A6150),
        error = Color(0xFFFF8A9B)
    ) else lightColorScheme(
        primary = Color(0xFF2B8762),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFD7F5E7),
        onPrimaryContainer = Color(0xFF0B3826),
        secondary = Color(0xFFCA6085),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFFE5EE),
        onSecondaryContainer = Color(0xFF4B1227),
        tertiary = Color(0xFFB5862A),
        background = Color(0xFFFAFEFC),
        onBackground = Color(0xFF142820),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF142820),
        surfaceVariant = Color(0xFFE8F7F0),
        onSurfaceVariant = Color(0xFF436355),
        outline = Color(0xFFBFE4D3),
        error = Color(0xFFC93B54)
    )

    AureliaAppTheme.SOFT_CREAM -> if (isDark) darkColorScheme(
        primary = Color(0xFFEDC987),
        onPrimary = Color(0xFF3B2806),
        primaryContainer = Color(0xFF573E14),
        onPrimaryContainer = Color(0xFFFFECC9),
        secondary = Color(0xFFF0A6B8),
        onSecondary = Color(0xFF4A1826),
        secondaryContainer = Color(0xFF632839),
        onSecondaryContainer = Color(0xFFFFDCE5),
        tertiary = Color(0xFF8CD3B5),
        background = Color(0xFF1B1710),
        onBackground = Color(0xFFF8F2E7),
        surface = Color(0xFF241E15),
        onSurface = Color(0xFFF8F2E7),
        surfaceVariant = Color(0xFF332B1F),
        onSurfaceVariant = Color(0xFFDCD0BC),
        outline = Color(0xFF61513A),
        error = Color(0xFFFF8A9B)
    ) else lightColorScheme(
        primary = Color(0xFFA6782B),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFFAECD2),
        onPrimaryContainer = Color(0xFF3B2705),
        secondary = Color(0xFFC65E7D),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFFE5ED),
        onSecondaryContainer = Color(0xFF491324),
        tertiary = Color(0xFF3C8A6D),
        background = Color(0xFFFFFCF7),
        onBackground = Color(0xFF2A2215),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF2A2215),
        surfaceVariant = Color(0xFFF8EFE0),
        onSurfaceVariant = Color(0xFF665843),
        outline = Color(0xFFEBD9B8),
        error = Color(0xFFC93B54)
    )

    AureliaAppTheme.POWDER_BLUE -> if (isDark) darkColorScheme(
        primary = Color(0xFF94CCFA),
        onPrimary = Color(0xFF0A2E4D),
        primaryContainer = Color(0xFF1C486E),
        onPrimaryContainer = Color(0xFFD6ECFF),
        secondary = Color(0xFFF0A6CA),
        onSecondary = Color(0xFF481731),
        secondaryContainer = Color(0xFF5E2946),
        onSecondaryContainer = Color(0xFFFFD9EC),
        tertiary = Color(0xFFEAC16C),
        background = Color(0xFF0E1821),
        onBackground = Color(0xFFEBF4FC),
        surface = Color(0xFF14212D),
        onSurface = Color(0xFFEBF4FC),
        surfaceVariant = Color(0xFF1E3142),
        onSurfaceVariant = Color(0xFFBDD3E6),
        outline = Color(0xFF3B5A75),
        error = Color(0xFFFF8A9B)
    ) else lightColorScheme(
        primary = Color(0xFF367AAD),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFDCF0FF),
        onPrimaryContainer = Color(0xFF0A2D4A),
        secondary = Color(0xFFC75E92),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFFE5F1),
        onSecondaryContainer = Color(0xFF49122E),
        tertiary = Color(0xFFB5862A),
        background = Color(0xFFF9FCFF),
        onBackground = Color(0xFF132333),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF132333),
        surfaceVariant = Color(0xFFEAF4FD),
        onSurfaceVariant = Color(0xFF476075),
        outline = Color(0xFFC1DFF7),
        error = Color(0xFFC93B54)
    )
}
