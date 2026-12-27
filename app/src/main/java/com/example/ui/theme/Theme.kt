package com.example.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.preferences.FontPreset
import com.example.data.preferences.StudioThemePreset
import com.example.data.preferences.SurfaceStyle

data class StudioVisualTokens(
    val themePreset: StudioThemePreset = StudioThemePreset.OBSIDIAN_GOLD,
    val surfaceStyle: SurfaceStyle = SurfaceStyle.AMBIENT_GLOW,
    val cardOpacity: Float = 0.88f,
    val showFormatBadges: Boolean = true,
    val activeAccent: Color = Color(0xFF2DD4BF),
    val secondaryAccent: Color = Color(0xFFF5A623)
)

val LocalStudioVisualTokens = staticCompositionLocalOf { StudioVisualTokens() }

data class ThemeSwatchColors(
    val primary: Color,
    val secondary: Color,
    val cardBg: Color,
    val baseBg: Color
)

fun themeColorsFor(preset: StudioThemePreset): ThemeSwatchColors = when (preset) {
    StudioThemePreset.OBSIDIAN_GOLD -> ThemeSwatchColors(
        primary = Color(0xFF2DD4BF),
        secondary = Color(0xFFF5A623),
        cardBg = Color(0xFF101923),
        baseBg = Color(0xFF070C12)
    )
    StudioThemePreset.AURORA_CYAN -> ThemeSwatchColors(
        primary = Color(0xFF22D3EE),
        secondary = Color(0xFF818CF8),
        cardBg = Color(0xFF111A2B),
        baseBg = Color(0xFF070B14)
    )
    StudioThemePreset.CRIMSON_VELVET -> ThemeSwatchColors(
        primary = Color(0xFFFB4D6D),
        secondary = Color(0xFFF5A623),
        cardBg = Color(0xFF211218),
        baseBg = Color(0xFF10070B)
    )
    StudioThemePreset.EMERALD_PULSE -> ThemeSwatchColors(
        primary = Color(0xFF22C55E),
        secondary = Color(0xFFFACC15),
        cardBg = Color(0xFF102016),
        baseBg = Color(0xFF060E09)
    )
    StudioThemePreset.SUNSET_CORAL -> ThemeSwatchColors(
        primary = Color(0xFFFB7149),
        secondary = Color(0xFFFBBF24),
        cardBg = Color(0xFF221612),
        baseBg = Color(0xFF110A07)
    )
    StudioThemePreset.MINIMAL_DAYLIGHT -> ThemeSwatchColors(
        primary = Color(0xFF1D6FE8),
        secondary = Color(0xFFD97706),
        cardBg = Color(0xFFFFFFFF),
        baseBg = Color(0xFFF5F6FA)
    )
}

