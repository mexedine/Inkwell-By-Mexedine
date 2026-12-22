package com.inkwell.model

import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class CanvasSettings(
    val width: Int = 1920,
    val height: Int = 1080,
    val dpi: Int = 300,
    val backgroundColor: Int = Color.White.toArgb(),
    val backgroundType: BackgroundType = BackgroundType.SOLID,
    val paperTexture: PaperTexture = PaperTexture.NONE,
    val gridEnabled: Boolean = false,
    val gridSize: Float = 50f,
    val gridColor: Int = 0xFFCCCCCC
) {
    fun copyWith(
        width: Int? = null,
        height: Int? = null,
        dpi: Int? = null,
        backgroundColor: Int? = null,
        backgroundType: BackgroundType? = null,
        paperTexture: PaperTexture? = null,
        gridEnabled: Boolean? = null,
        gridSize: Float? = null,
        gridColor: Int? = null
    ): CanvasSettings = CanvasSettings(
        width = width ?: this.width,
        height = height ?: this.height,
        dpi = dpi ?: this.dpi,
        backgroundColor = backgroundColor ?: this.backgroundColor,
        backgroundType = backgroundType ?: this.backgroundType,
        paperTexture = paperTexture ?: this.paperTexture,
        gridEnabled = gridEnabled ?: this.gridEnabled,
        gridSize = gridSize ?: this.gridSize,
        gridColor = gridColor ?: this.gridColor
    )
}

@Serializable
enum class BackgroundType {
    SOLID,
    TRANSPARENT,
    PAPER_TEXTURE,
    CUSTOM_IMAGE
}

@Serializable
enum class PaperTexture(
    val id: String,
    val name: String,
    val resourceName: String?
) {
    NONE("none", "None", null),
    WHITE("white", "White Paper", "paper_white"),
    CREAM("cream", "Cream Paper", "paper_cream"),
    LINEN("linen", "Linen", "paper_linen"),
    KRAFT("kraft", "Kraft Paper", "paper_kraft"),
    NEWSPRINT("newsprint", "Newsprint", "paper_newsprint"),
    GRAPH("graph", "Graph Paper", "paper_graph"),
    DARK("dark", "Dark Paper", "paper_dark");
}

@Serializable
data class ReferenceImage(
    val id: String = UUID.randomUUID().toString(),
    val uri: String, // MediaStore URI or file path
    val name: String,
    val opacity: Float = 0.5f,
    val positionX: Float = 0f,
    val positionY: Float = 0f,
    val scale: Float = 1.0f,
    val rotation: Float = 0f,
    val isVisible: Boolean = true,
    val layerId: String? = null // Optional: attach to specific layer
) {
    fun copyWith(
        id: String? = null,
        uri: String? = null,
        name: String? = null,
        opacity: Float? = null,
        positionX: Float? = null,
        positionY: Float? = null,
        scale: Float? = null,
        rotation: Float? = null,
        isVisible: Boolean? = null,
        layerId: String? = null
    ): ReferenceImage = ReferenceImage(
        id = id ?: this.id,
        uri = uri ?: this.uri,
        name = name ?: this.name,
        opacity = opacity ?: this.opacity,
        positionX = positionX ?: this.positionX,
        positionY = positionY ?: this.positionY,
        scale = scale ?: this.scale,
        rotation = rotation ?: this.rotation,
        isVisible = isVisible ?: this.isVisible,
        layerId = layerId ?: this.layerId
    )
}

@Serializable
data class LayerGroup(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val isExpanded: Boolean = true,
    val layerIds: List<String> = emptyList(),
    val order: Int = 0
) {
    fun copyWith(
        id: String? = null,
        name: String? = null,
        isExpanded: Boolean? = null,
        layerIds: List<String>? = null,
        order: Int? = null
    ): LayerGroup = LayerGroup(
        id = id ?: this.id,
        name = name ?: this.name,
        isExpanded = isExpanded ?: this.isExpanded,
        layerIds = layerIds ?: this.layerIds,
        order = order ?: this.order
    )
}

