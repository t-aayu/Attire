package com.attire.wardrobe

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.attire.wardrobe.core.model.GarmentColor
import com.attire.wardrobe.data.local.AndroidColorDetector
import com.attire.wardrobe.data.local.PhotoStorageManager
import com.attire.wardrobe.domain.wardrobe.ColorConfidence
import com.attire.wardrobe.domain.wardrobe.ColorDetectionInput
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

@RunWith(AndroidJUnit4::class)
class PhotoStorageManagerTest {

    @Test
    fun importsFromFileAndFileProviderContentUriAndDetectsColor(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val storage = PhotoStorageManager(context)
        val detector = AndroidColorDetector(storage)

        // 1. File URI import
        val tempFile = File(context.cacheDir, "test_navy_shirt.jpg")
        val bitmap = Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.rgb(37, 60, 96)) // Navy anchor
        FileOutputStream(tempFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
        }
        bitmap.recycle()

        val imported = storage.importFromUri(
            garmentId = "test-garment-photo",
            sourceUri = Uri.fromFile(tempFile),
            isPrimary = true
        )
        assertNotNull("importFromUri must succeed for valid JPEG file URI", imported)
        assertEquals(400, imported!!.widthPx)
        assertEquals(400, imported.heightPx)
        assertTrue(storage.resolveFile(imported.relativePath).exists())
        assertTrue(storage.resolveFile(imported.thumbnailRelativePath!!).exists())

        val detected = detector.detectColors(
            ColorDetectionInput(imagePath = storage.resolveFile(imported.relativePath).absolutePath)
        )
        assertEquals(GarmentColor.NAVY, detected.primaryCandidate?.color)
        assertEquals(ColorConfidence.HIGH, detected.confidence)

        // 2. FileProvider content:// URI import (simulating Camera capture URI)
        val cameraDir = File(context.cacheDir, "camera").apply { mkdirs() }
        val cameraFile = File(cameraDir, "test_camera_capture.jpg")
        tempFile.copyTo(cameraFile, overwrite = true)
        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            cameraFile
        )
        val importedFromContent = storage.importFromUri(
            garmentId = "test-garment-photo",
            sourceUri = contentUri,
            isPrimary = false
        )
        assertNotNull("importFromUri must succeed for FileProvider content:// URI", importedFromContent)

        storage.deleteGarmentDirectory("test-garment-photo")
        tempFile.delete()
        cameraFile.delete()
    }
}
