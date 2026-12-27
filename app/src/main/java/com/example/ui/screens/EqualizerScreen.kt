package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.preferences.EqPreset
import com.example.data.preferences.UserPreferences
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EqualizerScreen(
    preferences: UserPreferences,
    onSetEqPreset: (EqPreset) -> Unit,
    onSetEqBandDb: (Int, Int) -> Unit,
    onSetBassBoost: (Int) -> Unit,
    onSetPlaybackSpeed: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val freqLabels = remember { listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz") }
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "SOUND ENGINE",
                    style = MaterialTheme.typography.labelSmall,
                    color = primary,
                    letterSpacing = 1.6.sp
                )
                Text(
                    text = "FX Equalizer & Bass",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Live EQ Curve Preview Card
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = primary)
                            Text(
                                text = "Frequency Response • ${preferences.eqPreset.labelBn}",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Text(
                            text = "Bass ${(preferences.bassBoostStrength / 10)}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = secondary
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                    ) {
                        val w = size.width
                        val h = size.height
                        val midY = h / 2f
                        drawLine(
                            color = primary.copy(alpha = 0.2f),
                            start = Offset(0f, midY),
                            end = Offset(w, midY),
                            strokeWidth = 2f
                        )
                        val points = preferences.eqBandsDb.mapIndexed { idx, db ->
                            val x = (idx / 4f) * (w - 32f) + 16f
                            val y = midY - (db / 6f) * (h * 0.38f)
                            Offset(x, y)
                        }
                        val path = Path().apply {
                            points.forEachIndexed { idx, pt ->
                                if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                            }
                        }
                        drawPath(
                            path = path,
                            color = primary,
                            style = Stroke(width = 5f, cap = StrokeCap.Round)
                        )
                        points.forEach { pt ->
                            drawCircle(color = secondary, radius = 9f, center = pt)
                        }
                    }
                }
            }
        }

        // Presets
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(text = "Sound Presets", style = MaterialTheme.typography.titleLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EqPreset.entries.forEach { preset ->
                            FilterChip(
                                selected = preferences.eqPreset == preset,
                                onClick = { onSetEqPreset(preset) },
                                label = { Text(preset.labelBn) }
                            )
                        }
                    }
                }
            }
        }

        // 5-Band Sliders + Bass Boost
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(text = "5-Band Equalizer", style = MaterialTheme.typography.titleLarge)
                    preferences.eqBandsDb.forEachIndexed { index, db ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = freqLabels.getOrElse(index) { "" },
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.width(54.dp)
                            )
                            Slider(
                                value = db.toFloat(),
                                onValueChange = { onSetEqBandDb(index, it.roundToInt()) },
                                valueRange = -6f..6f,
                                steps = 11,
                                colors = SliderDefaults.colors(
                                    thumbColor = primary,
                                    activeTrackColor = primary
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (db > 0) "+$db dB" else "$db dB",
                                style = MaterialTheme.typography.labelSmall,
                                color = primary,
                                modifier = Modifier.width(48.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Bass Boost", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "${preferences.bassBoostStrength / 10}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = secondary
                        )
                    }
                    Slider(
                        value = preferences.bassBoostStrength.toFloat(),
                        onValueChange = { onSetBassBoost(it.roundToInt()) },
                        valueRange = 0f..1000f,
                        colors = SliderDefaults.colors(
                            thumbColor = secondary,
                            activeTrackColor = secondary
                        )
                    )
                }
            }
        }

        // Playback Speed Quick Control
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(text = "Playback Speed", style = MaterialTheme.typography.titleLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                            FilterChip(
                                selected = preferences.defaultPlaybackSpeed == speed,
                                onClick = { onSetPlaybackSpeed(speed) },
                                label = { Text("${speed}x") }
                            )
                        }
                    }
                }
            }
        }
    }
}
