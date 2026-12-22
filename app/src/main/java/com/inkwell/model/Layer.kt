package com.inkwell.model

import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class Layer(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val isVisible: Boolean = true,
    val opacity: Float = 1.0f,
    val blendMode: BlendMode = BlendMode.NORMAL,
    val isLocked: Boolean = false,
    val order: Int = 0,
    val strokes: List<BrushStroke> = emptyList(),
    val bitmapKey: String? = null
) {
    fun copyWith(
        id: String? = null,
        name: String? = null,
        isVisible: Boolean? = null,
        opacity: Float? = null,
        blendMode: BlendMode? = null,
        isLocked: Boolean? = null,
        order: Int? = null,
        strokes: List<BrushStroke>? = null,
        bitmapKey: String? = null
    ): Layer = Layer(
        id = id ?: this.id,
        name = name ?: this.name,
        isVisible = isVisible ?: this.isVisible,
        opacity = opacity ?: this.opacity,
        blendMode = blendMode ?: this.blendMode,
        isLocked = isLocked ?: this.isLocked,
        order = order ?: this.order,
        strokes = strokes ?: this.strokes,
        bitmapKey = bitmapKey ?: this.bitmapKey
    )

    fun addStroke(stroke: BrushStroke): Layer = copyWith(strokes = strokes + stroke)

    fun removeStroke(strokeId: String): Layer = copyWith(
        strokes = strokes.filter { it.points.isNotEmpty() && it.points.first().timestamp != strokeId.toLongOrNull() }
    )
}

@Serializable
enum class BlendMode(val id: String, val name: String) {
    NORMAL("normal", "Normal"),
    MULTIPLY("multiply", "Multiply"),
    SCREEN("screen", "Screen"),
    OVERLAY("overlay", "Overlay"),
    DARKEN("darken", "Darken"),
    LIGHTEN("lighten", "Lighten"),
    COLOR_DODGE("color_dodge", "Color Dodge"),
    COLOR_BURN("color_burn", "Color Burn"),
    HARD_LIGHT("hard_light", "Hard Light"),
    SOFT_LIGHT("soft_light", "Soft Light"),
    DIFFERENCE("difference", "Difference"),
    EXCLUSION("exclusion", "Exclusion"),
    HUE("hue", "Hue"),
    SATURATION("saturation", "Saturation"),
    COLOR("color", "Color"),
    LUMINOSITY("luminosity", "Luminosity"),
    ERASE("erase", "Erase"),
    ADD("add", "Add"),
    SUBTRACT("subtract", "Subtract");
}

@Serializable
data class LayerGroup(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val isExpanded: Boolean = true,
    val layerIds: List<String> = emptyList(),
    val order: Int = 0
)