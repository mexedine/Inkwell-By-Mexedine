package com.inkwell.model

import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable

@Serializable
enum class BrushType(val id: String, val displayName: String, val icon: String) {
    PENCIL("pencil", "Pencil", "edit"),
    PEN("pen", "Pen", "gesture"),
    CRAYON("crayon", "Crayon", "brush"),
    WATERCOLOR("watercolor", "Watercolor", "water_drop"),
    MARKER("marker", "Marker", "format_paint"),
    AIRBRUSH("airbrush", "Airbrush", "spray"),
    ERASER("eraser", "Eraser", "delete"),
    LASSO("lasso", "Lasso", "crop_free"),
    MOVE("move", "Move", "open_with"),
    TRANSFORM("transform", "Transform", "transform"),
    FILL("fill", "Fill", "format_color_fill"),
    EYEDROPPER("eyedropper", "Eyedropper", "color_lens");

    companion object {
        fun fromId(id: String): BrushType = values().firstOrNull { it.id == id } ?: PENCIL
    }
}

@Serializable
data class BrushSettings(
    val type: BrushType = BrushType.PENCIL,
    val size: Float = 8f,
    val opacity: Float = 1.0f,
    val hardness: Float = 0.5f,
    val color: Int = Color.Black.toArgb(),
    val spacing: Float = 0.1f,
    val flow: Float = 1.0f,
    val smoothing: Float = 0.3f,
    val pressureSensitivity: Boolean = true,
    val tiltSensitivity: Boolean = false
) {
    fun copyWith(
        type: BrushType? = null,
        size: Float? = null,
        opacity: Float? = null,
        hardness: Float? = null,
        color: Int? = null,
        spacing: Float? = null,
        flow: Float? = null,
        smoothing: Float? = null,
        pressureSensitivity: Boolean? = null,
        tiltSensitivity: Boolean? = null
    ): BrushSettings = BrushSettings(
        type = type ?: this.type,
        size = size ?: this.size,
        opacity = opacity ?: this.opacity,
        hardness = hardness ?: this.hardness,
        color = color ?: this.color,
        spacing = spacing ?: this.spacing,
        flow = flow ?: this.flow,
        smoothing = smoothing ?: this.smoothing,
        pressureSensitivity = pressureSensitivity ?: this.pressureSensitivity,
        tiltSensitivity = tiltSensitivity ?: this.tiltSensitivity
    )
}

@Serializable
data class BrushStroke(
    val points: List<StrokePoint>,
    val settings: BrushSettings,
    val layerId: String,
    val frameId: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Serializable
data class StrokePoint(
    val x: Float,
    val y: Float,
    val pressure: Float = 1.0f,
    val tiltX: Float = 0f,
    val tiltY: Float = 0f,
    val timestamp: Long = System.currentTimeMillis()
)