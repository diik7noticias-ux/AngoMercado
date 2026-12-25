package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import com.example.i18n.AppI18n
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import kotlin.math.max

data class SavedMediaBundle(
    val filenames: List<String>,
    val thumbnailFilename: String,
    val videoDurationMs: Long,
    val totalBytes: Long,
)

class LocalMediaStorage(private val context: Context) {

    companion object {
        const val MAX_VIDEO_DURATION_MS = 30_000L
        const val MAX_PUBLICATION_FILES = 4
    }

    val mediaDir: File
        get() = File(context.filesDir, "product_media").apply {
            if (!exists()) mkdirs()
        }

    fun getMediaFile(filename: String): File? {
        if (filename.isBlank()) return null
        val root = mediaDir.canonicalFile
        val target = File(root, filename).canonicalFile
        if (!target.path.startsWith(root.path + File.separator)) return null
        return target
    }

    fun getShareUri(filename: String): Uri? {
        val file = getMediaFile(filename) ?: return null
        if (!file.exists()) return null
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
    }

    fun createTempCameraImageUri(): Pair<File, Uri> {
        val file = File(mediaDir, "temp_cam_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        return Pair(file, uri)
    }

    fun createTempCameraVideoUri(): Pair<File, Uri> {
        val file = File(mediaDir, "temp_cam_vid_${System.currentTimeMillis()}.mp4")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        return Pair(file, uri)
    }

    suspend fun savePhotos(productId: String, uris: List<Uri>): SavedMediaBundle =
        withContext(Dispatchers.IO) {
            val savedNames = mutableListOf<String>()
            var totalBytes = 0L

            uris.take(MAX_PUBLICATION_FILES).forEachIndexed { index, uri ->
                val filename = "img_${productId}_${index}.jpg"
                val destFile = File(mediaDir, filename)
                val bitmap = decodeScaledBitmap(uri, maxDim = 1080)
                    ?: throw IllegalStateException(AppI18n.get("Não foi possível ler uma das fotos selecionadas."))
                try {
                    FileOutputStream(destFile).use { out ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 75, out)
                    }
                } finally {
                    bitmap.recycle()
                }
                totalBytes += destFile.length()
                savedNames.add(filename)
            }

            if (savedNames.isEmpty()) {
                throw IllegalArgumentException(AppI18n.get("Selecione pelo menos 1 foto."))
            }

            SavedMediaBundle(
                filenames = savedNames,
                thumbnailFilename = savedNames.first(),
                videoDurationMs = 0L,
                totalBytes = totalBytes,
            )
        }

    suspend fun saveAvatar(uri: Uri): String = withContext(Dispatchers.IO) {
        val filename = "seller_avatar_${System.currentTimeMillis()}.jpg"
        val destFile = File(mediaDir, filename)
        val bitmap = decodeScaledBitmap(uri, maxDim = 512) ?: return@withContext ""
        try {
            FileOutputStream(destFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
            }
        } finally {
            bitmap.recycle()
        }
        filename
    }

