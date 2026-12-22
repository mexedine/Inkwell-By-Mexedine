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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inkwell.model.Frame
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FramesPanel(
    modifier: Modifier = Modifier,
    viewModel: DrawingViewModel
) {
    val frames = viewModel.sortedFrames.value
    val currentIndex = viewModel.currentFrameIndex.value
    val isPlaying = viewModel.isPlaying.value

    Surface(
        modifier = modifier.fillMaxWidth().height(160.dp),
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Frames", fontSize = 18.sp, fontWeight = FontWeight.Medium)
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(8.dp))
                    if (isPlaying) {
                        androidx.compose.material3.Icon(
                            imageVector = androidx.compose.material.icons.filled.PlayCircle,
                            contentDescription = "Playing",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { viewModel.addFrame() },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(androidx.compose.material.icons.filled.Add, contentDescription = "Add Frame")
                    }

                    IconButton(
                        onClick = { viewModel.togglePlay() },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = if (isPlaying)
                                androidx.compose.material.icons.filled.Pause
                            else
                                androidx.compose.material.icons.filled.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play"
                        )
                    }
                }
            }

            // FPS slider
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("FPS: ${viewModel.project.value?.animationSettings.fps ?: 12}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                androidx.compose.material3.Slider(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    value = (viewModel.project.value?.animationSettings.fps ?: 12).toFloat(),
                    onValueChange = { viewModel.setFps(it.toInt()) },
                    valueRange = 1f..60f,
                    steps = 59
                )
            }

            // Onion skin toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                androidx.compose.material3.Checkbox(
                    checked = viewModel.project.value?.animationSettings.onionSkinEnabled ?: false,
                    onCheckedChange = { viewModel.setOnionSkinEnabled(it) },
                    colors = androidx.compose.material3.CheckboxDefaults.colors(
                        checkedColor = MaterialTheme.colorScheme.primary,
                        uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
                Text("Onion Skin", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(8.dp))
                androidx.compose.material3.Slider(
                    modifier = Modifier.fillMaxWidth(),
                    value = (viewModel.project.value?.animationSettings.onionSkinFrames ?: 2).toFloat(),
                    onValueChange = { viewModel.setOnionSkinFrames(it.toInt()) },
                    valueRange = 0f..5f,
                    steps = 5
                )
            }

            // Frame thumbnails
            androidx.compose.foundation.lazy.LazyRow(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(frames.size) { index ->
                    val frame = frames[index]
                    FrameItem(
                        frame = frame,
                        index = index,
                        isCurrent = index == currentIndex,
                        onSelect = { viewModel.setCurrentFrame(index) },
                        onDelete = { viewModel.deleteFrame(frame.id) },
                        onDuplicate = { viewModel.duplicateFrame(frame.id) },
                        onDurationChange = { viewModel.setFrameDuration(frame.id, it) }
                    )
                }

                // Add frame button at end
                item {
                    AddFrameButton(onClick = { viewModel.addFrame() })
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FrameItem(
    frame: Frame,
    index: Int,
    isCurrent: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
    onDuplicate: () -> Unit,
    onDurationChange: (Int) -> Unit
) {
    Card(
        modifier = Modifier
            .size(100.dp, 100.dp)
            .background(
                if (isCurrent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onSelect)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Thumbnail placeholder
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .background(Color.Transparent, RoundedCornerShape(4.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(4.dp))
            ) {}

            Text(
                text = frame.name,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${frame.duration}ms",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                androidx.compose.material3.MenuAnchor { anchor ->
                    androidx.compose.material3.IconButton(
                        onClick = { anchor.open() },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = androidx.compose.material.icons.filled.MoreVert,
                            contentDescription = "Frame options",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } {
                    androidx.compose.material3.DropdownMenu(
                        expanded = true,
                        onDismissRequest = { }
                    ) {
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
}

@Composable
fun AddFrameButton(onClick: () -> Unit) {
    androidx.compose.material3.Card(
        modifier = Modifier.size(100.dp, 100.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        shape = RoundedCornerShape(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(onClick = onClick)
                .background(Color.Transparent, RoundedCornerShape(8.dp))
        ) {
            androidx.compose.material3.Icon(
                imageVector = androidx.compose.material.icons.filled.Add,
                contentDescription = "Add frame",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}