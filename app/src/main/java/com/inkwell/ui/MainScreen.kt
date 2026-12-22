package com.inkwell.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.inkwell.model.BrushType
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
    viewModel: DrawingViewModel = viewModel()
) {
    val scaffoldState = remember { androidx.compose.material3.ScaffoldState() }
    val scope = rememberCoroutineScope()

    androidx.compose.material3.Scaffold(
        modifier = modifier.fillMaxSize(),
        scaffoldState = scaffoldState,
        topBar = {
            TopAppBar(
                modifier = Modifier.fillMaxWidth(),
                title = {
                    Text(
                        text = viewModel.project.value?.name ?: "Inkwell",
                        fontSize = 18.sp,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Medium
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { scope.launch { scaffoldState.drawerState.open() } }) {
                        Icon(
                            imageVector = androidx.compose.material.icons.filled.Menu,
                            contentDescription = "Menu"
                        )
                    }
                },
                actions = {
                    // Undo/Redo
                    IconButton(
                        onClick = { if (viewModel.canUndo()) viewModel.undo() },
                        enabled = viewModel.canUndo()
                    ) {
                        Icon(androidx.compose.material.icons.filled.Undo, contentDescription = "Undo")
                    }
                    IconButton(
                        onClick = { if (viewModel.canRedo()) viewModel.redo() },
                        enabled = viewModel.canRedo()
                    ) {
                        Icon(androidx.compose.material.icons.filled.Redo, contentDescription = "Redo")
                    }

                    // Save
                    IconButton(onClick = { viewModel.saveProject() }) {
                        Icon(androidx.compose.material.icons.filled.Save, contentDescription = "Save")
                    }

                    // Export menu
                    androidx.compose.material3.MenuAnchor { anchor ->
                        IconButton(onClick = { anchor.open() }) {
                            Icon(androidx.compose.material.icons.filled.Download, contentDescription = "Export")
                        }
                    } {
                        androidx.compose.material3.DropdownMenu(
                            expanded = true,
                            onDismissRequest = { }
                        ) {
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text("Export PNG", fontSize = 14.sp) },
                                onClick = { /* TODO: export PNG */ },
                                leadingIcon = { Icon(androidx.compose.material.icons.filled.Image, contentDescription = "") }
                            )
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text("Export Animation (GIF)", fontSize = 14.sp) },
                                onClick = { /* TODO: export GIF */ },
                                leadingIcon = { Icon(androidx.compose.material.icons.filled.Animation, contentDescription = "") }
                            )
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text("Export Project (.inkwell)", fontSize = 14.sp) },
                                onClick = { /* TODO: export project */ },
                                leadingIcon = { Icon(androidx.compose.material.icons.filed.FileDownload, contentDescription = "") }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        drawerContent = {
            androidx.compose.material3.ModalDrawerSheet(
                modifier = Modifier.width(280.dp)
            ) {
                DrawerContent(viewModel = viewModel)
            }
        },
        drawerGesturesEnabled = true
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            // Main drawing area
            Column(modifier = Modifier.fillMaxSize()) {
                // Toolbar on left
                Row(modifier = Modifier.fillMaxSize()) {
                    ToolBar(
                        modifier = Modifier.fillMaxHeight(),
                        viewModel = viewModel,
                        onToolSelected = { tool ->
                            viewModel.setBrushType(tool)
                        }
                    )

                    // Canvas area
                    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                        DrawingCanvas(
                            modifier = Modifier.fillMaxSize(),
                            viewModel = viewModel,
                            onStrokeComplete = { stroke ->
                                viewModel.updateProject { project ->
                                    val currentLayer = project.currentLayer
                                    val currentFrame = project.currentFrame
                                    if (currentLayer != null && currentFrame != null) {
                                        val updatedLayer = currentLayer.addStroke(stroke)
                                        val newLayers = project.layers.map { layer ->
                                            if (layer.id == updatedLayer.id) updatedLayer else layer
                                        }
                                        project.copyWith(layers = newLayers)
                                    } else {
                                        project
                                    }
                                }
                                viewModel.renderComposite()
                            }
                        )
                    }

                    // Right side panels
                    Column(modifier = Modifier.width(280.dp).fillMaxHeight()) {
                        if (viewModel.showBrushSettings.value) {
                            Surface(
                                modifier = Modifier.fillMaxWidth().height(200.dp),
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                tonalElevation = 2.dp
                            ) {
                                BrushSizeSlider(viewModel = viewModel)
                            }
                        }

                        if (viewModel.showColors.value) {
                            Surface(
                                modifier = Modifier.fillMaxWidth().height(300.dp),
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                tonalElevation = 2.dp
                            ) {
                                ColorPicker(
                                    modifier = Modifier.fillMaxSize(),
                                    viewModel = viewModel,
                                    onColorSelected = { }
                                )
                            }
                        }

                        if (viewModel.showLayers.value) {
                            LayersPanel(
                                modifier = Modifier.fillMaxWidth().weight(1f),
                                viewModel = viewModel
                            )
                        }
                    }
                }

                // Frames panel at bottom
                if (viewModel.showFrames.value) {
                    FramesPanel(
                        modifier = Modifier.fillMaxWidth(),
                        viewModel = viewModel
                    )
                }
            }
        }
    }
}

