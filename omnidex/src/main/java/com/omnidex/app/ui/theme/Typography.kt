package com.omnidex.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.omnidex.app.R

/** Bundled families plus the system default. */
enum class AppFont(val key: String, val label: String, val detail: String) {
    SYSTEM("system", "System default", "The phone's own typeface"),
    INTER("inter", "Inter", "Neutral, highly legible UI sans"),
    MANROPE("manrope", "Manrope", "Rounded geometric sans"),
    LORA("lora", "Lora", "Warm serif for reading"),
    MONO("mono", "JetBrains Mono", "Fixed-width, for keys and JSON");

    companion object {
        fun from(key: String?): AppFont = when (key) {
            // Migrate the old family keys instead of resetting the choice.
            "sans" -> INTER
            "serif" -> LORA
            "mono" -> MONO
            else -> entries.firstOrNull { it.key == key } ?: SYSTEM
        }
    }
}

/** The real FontFamily for a choice; used by the theme and the font preview. */
fun appFontFamily(font: AppFont): FontFamily = when (font) {
    AppFont.SYSTEM -> FontFamily.Default
    AppFont.INTER -> FontFamily(
        Font(R.font.inter_regular, FontWeight.Normal),
        Font(R.font.inter_medium, FontWeight.Medium),
        Font(R.font.inter_semibold, FontWeight.SemiBold)
    )
    AppFont.MANROPE -> FontFamily(
        Font(R.font.manrope, FontWeight.Normal),
        Font(R.font.manrope, FontWeight.Medium),
        Font(R.font.manrope, FontWeight.SemiBold)
    )
    AppFont.LORA -> FontFamily(
        Font(R.font.lora, FontWeight.Normal),
        Font(R.font.lora, FontWeight.Medium),
        Font(R.font.lora, FontWeight.SemiBold)
    )
    AppFont.MONO -> FontFamily(
        Font(R.font.jetbrains_mono, FontWeight.Normal),
        Font(R.font.jetbrains_mono, FontWeight.Medium)
    )
}

/**
 * Type ramp tuned for the settings/vault layout: 32sp display, 15sp section
 * labels, 16sp row titles and 13sp supporting text.
 */
fun appTypography(font: AppFont): Typography {
    val family = appFontFamily(font)
    val base = Typography()
    return base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = family, fontSize = 44.sp, lineHeight = 50.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.5).sp),
        displayMedium = base.displayMedium.copy(fontFamily = family, fontSize = 36.sp, lineHeight = 42.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.4).sp),
        displaySmall = base.displaySmall.copy(fontFamily = family, fontSize = 32.sp, lineHeight = 38.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.4).sp),
        headlineLarge = base.headlineLarge.copy(fontFamily = family, fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.SemiBold),
        headlineMedium = base.headlineMedium.copy(fontFamily = family, fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.SemiBold),
        headlineSmall = base.headlineSmall.copy(fontFamily = family, fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold),
        titleLarge = base.titleLarge.copy(fontFamily = family, fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.Medium),
        titleMedium = base.titleMedium.copy(fontFamily = family, fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.sp),
        titleSmall = base.titleSmall.copy(fontFamily = family, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
        bodyLarge = base.bodyLarge.copy(fontFamily = family, fontSize = 16.sp, lineHeight = 22.sp),
        bodyMedium = base.bodyMedium.copy(fontFamily = family, fontSize = 14.sp, lineHeight = 20.sp),
        bodySmall = base.bodySmall.copy(fontFamily = family, fontSize = 12.sp, lineHeight = 16.sp),
        labelLarge = base.labelLarge.copy(fontFamily = family, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
        labelMedium = base.labelMedium.copy(fontFamily = family, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
        labelSmall = base.labelSmall.copy(fontFamily = family, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium)
    )
}

/** Compact 15sp section header used above every settings group. */
val sectionLabelStyle = TextStyle(
    fontSize = 15.sp,
    lineHeight = 20.sp,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = 0.1.sp
)
