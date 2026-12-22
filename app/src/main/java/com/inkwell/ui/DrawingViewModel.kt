package com.inkwell.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableStateFlow
import androidx.lifecycle.asStateFlow
import com.inkwell.data.ProjectRepository
import com.inkwell.engine.BitmapLayerManager
import com.inkwell.engine.ExportManager
import com.inkwell.engine.StrokeRenderer
import com.inkwell.model.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

class DrawingViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as InkwellApplication).projectRepository
    private val exportManager = ExportManager(getApplication())
    private val ioScope = CoroutineScope(Dispatchers.IO + application.mainDispatcher)
    private val renderScope = CoroutineScope(Dispatchers.Default)

    // Current project state
    private val _project = MutableStateFlow<Project?>(null)
    val project = _project.asStateFlow()

    // Drawing state
    private val _brushSettings = MutableStateFlow(BrushSettings())
    val brushSettings = _brushSettings.asStateFlow()

    private val _selectedTool = MutableStateFlow(BrushType.PENCIL)
    val selectedTool = _selectedTool.asStateFlow()

    private val _selectedLayerId = MutableStateFlow<String?>(null)
    val selectedLayerId = _selectedLayerId.asStateFlow()

    private val _currentFrameIndex = MutableStateFlow(0)
    val currentFrameIndex = _currentFrameIndex.asStateFlow()

    private val _viewportState = MutableStateFlow(ViewportState())
    val viewportState = _viewportState.asStateFlow()

    private val _selection = MutableStateFlow(Selection())
    val selection = _selection.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying = _isPlaying.asStateFlow()

    private val _showLayers = MutableStateFlow(false)
    val showLayers = _showLayers.asStateFlow()

    private val _showFrames = MutableStateFlow(false)
    val showFrames = _showFrames.asStateFlow()

    private val _showColors = MutableStateFlow(false)
    val showColors = _showColors.asStateFlow()

    private val _showBrushSettings = MutableStateFlow(false)
    val showBrushSettings = _showBrushSettings.asStateFlow()

    // Export state
    private val _exportProgress = MutableStateFlow<Float>(0f)
    val exportProgress = _exportProgress.asStateFlow()

    private val _exportStatus = MutableStateFlow<String>("")
    val exportStatus = _exportStatus.asStateFlow()

    private val _isExporting = MutableStateFlow(false)
    val isExporting = _isExporting.asStateFlow()

    // Engine components
    private var layerManager: BitmapLayerManager? = null
    private var strokeRenderer: StrokeRenderer? = null
    private var compositeBitmap: Bitmap? = null

    // Undo/Redo stacks
    private val undoStack = mutableListOf<Project>()
    private val redoStack = mutableListOf<Project>()
    private const val MAX_UNDO_STACK = 50

    // Dialog state
    private val _showNewProjectDialog = MutableStateFlow(false)
    val showNewProjectDialog = _showNewProjectDialog.asStateFlow()

    private val _showCanvasSizeDialog = MutableStateFlow(false)
    val showCanvasSizeDialog = _showCanvasSizeDialog.asStateFlow()

    private val _showBackgroundPicker = MutableStateFlow(false)
    val showBackgroundPicker = _showBackgroundPicker.asStateFlow()

    private val _showGridDialog = MutableStateFlow(false)
    val showGridDialog = _showGridDialog.asStateFlow()

    private val _showExportDialog = MutableStateFlow(false)
    val showExportDialog = _showExportDialog.asStateFlow()

    private val _showImportDialog = MutableStateFlow(false)
    val showImportDialog = _showImportDialog.asStateFlow()

    private val _showOpenProjectDialog = MutableStateFlow(false)
    val showOpenProjectDialog = _showOpenProjectDialog.asStateFlow()

    // New project dialog inputs
    private val _newProjectName = MutableStateFlow("Untitled")
    val newProjectName = _newProjectName.asStateFlow()

    private val _newProjectWidth = MutableStateFlow(1920)
    val newProjectWidth = _newProjectWidth.asStateFlow()

    private val _newProjectHeight = MutableStateFlow(1080)
    val newProjectHeight = _newProjectHeight.asStateFlow()

    // Canvas size dialog inputs
    private val _canvasSizeWidth = MutableStateFlow(1920)
    val canvasSizeWidth = _canvasSizeWidth.asStateFlow()

    private val _canvasSizeHeight = MutableStateFlow(1080)
    val canvasSizeHeight = _canvasSizeHeight.asStateFlow()

    // Background picker
    private val _selectedPaperTexture = MutableStateFlow(PaperTexture.NONE)
    val selectedPaperTexture = _selectedPaperTexture.asStateFlow()

    private val _selectedBackgroundColor = MutableStateFlow(0xFFFFFFFF)
    val selectedBackgroundColor = _selectedBackgroundColor.asStateFlow()

    // Grid dialog
    private val _gridEnabled = MutableStateFlow(false)
    val gridEnabled = _gridEnabled.asStateFlow()

    private val _gridSize = MutableStateFlow(50f)
    val gridSize = _gridSize.asStateFlow()

    // Export dialog
    private val _exportFormat = MutableStateFlow(ExportManager.ExportFormat.PNG)
    val exportFormat = _exportFormat.asStateFlow()

    // Derived state
    val currentLayer = combine(project, selectedLayerId) { proj, layerId ->
        proj?.layers?.find { it.id == layerId }
    }.distinctUntilChanged().asStateFlow()

    val currentFrame = combine(project, currentFrameIndex) { proj, index ->
        proj?.frames?.getOrNull(index)
    }.distinctUntilChanged().asStateFlow()

    val sortedLayers = project.map { it?.sortedLayers ?: emptyList() }
    val sortedFrames = project.map { it?.sortedFrames ?: emptyList() }

    init {
        loadLastProject()
    }

    private fun loadLastProject() {
        ioScope.launch {
            val projects = repository.getAllProjects().first()
            if (projects.isNotEmpty()) {
                setProject(projects[0])
            } else {
                createNewProject()
            }
        }
    }

    fun createNewProject(name: String = "Untitled", width: Int = 1920, height: Int = 1080) {
        val defaultLayer = Layer(
            name = "Layer 1",
            order = 0
        )
        val defaultFrame = Frame(
            name = "Frame 1",
            duration = 100,
            layerIds = listOf(defaultLayer.id),
            order = 0
        )

        val project = Project(
            name = name,
            canvasSettings = CanvasSettings(width = width, height = height),
            layers = listOf(defaultLayer),
            frames = listOf(defaultFrame),
            selectedLayerId = defaultLayer.id,
            currentFrameIndex = 0
        )

        setProject(project)
    }

    fun setProject(project: Project) {
        _project.value = project
        _selectedLayerId.value = project.selectedLayerId ?: project.layers.firstOrNull()?.id
        _currentFrameIndex.value = project.currentFrameIndex
        _viewportState.value = project.viewportState
        _brushSettings.value = project.brushSettings
        _selectedTool.value = project.selectedTool
        _selectedPaperTexture.value = project.canvasSettings.paperTexture
        _selectedBackgroundColor.value = project.canvasSettings.backgroundColor
        _gridEnabled.value = project.canvasSettings.gridEnabled
        _gridSize.value = project.canvasSettings.gridSize

        initializeEngine(project)
    }

    private fun initializeEngine(project: Project) {
        val canvasWidth = project.canvasSettings.width
        val canvasHeight = project.canvasSettings.height

        layerManager = BitmapLayerManager(
            context = getApplication(),
            canvasWidth = canvasWidth,
            canvasHeight = canvasHeight
        )

        strokeRenderer = StrokeRenderer(
            layerManager = layerManager!!,
            canvasWidth = canvasWidth,
            canvasHeight = canvasHeight
        )

        for (layer in project.layers) {
            layerManager!!.getOrCreateLayerBitmap(layer.id, layer)
        }

        renderComposite()
    }

    fun renderComposite() {
        val proj = _project.value ?: return
        val manager = layerManager ?: return

        renderScope.launch {
            val bitmap = manager.compositeLayers(
                layers = proj.sortedLayers,
                backgroundColor = proj.canvasSettings.backgroundColor,
                backgroundType = proj.canvasSettings.backgroundType,
                paperTexture = proj.canvasSettings.paperTexture,
                viewportState = _viewportState.value,
                selection = _selection.value
            )
            compositeBitmap = bitmap
        }
    }

    fun getCompositeBitmap(): Bitmap? = compositeBitmap

    // Project operations
    fun saveProject() {
        val proj = _project.value?.copyWith(modifiedAt = System.currentTimeMillis()) ?: return
        _project.value = proj
        ioScope.launch {
            repository.saveProject(proj)
        }
    }

    fun updateProject(block: (Project) -> Project) {
        val current = _project.value ?: return
        val updated = block(current)
        _project.value = updated
        pushUndo(current)
    }

    private fun pushUndo(project: Project) {
        undoStack.add(project)
        if (undoStack.size > MAX_UNDO_STACK) {
            undoStack.removeAt(0)
        }
        redoStack.clear()
    }

    fun undo() {
        val current = _project.value ?: return
        if (undoStack.isNotEmpty()) {
            val previous = undoStack.removeAt(undoStack.lastIndex)
            redoStack.add(current)
            _project.value = previous
            initializeEngine(previous)
        }
    }

    fun redo() {
        val current = _project.value ?: return
        if (redoStack.isNotEmpty()) {
            val next = redoStack.removeAt(redoStack.lastIndex)
            undoStack.add(current)
            _project.value = next
            initializeEngine(next)
        }
    }

    fun canUndo(): Boolean = undoStack.isNotEmpty()
    fun canRedo(): Boolean = redoStack.isNotEmpty()

    // Brush operations
    fun setBrushType(type: BrushType) {
        _selectedTool.value = type
        _brushSettings.value = _brushSettings.value.copyWith(type = type)
        updateProject { it.copyWith(selectedTool = type, brushSettings = _brushSettings.value) }
    }

    fun updateBrushSettings(block: (BrushSettings) -> BrushSettings) {
        val current = _brushSettings.value
        val updated = block(current)
        _brushSettings.value = updated
        updateProject { it.copyWith(brushSettings = updated) }
    }

    fun setBrushSize(size: Float) {
        updateBrushSettings { it.copyWith(size = size.coerceIn(0.5f, 500f)) }
    }

    fun setBrushOpacity(opacity: Float) {
        updateBrushSettings { it.copyWith(opacity = opacity.coerceIn(0f, 1f)) }
    }

    fun setBrushHardness(hardness: Float) {
        updateBrushSettings { it.copyWith(hardness = hardness.coerceIn(0f, 1f)) }
    }

    fun setBrushColor(color: Int) {
        updateBrushSettings { it.copyWith(color = color) }
    }

    // Layer operations
    fun addLayer(name: String = "Layer ${(_project.value?.layers.size ?: 0) + 1}") {
        updateProject { project ->
            val newLayer = Layer(
                name = name,
                order = project.layers.size
            )
            val newLayers = project.layers + newLayer
            project.copyWith(
                layers = newLayers,
                selectedLayerId = newLayer.id
            )
        }
        _selectedLayerId.value = _project.value?.layers?.last()?.id
        layerManager?.let { manager ->
            val newLayer = _project.value?.layers?.last()
            newLayer?.let { layer ->
                manager.getOrCreateLayerBitmap(layer.id, layer)
            }
        }
        renderComposite()
    }

    fun deleteLayer(layerId: String) {
        updateProject { project ->
            val newLayers = project.layers.filter { it.id != layerId }
            if (newLayers.isEmpty()) {
                val defaultLayer = Layer(name = "Layer 1", order = 0)
                project.copyWith(layers = listOf(defaultLayer), selectedLayerId = defaultLayer.id)
            } else {
                val newSelectedId = if (project.selectedLayerId == layerId) {
                    newLayers.last().id
                } else {
                    project.selectedLayerId
                }
                project.copyWith(layers = newLayers, selectedLayerId = newSelectedId)
            }
        }
        layerManager?.markLayerDirty(layerId)
        renderComposite()
    }

    fun duplicateLayer(layerId: String) {
        updateProject { project ->
            val layer = project.layers.find { it.id == layerId } ?: return@copyWith project
            val newLayer = layer.copyWith(
                name = "${layer.name} Copy",
                order = project.layers.size,
                strokes = layer.strokes
            )
            project.copyWith(
                layers = project.layers + newLayer,
                selectedLayerId = newLayer.id
            )
        }
        renderComposite()
    }

    fun toggleLayerVisibility(layerId: String) {
        updateProject { project ->
            val newLayers = project.layers.map { layer ->
                if (layer.id == layerId) layer.copyWith(isVisible = !layer.isVisible) else layer
            }
            project.copyWith(layers = newLayers)
        }
        renderComposite()
    }

    fun setLayerOpacity(layerId: String, opacity: Float) {
        updateProject { project ->
            val newLayers = project.layers.map { layer ->
                if (layer.id == layerId) layer.copyWith(opacity = opacity.coerceIn(0f, 1f)) else layer
            }
            project.copyWith(layers = newLayers)
        }
        renderComposite()
    }

    fun setLayerBlendMode(layerId: String, blendMode: BlendMode) {
        updateProject { project ->
            val newLayers = project.layers.map { layer ->
                if (layer.id == layerId) layer.copyWith(blendMode = blendMode) else layer
            }
            project.copyWith(layers = newLayers)
        }
        renderComposite()
    }

    fun reorderLayers(fromIndex: Int, toIndex: Int) {
        updateProject { project ->
            val sorted = project.sortedLayers.toMutableList()
            val layer = sorted.removeAt(fromIndex)
            sorted.add(toIndex, layer)
            val reordered = sorted.mapIndexed { index, layer ->
                layer.copyWith(order = index)
            }
            project.copyWith(layers = reordered)
        }
        renderComposite()
    }

    // Frame operations
    fun addFrame() {
        updateProject { project ->
            val currentFrame = project.currentFrame
            val newFrame = Frame(
                name = "Frame ${project.frames.size + 1}",
                duration = currentFrame?.duration ?: 100,
                layerIds = project.layers.map { it.id },
                order = project.frames.size
            )
            project.copyWith(
                frames = project.frames + newFrame,
                currentFrameIndex = project.frames.size
            )
        }
        _currentFrameIndex.value = _project.value?.frames?.lastIndex ?: 0
        renderComposite()
    }

    fun deleteFrame(frameId: String) {
        updateProject { project ->
            val newFrames = project.frames.filter { it.id != frameId }
            if (newFrames.isEmpty()) {
                val defaultFrame = Frame(name = "Frame 1", duration = 100, layerIds = project.layers.map { it.id }, order = 0)
                project.copyWith(frames = listOf(defaultFrame), currentFrameIndex = 0)
            } else {
                val newIndex = (project.currentFrameIndex - 1).coerceIn(0, newFrames.lastIndex)
                project.copyWith(frames = newFrames, currentFrameIndex = newIndex)
            }
        }
        _currentFrameIndex.value = _project.value?.currentFrameIndex ?: 0
        renderComposite()
    }

    fun duplicateFrame(frameId: String) {
        updateProject { project ->
            val frame = project.frames.find { it.id == frameId } ?: return@copyWith project
            val newFrame = frame.copyWith(
                name = "${frame.name} Copy",
                order = project.frames.size
            )
            project.copyWith(
                frames = project.frames + newFrame,
                currentFrameIndex = project.frames.size
            )
        }
        _currentFrameIndex.value = _project.value?.frames?.lastIndex ?: 0
        renderComposite()
    }

    fun setCurrentFrame(index: Int) {
        _currentFrameIndex.value = index
        updateProject { it.copyWith(currentFrameIndex = index) }
        renderComposite()
    }

    fun setFrameDuration(frameId: String, duration: Int) {
        updateProject { project ->
            val newFrames = project.frames.map { frame ->
                if (frame.id == frameId) frame.copyWith(duration = duration.coerceIn(1, 10000)) else frame
            }
            project.copyWith(frames = newFrames)
        }
    }

    fun reorderFrames(fromIndex: Int, toIndex: Int) {
        updateProject { project ->
            val sorted = project.sortedFrames.toMutableList()
            val frame = sorted.removeAt(fromIndex)
            sorted.add(toIndex, frame)
            val reordered = sorted.mapIndexed { index, frame ->
                frame.copyWith(order = index)
            }
            project.copyWith(frames = reordered)
        }
    }

    // Animation
    fun togglePlay() {
        _isPlaying.value = !_isPlaying.value
    }

    fun setPlaying(playing: Boolean) {
        _isPlaying.value = playing
    }

    fun nextFrame() {
        val proj = _project.value ?: return
        val nextIndex = (proj.currentFrameIndex + 1) % proj.frames.size
        setCurrentFrame(nextIndex)
    }

    fun previousFrame() {
        val proj = _project.value ?: return
        val prevIndex = (proj.currentFrameIndex - 1).coerceIn(0, proj.frames.lastIndex)
        setCurrentFrame(prevIndex)
    }

    fun setFps(fps: Int) {
        updateProject { it.copyWith(animationSettings = it.animationSettings.copyWith(fps = fps.coerceIn(1, 60))) }
    }

    fun setOnionSkinEnabled(enabled: Boolean) {
        updateProject { it.copyWith(animationSettings = it.animationSettings.copyWith(onionSkinEnabled = enabled)) }
        renderComposite()
    }

    fun setOnionSkinFrames(frames: Int) {
        updateProject { it.copyWith(animationSettings = it.animationSettings.copyWith(onionSkinFrames = frames.coerceIn(0, 5))) }
        renderComposite()
    }

    // Viewport
    fun setViewportScale(scale: Float) {
        _viewportState.value = _viewportState.value.copyWith(scale = scale.coerceIn(0.1f, 10f))
        updateProject { it.copyWith(viewportState = _viewportState.value) }
        renderComposite()
    }

    fun setViewportOffset(offsetX: Float, offsetY: Float) {
        _viewportState.value = _viewportState.value.copyWith(offsetX = offsetX, offsetY = offsetY)
        updateProject { it.copyWith(viewportState = _viewportState.value) }
    }

    fun panViewport(deltaX: Float, deltaY: Float) {
        val current = _viewportState.value
        _viewportState.value = current.copyWith(
            offsetX = current.offsetX + deltaX,
            offsetY = current.offsetY + deltaY
        )
        updateProject { it.copyWith(viewportState = _viewportState.value) }
        renderComposite()
    }

    fun resetViewport() {
        _viewportState.value = ViewportState()
        updateProject { it.copyWith(viewportState = ViewportState()) }
        renderComposite()
    }

    // Selection
    fun setSelection(selection: Selection) {
        _selection.value = selection
        renderComposite()
    }

    fun clearSelection() {
        _selection.value = Selection()
        renderComposite()
    }

    // Canvas
    fun setCanvasSize(width: Int, height: Int) {
        updateProject { project ->
            project.copyWith(canvasSettings = project.canvasSettings.copyWith(width = width, height = height))
        }
        layerManager?.resizeCanvas(width, height)
        renderComposite()
    }

    fun setBackgroundColor(color: Int) {
        updateProject { project ->
            project.copyWith(canvasSettings = project.canvasSettings.copyWith(backgroundColor = color))
        }
        _selectedBackgroundColor.value = color
        renderComposite()
    }

    fun setBackgroundType(type: BackgroundType) {
        updateProject { project ->
            project.copyWith(canvasSettings = project.canvasSettings.copyWith(backgroundType = type))
        }
        renderComposite()
    }

    fun setPaperTexture(texture: PaperTexture) {
        updateProject { project ->
            project.copyWith(canvasSettings = project.canvasSettings.copyWith(paperTexture = texture))
        }
        _selectedPaperTexture.value = texture
        renderComposite()
    }

    fun setGridEnabled(enabled: Boolean) {
        updateProject { project ->
            project.copyWith(canvasSettings = project.canvasSettings.copyWith(gridEnabled = enabled))
        }
        _gridEnabled.value = enabled
        renderComposite()
    }

    fun setGridSize(size: Float) {
        updateProject { project ->
            project.copyWith(canvasSettings = project.canvasSettings.copyWith(gridSize = size.coerceIn(10f, 500f)))
        }
        _gridSize.value = size
        renderComposite()
    }

    // Dialog controls
    fun showNewProjectDialog(show: Boolean) {
        _showNewProjectDialog.value = show
        if (show) {
            _newProjectName.value = "Untitled"
            _newProjectWidth.value = 1920
            _newProjectHeight.value = 1080
        }
    }

    fun confirmNewProject() {
        createNewProject(_newProjectName.value, _newProjectWidth.value, _newProjectHeight.value)
        _showNewProjectDialog.value = false
    }

    fun showCanvasSizeDialog(show: Boolean) {
        _showCanvasSizeDialog.value = show
        if (show) {
            _canvasSizeWidth.value = _project.value?.canvasSettings.width ?: 1920
            _canvasSizeHeight.value = _project.value?.canvasSettings.height ?: 1080
        }
    }

    fun confirmCanvasSize() {
        setCanvasSize(_canvasSizeWidth.value, _canvasSizeHeight.value)
        _showCanvasSizeDialog.value = false
    }

    fun showBackgroundPicker(show: Boolean) {
        _showBackgroundPicker.value = show
    }

    fun showGridDialog(show: Boolean) {
        _showGridDialog.value = show
        _gridEnabled.value = _project.value?.canvasSettings.gridEnabled ?: false
        _gridSize.value = _project.value?.canvasSettings.gridSize ?: 50f
    }

    fun confirmGridSettings() {
        _showGridDialog.value = false
    }

    fun showExportDialog(show: Boolean) {
        _showExportDialog.value = show
        _exportProgress.value = 0f
        _exportStatus.value = ""
        _isExporting.value = false
    }

    fun showImportDialog(show: Boolean) {
        _showImportDialog.value = show
    }

    fun showOpenProjectDialog(show: Boolean) {
        _showOpenProjectDialog.value = show
    }

    fun setNewProjectName(name: String) {
        _newProjectName.value = name
    }

    fun setNewProjectWidth(width: Int) {
        _newProjectWidth.value = width.coerceIn(100, 8192)
    }

    fun setNewProjectHeight(height: Int) {
        _newProjectHeight.value = height.coerceIn(100, 8192)
    }

    fun setCanvasSizeWidth(width: Int) {
        _canvasSizeWidth.value = width.coerceIn(100, 8192)
    }

    fun setCanvasSizeHeight(height: Int) {
        _canvasSizeHeight.value = height.coerceIn(100, 8192)
    }

    fun setSelectedPaperTexture(texture: PaperTexture) {
        _selectedPaperTexture.value = texture
    }

    fun setSelectedBackgroundColor(color: Int) {
        _selectedBackgroundColor.value = color
    }

    fun setExportFormat(format: ExportManager.ExportFormat) {
        _exportFormat.value = format
    }

    // Export operations
    fun exportCurrentFrame() {
        val bitmap = compositeBitmap ?: return
        val project = _project.value ?: return
        _isExporting.value = true
        _exportProgress.value = 0f
        _exportStatus.value = "Exporting PNG..."

        exportManager.exportCurrentFrame(project, bitmap, object : ExportManager.ExportProgressListener {
            override fun onProgress(progress: Float) {
                _exportProgress.value = progress
                _exportStatus.value = "Exporting PNG... ${(progress * 100).toInt()}%"
            }

            override fun onComplete(result: ExportManager.ExportResult) {
                _isExporting.value = false
                if (result.success) {
                    _exportStatus.value = "Exported to ${result.filePath}"
                } else {
                    _exportStatus.value = "Failed: ${result.errorMessage}"
                }
            }

            override fun onError(error: String) {
                _isExporting.value = false
                _exportStatus.value = "Error: $error"
            }
        })
    }

    fun exportAnimationGif() {
        val project = _project.value ?: return
        _isExporting.value = true
        _exportProgress.value = 0f
        _exportStatus.value = "Preparing frames..."

        // Collect all frame bitmaps
        renderScope.launch {
            val frames = project.sortedFrames.mapNotNull { frame ->
                // For each frame, we need to composite only its layers
                // This is a simplified version - in reality you'd render each frame separately
                compositeBitmap?.let { bitmap ->
                    Pair(frame, bitmap)
                }
            }

            exportManager.exportAnimationGif(project, frames, object : ExportManager.ExportProgressListener {
                override fun onProgress(progress: Float) {
                    _exportProgress.value = progress
                    _exportStatus.value = "Exporting GIF... ${(progress * 100).toInt()}%"
                }

                override fun onComplete(result: ExportManager.ExportResult) {
                    _isExporting.value = false
                    if (result.success) {
                        _exportStatus.value = "Exported to ${result.filePath}"
                    } else {
                        _exportStatus.value = "Failed: ${result.errorMessage}"
                    }
                }

                override fun onError(error: String) {
                    _isExporting.value = false
                    _exportStatus.value = "Error: $error"
                }
            })
        }
    }

    fun exportAnimationMp4() {
        val project = _project.value ?: return
        _isExporting.value = true
        _exportProgress.value = 0f
        _exportStatus.value = "Preparing frames..."

        renderScope.launch {
            val frames = project.sortedFrames.mapNotNull { frame ->
                compositeBitmap?.let { bitmap ->
                    Pair(frame, bitmap)
                }
            }

            exportManager.exportAnimationMp4(project, frames, object : ExportManager.ExportProgressListener {
                override fun onProgress(progress: Float) {
                    _exportProgress.value = progress
                    _exportStatus.value = "Exporting MP4... ${(progress * 100).toInt()}%"
                }

                override fun onComplete(result: ExportManager.ExportResult) {
                    _isExporting.value = false
                    if (result.success) {
                        _exportStatus.value = "Exported to ${result.filePath}"
                    } else {
                        _exportStatus.value = "Failed: ${result.errorMessage}"
                    }
                }

                override fun onError(error: String) {
                    _isExporting.value = false
                    _exportStatus.value = "Error: $error"
                }
            })
        }
    }

    fun exportProject() {
        val project = _project.value ?: return
        _isExporting.value = true
        _exportProgress.value = 0f
        _exportStatus.value = "Exporting project..."

        exportManager.exportProject(project, object : ExportManager.ExportProgressListener {
            override fun onProgress(progress: Float) {
                _exportProgress.value = progress
                _exportStatus.value = "Exporting project... ${(progress * 100).toInt()}%"
            }

            override fun onComplete(result: ExportManager.ExportResult) {
                _isExporting.value = false
                if (result.success) {
                    _exportStatus.value = "Exported to ${result.filePath}"
                } else {
                    _exportStatus.value = "Failed: ${result.errorMessage}"
                }
            }

            override fun onError(error: String) {
                _isExporting.value = false
                _exportStatus.value = "Error: $error"
            }
        })
    }

    // Import project
    fun importProject(jsonString: String) {
        ioScope.launch {
            try {
                val project = repository.importProject(jsonString)
                setProject(project)
                _showImportDialog.value = false
            } catch (e: Exception) {
                _exportStatus.value = "Import failed: ${e.message}"
            }
        }
    }

    // Open project from list
    fun openProject(project: Project) {
        setProject(project)
        _showOpenProjectDialog.value = false
    }

    // UI state
    fun toggleLayersPanel() { _showLayers.value = !_showLayers.value }
    fun toggleFramesPanel() { _showFrames.value = !_showFrames.value }
    fun toggleColorsPanel() { _showColors.value = !_showColors.value }
    fun toggleBrushSettings() { _showBrushSettings.value = !_showBrushSettings.value }

    fun setShowLayers(show: Boolean) { _showLayers.value = show }
    fun setShowFrames(show: Boolean) { _showFrames.value = show }
    fun setShowColors(show: Boolean) { _showColors.value = show }
    fun setShowBrushSettings(show: Boolean) { _showBrushSettings.value = show }

    override fun onCleared() {
        super.onCleared()
        layerManager?.dispose()
        ioScope.cancel()
        renderScope.cancel()
    }
}