package com.inkwell.ui

import android.graphics.Bitmap
import android.graphics.Rect
import android.view.MotionEvent
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.graphics.asAndroidBitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.PorterDuffColorFilter
import androidx.compose.ui.graphics.PorterDuffMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.awaitPointerEventScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.px
import androidx.lifecycle.viewmodel.compose.viewModel
import com.inkwell.engine.BitmapLayerManager
import com.inkwell.engine.StrokeRenderer
import com.inkwell.model.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Composable
fun DrawingCanvas(
    modifier: Modifier = Modifier,
    viewModel: DrawingViewModel,
    onStrokeComplete: (BrushStroke) -> Unit
) {
    val context = LocalContext.current
    val canvasSize = remember { mutableStateOf(androidx.compose.ui.geometry.Size.Zero) }
    val bitmap = remember { mutableStateOf<Bitmap?>(null) }
    val isDrawing = remember { mutableStateOf(false) }
    val currentStrokePoints = remember { mutableStateOf<MutableList<StrokePoint>>(mutableListOf()) }
    val strokeStartTime = remember { mutableStateOf(0L) }

    // Get composite bitmap from view model
    LaunchedEffect(viewModel.project) {
        while (true) {
            val bmp = viewModel.getCompositeBitmap()
            if (bmp != null && !bmp.isRecycled) {
                bitmap.value = bmp
            }
            kotlinx.coroutines.delay(16) // ~60fps
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coordinates ->
                canvasSize.value = coordinates.size.toSize()
            }
            .pointerInput(Unit) {
                detectTransformGestures(
                    onGesture = { centroid, pan, zoom, rotation ->
                        viewModel.panViewport(pan.x, pan.y)
                        viewModel.setViewportScale(viewModel.viewportState.value.scale * zoom)
                    }
                )
            }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = waitForEvent()
                        when (event.type) {
                            PointerEventType.Press -> {
                                if (viewModel.selectedTool.value != BrushType.LASSO &&
                                    viewModel.selectedTool.value != BrushType.MOVE &&
                                    viewModel.selectedTool.value != BrushType.TRANSFORM &&
                                    viewModel.selectedTool.value != BrushType.FILL &&
                                    viewModel.selectedTool.value != BrushType.EYEDROPPER
                                ) {
                                    val pos = event.changes[0].position
                                    val viewport = viewModel.viewportState.value
                                    val canvasX = (pos.x - viewport.offsetX) / viewport.scale
                                    val canvasY = (pos.y - viewport.offsetY) / viewport.scale

                                    val layer = viewModel.currentLayer.value
                                    val frame = viewModel.currentFrame.value
                                    if (layer != null && frame != null) {
                                        isDrawing.value = true
                                        currentStrokePoints.value.clear()
                                        currentStrokePoints.value.add(StrokePoint(
                                            x = canvasX,
                                            y = canvasY,
                                            pressure = 1.0f
                                        ))
                                        strokeStartTime.value = System.currentTimeMillis()
                                    }
                                }
                            }
                            PointerEventType.Drag -> {
                                if (isDrawing.value) {
                                    val pos = event.changes[0].position
                                    val viewport = viewModel.viewportState.value
                                    val canvasX = (pos.x - viewport.offsetX) / viewport.scale
                                    val canvasY = (pos.y - viewport.offsetY) / viewport.scale

                                    val lastPoint = currentStrokePoints.value.lastOrNull() ?: return@awaitPointerEventScope
                                    val distance = Math.hypot(canvasX - lastPoint.x, canvasY - lastPoint.y).toFloat()
                                    if (distance > 0.5f) {
                                        currentStrokePoints.value.add(StrokePoint(
                                            x = canvasX,
                                            y = canvasY,
                                            pressure = 1.0f
                                        ))
                                    }
                                }
                            }
                            PointerEventType.Release -> {
                                if (isDrawing.value && currentStrokePoints.value.size >= 2) {
                                    val layer = viewModel.currentLayer.value
                                    val frame = viewModel.currentFrame.value
                                    if (layer != null && frame != null) {
                                        val stroke = BrushStroke(
                                            points = currentStrokePoints.value.toList(),
                                            settings = viewModel.brushSettings.value,
                                            layerId = layer.id,
                                            frameId = frame.id
                                        )
                                        onStrokeComplete(stroke)
                                    }
                                }
                                isDrawing.value = false
                                currentStrokePoints.value.clear()
                            }
                            PointerEventType.Cancel -> {
                                isDrawing.value = false
                                currentStrokePoints.value.clear()
                            }
                        }
                    }
                }
            }
    ) {
        // Render the composite bitmap
        bitmap.value?.let { bmp ->
            androidx.compose.foundation.Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Drawing canvas",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
                colorFilter = ColorFilter.tint(Color.Unspecified, PorterDuffMode.SRC_OVER)
            )
        }

        // Render current stroke preview
        if (isDrawing.value && currentStrokePoints.value.size >= 2) {
            StrokePreview(
                points = currentStrokePoints.value.toList(),
                settings = viewModel.brushSettings.value,
                viewport = viewModel.viewportState.value,
                canvasSize = canvasSize.value
            )
        }

        // Render selection overlay
        val selection = viewModel.selection.value
        if (selection.isActive) {
            SelectionOverlay(selection = selection, viewport = viewModel.viewportState.value)
        }
    }
}

