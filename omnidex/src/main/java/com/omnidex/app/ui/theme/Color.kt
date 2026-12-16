package com.omnidex.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * Accent hues from the supplied reference: red, orange, yellow, green and blue.
 * They colour text and navigation marks; surfaces stay neutral frosted glass.
 */
enum class AccentPalette(
    val key: String,
    val label: String,
    val hue: Float,
    val saturation: Float,
    val swatch: Color
) {
    MONO("mono", "Mono", 262f, 0.12f, Color(0xFFB9B2C6)),
    RED("red", "Red", 0f, 0.92f, Color(0xFFD93B3B)),
    ORANGE("orange", "Orange", 31f, 0.95f, Color(0xFFF5A03C)),
    YELLOW("yellow", "Yellow", 54f, 0.92f, Color(0xFFF2E33D)),
    GREEN("green", "Green", 131f, 0.62f, Color(0xFF66D36E)),
    BLUE("blue", "Blue", 232f, 0.68f, Color(0xFF3547C9)),
    DYNAMIC("dynamic", "Dynamic", 232f, 0.68f, Color(0xFF546E7A));

    companion object {
        val swatches = listOf(RED, ORANGE, YELLOW, GREEN, BLUE)
        fun from(key: String?): AccentPalette = entries.firstOrNull { it.key == key } ?: BLUE
    }
}

/** Material "palette style" variants. */
enum class PaletteStyle(
    val key: String,
    val label: String,
    val chroma: Float,
    val hueShift: Float
) {
    TONAL("tonal", "Tonal spot", 1.00f, 0f),
    NEUTRAL("neutral", "Neutral", 0.42f, 0f),
    VIBRANT("vibrant", "Vibrant", 1.55f, 0f),
    EXPRESSIVE("expressive", "Expressive", 1.15f, 28f);

    companion object {
        fun from(key: String?): PaletteStyle = entries.firstOrNull { it.key == key } ?: TONAL
    }
}

/**
 * A compact HCT-flavoured tonal palette: hue stays fixed, saturation follows
 * the palette style's chroma, lightness is the M3 tone value.
 */
private fun tone(hue: Float, saturation: Float, lightness: Float): Color {
    val h = ((hue % 360f) + 360f) % 360f
    val s = saturation.coerceIn(0f, 1f)
    val l = lightness.coerceIn(0f, 1f)
    // No damping: the saturation slider is in charge, not the tone curve.
    return Color.hsl(h, s, l)
}

/** Main colour scheme builder. */
object Palette {

