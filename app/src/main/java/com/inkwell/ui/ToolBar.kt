package com.inkwell.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inkwell.model.BrushType
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolBar(
    modifier: Modifier = Modifier,
    viewModel: DrawingViewModel,
    onToolSelected: (BrushType) -> Unit
) {
    val tools = listOf(
        BrushType.PENCIL,
        BrushType.PEN,
        BrushType.CRAYON,
        BrushType.WATERCOLOR,
        BrushType.MARKER,
        BrushType.AIRBRUSH,
        BrushType.ERASER,
        BrushType.LASSO,
        BrushType.MOVE,
        BrushType.TRANSFORM,
        BrushType.FILL,
        BrushType.EYEDROPPER
    )

    Surface(
        modifier = modifier
            .fillMaxHeight()
            .width(56.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 4.dp
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(top = 16.dp))

            tools.forEach { tool ->
                ToolButton(
                    tool = tool,
                    isSelected = viewModel.selectedTool.value == tool,
                    onClick = { onToolSelected(tool) }
                )
            }

            androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(bottom = 16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolButton(
    tool: BrushType,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val colors = androidx.compose.material3.IconButtonDefaults.iconButtonColors(
        containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
    )

    IconButton(
        onClick = onClick,
        modifier = modifier.size(48.dp),
        interactionSource = interactionSource,
        colors = colors,
        shape = RoundedCornerShape(12.dp)
    ) {
        Icon(
            imageVector = getToolIcon(tool),
            contentDescription = tool.displayName,
            tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun BrushSizeSlider(
    viewModel: DrawingViewModel,
    modifier: Modifier = Modifier
) {
    val brushSize = viewModel.brushSettings.value.size
    val opacity = viewModel.brushSettings.value.opacity
    val hardness = viewModel.brushSettings.value.hardness

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SliderRow(
            label = "Size",
            value = brushSize,
            range = 0.5f..100f,
            onValueChange = { viewModel.setBrushSize(it) },
            valueFormat = "%.0f"
        )

        SliderRow(
            label = "Opacity",
            value = opacity,
            range = 0f..1f,
            onValueChange = { viewModel.setBrushOpacity(it) },
            valueFormat = "%.0f%%"
        )

        SliderRow(
            label = "Hardness",
            value = hardness,
            range = 0f..1f,
            onValueChange = { viewModel.setBrushHardness(it) },
            valueFormat = "%.0f%%"
        )
    }
}

@Composable
fun SliderRow(
    label: String,
    value: Float,
    range: androidx.compose.ui.unit.ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    valueFormat: String
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
            Text(text = String.format(valueFormat, value), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        androidx.compose.material3.Slider(
            modifier = Modifier.fillMaxWidth(),
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            steps = ((range.endInclusive - range.start) / 0.5f).toInt(),
            enabled = true,
            colors = androidx.compose.material3.SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.primaryContainer,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        )
    }
}

fun getToolIcon(tool: BrushType): ImageVector {
    return when (tool) {
        BrushType.PENCIL -> androidx.compose.material.icons.filled.Edit
        BrushType.PEN -> androidx.compose.material.icons.filled.Gesture
        BrushType.CRAYON -> androidx.compose.material.icons.filled.Brush
        BrushType.WATERCOLOR -> androidx.compose.material.icons.filled.WaterDrop
        BrushType.MARKER -> androidx.compose.material.icons.filled.FormatPaint
        BrushType.AIRBRUSH -> androidx.compose.material.icons.filled.Spray
        BrushType.ERASER -> androidx.compose.material.icons.filled.Delete
        BrushType.LASSO -> androidx.compose.material.icons.filled.CropFree
        BrushType.MOVE -> androidx.compose.material.icons.filled.OpenWith
        BrushType.TRANSFORM -> androidx.compose.material.icons.filled.Transform
        BrushType.FILL -> androidx.compose.material.icons.filled.FormatColorFill
        BrushType.EYEDROPPER -> androidx.compose.material.icons.filled.ColorLens
    }
}