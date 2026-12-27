package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.MediaItemEntity
import com.example.data.model.MediaType
import com.example.data.preferences.AudioArtworkStyle
import com.example.data.preferences.FontPreset
import com.example.data.preferences.ListDensity
import com.example.data.preferences.StudioThemePreset
import com.example.data.preferences.SurfaceStyle
import com.example.data.preferences.UserPreferences
import com.example.ui.components.MediaThumbnail
import com.example.ui.theme.fontFamilyFor
import com.example.ui.theme.themeColorsFor
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomizeScreen(
    preferences: UserPreferences,
    currentMediaItem: MediaItemEntity?,
    onSetThemePreset: (StudioThemePreset) -> Unit,
    onSetUseCustomAccent: (Boolean) -> Unit,
    onSetCustomAccentHue: (Float) -> Unit,
    onSetDynamicTrackTint: (Boolean) -> Unit,
    onSetSurfaceStyle: (SurfaceStyle) -> Unit,
    onSetCardCornerRadiusDp: (Int) -> Unit,
    onSetCardOpacityPercent: (Int) -> Unit,
    onSetFontPreset: (FontPreset) -> Unit,
    onSetTextScale: (Float) -> Unit,
    onSetShowFormatBadges: (Boolean) -> Unit,
    onSetListDensity: (ListDensity) -> Unit,
    onSetShowHeroBanner: (Boolean) -> Unit,
    onSetCustomTagline: (String) -> Unit,
    onSetDefaultSpeed: (Float) -> Unit,
    onSetSeekIntervalSec: (Int) -> Unit,
    onSetControlsAutoHideSec: (Int) -> Unit,
    onSetDefaultZoomCrop: (Boolean) -> Unit,
    onSetBackgroundAudio: (Boolean) -> Unit,
    onSetAudioArtworkStyle: (AudioArtworkStyle) -> Unit,
    onSetVisualizerAnimation: (Boolean) -> Unit,
    onResetAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    var taglineDraft by remember(preferences.customBannerTagline) {
        mutableStateOf(preferences.customBannerTagline)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header: STUDIO DESIGN + Customize Everything + Reset Icon
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "STUDIO DESIGN",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = 1.6.sp
                    )
                    Text(
                        text = "Customize Everything",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(
                    onClick = onResetAll,
                    modifier = Modifier.testTag("reset_customization_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Reset customization",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Live Preview Card (exact visual match to reference screenshots)
        item {
            LiveStudioPreviewCard(
                preferences = preferences,
                currentMediaItem = currentMediaItem
            )
        }

        // Section 1: Theme & Accent Color
        item {
            StudioGlassCard(
                title = "Theme & Accent Color",
                icon = Icons.Rounded.Palette
            ) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(StudioThemePreset.entries) { preset ->
                        ThemePresetCard(
                            preset = preset,
                            selected = preferences.themePreset == preset,
                            onClick = { onSetThemePreset(preset) }
                        )
                    }
                }

                StudioSwitchRow(
                    title = "Use Custom Accent Color",
                    subtitle = "Override theme accent with your chosen hue",
                    checked = preferences.useCustomAccentColor,
                    onCheckedChange = onSetUseCustomAccent,
                    modifier = Modifier.testTag("custom_accent_switch")
                )

                if (preferences.useCustomAccentColor) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Custom Hue",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(Color.hsv(preferences.customAccentHue, 0.78f, 0.94f))
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            Color.hsv(0f, 0.85f, 0.95f),
                                            Color.hsv(60f, 0.85f, 0.95f),
                                            Color.hsv(120f, 0.85f, 0.95f),
                                            Color.hsv(180f, 0.85f, 0.95f),
                                            Color.hsv(240f, 0.85f, 0.95f),
                                            Color.hsv(300f, 0.85f, 0.95f),
                                            Color.hsv(360f, 0.85f, 0.95f)
                                        )
                                    )
                                )
                        )
                        Slider(
                            value = preferences.customAccentHue,
                            onValueChange = onSetCustomAccentHue,
                            valueRange = 0f..360f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color.hsv(preferences.customAccentHue, 0.8f, 0.95f),
                                activeTrackColor = Color.hsv(preferences.customAccentHue, 0.8f, 0.95f)
                            )
                        )
                    }
                }

                StudioSwitchRow(
                    title = "Dynamic Track Accent Tint",
                    subtitle = "Adapt accent color to each song's cover palette",
                    checked = preferences.dynamicTrackAccentTint,
                    onCheckedChange = onSetDynamicTrackTint,
                    modifier = Modifier.testTag("dynamic_track_tint_switch")
                )
            }
        }

        // Section 2: Background & Surface
        item {
            StudioGlassCard(
                title = "Background & Surface",
                icon = Icons.Rounded.Image
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SurfaceStyle.entries.forEach { style ->
                        val selected = preferences.surfaceStyle == style
                        Surface(
                            onClick = { onSetSurfaceStyle(style) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("surface_${style.name.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 11.dp, horizontal = 4.dp)
                            ) {
                                Text(
                                    text = style.displayName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                StudioSliderRow(
                    label = "Corner Roundness",
                    valueLabel = "${preferences.cardCornerRadiusDp} dp",
                    value = preferences.cardCornerRadiusDp.toFloat(),
                    valueRange = 4f..28f,
                    onValueChange = { onSetCardCornerRadiusDp(it.roundToInt()) }
                )

                StudioSliderRow(
                    label = "Card Opacity (Glass)",
                    valueLabel = "${preferences.cardOpacityPercent}%",
                    value = preferences.cardOpacityPercent.toFloat(),
                    valueRange = 35f..100f,
                    onValueChange = { onSetCardOpacityPercent(it.roundToInt()) }
                )
            }
        }

        // Section 3: Typography & Font
        item {
            StudioGlassCard(
                title = "Typography & Font",
                icon = Icons.Rounded.TextFields
            ) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(FontPreset.entries) { font ->
                        FontPresetCard(
                            preset = font,
                            selected = preferences.fontPreset == font,
                            onClick = { onSetFontPreset(font) }
                        )
                    }
                }

                StudioSliderRow(
                    label = "Text Scale",
                    valueLabel = String.format(Locale.US, "%.2fx", preferences.textScale),
                    value = preferences.textScale,
                    valueRange = 0.85f..1.25f,
                    onValueChange = onSetTextScale
                )

                StudioSwitchRow(
                    title = "Show Format Badges",
                    subtitle = "Display MP3, MP4, 1080p pills on media cards",
                    checked = preferences.showFormatBadges,
                    onCheckedChange = onSetShowFormatBadges
                )
            }
        }

        // Section 4: Layout & Player Controls
        item {
            StudioGlassCard(
                title = "Layout & Player Controls",
                icon = Icons.Rounded.Tune
            ) {
                Text(text = "Library Density", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ListDensity.entries.forEach { density ->
                        FilterChip(
                            selected = preferences.listDensity == density,
                            onClick = { onSetListDensity(density) },
                            label = { Text(density.labelBn) }
                        )
                    }
                }

                StudioSwitchRow(
                    title = "Show Home Studio Banner",
                    subtitle = "Display FX PLAYER hero banner on Home screen",
                    checked = preferences.showHeroBanner,
                    onCheckedChange = onSetShowHeroBanner
                )

                if (preferences.showHeroBanner) {
                    OutlinedTextField(
                        value = taglineDraft,
                        onValueChange = {
                            taglineDraft = it
                            onSetCustomTagline(it)
                        },
                        label = { Text("Custom Banner Tagline") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_tagline_input")
                    )
                }

                Text(text = "Audio Artwork Style", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AudioArtworkStyle.entries.forEach { style ->
                        FilterChip(
                            selected = preferences.audioArtworkStyle == style,
                            onClick = { onSetAudioArtworkStyle(style) },
                            label = { Text(style.labelBn) }
                        )
                    }
                }

                Text(text = "Default Playback Speed", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                        FilterChip(
                            selected = preferences.defaultPlaybackSpeed == speed,
                            onClick = { onSetDefaultSpeed(speed) },
                            label = { Text("${speed}x") }
                        )
                    }
                }

                Text(text = "Seek Skip Interval", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 15, 30).forEach { sec ->
                        FilterChip(
                            selected = preferences.seekIntervalSeconds == sec,
                            onClick = { onSetSeekIntervalSec(sec) },
                            label = { Text("${sec}s") }
                        )
                    }
                }

                Text(text = "Video Controls Auto-Hide", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 4, 6).forEach { sec ->
                        FilterChip(
                            selected = preferences.controlsAutoHideSeconds == sec,
                            onClick = { onSetControlsAutoHideSec(sec) },
                            label = { Text("${sec}s") }
                        )
                    }
                }

                StudioSwitchRow(
                    title = "Zoom-to-Fill Video by Default",
                    subtitle = "Crop video edges to fill the screen",
                    checked = preferences.defaultVideoZoomCrop,
                    onCheckedChange = onSetDefaultZoomCrop
                )

                StudioSwitchRow(
                    title = "Keep Video Audio in Background",
                    subtitle = "Continue listening when leaving video screen",
                    checked = preferences.backgroundAudioForVideo,
                    onCheckedChange = onSetBackgroundAudio
                )

                StudioSwitchRow(
                    title = "Animated Disc & Equalizer",
                    subtitle = "Spin vinyl disc and animate equalizer bars",
                    checked = preferences.enableVisualizerAnimation,
                    onCheckedChange = onSetVisualizerAnimation
                )
            }
        }
    }
}