    fun scheme(
        accent: AccentPalette,
        style: PaletteStyle,
        dark: Boolean,
        pureBlack: Boolean = false,
        dynamicSeed: Color? = null
    ): ColorScheme {
        val hue = (dynamicSeed?.let { hueOf(it) } ?: accent.hue) + style.hueShift
        // Push every accent to full saturation by default; the slider can still
        // lower it. Mono stays deliberately low-chroma.
        val sat = accent.saturation.coerceIn(0.02f, 1f)
        // Surfaces stay near-neutral; the accent belongs to text and nav marks.
        val neutralSat = 0.018f

        return if (!dark) {
            val surface = tone(hue, neutralSat, 0.968f)
            val variant = tone(hue, (neutralSat * 2.4f).coerceIn(0.012f, 0.09f), 0.885f)
            lightColorScheme(
                primary = tone(hue, sat, 0.335f),
                onPrimary = tone(hue, 0.06f, 1f),
                primaryContainer = tone(hue, sat * 0.55f, 0.87f),
                onPrimaryContainer = tone(hue, sat * 0.8f, 0.16f),
                secondary = tone(hue + 24f, sat * 0.45f, 0.40f),
                onSecondary = tone(hue, 0.05f, 1f),
                secondaryContainer = tone(hue + 24f, sat * 0.28f, 0.88f),
                onSecondaryContainer = tone(hue + 24f, sat * 0.55f, 0.18f),
                tertiary = tone(hue - 55f, sat * 0.5f, 0.42f),
                onTertiary = tone(hue, 0.05f, 1f),
                tertiaryContainer = tone(hue - 55f, sat * 0.3f, 0.89f),
                onTertiaryContainer = tone(hue - 55f, sat * 0.6f, 0.18f),
                error = Color(0xFFB3261E),
                onError = Color(0xFFFFFFFF),
                errorContainer = Color(0xFFF9DEDC),
                onErrorContainer = Color(0xFF410E0B),
                background = surface,
                onBackground = tone(hue, neutralSat * 3f, 0.11f),
                surface = surface,
                onSurface = tone(hue, neutralSat * 3f, 0.11f),
                surfaceVariant = variant,
                onSurfaceVariant = tone(hue, neutralSat * 3.4f, 0.30f),
                outline = tone(hue, (neutralSat * 3.4f).coerceIn(0.02f, 0.13f), 0.53f),
                outlineVariant = tone(hue, (neutralSat * 3f).coerceIn(0.015f, 0.10f), 0.78f),
                scrim = Color(0xFF000000),
                inverseSurface = tone(hue, neutralSat * 3f, 0.20f),
                inverseOnSurface = tone(hue, neutralSat, 0.95f),
                inversePrimary = tone(hue, sat * 0.7f, 0.80f),
                surfaceTint = tone(hue, sat, 0.40f)
            )
        } else {
            val surface = if (pureBlack) Color(0xFF000000) else tone(hue, neutralSat, 0.085f)
            val variant = if (pureBlack) Color(0xFF141118)
            else tone(hue, (neutralSat * 2.4f).coerceIn(0.012f, 0.09f), 0.165f)
            darkColorScheme(
                primary = tone(hue, sat * 0.85f, 0.78f),
                onPrimary = tone(hue, sat, 0.18f),
                primaryContainer = tone(hue, sat * 0.7f, 0.34f),
                onPrimaryContainer = tone(hue, sat * 0.5f, 0.92f),
                secondary = tone(hue + 24f, sat * 0.45f, 0.80f),
                onSecondary = tone(hue + 24f, sat * 0.6f, 0.18f),
                secondaryContainer = tone(hue + 24f, sat * 0.4f, 0.30f),
                onSecondaryContainer = tone(hue + 24f, sat * 0.35f, 0.92f),
                tertiary = tone(hue - 55f, sat * 0.55f, 0.82f),
                onTertiary = tone(hue - 55f, sat * 0.6f, 0.18f),
                tertiaryContainer = tone(hue - 55f, sat * 0.45f, 0.32f),
                onTertiaryContainer = tone(hue - 55f, sat * 0.35f, 0.92f),
                error = Color(0xFFF2B8B5),
                onError = Color(0xFF601410),
                errorContainer = Color(0xFF8C1D18),
                onErrorContainer = Color(0xFFF9DEDC),
                background = surface,
                onBackground = tone(hue, neutralSat * 3f, 0.93f),
                surface = surface,
                onSurface = tone(hue, neutralSat * 3f, 0.93f),
                surfaceVariant = variant,
                onSurfaceVariant = tone(hue, neutralSat * 3.4f, 0.79f),
                outline = tone(hue, (neutralSat * 3.4f).coerceIn(0.02f, 0.13f), 0.56f),
                outlineVariant = tone(hue, (neutralSat * 3f).coerceIn(0.015f, 0.10f), 0.27f),
                scrim = Color(0xFF000000),
                inverseSurface = tone(hue, neutralSat, 0.92f),
                inverseOnSurface = tone(hue, neutralSat * 3f, 0.16f),
                inversePrimary = tone(hue, sat, 0.38f),
                surfaceTint = tone(hue, sat, 0.78f)
            )
        }
    }

    private fun hueOf(color: Color): Float {
        val max = maxOf(color.red, color.green, color.blue)
        val min = minOf(color.red, color.green, color.blue)
        val d = max - min
        if (d == 0f) return 214f
        val h = when (max) {
            color.red -> ((color.green - color.blue) / d) % 6f
            color.green -> ((color.blue - color.red) / d) + 2f
            else -> ((color.red - color.green) / d) + 4f
        }
        return (h * 60f + 360f) % 360f
    }
}

/**
 * Extra surfaces the expressive layout needs on top of [ColorScheme].
 * Rows are tinted versions of the canvas; [shading] scales the tint strength.
 */
