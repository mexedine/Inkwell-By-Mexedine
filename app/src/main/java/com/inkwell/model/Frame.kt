package com.inkwell.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class Frame(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val duration: Int = 100, // milliseconds
    val layerIds: List<String> = emptyList(),
    val order: Int = 0,
    val thumbnailKey: String? = null
) {
    fun copyWith(
        id: String? = null,
        name: String? = null,
        duration: Int? = null,
        layerIds: List<String>? = null,
        order: Int? = null,
        thumbnailKey: String? = null
    ): Frame = Frame(
        id = id ?: this.id,
        name = name ?: this.name,
        duration = duration ?: this.duration,
        layerIds = layerIds ?: this.layerIds,
        order = order ?: this.order,
        thumbnailKey = thumbnailKey ?: this.thumbnailKey
    )
}

@Serializable
data class AnimationSettings(
    val fps: Int = 12,
    val loop: Boolean = true,
    val onionSkinEnabled: Boolean = false,
    val onionSkinFrames: Int = 2,
    val onionSkinOpacity: Float = 0.3f,
    val onionSkinColorPrevious: Int = 0xFF00FF00, // Green
    val onionSkinColorNext: Int = 0xFFFF0000,    // Red
    val playDirection: PlayDirection = PlayDirection.FORWARD
) {
    fun copyWith(
        fps: Int? = null,
        loop: Boolean? = null,
        onionSkinEnabled: Boolean? = null,
        onionSkinFrames: Int? = null,
        onionSkinOpacity: Float? = null,
        onionSkinColorPrevious: Int? = null,
        onionSkinColorNext: Int? = null,
        playDirection: PlayDirection? = null
    ): AnimationSettings = AnimationSettings(
        fps = fps ?: this.fps,
        loop = loop ?: this.loop,
        onionSkinEnabled = onionSkinEnabled ?: this.onionSkinEnabled,
        onionSkinFrames = onionSkinFrames ?: this.onionSkinFrames,
        onionSkinOpacity = onionSkinOpacity ?: this.onionSkinOpacity,
        onionSkinColorPrevious = onionSkinColorPrevious ?: this.onionSkinColorPrevious,
        onionSkinColorNext = onionSkinColorNext ?: this.onionSkinColorNext,
        playDirection = playDirection ?: this.playDirection
    )
}

@Serializable
enum class PlayDirection {
    FORWARD,
    REVERSE,
    PING_PONG
}