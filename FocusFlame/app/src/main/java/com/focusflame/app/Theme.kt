package com.focusflame.app

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.ColorUtils

private fun hsl(h: Float, s: Float, l: Float): Color =
    Color(ColorUtils.HSLToColor(floatArrayOf(((h % 360f) + 360f) % 360f, s.coerceIn(0f, 1f), l.coerceIn(0f, 1f))))

/** Schema Material 3 generato da un colore seme (usato quando non c'è Material You dinamico). */
fun schemeFromSeed(seed: Int, dark: Boolean): ColorScheme {
    val seedHsl = FloatArray(3)
    ColorUtils.colorToHSL(seed, seedHsl)
    val h = seedHsl[0]
    val s = seedHsl[1].coerceIn(0.40f, 0.85f)
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return if (!dark) base.copy(
        primary = hsl(h, s, 0.40f), onPrimary = Color.White,
        primaryContainer = hsl(h, s, 0.90f), onPrimaryContainer = hsl(h, s, 0.12f),
        secondary = hsl(h, 0.25f, 0.40f), onSecondary = Color.White,
        secondaryContainer = hsl(h, 0.30f, 0.90f), onSecondaryContainer = hsl(h, 0.30f, 0.12f),
        tertiary = hsl(h + 60f, 0.40f, 0.40f), onTertiary = Color.White,
        tertiaryContainer = hsl(h + 60f, 0.45f, 0.90f), onTertiaryContainer = hsl(h + 60f, 0.45f, 0.12f),
        background = hsl(h, 0.20f, 0.98f), onBackground = hsl(h, 0.10f, 0.10f),
        surface = hsl(h, 0.20f, 0.98f), onSurface = hsl(h, 0.10f, 0.10f),
        surfaceVariant = hsl(h, 0.20f, 0.90f), onSurfaceVariant = hsl(h, 0.12f, 0.30f),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = hsl(h, 0.20f, 0.96f),
        surfaceContainer = hsl(h, 0.20f, 0.94f),
        surfaceContainerHigh = hsl(h, 0.20f, 0.92f),
        surfaceContainerHighest = hsl(h, 0.20f, 0.90f),
        outline = hsl(h, 0.08f, 0.48f), outlineVariant = hsl(h, 0.15f, 0.80f)
    ) else base.copy(
        primary = hsl(h, s, 0.78f), onPrimary = hsl(h, s, 0.18f),
        primaryContainer = hsl(h, s, 0.28f), onPrimaryContainer = hsl(h, s, 0.90f),
        secondary = hsl(h, 0.30f, 0.78f), onSecondary = hsl(h, 0.30f, 0.18f),
        secondaryContainer = hsl(h, 0.25f, 0.28f), onSecondaryContainer = hsl(h, 0.30f, 0.90f),
        tertiary = hsl(h + 60f, 0.45f, 0.78f), onTertiary = hsl(h + 60f, 0.45f, 0.18f),
        tertiaryContainer = hsl(h + 60f, 0.35f, 0.28f), onTertiaryContainer = hsl(h + 60f, 0.45f, 0.90f),
        background = hsl(h, 0.12f, 0.08f), onBackground = hsl(h, 0.08f, 0.90f),
        surface = hsl(h, 0.12f, 0.08f), onSurface = hsl(h, 0.08f, 0.90f),
        surfaceVariant = hsl(h, 0.10f, 0.26f), onSurfaceVariant = hsl(h, 0.08f, 0.78f),
        surfaceContainerLowest = hsl(h, 0.12f, 0.05f),
        surfaceContainerLow = hsl(h, 0.12f, 0.10f),
        surfaceContainer = hsl(h, 0.12f, 0.12f),
        surfaceContainerHigh = hsl(h, 0.12f, 0.16f),
        surfaceContainerHighest = hsl(h, 0.12f, 0.20f),
        outline = hsl(h, 0.06f, 0.58f), outlineVariant = hsl(h, 0.08f, 0.30f)
    )
}

@Composable
fun isAppDark(): Boolean {
    val st by Store.settings.collectAsState()
    return when (st.themeMode) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }
}

@Composable
fun FocusTheme(content: @Composable () -> Unit) {
    val st by Store.settings.collectAsState()
    val dark = isAppDark()
    val ctx = LocalContext.current
    val scheme = if (st.dynamic && Build.VERSION.SDK_INT >= 31) {
        if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
    } else {
        schemeFromSeed(st.seed, dark)
    }
    MaterialTheme(colorScheme = scheme, typography = Typography(), content = content)
}
