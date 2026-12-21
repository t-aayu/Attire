package com.attire.wardrobe

import android.content.Context
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.attire.wardrobe.core.model.GarmentPhoto
import com.attire.wardrobe.core.preferences.AppearancePreferences
import com.attire.wardrobe.data.local.PhotoStorageManager
import com.attire.wardrobe.feature.settings.AppHealthSnapshot
import com.attire.wardrobe.feature.settings.buildSanitisedDiagnosticReport
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

@RunWith(AndroidJUnit4::class)
class Phase6HardeningTest {

    @Test
    fun orphanCleanup_respectsGracePeriodAndPreservesReferencedPhotos(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val mgr = PhotoStorageManager(context)

        val refFile = File(context.filesDir, "photos/g-ref/keep.jpg").apply { parentFile?.mkdirs() }
        val orphanOld = File(context.filesDir, "photos/g-old/orphan.jpg").apply { parentFile?.mkdirs() }
        val orphanFresh = File(context.filesDir, "photos/g-fresh/recent.jpg").apply { parentFile?.mkdirs() }

        val bmp = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888)
        listOf(refFile, orphanOld, orphanFresh).forEach { f ->
            FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.JPEG, 80, it) }
        }
        bmp.recycle()

        orphanOld.setLastModified(System.currentTimeMillis() - 48 * 60 * 60 * 1000L)
        orphanFresh.setLastModified(System.currentTimeMillis())

        val cleaned = mgr.cleanupOrphanFiles(
            referencedRelativePaths = setOf("photos/g-ref/keep.jpg"),
            gracePeriodMs = 24 * 60 * 60 * 1000L
        )
        assertTrue(cleaned >= 1)
        assertTrue(refFile.exists())
        assertFalse(orphanOld.exists())
        assertTrue(orphanFresh.exists())

        // Verify thumbnail regeneration
        val thumbRel = "thumbs/g-ref/keep.jpg"
        val thumbFile = mgr.resolveFile(thumbRel)
        thumbFile.delete()
        val regen = mgr.regenerateMissingThumbnails(
            listOf(
                GarmentPhoto(
                    id = "keep",
                    garmentId = "g-ref",
                    relativePath = "photos/g-ref/keep.jpg",
                    thumbnailRelativePath = thumbRel,
                    mimeType = "image/jpeg",
                    widthPx = 32,
                    heightPx = 32,
                    sha256 = "0",
                    isPrimary = true,
                    createdAtEpochMs = 1L
                )
            )
        )
        assertEquals(1, regen)
        assertTrue(thumbFile.exists())

        refFile.delete()
        orphanFresh.delete()
        thumbFile.delete()
    }

    @Test
    fun sanitisedDiagnosticReport_excludesSensitiveData() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val report = buildSanitisedDiagnosticReport(
            context = context,
            preferences = AppearancePreferences(),
            snapshot = AppHealthSnapshot(activeGarments = 12, archivedGarments = 2, photoCount = 10)
        )
        assertTrue(report.contains("Attire Sanitised Diagnostic Report"))
        assertTrue(report.contains("Garments: 12 active, 2 archived"))
        assertFalse(report.contains("api_key="))
        assertFalse(report.contains("password="))
        assertFalse(report.contains("White Shirt"))
    }
}
