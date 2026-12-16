package com.omnidex.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import com.omnidex.app.data.AppSettings
import com.omnidex.app.ui.motion.LocalMotionScale

val LocalAppColors = staticCompositionLocalOf<AppColors> {
    error("LocalAppColors accessed outside OmniDexTheme")
}

/** Current settings, available to any component that needs one of the live knobs. */
val LocalAppSettings = staticCompositionLocalOf<AppSettings> { AppSettings() }

object OmniDexTheme {
    val colors: AppColors
        @Composable get() = LocalAppColors.current
    val settings: AppSettings
        @Composable get() = LocalAppSettings.current
}

@Composable
fun OmniDexTheme(
    settings: AppSettings,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val dark = when (settings.themeMode) {
        "light" -> false
        "dark" -> true
        else -> systemDark
    }

    val dynamicSeed = remember(settings.accent, dark) {
        if (settings.accent == AccentPalette.DYNAMIC.key && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val scheme = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            scheme.primary
        } else null
    }

    val accent = AccentPalette.from(settings.accent)
    val scheme = remember(accent, dark, settings.pureBlack, dynamicSeed, settings.paletteSaturation) {
        Palette.scheme(
            accent = accent,
            style = PaletteStyle.TONAL,
            dark = dark,
            pureBlack = settings.pureBlack,
            dynamicSeed = dynamicSeed,
            saturation = settings.paletteSaturation
        )
    }
    val vividText = (0.10f + ((settings.paletteSaturation - 0.5f) / 2f).coerceIn(0f, 1f) * 0.40f)
    val colors = remember(scheme, dark, settings.surfaceTransparency, vividText) {
        AppColors.of(scheme, dark, settings.surfaceTransparency, vividText)
    }

    val baseDensity = LocalDensity.current
    val density = remember(baseDensity, settings.uiScale) {
        Density(baseDensity.density * settings.uiScale.coerceIn(0.75f, 1.3f), baseDensity.fontScale)
    }

    val typography = remember(settings.font) { appTypography(AppFont.from(settings.font)) }
    val motionScale = settings.animationScale.coerceIn(0.5f, 1.6f)

    // Keep the transparent bars readable: dark icons on light surfaces and back.
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }

    CompositionLocalProvider(
        LocalDensity provides density,
        LocalAppColors provides colors,
        LocalAppSettings provides settings,
        LocalMotionScale provides motionScale
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = typography,
            shapes = appShapes(settings.cornerScale),
            content = content
        )
    }
}

/** Walks ContextWrappers until the hosting Activity is found. */
private tailrec fun android.content.Context.findActivity(): android.app.Activity? = when (this) {
    is android.app.Activity -> this
    is android.content.ContextWrapper -> baseContext.findActivity()
    else -> null
}
