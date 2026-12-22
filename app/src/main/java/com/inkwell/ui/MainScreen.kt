package com.inkwell.ui

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.inkwell.engine.ExportManager
import com.inkwell.model.BackgroundType
import com.inkwell.model.BrushType
import com.inkwell.model.PaperTexture
import com.inkwell.model.Project
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
    viewModel: DrawingViewModel = viewModel()
) {
    val scaffoldState = remember { androidx.compose.material3.ScaffoldState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // File picker for import
    val pickFile = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri: Uri? ->
            uri?.let { readFileContent(it) }
        }
    )

    // File picker for open project (inkwell files)
    val pickInkwellFile = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri: Uri? ->
            uri?.let { readInkwellFile(it) }
        }
    )

    fun readFileContent(uri: Uri) {
        scope.launch(Dispatchers.IO) {
            try {
                val contentResolver: ContentResolver = context.contentResolver
                val inputStream = contentResolver.openInputStream(uri) ?: return@launch
                val jsonString = inputStream.readText()
                inputStream.close()
                viewModel.importProject(jsonString)
            } catch (e: Exception) {
                // Handle error
            }
        }
    }

    fun readInkwellFile(uri: Uri) {
        scope.launch(Dispatchers.IO) {
            try {
                val contentResolver: ContentResolver = context.contentResolver
                val inputStream = contentResolver.openInputStream(uri) ?: return@launch
                val jsonString = inputStream.readText()
                inputStream.close()
                viewModel.importProject(jsonString)
            } catch (e: Exception) {
                // Handle error
            }
        }
    }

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
                        fontWeight = FontWeight.Medium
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
                                onClick = { viewModel.exportCurrentFrame(); viewModel.showExportDialog(true) },
                                leadingIcon = { Icon(androidx.compose.material.icons.filled.Image, contentDescription = "") }
                            )
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text("Export GIF", fontSize = 14.sp) },
                                onClick = { viewModel.exportAnimationGif(); viewModel.showExportDialog(true) },
                                leadingIcon = { Icon(androidx.compose.material.icons.filled.Animation, contentDescription = "") }
                            )
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text("Export MP4", fontSize = 14.sp) },
                                onClick = { viewModel.exportAnimationMp4(); viewModel.showExportDialog(true) },
                                leadingIcon = { Icon(androidx.compose.material.icons.filled.Videocam, contentDescription = "") }
                            )
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text("Export Project (.inkwell)", fontSize = 14.sp) },
                                onClick = { viewModel.exportProject(); viewModel.showExportDialog(true) },
                                leadingIcon = { Icon(androidx.compose.material.icons.filled.FileDownload, contentDescription = "") }
                            )
                        }
                    }

                    // Import
                    IconButton(onClick = { pickFile.launch(arrayOf("application/json", "text/plain")) }) {
                        Icon(androidx.compose.material.icons.filled.FileUpload, contentDescription = "Import Project")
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
            Column(modifier = Modifier.fillMaxSize()) {
                Row(modifier = Modifier.fillMaxSize()) {
                    ToolBar(
                        modifier = Modifier.fillMaxHeight(),
                        viewModel = viewModel,
                        onToolSelected = { tool ->
                            viewModel.setBrushType(tool)
                        }
                    )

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
                            )
                        }

                        if (viewModel.showLayers.value) {
                            LayersPanel(
                                modifier = Modifier.fillMaxWidth().weight(1f),
                                viewModel = viewModel
                            )
                        }
                    }
                }

                if (viewModel.showFrames.value) {
                    FramesPanel(
                        modifier = Modifier.fillMaxWidth(),
                        viewModel = viewModel
                    )
                }
            }
        }

        // Dialogs
        NewProjectDialog(viewModel = viewModel)
        CanvasSizeDialog(viewModel = viewModel)
        BackgroundPickerDialog(viewModel = viewModel)
        GridSettingsDialog(viewModel = viewModel)
        ExportProgressDialog(viewModel = viewModel)
        ImportProjectDialog(viewModel = viewModel, onPickFile = { pickInkwellFile.launch(arrayOf("application/json", "text/plain", "application/inkwell")) })
        OpenProjectDialog(viewModel = viewModel)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DrawerContent(viewModel: DrawingViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Inkwell", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text("A drawing & animation studio", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

        androidx.compose.material3.Divider()

        FilledButton(
            onClick = { viewModel.showNewProjectDialog(true) },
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

        OutlinedButton(
            onClick = { viewModel.showOpenProjectDialog(true) },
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

        OutlinedButton(
            onClick = { viewModel.showImportDialog(true) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(androidx.compose.material.icons.filled.FileUpload, contentDescription = "")
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(8.dp))
                Text("Import Project")
            }
        )

        androidx.compose.material3.Divider()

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

        Text("Settings", fontSize = 16.sp, fontWeight = FontWeight.Medium)
        SettingsItem(
            title = "Canvas Size",
            subtitle = "${viewModel.project.value?.canvasSettings.width ?: 1920} × ${viewModel.project.value?.canvasSettings.height ?: 1080}",
            icon = androidx.compose.material.icons.filled.Crop,
            onClick = { viewModel.showCanvasSizeDialog(true) }
        )
        SettingsItem(
            title = "Background",
            subtitle = viewModel.project.value?.canvasSettings.paperTexture?.name ?: "White",
            icon = androidx.compose.material.icons.filled.FormatColorFill,
            onClick = { viewModel.showBackgroundPicker(true) }
        )
        SettingsItem(
            title = "Grid",
            subtitle = if (viewModel.project.value?.canvasSettings.gridEnabled == true) "On (${viewModel.project.value?.canvasSettings.gridSize?.toInt() ?: 50}px)" else "Off",
            icon = androidx.compose.material.icons.filled.GridOn,
            onClick = { viewModel.showGridDialog(true) }
        )

        androidx.compose.foundation.layout.Spacer(modifier = Modifier.weight(1f))

        Text("Inkwell v2.0.0", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
        Text("Built with Jetpack Compose & Kotlin", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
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

@OptIn(ExperimentalMaterial3Api::class)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewProjectDialog(viewModel: DrawingViewModel) {
    if (!viewModel.showNewProjectDialog.value) return

    AlertDialog(
        onDismissRequest = { viewModel.showNewProjectDialog(false) },
        confirmButton = {
            androidx.compose.material3.TextButton(
                onClick = { viewModel.confirmNewProject() }
            ) {
                Text("Create", fontWeight = FontWeight.Medium)
            }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(
                onClick = { viewModel.showNewProjectDialog(false) }
            ) {
                Text("Cancel")
            }
        },
        title = { Text("New Project", fontSize = 20.sp, fontWeight = FontWeight.Medium) },
        text = {
            Column(
                modifier = Modifier.padding(16.dp).width(320.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                TextField(
                    value = viewModel.newProjectName.value,
                    onValueChange = { viewModel.setNewProjectName(it) },
                    label = { Text("Project Name") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    TextField(
                        value = viewModel.newProjectWidth.value.toString(),
                        onValueChange = { viewModel.setNewProjectWidth(it.toIntOrNull() ?: 1920) },
                        label = { Text("Width") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    TextField(
                        value = viewModel.newProjectHeight.value.toString(),
                        onValueChange = { viewModel.setNewProjectHeight(it.toIntOrNull() ?: 1080) },
                        label = { Text("Height") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CanvasSizeDialog(viewModel: DrawingViewModel) {
    if (!viewModel.showCanvasSizeDialog.value) return

    AlertDialog(
        onDismissRequest = { viewModel.showCanvasSizeDialog(false) },
        confirmButton = {
            androidx.compose.material3.TextButton(
                onClick = { viewModel.confirmCanvasSize() }
            ) {
                Text("Apply", fontWeight = FontWeight.Medium)
            }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(
                onClick = { viewModel.showCanvasSizeDialog(false) }
            ) {
                Text("Cancel")
            }
        },
        title = { Text("Canvas Size", fontSize = 20.sp, fontWeight = FontWeight.Medium) },
        text = {
            Column(
                modifier = Modifier.padding(16.dp).width(320.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    TextField(
                        value = viewModel.canvasSizeWidth.value.toString(),
                        onValueChange = { viewModel.setCanvasSizeWidth(it.toIntOrNull() ?: 1920) },
                        label = { Text("Width") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    TextField(
                        value = viewModel.canvasSizeHeight.value.toString(),
                        onValueChange = { viewModel.setCanvasSizeHeight(it.toIntOrNull() ?: 1080) },
                        label = { Text("Height") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
                Text(
                    "Changing canvas size will resize all layers. Existing content will be scaled.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackgroundPickerDialog(viewModel: DrawingViewModel) {
    if (!viewModel.showBackgroundPicker.value) return

    val project = viewModel.project.value
    val currentType = project?.canvasSettings.backgroundType ?: BackgroundType.SOLID
    val currentTexture = project?.canvasSettings.paperTexture ?: PaperTexture.NONE
    val currentColor = project?.canvasSettings.backgroundColor ?: 0xFFFFFFFF

    AlertDialog(
        onDismissRequest = { viewModel.showBackgroundPicker(false) },
        confirmButton = {
            androidx.compose.material3.TextButton(
                onClick = { viewModel.showBackgroundPicker(false) }
            ) {
                Text("Done", fontWeight = FontWeight.Medium)
            }
        },
        title = { Text("Background", fontSize = 20.sp, fontWeight = FontWeight.Medium) },
        text = {
            Column(
                modifier = Modifier.padding(16.dp).width(360.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Background type selector
                Text("Type", fontSize = 16.sp, fontWeight = FontWeight.Medium)
                androidx.compose.material3.SegmentedButton(
                    selectedIndex = BackgroundType.values().indexOfFirst { it == currentType },
                    onIndexChange = { index ->
                        viewModel.setBackgroundType(BackgroundType.values()[index])
                    },
                    singleLine = false
                ) {
                    BackgroundType.values().forEach { type ->
                        androidx.compose.material3.SegmentedButtonItem(
                            label = { Text(type.name, fontSize = 14.sp) }
                        )
                    }
                }

                // Color picker for solid background
                if (currentType == BackgroundType.SOLID) {
                    Text("Color", fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    ColorGrid(
                        colors = listOf(
                            0xFFFFFFFF, 0xFFFDFBF7, 0xFFFAF8F4, 0xFFF5F0E8,
                            0xFFE8D5C4, 0xFFEDE8E0, 0xFFE8E8E8, 0xFF2D1F15,
                            0xFF1A1A1A, 0xFF3D3D3D, 0xFF757575, 0xFFBDBDBD
                        ),
                        selectedColor = viewModel.selectedBackgroundColor.value,
                        onColorClick = { viewModel.setSelectedBackgroundColor(it); viewModel.setBackgroundColor(it) }
                    )
                }

                // Paper texture selector
                if (currentType == BackgroundType.PAPER_TEXTURE) {
                    Text("Paper Texture", fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    LazyColumn(
                        modifier = Modifier.height(200.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(PaperTexture.values()) { texture ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp)
                                    .background(
                                        if (texture == currentTexture) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                        androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
                                    )
                                    .clickable { viewModel.setSelectedPaperTexture(texture); viewModel.setPaperTexture(texture) },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .background(
                                            when (texture) {
                                                PaperTexture.WHITE -> Color(0xFFFDFBF7)
                                                PaperTexture.CREAM -> Color(0xFFFAF8F4)
                                                PaperTexture.LINEN -> Color(0xFFF5F0E8)
                                                PaperTexture.KRAFT -> Color(0xFFE8D5C4)
                                                PaperTexture.NEWSPRINT -> Color(0xFFEDE8E0)
                                                PaperTexture.GRAPH -> Color(0xFFE8E8E8)
                                                PaperTexture.DARK -> Color(0xFF2D1F15)
                                                else -> Color.Transparent
                                            },
                                            androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
                                        )
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                                ) {}
                                androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(16.dp))
                                Text(texture.name, fontSize = 16.sp)
                                if (texture == currentTexture) {
                                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.weight(1f))
                                    Icon(
                                        imageVector = androidx.compose.material.icons.filled.Check,
                                        contentDescription = "",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColorGrid(
    colors: List<Int>,
    selectedColor: Int,
    onColorClick: (Int) -> Unit
) {
    androidx.compose.foundation.lazy.LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(colors) { color ->
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(Color(color), androidx.compose.foundation.shape.CircleShape)
                    .border(if (color == selectedColor) 3.dp else 0.dp, MaterialTheme.colorScheme.primary, androidx.compose.foundation.shape.CircleShape)
                    .padding(2.dp)
                    .clickable { onColorClick(color) }
            ) {}
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GridSettingsDialog(viewModel: DrawingViewModel) {
    if (!viewModel.showGridDialog.value) return

    AlertDialog(
        onDismissRequest = { viewModel.confirmGridSettings() },
        confirmButton = {
            androidx.compose.material3.TextButton(
                onClick = { viewModel.confirmGridSettings() }
            ) {
                Text("Done", fontWeight = FontWeight.Medium)
            }
        },
        title = { Text("Grid Settings", fontSize = 20.sp, fontWeight = FontWeight.Medium) },
        text = {
            Column(
                modifier = Modifier.padding(16.dp).width(320.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = viewModel.gridEnabled.value,
                        onCheckedChange = { viewModel.setGridEnabled(it) }
                    )
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(12.dp))
                    Text("Show Grid", fontSize = 16.sp)
                }

                if (viewModel.gridEnabled.value) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Grid Size: ${viewModel.gridSize.value.toInt()}px", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        androidx.compose.material3.Slider(
                            modifier = Modifier.fillMaxWidth(),
                            value = viewModel.gridSize.value,
                            onValueChange = { viewModel.setGridSize(it) },
                            valueRange = 10f..500f,
                            steps = 49
                        )
                    }
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportProgressDialog(viewModel: DrawingViewModel) {
    if (!viewModel.showExportDialog.value) return

    AlertDialog(
        onDismissRequest = { if (!viewModel.isExporting.value) viewModel.showExportDialog(false) },
        confirmButton = {
            if (!viewModel.isExporting.value) {
                androidx.compose.material3.TextButton(
                    onClick = { viewModel.showExportDialog(false) }
                ) {
                    Text("Close")
                }
            }
        },
        title = { Text("Export", fontSize = 20.sp, fontWeight = FontWeight.Medium) },
        text = {
            Column(
                modifier = Modifier.padding(16.dp).width(320.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (viewModel.isExporting.value) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProgressIndicator(progress = viewModel.exportProgress.value)
                        Text(viewModel.exportStatus.value, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        androidx.compose.material3.Divider()
                        Text(viewModel.exportStatus.value, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        androidx.compose.material3.Divider()
                    }
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportProjectDialog(viewModel: DrawingViewModel, onPickFile: () -> Unit) {
    if (!viewModel.showImportDialog.value) return

    AlertDialog(
        onDismissRequest = { viewModel.showImportDialog(false) },
        confirmButton = {
            androidx.compose.material3.TextButton(
                onClick = { onPickFile() }
            ) {
                Text("Select File", fontWeight = FontWeight.Medium)
            }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(
                onClick = { viewModel.showImportDialog(false) }
            ) {
                Text("Cancel")
            }
        },
        title = { Text("Import Project", fontSize = 20.sp, fontWeight = FontWeight.Medium) },
        text = {
            Column(
                modifier = Modifier.padding(16.dp).width(320.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    "Select a .inkwell or .json file to import.",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "This will replace the current project.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.8f)
                )
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OpenProjectDialog(viewModel: DrawingViewModel) {
    if (!viewModel.showOpenProjectDialog.value) return

    val projects = viewModel.project.value?.let { _ -> emptyList<Project>() } ?: emptyList<Project>()
    // In a real app, you'd fetch from repository

    AlertDialog(
        onDismissRequest = { viewModel.showOpenProjectDialog(false) },
        title = { Text("Open Project", fontSize = 20.sp, fontWeight = FontWeight.Medium) },
        text = {
            Column(
                modifier = Modifier.padding(16.dp).width(360.dp).height(400.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // This would show a list of projects from the database
                Text("Recent projects would appear here", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Tap to open, long press for options", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(
                onClick = { viewModel.showOpenProjectDialog(false) }
            ) {
                Text("Close")
            }
        }
    )
}