@Composable
fun StrokePreview(
    points: List<StrokePoint>,
    settings: BrushSettings,
    viewport: ViewportState,
    canvasSize: androidx.compose.ui.geometry.Size
) {
    androidx.compose.ui.graphics.Canvas(
        modifier = Modifier.fillMaxSize()
    ) {
        val scale = viewport.scale
        val offsetX = viewport.offsetX
        val offsetY = viewport.offsetY

        val paint = androidx.compose.ui.graphics.Paint().apply {
            color = androidx.compose.ui.graphics.Color(settings.color)
            strokeWidth = settings.size / scale
            style = androidx.compose.ui.graphics.PaintingStyle.Stroke
            strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
            strokeJoin = androidx.compose.ui.graphics.StrokeJoin.Round
            alpha = settings.opacity * 0.8f
            isAntiAlias = true
        }

        if (points.size >= 2) {
            val path = androidx.compose.ui.graphics.Path()
            val first = points[0]
            path.moveTo(
                first.x * scale + offsetX,
                first.y * scale + offsetY
            )

            for (i in 1 until points.size) {
                val current = points[i]
                val prev = points[i - 1]
                val midX = (prev.x + current.x) / 2 * scale + offsetX
                val midY = (prev.y + current.y) / 2 * scale + offsetY
                path.quadraticBezierTo(
                    prev.x * scale + offsetX,
                    prev.y * scale + offsetY,
                    midX, midY
                )
            }

            val last = points.last()
            path.lineTo(last.x * scale + offsetX, last.y * scale + offsetY)
            drawPath(path, paint)
        }
    }
}

@Composable
fun SelectionOverlay(selection: Selection, viewport: ViewportState) {
    androidx.compose.ui.graphics.Canvas(
        modifier = Modifier.fillMaxSize()
    ) {
        val scale = viewport.scale
        val offsetX = viewport.offsetX
        val offsetY = viewport.offsetY

        val paint = androidx.compose.ui.graphics.Paint().apply {
            color = androidx.compose.ui.graphics.Color(0xFF0096FF)
            strokeWidth = 2f / scale
            style = androidx.compose.ui.graphics.PaintingStyle.Stroke
            pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(8f, 4f), 0f)
        }

        if (selection.path.size >= 3) {
            val path = androidx.compose.ui.graphics.Path()
            path.moveTo(
                selection.path[0].x * scale + offsetX,
                selection.path[0].y * scale + offsetY
            )
            for (i in 1 until selection.path.size) {
                path.lineTo(
                    selection.path[i].x * scale + offsetX,
                    selection.path[i].y * scale + offsetY
                )
            }
            path.close()
            drawPath(path, paint)
        } else if (selection.bounds.width > 0 && selection.bounds.height > 0) {
            drawRect(
                androidx.compose.ui.graphics.Rect(
                    left = selection.bounds.left * scale + offsetX,
                    top = selection.bounds.top * scale + offsetY,
                    right = selection.bounds.right * scale + offsetX,
                    bottom = selection.bounds.bottom * scale + offsetY
                ),
                paint
            )
        }
    }
}