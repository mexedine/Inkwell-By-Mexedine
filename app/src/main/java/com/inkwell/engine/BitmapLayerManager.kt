package com.inkwell.engine

import android.content.Context
import android.graphics.*
import android.graphics.Bitmap.Config
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import androidx.annotation.Keep
import com.inkwell.model.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

@Keep
class BitmapLayerManager(
    private val context: Context,
    private val canvasWidth: Int,
    private val canvasHeight: Int,
    private val maxLayerCacheSize: Int = 50 * 1024 * 1024 // 50MB
) {
    private val layerBitmaps = ConcurrentHashMap<String, LayerBitmap>()
    private val compositeCache = LruCache<String, Bitmap>(maxLayerCacheSize) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    private val dirtyLayers = ConcurrentHashMap<String, Boolean>()
    private val renderCallbacks = mutableListOf<OnRenderComplete>()
    private val isRendering = AtomicBoolean(false)
    private val frameCounter = AtomicLong(0)
    private val handler = Handler(Looper.getMainLooper())
    private val renderScope = CoroutineScope(Dispatchers.Default)

    private var currentCanvasWidth = canvasWidth
    private var currentCanvasHeight = canvasHeight

    data class LayerBitmap(
        val bitmap: Bitmap,
        val lastModified: Long,
        val isDirty: Boolean = true
    ) {
        fun copy(bitmap: Bitmap? = null, lastModified: Long? = null, isDirty: Boolean? = null): LayerBitmap =
            LayerBitmap(
                bitmap = bitmap ?: this.bitmap,
                lastModified = lastModified ?: this.lastModified,
                isDirty = isDirty ?: this.isDirty
            )
    }

    interface OnRenderComplete {
        fun onRenderComplete(compositeBitmap: Bitmap, frameNumber: Long)
    }

    fun addRenderCallback(callback: OnRenderComplete) {
        renderCallbacks.add(callback)
    }

    fun removeRenderCallback(callback: OnRenderComplete) {
        renderCallbacks.remove(callback)
    }

    fun getOrCreateLayerBitmap(layerId: String, layer: Layer): Bitmap {
        return layerBitmaps.computeIfAbsent(layerId) { id ->
            val bitmap = createLayerBitmap(layer)
            LayerBitmap(bitmap, System.currentTimeMillis(), true)
        }.bitmap
    }

    private fun createLayerBitmap(layer: Layer): Bitmap {
        val bitmap = Bitmap.createBitmap(
            currentCanvasWidth,
            currentCanvasHeight,
            Config.ARGB_8888
        )
        bitmap.eraseColor(Color.TRANSPARENT)
        if (layer.strokes.isNotEmpty()) {
            renderStrokesToBitmap(bitmap, layer.strokes)
        }
        return bitmap
    }

    fun updateLayerBitmap(layerId: String, layer: Layer, newStrokes: List<BrushStroke> = emptyList()): Bitmap {
        val layerBitmap = layerBitmaps[layerId] ?: return createLayerBitmap(layer).also {
            layerBitmaps[layerId] = LayerBitmap(it, System.currentTimeMillis(), false)
        }

        if (layerBitmap.isDirty || newStrokes.isNotEmpty()) {
            val canvas = Canvas(layerBitmap.bitmap)
            if (newStrokes.isNotEmpty()) {
                renderStrokesToBitmap(canvas, newStrokes)
            } else {
                canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
                renderStrokesToBitmap(canvas, layer.strokes)
            }
            layerBitmaps[layerId] = layerBitmap.copy(lastModified = System.currentTimeMillis(), isDirty = false)
        }
        return layerBitmap.bitmap
    }

    private fun renderStrokesToBitmap(canvas: Canvas, strokes: List<BrushStroke>) {
        for (stroke in strokes) {
            renderStroke(canvas, stroke)
        }
    }

    private fun renderStroke(canvas: Canvas, stroke: BrushStroke) {
        if (stroke.points.size < 2) return

        val paint = createBrushPaint(stroke.settings)
        val path = buildStrokePath(stroke.points)

        canvas.drawPath(path, paint)
    }

    private fun createBrushPaint(settings: BrushSettings): Paint {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG or Paint.FILTER_BITMAP_FLAG)
        paint.color = settings.color
        paint.strokeWidth = settings.size
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeJoin = Paint.Join.ROUND
        paint.style = Paint.Style.STROKE
        paint.isAntiAlias = true
        paint.isDither = true
        paint.isFilterBitmap = true

        val alpha = (settings.opacity * 255).toInt()
        paint.alpha = alpha

        when (settings.type) {
            BrushType.PENCIL -> configurePencilPaint(paint, settings)
            BrushType.PEN -> configurePenPaint(paint, settings)
            BrushType.CRAYON -> configureCrayonPaint(paint, settings)
            BrushType.WATERCOLOR -> configureWatercolorPaint(paint, settings)
            BrushType.MARKER -> configureMarkerPaint(paint, settings)
            BrushType.AIRBRUSH -> configureAirbrushPaint(paint, settings)
            BrushType.ERASER -> configureEraserPaint(paint)
            else -> paint.style = Paint.Style.STROKE
        }

        return paint
    }

    private fun configurePencilPaint(paint: Paint, settings: BrushSettings) {
        paint.style = Paint.Style.STROKE
        paint.pathEffect = PathEffect.compose(
            DiscretePathEffect(settings.size * 0.15f, settings.size * 0.15f),
            CornerPathEffect(settings.size * 0.3f)
        )
        val shader = LinearGradient(
            0f, 0f, settings.size * 2, settings.size * 2,
            intArrayOf(
                settings.color,
                (settings.color and 0x00FFFFFF) | ((settings.color shr 24 and 0xFF) shl 24)
            ),
            null,
            Shader.TileMode.MIRROR
        )
        paint.shader = shader
    }

    private fun configurePenPaint(paint: Paint, settings: BrushSettings) {
        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeJoin = Paint.Join.ROUND
    }

    private fun configureCrayonPaint(paint: Paint, settings: BrushSettings) {
        paint.style = Paint.Style.STROKE
        paint.pathEffect = PathEffect.compose(
            DiscretePathEffect(settings.size * 0.25f, settings.size * 0.1f),
            CornerPathEffect(settings.size * 0.2f)
        )
        val shader = LinearGradient(
            0f, 0f, settings.size * 3, settings.size * 3,
            intArrayOf(
                settings.color,
                (settings.color and 0x00FFFFFF) | (((settings.color shr 24 and 0xFF) * 0.6).toInt() shl 24)
            ),
            floatArrayOf(0f, 1f),
            Shader.TileMode.MIRROR
        )
        paint.shader = shader
    }

    private fun configureWatercolorPaint(paint: Paint, settings: BrushSettings) {
        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeJoin = Paint.Join.ROUND
        paint.alpha = (settings.opacity * 128).toInt()
        val shader = RadialGradient(
            0f, 0f, settings.size * 2,
            intArrayOf(
                settings.color,
                (settings.color and 0x00FFFFFF) | 0x00000000
            ),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        paint.shader = shader
    }

    private fun configureMarkerPaint(paint: Paint, settings: BrushSettings) {
        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.SQUARE
        paint.strokeJoin = Paint.Join.BEVEL
        val shader = LinearGradient(
            0f, 0f, 0f, settings.size * 1.5f,
            intArrayOf(
                settings.color,
                (settings.color and 0x00FFFFFF) | (((settings.color shr 24 and 0xFF) * 0.7).toInt() shl 24)
            ),
            null,
            Shader.TileMode.CLAMP
        )
        paint.shader = shader
    }

    private fun configureAirbrushPaint(paint: Paint, settings: BrushSettings) {
        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        paint.alpha = (settings.opacity * 64).toInt()
        paint.pathEffect = PathEffect.compose(
            DiscretePathEffect(settings.size * 0.1f, settings.size * 0.05f),
            CornerPathEffect(settings.size * 0.5f)
        )
    }

    private fun configureEraserPaint(paint: Paint) {
        paint.color = Color.TRANSPARENT
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeJoin = Paint.Join.ROUND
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

    fun compositeLayers(
        layers: List<Layer>,
        backgroundColor: Int = Color.WHITE,
        backgroundType: BackgroundType = BackgroundType.SOLID,
        paperTexture: PaperTexture = PaperTexture.NONE,
        viewportState: ViewportState = ViewportState(),
        selection: Selection? = null
    ): Bitmap {
        val cacheKey = buildCacheKey(layers, backgroundColor, backgroundType, paperTexture, viewportState)

        val cached = compositeCache.get(cacheKey)
        if (cached != null && !layers.any { dirtyLayers[it.id] == true }) {
            return cached
        }

        val composite = Bitmap.createBitmap(
            currentCanvasWidth,
            currentCanvasHeight,
            Config.ARGB_8888
        )

        val canvas = Canvas(composite)

        drawBackground(canvas, backgroundColor, backgroundType, paperTexture)

        val sortedLayers = layers.sortedBy { it.order }.filter { it.isVisible }
        for (layer in sortedLayers) {
            val layerBitmap = layerBitmaps[layer.id]?.bitmap ?: continue
            val paint = Paint(Paint.FILTER_BITMAP_FLAG)
            paint.alpha = (layer.opacity * 255).toInt()
            paint.xfermode = getXfermodeForBlendMode(layer.blendMode)
            canvas.drawBitmap(layerBitmap, 0f, 0f, paint)
        }

        if (selection != null && selection.isActive) {
            drawSelectionOverlay(canvas, selection)
        }

        applyViewportTransform(canvas, viewportState)

        compositeCache.put(cacheKey, composite)
        dirtyLayers.clear()

        val frameNum = frameCounter.incrementAndGet()
        for (callback in renderCallbacks) {
            handler.post { callback.onRenderComplete(composite, frameNum) }
        }

        return composite
    }

    private fun buildCacheKey(
        layers: List<Layer>,
        backgroundColor: Int,
        backgroundType: BackgroundType,
        paperTexture: PaperTexture,
        viewportState: ViewportState
    ): String {
        val sb = StringBuilder()
        sb.append("bg:$backgroundColor:$backgroundType:$paperTexture:")
        sb.append("vp:${viewportState.scale}:${viewportState.offsetX}:${viewportState.offsetY}:${viewportState.rotation}:")
        for (layer in layers.sortedBy { it.id }) {
            sb.append("${layer.id}:${layer.order}:${layer.opacity}:${layer.isVisible}:${layer.blendMode}:${layer.lastModified}:")
        }
        return sb.toString()
    }

    private fun drawBackground(
        canvas: Canvas,
        color: Int,
        type: BackgroundType,
        texture: PaperTexture
    ) {
        when (type) {
            BackgroundType.TRANSPARENT -> canvas.drawColor(Color.TRANSPARENT)
            BackgroundType.SOLID -> canvas.drawColor(color)
            BackgroundType.PAPER_TEXTURE -> drawPaperTexture(canvas, texture)
            BackgroundType.CUSTOM_IMAGE -> canvas.drawColor(color)
        }
    }

    private fun drawPaperTexture(canvas: Canvas, texture: PaperTexture) {
        canvas.drawColor(Color.WHITE)

        val paint = Paint()
        paint.alpha = 40

        when (texture) {
            PaperTexture.WHITE -> {}
            PaperTexture.CREAM -> canvas.drawColor(0xFFFDF8F0)
            PaperTexture.LINEN -> drawLinenTexture(canvas, paint)
            PaperTexture.KRAFT -> canvas.drawColor(0xFFE8D5C4)
            PaperTexture.NEWSPRINT -> drawNewsprintTexture(canvas, paint)
            PaperTexture.GRAPH -> drawGraphTexture(canvas)
            PaperTexture.DARK -> canvas.drawColor(0xFF2D1F15)
            else -> {}
        }
    }

    private fun drawLinenTexture(canvas: Canvas, paint: Paint) {
        val width = canvas.width.toFloat()
        val height = canvas.height.toFloat()
        val spacing = 4f

        for (x in 0f..width step spacing) {
            canvas.drawLine(x, 0f, x, height, paint)
        }
        for (y in 0f..height step spacing) {
            canvas.drawLine(0f, y, width, y, paint)
        }
    }

    private fun drawNewsprintTexture(canvas: Canvas, paint: Paint) {
        val random = java.util.Random(42)
        val width = canvas.width
        val height = canvas.height
        val dotPaint = Paint(paint)
        dotPaint.strokeWidth = 1f

        for (i in 0 until 5000) {
            val x = random.nextInt(width)
            val y = random.nextInt(height)
            val alpha = random.nextInt(30)
            dotPaint.alpha = alpha
            canvas.drawPoint(x.toFloat(), y.toFloat(), dotPaint)
        }
    }

    private fun drawGraphTexture(canvas: Canvas) {
        val paint = Paint()
        paint.color = 0xFFDDDDDD
        paint.strokeWidth = 0.5f
        paint.style = Paint.Style.STROKE

        val width = canvas.width.toFloat()
        val height = canvas.height.toFloat()
        val spacing = 20f

        val path = Path()
        for (x in 0f..width step spacing) {
            path.moveTo(x, 0f)
            path.lineTo(x, height)
        }
        for (y in 0f..height step spacing) {
            path.moveTo(0f, y)
            path.lineTo(width, y)
        }
        canvas.drawPath(path, paint)
    }

    private fun drawSelectionOverlay(canvas: Canvas, selection: Selection) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.style = Paint.Style.STROKE
        paint.color = 0xFF0096FF
        paint.strokeWidth = 2f
        paint.pathEffect = DashPathEffect(floatArrayOf(8f, 4f), 0f)

        if (selection.path.size >= 3) {
            val path = Path()
            path.moveTo(selection.path[0].x, selection.path[0].y)
            for (i in 1 until selection.path.size) {
                path.lineTo(selection.path[i].x, selection.path[i].y)
            }
            path.close()
            canvas.drawPath(path, paint)
        } else if (selection.bounds.width > 0 && selection.bounds.height > 0) {
            canvas.drawRect(selection.bounds.left, selection.bounds.top, selection.bounds.right, selection.bounds.bottom, paint)
        }
    }

    private fun applyViewportTransform(canvas: Canvas, viewport: ViewportState) {
        canvas.translate(viewport.offsetX, viewport.offsetY)
        canvas.scale(viewport.scale, viewport.scale)
        canvas.rotate(viewport.rotation)
    }

    private fun getXfermodeForBlendMode(mode: BlendMode): Xfermode? {
        return when (mode) {
            BlendMode.NORMAL -> PorterDuffXfermode(PorterDuff.Mode.SRC_OVER)
            BlendMode.MULTIPLY -> PorterDuffXfermode(PorterDuff.Mode.MULTIPLY)
            BlendMode.SCREEN -> PorterDuffXfermode(PorterDuff.Mode.SCREEN)
            BlendMode.OVERLAY -> PorterDuffXfermode(PorterDuff.Mode.OVERLAY)
            BlendMode.DARKEN -> PorterDuffXfermode(PorterDuff.Mode.DARKEN)
            BlendMode.LIGHTEN -> PorterDuffXfermode(PorterDuff.Mode.LIGHTEN)
            BlendMode.COLOR_DODGE -> PorterDuffXfermode(PorterDuff.Mode.DST_ATOP)
            BlendMode.COLOR_BURN -> PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
            BlendMode.HARD_LIGHT -> null
            BlendMode.SOFT_LIGHT -> null
            BlendMode.DIFFERENCE -> null
            BlendMode.EXCLUSION -> null
            BlendMode.HUE -> null
            BlendMode.SATURATION -> null
            BlendMode.COLOR -> null
            BlendMode.LUMINOSITY -> null
            BlendMode.ERASE -> PorterDuffXfermode(PorterDuff.Mode.CLEAR)
            BlendMode.ADD -> null
            BlendMode.SUBTRACT -> null
        }
    }

    fun markLayerDirty(layerId: String) {
        dirtyLayers[layerId] = true
        layerBitmaps[layerId]?.let { lb ->
            layerBitmaps[layerId] = lb.copy(isDirty = true)
        }
    }

    fun invalidateCache() {
        compositeCache.evictAll()
        dirtyLayers.clear()
    }

    fun resizeCanvas(newWidth: Int, newHeight: Int) {
        if (newWidth == currentCanvasWidth && newHeight == currentCanvasHeight) return

        currentCanvasWidth = newWidth
        currentCanvasHeight = newHeight

        for ((layerId, layerBitmap) in layerBitmaps) {
            val newBitmap = Bitmap.createBitmap(newWidth, newHeight, Config.ARGB_8888)
            val canvas = Canvas(newBitmap)
            canvas.drawBitmap(layerBitmap.bitmap, 0f, 0f, null)
            layerBitmaps[layerId] = layerBitmap.copy(bitmap = newBitmap, isDirty = true)
        }
        invalidateCache()
    }

    fun dispose() {
        for (layerBitmap in layerBitmaps.values) {
            layerBitmap.bitmap.recycle()
        }
        layerBitmaps.clear()
        compositeCache.evictAll()
    }

    fun getLayerBitmap(layerId: String): Bitmap? = layerBitmaps[layerId]?.bitmap

    fun getMemoryUsage(): Long {
        return layerBitmaps.values.sumOf { it.bitmap.byteCount.toLong() } + compositeCache.snapshot().values.sumOf { it.byteCount.toLong() }
    }
}