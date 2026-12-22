package com.inkwell.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.PorterDuffColorFilter
import androidx.compose.ui.graphics.PorterDuffMode
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inkwell.model.BlendMode
import com.inkwell.model.Layer
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LayersPanel(
    modifier: Modifier = Modifier,
    viewModel: DrawingViewModel
) {
    val layers = viewModel.sortedLayers.value
    val selectedLayerId = viewModel.selectedLayerId.value

    Surface(
        modifier = modifier.fillMaxHeight().width(280.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 4.dp
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Top
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Layers", fontSize = 18.sp, fontWeight = FontWeight.Medium)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { viewModel.addLayer() },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(androidx.compose.material.icons.filled.Add, contentDescription = "Add Layer")
                    }
                }
            }

            androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(horizontal = 16.dp))
            androidx.compose.material3.Divider()
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(vertical = 8.dp))

            // Layer list
            androidx.compose.foundation.lazy.LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(layers.size) { index ->
                    val layer = layers[index]
                    LayerItem(
                        layer = layer,
                        isSelected = layer.id == selectedLayerId,
                        onSelect = { viewModel._selectedLayerId.value = layer.id },
                        onVisibilityToggle = { viewModel.toggleLayerVisibility(layer.id) },
                        onDelete = { viewModel.deleteLayer(layer.id) },
                        onDuplicate = { viewModel.duplicateLayer(layer.id) },
                        onOpacityChange = { opacity -> viewModel.setLayerOpacity(layer.id, opacity) },
                        onBlendModeChange = { mode -> viewModel.setLayerBlendMode(layer.id, mode) },
                        onReorder = { from, to -> viewModel.reorderLayers(from, to) },
                        index = index
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LayerItem(
    layer: Layer,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onVisibilityToggle: () -> Unit,
    onDelete: () -> Unit,
    onDuplicate: () -> Unit,
    onOpacityChange: (Float) -> Unit,
    onBlendModeChange: (BlendMode) -> Unit,
    onReorder: (Int, Int) -> Unit,
    index: Int
) {
    val opacity = remember { mutableStateOf(layer.opacity) }
    val showOptions = remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(4.dp)
            .background(
                if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onSelect)
            .pointerInput(Unit) {
                androidx.compose.foundation.gestures.detectTapGestures(
                    onTap = onSelect,
                    onLongPress = { showOptions.value = true }
                )
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Drag handle
            androidx.compose.material3.Icon(
                imageVector = androidx.compose.material.icons.filled.DragIndicator,
                contentDescription = "Drag to reorder",
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier
                    .size(24.dp)
                    .padding(end = 8.dp)
            )

            // Visibility toggle
            androidx.compose.material3.IconButton(
                onClick = onVisibilityToggle,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = if (layer.isVisible)
                        androidx.compose.material.icons.filled.Visibility
                    else
                        androidx.compose.material.icons.filled.VisibilityOff,
                    contentDescription = if (layer.isVisible) "Hide layer" else "Show layer",
                    tint = if (layer.isVisible) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
            }

            // Layer thumbnail (placeholder)
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        if (layer.strokes.isNotEmpty()) Color.LightGray else Color.Transparent,
                        RoundedCornerShape(4.dp)
                    )
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(4.dp))
            ) {}

            // Layer name
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 8.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = layer.name,
                    fontSize = 14.sp,
                    fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                // Opacity slider
                androidx.compose.material3.Slider(
                    modifier = Modifier.fillMaxWidth(),
                    value = opacity.value,
                    onValueChange = { opacity.value = it; onOpacityChange(it) },
                    valueRange = 0f..1f,
                    colors = androidx.compose.material3.SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primaryContainer,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                )
            }

            // Blend mode dropdown
            androidx.compose.material3.MenuAnchor { anchor ->
                androidx.compose.material3.IconButton(
                    onClick = { anchor.open() },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = androidx.compose.material.icons.filled.MoreVert,
                        contentDescription = "Layer options",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } {
                androidx.compose.material3.DropdownMenu(
                    expanded = true,
                    onDismissRequest = { /* handled by anchor */ }
                ) {
                    BlendMode.values().forEach { mode ->
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text(mode.name, fontSize = 14.sp) },
                            onClick = { onBlendModeChange(mode) },
                            leadingIcon = {
                                if (layer.blendMode == mode) {
                                    Icon(
                                        imageVector = androidx.compose.material.icons.filled.Check,
                                        contentDescription = "",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        )
                    }
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text("Duplicate", fontSize = 14.sp) },
                        onClick = { onDuplicate() },
                        leadingIcon = { Icon(androidx.compose.material.icons.filled.ContentCopy, contentDescription = "") }
                    )
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text("Delete", fontSize = 14.sp, color = MaterialTheme.colorScheme.error) },
                        onClick = { onDelete() },
                        leadingIcon = { Icon(androidx.compose.material.icons.filled.Delete, contentDescription = "", tint = MaterialTheme.colorScheme.error) }
                    )
                }
            }
        }
    }
}