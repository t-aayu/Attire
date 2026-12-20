package com.attire.wardrobe

import com.attire.wardrobe.core.model.ColorSource
import com.attire.wardrobe.core.model.ColorSpec
import com.attire.wardrobe.core.model.ExposureLevel
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.GarmentAvailability
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.GarmentColor
import com.attire.wardrobe.core.model.Outfit
import com.attire.wardrobe.core.model.OutfitContext
import com.attire.wardrobe.core.model.OutfitItem
import com.attire.wardrobe.core.model.OutfitSlotRole
import com.attire.wardrobe.core.model.OutfitSource
import com.attire.wardrobe.core.model.TimeSegment
import com.attire.wardrobe.core.model.WearItemSnapshot
import com.attire.wardrobe.core.model.WearRecord
import com.attire.wardrobe.core.model.WidgetPrivacyMode
import com.attire.wardrobe.data.backup.BackupCrypto
import com.attire.wardrobe.data.backup.BackupRetentionManager
import com.attire.wardrobe.data.backup.TrackedAutoBackup
import com.attire.wardrobe.data.local.PersistedOutfitSelection
import com.attire.wardrobe.widgets.WidgetOutfitStatus
import com.attire.wardrobe.widgets.WidgetStateBuilder
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class Phase4BackupCryptoAndRetentionTest {

    @Test
    fun backupCryptoRoundTripWrongPasswordAndTamperingDetected() {
        val plain = "Attire portable backup payload".toByteArray(Charsets.UTF_8)
        val password = "test-password-123".toCharArray()
        val encrypted1 = BackupCrypto.encrypt(plain, password, iterations = 10_000)
        val encrypted2 = BackupCrypto.encrypt(plain, password, iterations = 10_000)

        assertTrue(BackupCrypto.isEncryptedContainer(encrypted1))
        // Unique nonce/salt means identical plaintexts encrypt differently
        assertFalse(encrypted1.contentEquals(encrypted2))

        val decrypted = BackupCrypto.decrypt(encrypted1, "test-password-123".toCharArray())
        assertArrayEquals(plain, decrypted)

        try {
            BackupCrypto.decrypt(encrypted1, "wrong-password".toCharArray())
            fail("Expected InvalidPasswordException")
        } catch (_: BackupCrypto.InvalidPasswordException) {
            // expected
        }

        // Tamper with ciphertext
        val tampered = encrypted1.copyOf()
        tampered[tampered.size - 1] = (tampered[tampered.size - 1].toInt() xor 0xFF).toByte()
        try {
            BackupCrypto.decrypt(tampered, "test-password-123".toCharArray())
            fail("Expected InvalidPasswordException on tampered ciphertext")
        } catch (_: BackupCrypto.InvalidPasswordException) {
            // expected
        }
    }

    @Test
    fun retentionPolicyKeeps7DailyAnd4WeeklyAndIgnoresManualFiles() {
        val zone = ZoneId.of("UTC")
        val base = LocalDate.of(2026, 12, 20)
        // 35 days of daily auto backups + 1 manual file
        val items = (0 until 35).map { d ->
            val date = base.minusDays(d.toLong())
            val ms = date.atTime(23, 0).atZone(zone).toInstant().toEpochMilli()
            TrackedAutoBackup("uri-$d", "Attire_Auto_${date}_23-00.attirebackup", ms)
        } + TrackedAutoBackup("manual-1", "Attire_2026-11-01_10-00.attirebackup", 1000L)

        val toPrune = BackupRetentionManager.selectBackupsToPrune(items, zone)
        // Manual file must never be pruned
        assertFalse(toPrune.any { it.identifier == "manual-1" })
        // At most 11 distinct backups kept (up to 7 daily + 4 weekly; latest satisfies both)
        val keptCount = 35 - toPrune.size
        assertTrue("Expected <= 11 kept, got $keptCount", keptCount in 7..11)

        // Single known-good backup is never pruned
        val single = listOf(TrackedAutoBackup("only", "Attire_Auto_2026-12-20_23-00.attirebackup", 1000L))
        assertTrue(BackupRetentionManager.selectBackupsToPrune(single, zone).isEmpty())
    }

    @Test
    fun widgetStateBuilderCoversAllStatusesAndPrivacyModes() {
        val shirt = Garment("s1", GarmentCategory.SHIRT, displayName = "White Shirt", primaryColor = ColorSpec(GarmentColor.WHITE, source = ColorSource.MANUAL), createdAtEpochMs = 1L, updatedAtEpochMs = 1L)
        val ctx = OutfitContext("2026-12-20", "Asia/Kolkata", TimeSegment.ALL_DAY, "tpl-1")
        val outfit = Outfit("o1", templateId = "tpl-1", source = OutfitSource.ENGINE_RECOMMENDED, items = listOf(OutfitItem("s1", OutfitSlotRole.SHIRT, "White Shirt", GarmentColor.WHITE)), createdAtEpochMs = 1L)
        val selection = PersistedOutfitSelection(outfit, ctx, 1L)

        // Not generated
        assertEquals(
            WidgetOutfitStatus.NOT_GENERATED,
            WidgetStateBuilder.build(null, emptyList(), mapOf("s1" to shirt), "Formal", null, false, WidgetPrivacyMode.SHOW_DETAILS).status
        )
        // Recommended
        assertEquals(
            WidgetOutfitStatus.RECOMMENDED,
            WidgetStateBuilder.build(selection, emptyList(), mapOf("s1" to shirt), "Formal", 12.0, false, WidgetPrivacyMode.SHOW_DETAILS).status
        )
        // Invalidated when garment in laundry
        val laundryShirt = shirt.copy(availability = GarmentAvailability.LAUNDRY)
        assertEquals(
            WidgetOutfitStatus.INVALIDATED,
            WidgetStateBuilder.build(selection, emptyList(), mapOf("s1" to laundryShirt), "Formal", 12.0, false, WidgetPrivacyMode.SHOW_DETAILS).status
        )
        // Worn overrides selection + generic privacy hides garment names
        val worn = WearRecord("w1", "2026-12-20", "Asia/Kolkata", TimeSegment.ALL_DAY, 1L, items = listOf(WearItemSnapshot("s1", OutfitSlotRole.SHIRT, GarmentCategory.SHIRT, "White Shirt")))
        val wornGeneric = WidgetStateBuilder.build(selection, listOf(worn), mapOf("s1" to shirt), "Formal", 12.0, true, WidgetPrivacyMode.GENERIC_ONLY)
        assertEquals(WidgetOutfitStatus.WORN, wornGeneric.status)
        assertFalse(wornGeneric.garmentLines.any { it.contains("White Shirt") })
    }
}