@Composable
fun FXPlayerTheme(
    themePreset: StudioThemePreset = StudioThemePreset.OBSIDIAN_GOLD,
    useCustomAccentColor: Boolean = false,
    customAccentHue: Float = 172f,
    dynamicTrackTint: Color? = null,
    surfaceStyle: SurfaceStyle = SurfaceStyle.AMBIENT_GLOW,
    cornerRadiusDp: Int = 18,
    cardOpacityPercent: Int = 88,
    fontPreset: FontPreset = FontPreset.OUTFIT,
    textScale: Float = 1.0f,
    showFormatBadges: Boolean = true,
    content: @Composable () -> Unit
) {
    val swatch = themeColorsFor(themePreset)
    val customAccent = Color.hsv(customAccentHue.coerceIn(0f, 360f), 0.78f, 0.94f)

    val effectivePrimary = when {
        useCustomAccentColor -> customAccent
        dynamicTrackTint != null -> dynamicTrackTint
        else -> swatch.primary
    }
    val effectiveSecondary = swatch.secondary
    val isAmoled = !themePreset.isLight && surfaceStyle == SurfaceStyle.AMOLED
    val bgColor = if (isAmoled) Color.Black else swatch.baseBg
    val opacity = (cardOpacityPercent.coerceIn(35, 100) / 100f)
    val surfaceColor = if (isAmoled) {
        Color(0xFF0A0C10).copy(alpha = opacity)
    } else {
        swatch.cardBg.copy(alpha = opacity)
    }

    val colorScheme = if (!themePreset.isLight) {
        darkColorScheme(
            primary = effectivePrimary,
            onPrimary = Color(0xFF071316),
            primaryContainer = effectivePrimary.copy(alpha = 0.22f),
            onPrimaryContainer = effectivePrimary,
            secondary = effectiveSecondary,
            onSecondary = Color(0xFF1A1000),
            secondaryContainer = effectiveSecondary.copy(alpha = 0.20f),
            onSecondaryContainer = effectiveSecondary,
            tertiary = Color(0xFFFB7185),
            onTertiary = Color(0xFF28060D),
            background = bgColor,
            onBackground = Color(0xFFF3F6FA),
            surface = surfaceColor,
            onSurface = Color(0xFFF3F6FA),
            surfaceVariant = swatch.cardBg.copy(alpha = (opacity * 0.9f).coerceAtLeast(0.4f)),
            onSurfaceVariant = Color(0xFF9BA8B8),
            surfaceContainerHigh = swatch.cardBg.copy(alpha = opacity),
            outline = Color.White.copy(alpha = 0.14f)
        )
    } else {
        lightColorScheme(
            primary = effectivePrimary,
            onPrimary = Color.White,
            primaryContainer = effectivePrimary.copy(alpha = 0.15f),
            onPrimaryContainer = Color(0xFF0F172A),
            secondary = effectiveSecondary,
            onSecondary = Color.White,
            secondaryContainer = effectiveSecondary.copy(alpha = 0.15f),
            onSecondaryContainer = Color(0xFF0F172A),
            tertiary = Color(0xFFE11D48),
            onTertiary = Color.White,
            background = bgColor,
            onBackground = Color(0xFF111827),
            surface = surfaceColor,
            onSurface = Color(0xFF111827),
            surfaceVariant = Color(0xFFE8ECF4).copy(alpha = opacity),
            onSurfaceVariant = Color(0xFF526074),
            surfaceContainerHigh = Color.White.copy(alpha = opacity),
            outline = Color(0xFFD0D7E2)
        )
    }

    val safeRadius = cornerRadiusDp.coerceIn(4, 28)
    val shapes = Shapes(
        small = RoundedCornerShape((safeRadius * 0.55f).dp),
        medium = RoundedCornerShape(safeRadius.dp),
        large = RoundedCornerShape((safeRadius + 6).dp),
        extraLarge = RoundedCornerShape((safeRadius + 12).dp)
    )

    val typography = buildStudioTypography(fontPreset, textScale)
    val tokens = StudioVisualTokens(
        themePreset = themePreset,
        surfaceStyle = surfaceStyle,
        cardOpacity = opacity,
        showFormatBadges = showFormatBadges,
        activeAccent = effectivePrimary,
        secondaryAccent = effectiveSecondary
    )

    CompositionLocalProvider(LocalStudioVisualTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapes,
            content = content
        )
    }
}

@Composable
fun StudioBackdropContainer(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val tokens = LocalStudioVisualTokens.current
    val baseBg = MaterialTheme.colorScheme.background
    val primary = tokens.activeAccent
    val secondary = tokens.secondaryAccent

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseBg)
            .drawBehind {
                if (!tokens.themePreset.isLight) {
                    when (tokens.surfaceStyle) {
                        SurfaceStyle.AMBIENT_GLOW -> {
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        primary.copy(alpha = 0.24f),
                                        Color.Transparent
                                    ),
                                    center = Offset(size.width * 0.5f, size.height * 0.14f),
                                    radius = size.maxDimension * 0.72f
                                )
                            )
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        secondary.copy(alpha = 0.10f),
                                        Color.Transparent
                                    ),
                                    center = Offset(size.width * 0.85f, size.height * 0.82f),
                                    radius = size.maxDimension * 0.55f
                                )
                            )
                        }
                        SurfaceStyle.MESH_GRADIENT -> {
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        primary.copy(alpha = 0.22f),
                                        secondary.copy(alpha = 0.16f),
                                        baseBg
                                    ),
                                    start = Offset(0f, 0f),
                                    end = Offset(size.width, size.height)
                                )
                            )
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        primary.copy(alpha = 0.20f),
                                        Color.Transparent
                                    ),
                                    center = Offset(size.width * 0.18f, size.height * 0.75f),
                                    radius = size.maxDimension * 0.6f
                                )
                            )
                        }
                        SurfaceStyle.AMOLED -> Unit
                    }
                } else if (tokens.surfaceStyle == SurfaceStyle.MESH_GRADIENT) {
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                primary.copy(alpha = 0.08f),
                                secondary.copy(alpha = 0.06f),
                                baseBg
                            )
                        )
                    )
                }
            }
    ) {
        content()
    }
}
