package com.kelsuita.starroad

import com.kelsuita.starroad.data.BackupArchive
import com.kelsuita.starroad.data.BackupCategoryVector
import com.kelsuita.starroad.data.BackupData
import com.kelsuita.starroad.data.BackupExtras
import com.kelsuita.starroad.data.BackupImageRef
import com.kelsuita.starroad.data.ImageStorageCleaner
import com.kelsuita.starroad.data.db.DetailEntity
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BackupVectorsTest {
    @Test
    fun categoryVectorsRoundTripThroughBackupJson() {
        val bytes = byteArrayOf(1, 2, 3, -1, 0, 42)
        val original = BackupCategoryVector(
            textHash = "hash",
            rawText = "午饭",
            coreText = "午饭",
            type = 0,
            category = "餐饮",
            subCategory = "午餐",
            vectorBase64 = java.util.Base64.getEncoder().encodeToString(bytes),
            weight = 0.9,
            hitCount = 3,
            source = 4,
            detailId = 88L,
            modelVersion = "v1",
            createdAt = 1000L,
            lastHitAt = 2000L,
        )
        val decoded = BackupData.fromJson(BackupData.toJson(BackupData(categoryVectors = listOf(original))))
        assertEquals(1, decoded.categoryVectors.size)
        val restored = decoded.categoryVectors.first().toEntity()
        assertNotNull(restored)
        assertArrayEquals(bytes, restored!!.vector)
        assertEquals("午餐", restored.subCategory)
        assertEquals(88L, restored.detailId)
    }

    @Test
    fun billImagesAreManagedAndBackedUp() {
        assertTrue(ImageStorageCleaner.isManagedImagePath("bill_images/bill_1.jpg"))
        val refs = ImageStorageCleaner.collectReferencedPaths(
            appConfigs = emptyList(),
            details = listOf(DetailEntity(bookId = 1, timeMs = 0, detailType = 0, amountCents = 1, img = "bill_images/bill_1.jpg")),
        )
        assertTrue("bill_images/bill_1.jpg" in refs)

        val tempDir = File(System.getProperty("java.io.tmpdir"), "starroad-backup-test-${System.nanoTime()}")
        tempDir.mkdirs()
        val file = File(tempDir, "backup.zip")
        val asset = File(tempDir, "asset.jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        try {
            val extras = BackupExtras(images = listOf(BackupImageRef("bill_images/bill_1.jpg", "bill1.jpg")))
            BackupArchive.writeArchive(
                file = file,
                backup = BackupData(categoryVectors = listOf(
                    BackupCategoryVector(
                        textHash = "h", rawText = "r", coreText = "c", type = 0, category = "a",
                        vectorBase64 = java.util.Base64.getEncoder().encodeToString(byteArrayOf(9)),
                        modelVersion = "v1", createdAt = 1L,
                    ),
                )),
                extras = extras,
                assets = mapOf("images/bill1.jpg" to asset),
                password = null,
            )
            val payload = BackupArchive.read(file, password = null)
            try {
                assertTrue("bill_images/bill_1.jpg" in payload.images.keys)
                assertEquals(1, payload.backup.categoryVectors.size)
            } finally {
                payload.close()
            }
        } finally {
            file.delete()
            asset.delete()
            tempDir.delete()
        }
    }
}