@Serializable
data class Project(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Untitled",
    val createdAt: Long = System.currentTimeMillis(),
    val modifiedAt: Long = System.currentTimeMillis(),
    val canvasSettings: CanvasSettings = CanvasSettings(),
    val layers: List<Layer> = emptyList(),
    val layerGroups: List<LayerGroup> = emptyList(),
    val frames: List<Frame> = emptyList(),
    val referenceImages: List<ReferenceImage> = emptyList(),
    val animationSettings: AnimationSettings = AnimationSettings(),
    val currentFrameIndex: Int = 0,
    val selectedLayerId: String? = null,
    val selectedTool: BrushType = BrushType.PENCIL,
    val brushSettings: BrushSettings = BrushSettings(),
    val viewportState: ViewportState = ViewportState(),
    val thumbnailKey: String? = null,
    val version: Int = 2
) {
    fun copyWith(
        id: String? = null,
        name: String? = null,
        createdAt: Long? = null,
        modifiedAt: Long? = null,
        canvasSettings: CanvasSettings? = null,
        layers: List<Layer>? = null,
        layerGroups: List<LayerGroup>? = null,
        frames: List<Frame>? = null,
        referenceImages: List<ReferenceImage>? = null,
        animationSettings: AnimationSettings? = null,
        currentFrameIndex: Int? = null,
        selectedLayerId: String? = null,
        selectedTool: BrushType? = null,
        brushSettings: BrushSettings? = null,
        viewportState: ViewportState? = null,
        thumbnailKey: String? = null,
        version: Int? = null
    ): Project = Project(
        id = id ?: this.id,
        name = name ?: this.name,
        createdAt = createdAt ?: this.createdAt,
        modifiedAt = modifiedAt ?: System.currentTimeMillis(),
        canvasSettings = canvasSettings ?: this.canvasSettings,
        layers = layers ?: this.layers,
        layerGroups = layerGroups ?: this.layerGroups,
        frames = frames ?: this.frames,
        referenceImages = referenceImages ?: this.referenceImages,
        animationSettings = animationSettings ?: this.animationSettings,
        currentFrameIndex = currentFrameIndex ?: this.currentFrameIndex,
        selectedLayerId = selectedLayerId ?: this.selectedLayerId,
        selectedTool = selectedTool ?: this.selectedTool,
        brushSettings = brushSettings ?: this.brushSettings,
        viewportState = viewportState ?: this.viewportState,
        thumbnailKey = thumbnailKey ?: this.thumbnailKey,
        version = version ?: this.version
    )

    val currentFrame: Frame?
        get() = if (frames.indices.contains(currentFrameIndex)) frames[currentFrameIndex] else null

    val currentLayer: Layer?
        get() = selectedLayerId?.let { id -> layers.find { it.id == id } }

    val sortedLayers: List<Layer>
        get() = layers.sortedBy { it.order }

    val sortedFrames: List<Frame>
        get() = frames.sortedBy { it.order }

    val sortedLayerGroups: List<LayerGroup>
        get() = layerGroups.sortedBy { it.order }

    val visibleReferenceImages: List<ReferenceImage>
        get() = referenceImages.filter { it.isVisible }
}

@Serializable
data class ViewportState(
    val scale: Float = 1.0f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val rotation: Float = 0f
) {
    fun copyWith(
        scale: Float? = null,
        offsetX: Float? = null,
        offsetY: Float? = null,
        rotation: Float? = null
    ): ViewportState = ViewportState(
        scale = scale ?: this.scale,
        offsetX = offsetX ?: this.offsetX,
        offsetY = offsetY ?: this.offsetY,
        rotation = rotation ?: this.rotation
    )
}

@Serializable
data class Selection(
    val bounds: RectF = RectF(0f, 0f, 0f, 0f),
    val path: List<PointF> = emptyList(),
    val mode: SelectionMode = SelectionMode.NEW,
    val feather: Float = 0f,
    val isActive: Boolean = false
) {
    fun copyWith(
        bounds: RectF? = null,
        path: List<PointF>? = null,
        mode: SelectionMode? = null,
        feather: Float? = null,
        isActive: Boolean? = null
    ): Selection = Selection(
        bounds = bounds ?: this.bounds,
        path = path ?: this.path,
        mode = mode ?: this.mode,
        feather = feather ?: this.feather,
        isActive = isActive ?: this.isActive
    )
}

@Serializable
enum class SelectionMode {
    NEW,
    ADD,
    SUBTRACT,
    INTERSECT,
    INVERT
}

@Serializable
data class RectF(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 0f,
    val bottom: Float = 0f
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val centerX: Float get() = left + width / 2
    val centerY: Float get() = top + height / 2
    fun contains(x: Float, y: Float): Boolean = x >= left && x <= right && y >= top && y <= bottom
}

@Serializable
data class PointF(
    val x: Float = 0f,
    val y: Float = 0f
)