package com.inkwell.engine

import android.graphics.*
import androidx.compose.ui.geometry.Offset
import com.inkwell.model.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class StrokeRenderer(
    private val layerManager: BitmapLayerManager,
    private val canvasWidth: Int,
    private val canvasHeight: Int
) {
    private val strokeChannel = Channel<StrokeRenderRequest>(capacity = 100)
    private val currentStrokePoints = mutableListOf<StrokePoint>()
    private val currentStrokeSettings: BrushSettings? = null
    private val currentLayerId: String? = null
    private val currentFrameId: String? = null
    private val isDrawing = MutableStateFlow(false)
    private var strokeStartTime = 0L

    val isDrawingState = isDrawing.asStateFlow()

    data class StrokeRenderRequest(
        val points: List<StrokePoint>,
        val settings: BrushSettings,
        val layerId: String,
        val frameId: String,
        val isComplete: Boolean
    )

    fun startStroke(
        initialPoint: Offset,
        pressure: Float,
        settings: BrushSettings,
        layerId: String,
        frameId: String
    ) {
        currentStrokePoints.clear()
        currentStrokePoints.add(StrokePoint(
            x = initialPoint.x,
            y = initialPoint.y,
            pressure = pressure
        ))
        strokeStartTime = System.currentTimeMillis()
        isDrawing.value = true
    }

    fun continueStroke(
        point: Offset,
        pressure: Float,
        tiltX: Float = 0f,
        tiltY: Float = 0f
    ) {
        if (!isDrawing.value) return

        val lastPoint = currentStrokePoints.lastOrNull() ?: return
        val distance = Math.hypot(point.x - lastPoint.x, point.y - lastPoint.y).toFloat()

        if (distance > 0.5f) {
            currentStrokePoints.add(StrokePoint(
                x = point.x,
                y = point.y,
                pressure = pressure,
                tiltX = tiltX,
                tiltY = tiltY
            ))
        }
    }

    fun endStroke(): BrushStroke? {
        if (!isDrawing.value || currentStrokePoints.size < 2) {
            isDrawing.value = false
            return null
        }

        val stroke = BrushStroke(
            points = currentStrokePoints.toList(),
            settings = currentStrokeSettings!!,
            layerId = currentLayerId!!,
            frameId = currentFrameId!!
        )

        currentStrokePoints.clear()
        isDrawing.value = false
        return stroke
    }

    fun cancelStroke() {
        currentStrokePoints.clear()
        isDrawing.value = false
    }

    fun renderStrokePreview(canvas: Canvas, settings: BrushSettings, viewport: ViewportState) {
        if (currentStrokePoints.size < 2) return

        canvas.save()
        canvas.translate(viewport.offsetX, viewport.offsetY)
        canvas.scale(viewport.scale, viewport.scale)
        canvas.rotate(viewport.rotation)

        val paint = createPreviewPaint(settings)
        val path = buildStrokePath(currentStrokePoints)
        canvas.drawPath(path, paint)

        canvas.restore()
    }

    private fun createPreviewPaint(settings: BrushSettings): Paint {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = settings.color
        paint.strokeWidth = settings.size / 2f
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeJoin = Paint.Join.ROUND
        paint.style = Paint.Style.STROKE
        paint.alpha = (settings.opacity * 200).toInt()
        paint.isAntiAlias = true
        return paint
    }

    private fun buildStrokePath(points: List<StrokePoint>): Path {
        val path = Path()
        if (points.size < 2) return path

        val first = points[0]
        path.moveTo(first.x, first.y)

        for (i in 1 until points.size) {
            val current = points[i]
            val prev = points[i - 1]
            val midX = (prev.x + current.x) / 2
            val midY = (prev.y + current.y) / 2
            path.quadTo(prev.x, prev.y, midX, midY)
        }

        val last = points.last()
        path.lineTo(last.x, last.y)
        return path
    }

    fun getCurrentStrokePoints(): List<StrokePoint> = currentStrokePoints.toList()

    fun getStrokeDuration(): Long = System.currentTimeMillis() - strokeStartTime
}

class StrokeSmoother {
    companion object {
        fun smooth(points: List<StrokePoint>, smoothing: Float): List<StrokePoint> {
            if (points.size < 3 || smoothing <= 0f) return points

            val smoothed = mutableListOf<StrokePoint>()
            smoothed.add(points[0])

            for (i in 1 until points.size - 1) {
                val prev = points[i - 1]
                val curr = points[i]
                val next = points[i + 1]

                val smoothedX = curr.x + (prev.x + next.x - 2 * curr.x) * smoothing
                val smoothedY = curr.y + (prev.y + next.y - 2 * curr.y) * smoothing
                val smoothedPressure = curr.pressure + (prev.pressure + next.pressure - 2 * curr.pressure) * smoothing

                smoothed.add(StrokePoint(
                    x = smoothedX,
                    y = smoothedY,
                    pressure = smoothedPressure.coerceIn(0f, 1f),
                    tiltX = curr.tiltX,
                    tiltY = curr.tiltY
                ))
            }

            smoothed.add(points.last())
            return smoothed
        }

        fun simplify(points: List<StrokePoint>, tolerance: Float): List<StrokePoint> {
            if (points.size < 3) return points

            val simplified = mutableListOf<StrokePoint>()
            simplified.add(points[0])

            var lastAdded = points[0]
            for (i in 1 until points.size - 1) {
                val point = points[i]
                val distance = Math.hypot(point.x - lastAdded.x, point.y - lastAdded.y).toFloat()
                if (distance > tolerance) {
                    simplified.add(point)
                    lastAdded = point
                }
            }

            simplified.add(points.last())
            return simplified
        }

        fun resample(points: List<StrokePoint>, spacing: Float): List<StrokePoint> {
            if (points.size < 2 || spacing <= 0f) return points

            val resampled = mutableListOf<StrokePoint>()
            resampled.add(points[0])

            var accumulatedDistance = 0f
            for (i in 1 until points.size) {
                val prev = points[i - 1]
                val curr = points[i]
                val segmentDistance = Math.hypot(curr.x - prev.x, curr.y - prev.y).toFloat()

                accumulatedDistance += segmentDistance

                while (accumulatedDistance >= spacing) {
                    val ratio = (accumulatedDistance - spacing) / segmentDistance
                    val newX = curr.x - (curr.x - prev.x) * ratio
                    val newY = curr.y - (curr.y - prev.y) * ratio
                    val newPressure = curr.pressure - (curr.pressure - prev.pressure) * ratio

                    resampled.add(StrokePoint(
                        x = newX,
                        y = newY,
                        pressure = newPressure,
                        tiltX = curr.tiltX,
                        tiltY = curr.tiltY
                    ))

                    accumulatedDistance -= spacing
                }
            }

            resampled.add(points.last())
            return resampled
        }
    }
}