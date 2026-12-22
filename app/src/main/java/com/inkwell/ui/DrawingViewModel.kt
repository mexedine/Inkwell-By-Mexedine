package com.inkwell.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableStateFlow
import androidx.lifecycle.asStateFlow
import com.inkwell.data.ProjectRepository
import com.inkwell.engine.BitmapLayerManager
import com.inkwell.engine.StrokeRenderer
import com.inkwell.model.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.util.concurrent.Executors

class DrawingViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as InkwellApplication).projectRepository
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

    // Engine components
    private var layerManager: BitmapLayerManager? = null
    private var strokeRenderer: StrokeRenderer? = null
    private var compositeBitmap: android.graphics.Bitmap? = null

    // Undo/Redo stacks
    private val undoStack = mutableListOf<Project>()
    private val redoStack = mutableListOf<Project>()
    private const val MAX_UNDO_STACK = 50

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

        // Pre-render all layers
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

    fun getCompositeBitmap(): android.graphics.Bitmap? = compositeBitmap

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
        renderComposite()
    }

    fun setPaperTexture(texture: PaperTexture) {
        updateProject { project ->
            project.copyWith(canvasSettings = project.canvasSettings.copyWith(paperTexture = texture))
        }
        renderComposite()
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

    // Export
    fun exportCurrentFrame(): android.graphics.Bitmap? {
        return compositeBitmap
    }

    fun exportProjectJson(): String? {
        return _project.value?.let { proj ->
            com.inkwell.data.ProjectRepository(proj).exportProject(proj)
        }
    }

    override fun onCleared() {
        super.onCleared()
        layerManager?.dispose()
        ioScope.cancel()
        renderScope.cancel()
    }
}