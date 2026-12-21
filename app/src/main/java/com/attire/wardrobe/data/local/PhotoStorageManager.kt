package com.attire.wardrobe.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import com.attire.wardrobe.core.model.GarmentPhoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Manages app-private garment photographs and thumbnails.
 * - Copies photos into app-private storage (no external URI dependency).
 * - Uses ImageDecoder (API 29+) with BitmapFactory fallback, honours EXIF orientation,
 *   and strips nonessential EXIF metadata by re-encoding to JPEG.
 * - Caps managed photo long edge at 1600 px and thumbnails at 320 px.
 */
class PhotoStorageManager(private val context: Context) {

    private val photosRoot: File
        get() = File(context.filesDir, "photos").apply { mkdirs() }

    private val thumbsRoot: File
        get() = File(context.filesDir, "thumbs").apply { mkdirs() }

    private val cameraTempDir: File
        get() = File(context.cacheDir, "camera").apply { mkdirs() }

    fun createTempCameraUri(): Uri {
        val tempFile = File(cameraTempDir, "capture_${UUID.randomUUID()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            tempFile
        )
    }

    fun resolveFile(relativePath: String): File = File(context.filesDir, relativePath)

    suspend fun importFromUri(
        garmentId: String,
        sourceUri: Uri,
        isPrimary: Boolean
    ): GarmentPhoto? = withContext(Dispatchers.IO) {
        val finalBitmap = decodeViaImageDecoder(sourceUri)
            ?: decodeViaBitmapFactory(sourceUri)
            ?: run {
                Log.e(TAG, "Failed to decode bitmap from URI: $sourceUri")
                return@withContext null
            }

        val photoId = UUID.randomUUID().toString()
        val photoRelPath = "photos/$garmentId/$photoId.jpg"
        val thumbRelPath = "thumbs/$garmentId/$photoId.jpg"

        val photoFile = resolveFile(photoRelPath).apply { parentFile?.mkdirs() }
        val thumbFile = resolveFile(thumbRelPath).apply { parentFile?.mkdirs() }

        return@withContext try {
            val width = finalBitmap.width
            val height = finalBitmap.height

            FileOutputStream(photoFile).use { out ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            val thumbBitmap = scaleDownIfNeeded(finalBitmap, THUMB_EDGE_PX, recycleSource = false)
            FileOutputStream(thumbFile).use { out ->
                thumbBitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
            }
            if (thumbBitmap !== finalBitmap) {
                thumbBitmap.recycle()
            }
            finalBitmap.recycle()

            val hash = sha256OfFile(photoFile)
            GarmentPhoto(
                id = photoId,
                garmentId = garmentId,
                relativePath = photoRelPath,
                thumbnailRelativePath = thumbRelPath,
                mimeType = "image/jpeg",
                widthPx = width,
                heightPx = height,
                sha256 = hash,
                isPrimary = isPrimary,
                createdAtEpochMs = System.currentTimeMillis()
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save managed photo for URI: $sourceUri", e)
            photoFile.delete()
            thumbFile.delete()
            null
        }
    }

    private fun decodeViaImageDecoder(uri: Uri): Bitmap? {
        return try {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val w = info.size.width
                val h = info.size.height
                val longEdge = max(w, h)
                if (longEdge > MAX_PHOTO_EDGE_PX && w > 0 && h > 0) {
                    val scale = MAX_PHOTO_EDGE_PX.toFloat() / longEdge.toFloat()
                    decoder.setTargetSize(
                        max(1, (w * scale).roundToInt()),
                        max(1, (h * scale).roundToInt())
                    )
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "ImageDecoder failed for $uri, falling back to BitmapFactory", e)
            null
        }
    }

    private fun decodeViaBitmapFactory(uri: Uri): Bitmap? {
        return try {
            val orientation = readExifOrientation(uri)
            val decoded = decodeSampledBitmap(uri, MAX_PHOTO_EDGE_PX) ?: return null
            val oriented = applyOrientation(decoded, orientation)
            scaleDownIfNeeded(oriented, MAX_PHOTO_EDGE_PX, recycleSource = true)
        } catch (e: Exception) {
            Log.e(TAG, "BitmapFactory fallback failed for $uri", e)
            null
        }
    }

    suspend fun copyPhotoForDuplicate(
        source: GarmentPhoto,
        targetGarmentId: String,
        isPrimary: Boolean
    ): GarmentPhoto? = withContext(Dispatchers.IO) {
        val srcFile = resolveFile(source.relativePath)
        if (!srcFile.exists()) return@withContext null

        val newId = UUID.randomUUID().toString()
        val newRelPath = "photos/$targetGarmentId/$newId.jpg"
        val dstFile = resolveFile(newRelPath).apply { parentFile?.mkdirs() }
        srcFile.copyTo(dstFile, overwrite = true)

        val newThumbRelPath = source.thumbnailRelativePath?.let { thumbRel ->
            val srcThumb = resolveFile(thumbRel)
            if (srcThumb.exists()) {
                val dstRel = "thumbs/$targetGarmentId/$newId.jpg"
                val dstThumb = resolveFile(dstRel).apply { parentFile?.mkdirs() }
                srcThumb.copyTo(dstThumb, overwrite = true)
                dstRel
            } else {
                null
            }
        }

        source.copy(
            id = newId,
            garmentId = targetGarmentId,
            relativePath = newRelPath,
            thumbnailRelativePath = newThumbRelPath,
            isPrimary = isPrimary,
            createdAtEpochMs = System.currentTimeMillis()
        )
    }

    suspend fun deletePhotoFiles(photo: GarmentPhoto) = withContext(Dispatchers.IO) {
        resolveFile(photo.relativePath).delete()
        photo.thumbnailRelativePath?.let { resolveFile(it).delete() }
        Unit
    }

    suspend fun deleteGarmentDirectory(garmentId: String) = withContext(Dispatchers.IO) {
        File(photosRoot, garmentId).deleteRecursively()
        File(thumbsRoot, garmentId).deleteRecursively()
        Unit
    }

    private fun readExifOrientation(uri: Uri): Int {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }
    }

    private fun decodeSampledBitmap(uri: Uri, maxEdgePx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val opened = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
            true
        } ?: false

        if (!opened || bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var inSampleSize = 1
        val longEdge = max(bounds.outWidth, bounds.outHeight)
        while (longEdge / inSampleSize > maxEdgePx * 2) {
            inSampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
            this.inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        }
    }

    private fun applyOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            else -> return bitmap
        }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated !== bitmap) {
            bitmap.recycle()
        }
        return rotated
    }

    private fun scaleDownIfNeeded(
        bitmap: Bitmap,
        maxEdgePx: Int,
        recycleSource: Boolean = true
    ): Bitmap {
        val longEdge = max(bitmap.width, bitmap.height)
        if (longEdge <= maxEdgePx) return bitmap
        val scale = maxEdgePx.toFloat() / longEdge.toFloat()
        val targetW = max(1, (bitmap.width * scale).roundToInt())
        val targetH = max(1, (bitmap.height * scale).roundToInt())
        val scaled = Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
        if (recycleSource && scaled !== bitmap) {
            bitmap.recycle()
        }
        return scaled
    }

    private fun sha256OfFile(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(8192)
            var read = input.read(buffer)
            while (read > 0) {
                digest.update(buffer, 0, read)
                read = input.read(buffer)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    data class PhotoStorageUsage(
        val photoBytes: Long,
        val thumbBytes: Long,
        val cacheBytes: Long
    )

    suspend fun computeStorageUsage(): PhotoStorageUsage = withContext(Dispatchers.IO) {
        fun dirSize(dir: File): Long =
            if (!dir.exists()) 0L else dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        PhotoStorageUsage(
            photoBytes = dirSize(photosRoot),
            thumbBytes = dirSize(thumbsRoot),
            cacheBytes = dirSize(context.cacheDir)
        )
    }

    /**
     * Conservatively removes unreferenced photo/thumbnail files older than [gracePeriodMs]
     * and stale camera temp files older than 1 hour. Never removes referenced files.
     */
    suspend fun cleanupOrphanFiles(
        referencedRelativePaths: Set<String>,
        gracePeriodMs: Long = 24 * 60 * 60 * 1000L
    ): Int = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        var deleted = 0
        val cutoff = now - gracePeriodMs
        listOf(photosRoot, thumbsRoot).forEach { root ->
            if (!root.exists()) return@forEach
            root.walkTopDown().filter { it.isFile }.forEach { file ->
                val rel = file.relativeTo(context.filesDir).invariantSeparatorsPath
                if (rel !in referencedRelativePaths && file.lastModified() < cutoff) {
                    if (file.delete()) deleted++
                }
            }
        }
        val camCutoff = now - 60 * 60 * 1000L
        if (cameraTempDir.exists()) {
            cameraTempDir.listFiles()?.forEach { file ->
                if (file.isFile && file.lastModified() < camCutoff && file.delete()) {
                    deleted++
                }
            }
        }
        deleted
    }

    suspend fun regenerateMissingThumbnails(
        photos: List<GarmentPhoto>
    ): Int = withContext(Dispatchers.IO) {
        var regenerated = 0
        for (photo in photos) {
            val origFile = resolveFile(photo.relativePath)
            val thumbRel = photo.thumbnailRelativePath ?: continue
            val thumbFile = resolveFile(thumbRel)
            if (origFile.exists() && !thumbFile.exists()) {
                val bmp = BitmapFactory.decodeFile(origFile.absolutePath) ?: continue
                try {
                    val thumb = scaleDownIfNeeded(bmp, THUMB_EDGE_PX, recycleSource = true)
                    thumbFile.parentFile?.mkdirs()
                    FileOutputStream(thumbFile).use { out ->
                        thumb.compress(Bitmap.CompressFormat.JPEG, 85, out)
                    }
                    if (!thumb.isRecycled) thumb.recycle()
                    regenerated++
                } catch (_: Exception) {
                    if (!bmp.isRecycled) bmp.recycle()
                }
            }
        }
        regenerated
    }

    companion object {
        private const val TAG = "PhotoStorageManager"
        const val MAX_PHOTO_EDGE_PX = 1600
        const val THUMB_EDGE_PX = 320
        const val MAX_PHOTOS_PER_GARMENT = 5
    }
}
