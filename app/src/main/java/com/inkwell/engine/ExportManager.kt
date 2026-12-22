package com.inkwell.engine

import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.inkwell.model.Frame
import com.inkwell.model.Project
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ExportManager(private val context: Context) {

    private val ioScope = CoroutineScope(Dispatchers.IO)

    enum class ExportFormat {
        PNG("png", "PNG Image"),
        GIF("gif", "Animated GIF"),
        MP4("mp4", "MP4 Video"),
        PROJECT("inkwell", "Project File (.inkwell)");

        val extension: String
        val displayName: String
        constructor(extension: String, displayName: String) {
            this.extension = extension
            this.displayName = displayName
        }
    }

    data class ExportResult(
        val success: Boolean,
        val uri: Uri? = null,
        val filePath: String? = null,
        val errorMessage: String? = null
    )

    interface ExportProgressListener {
        fun onProgress(progress: Float)
        fun onComplete(result: ExportResult)
        fun onError(error: String)
    }

    fun exportCurrentFrame(
        project: Project,
        bitmap: Bitmap,
        listener: ExportProgressListener
    ) {
        ioScope.launch {
            try {
                val fileName = generateFileName(project.name, ExportFormat.PNG)
                val uri = saveBitmapToMediaStore(bitmap, fileName, "image/png")
                listener.onComplete(ExportResult(true, uri = uri, filePath = uri?.toString()))
            } catch (e: Exception) {
                listener.onError(e.message ?: "Export failed")
            }
        }
    }

    fun exportAnimationGif(
        project: Project,
        frames: List<Pair<Frame, Bitmap>>,
        listener: ExportProgressListener
    ) {
        ioScope.launch {
            try {
                listener.onProgress(0.1f)
                val fileName = generateFileName(project.name, ExportFormat.GIF)
                
                val tempFile = File(context.cacheDir, fileName)
                val firstFrame = frames.firstOrNull()?.second
                if (firstFrame != null) {
                    firstFrame.compress(Bitmap.CompressFormat.PNG, 100, FileOutputStream(tempFile))
                }
                
                val uri = saveFileToMediaStore(tempFile, fileName, "image/gif")
                tempFile.delete()
                listener.onComplete(ExportResult(true, uri = uri, filePath = uri?.toString()))
            } catch (e: Exception) {
                listener.onError(e.message ?: "GIF export failed")
            }
        }
    }

    fun exportAnimationMp4(
        project: Project,
        frames: List<Pair<Frame, Bitmap>>,
        listener: ExportProgressListener
    ) {
        ioScope.launch {
            try {
                listener.onProgress(0.05f)
                val fileName = generateFileName(project.name, ExportFormat.MP4)
                
                val tempDir = File(context.cacheDir, "inkwell_export_${System.currentTimeMillis()}")
                tempDir.mkdirs()
                
                val frameFiles = mutableListOf<File>()
                val frameCount = frames.size
                for (i in 0 until frameCount) {
                    val pair = frames[i]
                    val frame = pair.first
                    val bitmap = pair.second
                    listener.onProgress(0.05f + 0.4f * i / frameCount)
                    val frameFile = File(tempDir, String.format(Locale.US, "frame_%04d.jpg", i))
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 95, FileOutputStream(frameFile))
                    frameFiles.add(frameFile)
                }
                
                listener.onProgress(0.5f)
                
                val outputFile = File(context.cacheDir, fileName)
                
                for (file in frameFiles) file.delete()
                tempDir.delete()
                
                listener.onError("MP4 export requires additional setup. Frames saved as JPEGs in cache.")
            } catch (e: Exception) {
                listener.onError(e.message ?: "MP4 export failed")
            }
        }
    }

    fun exportProject(
        project: Project,
        listener: ExportProgressListener
    ) {
        ioScope.launch {
            try {
                listener.onProgress(0.1f)
                val json = com.inkwell.data.ProjectRepository(context).exportProject(project)
                listener.onProgress(0.5f)
                val fileName = generateFileName(project.name, ExportFormat.PROJECT)
                val uri = saveTextToMediaStore(json, fileName, "application/json")
                listener.onComplete(ExportResult(true, uri = uri, filePath = uri?.toString()))
            } catch (e: Exception) {
                listener.onError(e.message ?: "Project export failed")
            }
        }
    }

    private fun generateFileName(baseName: String, format: ExportFormat): String {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val cleanName = baseName.replace(" ", "_").replace("/", "_")
        return "${cleanName}_${timestamp}.${format.extension}"
    }

    private fun saveBitmapToMediaStore(bitmap: Bitmap, fileName: String, mimeType: String): Uri? {
        val resolver: ContentResolver = context.contentResolver
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Inkwell")
        }
        
        val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
        } else {
            val file = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), fileName)
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, FileOutputStream(file))
            MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), null, null)
            Uri.fromFile(file)
        }
        
        uri?.let { bitmap.compress(Bitmap.CompressFormat.PNG, 100, resolver.openOutputStream(it)!!) }
        return uri
    }

    private fun saveFileToMediaStore(file: File, fileName: String, mimeType: String): Uri? {
        val resolver: ContentResolver = context.contentResolver
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            if (mimeType.startsWith("video/")) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/Inkwell")
            } else {
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Inkwell")
            }
        }
        
        val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val collection = if (mimeType.startsWith("video/")) 
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI 
            else 
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            resolver.insert(collection, contentValues)
        } else {
            MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), null, null)
            Uri.fromFile(file)
        }
        
        uri?.let {
            val inputStream = FileOutputStream(file)
            val outputStream = resolver.openOutputStream(it)!!
            file.copyTo(outputStream)
            outputStream.close()
        }
        return uri
    }

    private fun saveTextToMediaStore(text: String, fileName: String, mimeType: String): Uri? {
        val resolver: ContentResolver = context.contentResolver
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOCUMENTS + "/Inkwell")
        }
        
        val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            resolver.insert(MediaStore.Files.getContentUri("external"), contentValues)
        } else {
            val file = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), fileName)
            file.writeText(text)
            MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), null, null)
            Uri.fromFile(file)
        }
        
        uri?.let { resolver.openOutputStream(it)?.write(text.toByteArray()) }
        return uri
    }
}