    suspend fun saveDocumentImage(prefix: String, uri: Uri): String = withContext(Dispatchers.IO) {
        val filename = "${prefix}_${System.currentTimeMillis()}.jpg"
        val destFile = File(mediaDir, filename)
        val bitmap = decodeScaledBitmap(uri, maxDim = 1080)
            ?: throw IllegalStateException(AppI18n.get("Não foi possível ler a imagem selecionada."))
        try {
            FileOutputStream(destFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 75, out)
            }
        } finally {
            bitmap.recycle()
        }
        filename
    }

    suspend fun saveVideo(productId: String, uri: Uri): SavedMediaBundle =
        withContext(Dispatchers.IO) {
            val videoFilename = "vid_${productId}.mp4"
            val videoFile = File(mediaDir, videoFilename)

            val inputStream = context.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException(AppI18n.get("Não foi possível abrir o vídeo selecionado."))

            inputStream.use { input ->
                FileOutputStream(videoFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                    }
                }
            }

            var durationMs = 0L
            val thumbFilename = "thumb_${productId}.jpg"
            val thumbFile = File(mediaDir, thumbFilename)
            var hasThumbnail = false

            val preRetriever = MediaMetadataRetriever()
            try {
                preRetriever.setDataSource(videoFile.absolutePath)
                durationMs = preRetriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull() ?: 0L
            } catch (_: Exception) {
                durationMs = 0L
            } finally {
                runCatching { preRetriever.release() }
            }

            if (durationMs > MAX_VIDEO_DURATION_MS) {
                val trimmedFile = File(mediaDir, "trim_${productId}.mp4")
                val trimmedOk = trimMp4ToMaxDuration(
                    sourceFile = videoFile,
                    destFile = trimmedFile,
                    maxDurationUs = MAX_VIDEO_DURATION_MS * 1000L,
                )
                if (trimmedOk && trimmedFile.exists() && trimmedFile.length() > 0L) {
                    videoFile.delete()
                    trimmedFile.renameTo(videoFile)
                    durationMs = MAX_VIDEO_DURATION_MS
                } else {
                    trimmedFile.delete()
                }
            }

            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(videoFile.absolutePath)
                if (durationMs <= 0L || durationMs > MAX_VIDEO_DURATION_MS) {
                    val extracted = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                        ?.toLongOrNull() ?: durationMs
                    durationMs = extracted.coerceAtMost(MAX_VIDEO_DURATION_MS)
                }
                val frame = retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                if (frame != null) {
                    try {
                        FileOutputStream(thumbFile).use { out ->
                            frame.compress(Bitmap.CompressFormat.JPEG, 82, out)
                        }
                        hasThumbnail = true
                    } finally {
                        frame.recycle()
                    }
                }
            } catch (_: Exception) {
                // Fallback gracefully if thumbnail extraction is unsupported for a codec
            } finally {
                runCatching { retriever.release() }
            }

            val totalBytes = videoFile.length() + (if (hasThumbnail) thumbFile.length() else 0L)

            SavedMediaBundle(
                filenames = listOf(videoFilename),
                thumbnailFilename = if (hasThumbnail) thumbFilename else "",
                videoDurationMs = durationMs,
                totalBytes = totalBytes,
            )
        }

    private fun trimMp4ToMaxDuration(
        sourceFile: File,
        destFile: File,
        maxDurationUs: Long,
    ): Boolean {
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        return try {
            extractor.setDataSource(sourceFile.absolutePath)
            val trackCount = extractor.trackCount
            if (trackCount <= 0) return false

            muxer = MediaMuxer(destFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val trackMap = mutableMapOf<Int, Int>()
            var maxBufferSize = 512 * 1024

            for (i in 0 until trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("video/") || mime.startsWith("audio/")) {
                    extractor.selectTrack(i)
                    val dstIndex = muxer.addTrack(format)
                    trackMap[i] = dstIndex
                    if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                        val size = format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE)
                        if (size > maxBufferSize) maxBufferSize = size
                    }
                }
            }

            if (trackMap.isEmpty()) return false

            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(sourceFile.absolutePath)
                val rot = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                    ?.toIntOrNull()
                if (rot != null) muxer.setOrientationHint(rot)
            } catch (_: Exception) {
            } finally {
                runCatching { retriever.release() }
            }

            muxer.start()
            val buffer = ByteBuffer.allocate(maxBufferSize)
            val bufferInfo = MediaCodec.BufferInfo()
            extractor.seekTo(0L, MediaExtractor.SEEK_TO_CLOSEST_SYNC)

            while (true) {
                val sampleSize = extractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break
                val sampleTimeUs = extractor.sampleTime
                if (sampleTimeUs > maxDurationUs) break

                val sourceTrack = extractor.sampleTrackIndex
                val dstTrack = trackMap[sourceTrack]
                if (dstTrack != null) {
                    bufferInfo.offset = 0
                    bufferInfo.size = sampleSize
                    bufferInfo.presentationTimeUs = sampleTimeUs
                    @Suppress("DEPRECATION")
                    val isSync = (extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0
                    bufferInfo.flags = if (isSync) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0
                    muxer.writeSampleData(dstTrack, buffer, bufferInfo)
                }
                extractor.advance()
            }
            muxer.stop()
            true
        } catch (_: Exception) {
            false
        } finally {
            runCatching { muxer?.release() }
            runCatching { extractor.release() }
        }
    }

    suspend fun deleteFiles(filenames: List<String>) = withContext(Dispatchers.IO) {
        filenames.forEach { name ->
            getMediaFile(name)?.let { file ->
                if (file.exists()) file.delete()
            }
        }
    }

    suspend fun getTotalStorageBytes(): Long = withContext(Dispatchers.IO) {
        mediaDir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    private fun decodeScaledBitmap(uri: Uri, maxDim: Int): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return runCatching {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    val w = info.size.width
                    val h = info.size.height
                    val largest = max(w, h)
                    if (largest > maxDim && largest > 0) {
                        val scale = maxDim.toFloat() / largest.toFloat()
                        decoder.setTargetSize(
                            (w * scale).toInt().coerceAtLeast(1),
                            (h * scale).toInt().coerceAtLeast(1),
                        )
                    }
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
            }.getOrNull()
        }

        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val largest = max(boundsOpts.outWidth, boundsOpts.outHeight)
        var sampleSize = 1
        while (largest / sampleSize > maxDim * 2) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        }
    }
}