data class AppColors(
    val canvas: Color,
    val canvasBottom: Color,
    val row: Color,
    val rowInset: Color,
    val rowStrong: Color,
    val hairline: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val trackOff: Color,
    val knobOff: Color,
    val glassTop: Color,
    val glassBottom: Color,
    val glassBorder: Color,
    val glassRow: Color,
    val glassSheen: Color,
    val error: Color = Color(0xFFEF4444),
    val warning: Color = Color(0xFFF59E0B)
) {
    /** Third-level text: quieter than [textSecondary], still legible on [row]. */
    val textTertiary: Color get() = textSecondary.copy(alpha = 0.72f)

    companion object {
        fun of(
            scheme: ColorScheme,
            dark: Boolean,
            surfaceTransparency: Float = 0f
        ): AppColors {
            val canvas = scheme.background
            val tint = scheme.surfaceTint
            val neutral = if (dark) Color(0xFF2A2733) else Color(0xFFD6CFDF)
            // Surface shading was fixed at 64%; the accent now does most of the tinting.
            val strength = 0.64f
            val tintedNeutral = lerp(neutral, tint, if (dark) 0.16f else 0.08f)
            val baseRow = lerp(canvas, tintedNeutral, strength)
            // Dark mode is smoked, accent-tinted glass; light mode stays clear.
            val rowBase = if (dark) lerp(baseRow, scheme.primary, 0.10f) else baseRow
            val alpha = (1f - surfaceTransparency).coerceIn(0.35f, 1f)
            val row = rowBase.copy(alpha = alpha)
            val rowStrong = lerp(rowBase, if (dark) Color.White else Color.Black, if (dark) 0.06f else 0.05f)
                .copy(alpha = (alpha + 0.14f).coerceAtMost(1f))
            val rowInset = lerp(rowBase, scheme.primary, if (dark) 0.20f else 0.10f)
                .copy(alpha = (alpha + 0.04f).coerceAtMost(1f))
            val accent = scheme.primary
            val canvasBottom = canvas
            return AppColors(
                canvas = canvas,
                canvasBottom = canvasBottom,
                row = row,
                rowInset = rowInset,
                rowStrong = rowStrong,
                hairline = lerp(row, scheme.onSurface, 0.10f),
                accent = accent,
                onAccent = scheme.onPrimary,
                accentSoft = lerp(rowBase, accent, 0.30f),
                textPrimary = if (dark) Color.White else Color.Black,
                textSecondary = (if (dark) Color.White else Color.Black).copy(alpha = 0.66f),
                trackOff = lerp(row, scheme.onSurfaceVariant, 0.22f),
                knobOff = lerp(row, scheme.onSurfaceVariant, 0.45f),
                glassTop = (if (dark) lerp(Color(0xFF17171A), accent, 0.13f) else scheme.surface)
                    .copy(alpha = (if (dark) 0.78f else 0.76f) * alpha),
                glassBottom = (if (dark) lerp(Color(0xFF0F0F12), accent, 0.17f) else scheme.surface)
                    .copy(alpha = (if (dark) 0.66f else 0.62f) * alpha),
                glassBorder = scheme.onSurface.copy(alpha = if (dark) 0.16f else 0.12f),
                glassRow = rowBase.copy(alpha = (if (dark) 0.80f else 0.74f) * alpha),
                glassSheen = if (dark) Color.White.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.28f),
                error = if (dark) Color(0xFFF87171) else Color(0xFFDC2626),
                warning = if (dark) Color(0xFFFBBF24) else Color(0xFFD97706)
            )
        }
    }
}

/** Semantic accent colours used by brand chips and type badges. */
object TypeColors {
    val token = Color(0xFF1F5FA8)
    val api = Color(0xFF2E7D32)
    val json = Color(0xFF7B5BB8)
    val link = Color(0xFFB26A00)
    val note = Color(0xFF5A6270)
}

/** Bright gold used for favourite stars. */
val FavoriteGold = Color(0xFFFFC02E)

/** Green used for verified credentials and successful checks. */
val VerifiedGreen = Color(0xFF22C55E)
