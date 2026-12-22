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
data class Project(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Untitled",
    val createdAt: Long = System.currentTimeMillis(),
    val modifiedAt: Long = System.currentTimeMillis(),
    val canvasSettings: CanvasSettings = CanvasSettings(),
    val layers: List<Layer> = emptyList(),
    val frames: List<Frame> = emptyList(),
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
        frames: List<Frame>? = null,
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
        frames = frames ?: this.frames,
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