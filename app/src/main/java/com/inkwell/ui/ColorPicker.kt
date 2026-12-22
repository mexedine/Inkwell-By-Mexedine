package com.inkwell.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.spacer
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.FormatColorFill
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColorPicker(
    modifier: Modifier = Modifier,
    viewModel: DrawingViewModel,
    onColorSelected: (Int) -> Unit
) {
    val currentColor = viewModel.brushSettings.value.color
    val showCustomPicker = remember { mutableStateOf(false) }
    val customColor = remember { mutableStateOf(currentColor) }
    val customHue = remember { mutableStateOf(0f) }
    val customSaturation = remember { mutableStateOf(1f) }
    val customValue = remember { mutableStateOf(1f) }

    // Initialize custom color from current
    androidx.compose.runtime.LaunchedEffect(currentColor) {
        val color = android.graphics.Color.valueOf(currentColor)
        val hsv = floatArrayOf(0f, 0f, 0f)
        android.graphics.Color.colorToHSV(color, hsv)
        customHue.value = hsv[0]
        customSaturation.value = hsv[1]
        customValue.value = hsv[2]
        customColor.value = currentColor
    }

    val presetColors = listOf(
        0xFF1A1A1A, 0xFF3D3D3D, 0xFF757575, 0xFFBDBDBD, 0xFFFFFFFF,
        0xFF5D4037, 0xFFC62828, 0xFFEF6C00, 0xFFF9A825, 0xFF2E7D32,
        0xFF00695C, 0xFF1565C0, 0xFF283593, 0xFF6A1B9A, 0xFFC2185B
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Current color preview
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Current Color", fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
                Box(
                    modifier = Modifier.size(48.dp)
                        .background(Color(currentColor), CircleShape)
                        .border(2.dp, MaterialTheme.colorScheme.outline, CircleShape)
                )
            }

            // Preset colors
            Text("Presets", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            androidx.compose.foundation.lazy.LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
            ) {
                items(presetColors) { color ->
                    ColorSwatch(
                        color = color,
                        isSelected = color == currentColor,
                        onClick = {
                            viewModel.setBrushColor(color)
                            onColorSelected(color)
                        }
                    )
                }
            }

            // Custom color picker toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Custom Color", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                androidx.compose.material3.Switch(
                    checked = showCustomPicker.value,
                    onCheckedChange = { showCustomPicker.value = it },
                    colors = androidx.compose.material3.SwitchDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
            }

            if (showCustomPicker.value) {
                CustomColorPicker(
                    hue = customHue.value,
                    saturation = customSaturation.value,
                    value = customValue.value,
                    onHueChange = { customHue.value = it; updateCustomColor() },
                    onSaturationChange = { customSaturation.value = it; updateCustomColor() },
                    onValueChange = { customValue.value = it; updateCustomColor() }
                )
            }
        }
    }

    fun updateCustomColor() {
        val hsv = floatArrayOf(customHue.value, customSaturation.value, customValue.value)
        val color = android.graphics.Color.HSVToColor(hsv)
        customColor.value = color
        viewModel.setBrushColor(color)
        onColorSelected(color)
    }
}

@Composable
fun ColorSwatch(
    color: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(40.dp)
            .background(Color(color), CircleShape)
            .border(if (isSelected) 3.dp else 0.dp, MaterialTheme.colorScheme.primary, CircleShape)
            .padding(2.dp)
            .clickable(interactionSource = interactionSource, onClick = onClick)
            .pointerInput(Unit) {
                androidx.compose.foundation.gestures.detectTapGestures(onTap = onClick)
            }
    ) {}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomColorPicker(
    hue: Float,
    saturation: Float,
    value: Float,
    onHueChange: (Float) -> Unit,
    onSaturationChange: (Float) -> Unit,
    onValueChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hue slider
        VStack("Hue", hue, 0f..360f, onHueChange) { h ->
            val hsv = floatArrayOf(h, 1f, 1f)
            Color.HSVToColor(hsv)
        }

        // Saturation slider
        VStack("Saturation", saturation, 0f..1f, onSaturationChange) { s ->
            val hsv = floatArrayOf(hue, s, 1f)
            Color.HSVToColor(hsv)
        }

        // Value slider
        VStack("Brightness", value, 0f..1f, onValueChange) { v ->
            val hsv = floatArrayOf(hue, saturation, v)
            Color.HSVToColor(hsv)
        }

        // Preview
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Preview", fontSize = 14.sp)
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .background(
                        Color(Color.HSVToColor(floatArrayOf(hue, saturation, value))),
                        RoundedCornerShape(8.dp)
                    )
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
            )
        }
    }
}

@Composable
fun VStack(
    label: String,
    value: Float,
    range: androidx.compose.ui.unit.ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    colorProvider: (Float) -> Color
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text = "%.0f".format(value), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        androidx.compose.material3.Slider(
            modifier = Modifier.fillMaxWidth(),
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            steps = 100,
            colors = androidx.compose.material3.SliderDefaults.colors(
                thumbColor = colorProvider(value),
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                activeTrackColor = colorProvider(value),
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        )
    }
}