@Composable
fun DrawerContent(viewModel: DrawingViewModel) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Inkwell", fontSize = 24.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text("A drawing & animation studio", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

        androidx.compose.material3.Divider()

        // New project
        androidx.compose.material3.FilledButton(
            onClick = {
                viewModel.createNewProject()
                viewModel._showLayers.value = true
                viewModel._showFrames.value = true
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(androidx.compose.material.icons.filled.Add, contentDescription = "")
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(8.dp))
                Text("New Project")
            }
        }

        // Open project
        androidx.compose.material3.OutlinedButton(
            onClick = { /* TODO: open project picker */ },
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(androidx.compose.material.icons.filled.FolderOpen, contentDescription = "")
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(8.dp))
                Text("Open Project")
            }
        }

        // Import project
        androidx.compose.material3.OutlinedButton(
            onClick = { /* TODO: import project */ },
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(androidx.compose.material.icons.filed.FileUpload, contentDescription = "")
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(8.dp))
                Text("Import Project")
            }
        }

        androidx.compose.material3.Divider()

        // Panels toggles
        PanelToggle(
            title = "Layers",
            icon = androidx.compose.material.icons.filled.Layers,
            isChecked = viewModel.showLayers.value,
            onCheckedChange = { viewModel.setShowLayers(it) }
        )
        PanelToggle(
            title = "Frames",
            icon = androidx.compose.material.icons.filled.Animation,
            isChecked = viewModel.showFrames.value,
            onCheckedChange = { viewModel.setShowFrames(it) }
        )
        PanelToggle(
            title = "Colors",
            icon = androidx.compose.material.icons.filled.Palette,
            isChecked = viewModel.showColors.value,
            onCheckedChange = { viewModel.setShowColors(it) }
        )
        PanelToggle(
            title = "Brush Settings",
            icon = androidx.compose.material.icons.filled.Tune,
            isChecked = viewModel.showBrushSettings.value,
            onCheckedChange = { viewModel.setShowBrushSettings(it) }
        )

        androidx.compose.material3.Divider()

        // Settings
        Text("Settings", fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
        SettingsItem(
            title = "Canvas Size",
            subtitle = "${viewModel.project.value?.canvasSettings.width ?: 1920} × ${viewModel.project.value?.canvasSettings.height ?: 1080}",
            icon = androidx.compose.material.icons.filled.Crop,
            onClick = { /* TODO: canvas size dialog */ }
        )
        SettingsItem(
            title = "Background",
            subtitle = viewModel.project.value?.canvasSettings.paperTexture?.name ?: "White",
            icon = androidx.compose.material.icons.filled.FormatColorFill,
            onClick = { /* TODO: background picker */ }
        )
        SettingsItem(
            title = "Grid",
            subtitle = if (viewModel.project.value?.canvasSettings.gridEnabled == true) "On" else "Off",
            icon = androidx.compose.material.icons.filled.GridOn,
            onClick = { /* TODO: grid toggle */ }
        )

        androidx.compose.foundation.layout.Spacer(modifier = Modifier.weight(1f))

        // Version info
        Text("Inkwell v2.0.0", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
        Text("Built with Jetpack Compose & Kotlin", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
    }
}

@Composable
fun PanelToggle(
    title: String,
    icon: ImageVector,
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable(onClick = { onCheckedChange(!isChecked) }),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = icon, contentDescription = "", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(24.dp))
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(12.dp))
            Text(title, fontSize = 16.sp)
        }
        androidx.compose.material3.Switch(
            checked = isChecked,
            onCheckedChange = onCheckedChange,
            colors = androidx.compose.material3.SwitchDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.primaryContainer
            )
        )
    }
}

@Composable
fun SettingsItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = icon, contentDescription = "", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(24.dp))
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(title, fontSize = 16.sp)
                Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Icon(
            imageVector = androidx.compose.material.icons.filled.ChevronRight,
            contentDescription = "",
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
        )
    }
}