@Composable
private fun LiveStudioPreviewCard(
    preferences: UserPreferences,
    currentMediaItem: MediaItemEntity?
) {
    val primary = MaterialTheme.colorScheme.primary
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_vinyl_fallback)
    } else {
        null
    }
    val trackTitle = currentMediaItem?.title ?: "FX Studio • Acoustic Session"
    val formatTag = when {
        currentMediaItem?.mediaType == MediaType.VIDEO -> "MP4"
        currentMediaItem != null -> currentMediaItem.mimeType.substringAfter('/').uppercase().take(5)
        else -> "MP3"
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, primary.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(
                            if (preferences.audioArtworkStyle == AudioArtworkStyle.VINYL_DISC) {
                                CircleShape
                            } else {
                                MaterialTheme.shapes.small
                            }
                        )
                ) {
                    if (currentMediaItem != null) {
                        MediaThumbnail(item = currentMediaItem, modifier = Modifier.fillMaxSize())
                    } else {
                        AsyncImage(
                            model = R.drawable.img_vinyl_fallback,
                            contentDescription = "Preview Artwork",
                            placeholder = previewPainter,
                            error = previewPainter,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                }

                Spacer(Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "LIVE PREVIEW  •  ${preferences.themePreset.displayName.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = trackTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (preferences.showFormatBadges) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = primary.copy(alpha = 0.22f)
                            ) {
                                Text(
                                    text = formatTag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = primary,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "${preferences.fontPreset.displayName} • ${preferences.audioArtworkStyle.labelBn}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Dashed accent progress strip matching screenshot
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                repeat(22) { idx ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(
                                if (idx < 14) primary else primary.copy(alpha = 0.25f)
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemePresetCard(
    preset: StudioThemePreset,
    selected: Boolean,
    onClick: () -> Unit
) {
    val swatch = themeColorsFor(preset)
    val textColor = if (preset.isLight) Color(0xFF111827) else Color.White
    val borderColor = when {
        selected -> swatch.secondary
        preset.isLight -> Color(0xFFD1D5DB)
        else -> Color.White.copy(alpha = 0.14f)
    }

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = swatch.cardBg,
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
        modifier = Modifier
            .width(142.dp)
            .testTag("theme_preset_${preset.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(swatch.secondary)
                    )
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(swatch.primary)
                    )
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected",
                        tint = swatch.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = preset.displayName,
                style = MaterialTheme.typography.titleSmall,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FontPresetCard(
    preset: FontPreset,
    selected: Boolean,
    onClick: () -> Unit
) {
    val family = fontFamilyFor(preset)
    val primary = MaterialTheme.colorScheme.primary
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = if (selected) primary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(
            width = if (selected) 1.6.dp else 1.dp,
            color = if (selected) primary else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier.width(136.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Aa",
                fontFamily = family,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) primary else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = preset.displayName,
                fontFamily = family,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = preset.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StudioGlassCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
            content()
        }
    }
}

@Composable
private fun StudioSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}

@Composable
private fun StudioSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
            )
        )
    }
}
