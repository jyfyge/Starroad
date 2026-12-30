package com.kelsuita.starroad

import com.kelsuita.starroad.data.AppLanguage
import com.kelsuita.starroad.data.BackupData
import com.kelsuita.starroad.data.DetailListStyleConfig
import com.kelsuita.starroad.data.ExtensionSettings
import com.kelsuita.starroad.data.FeatureSwitches
import com.kelsuita.starroad.data.ImageStorageCleaner
import com.kelsuita.starroad.data.Languages
import com.kelsuita.starroad.data.db.AppConfigEntity
import com.kelsuita.starroad.data.db.DetailEntity
import com.kelsuita.starroad.domain.SettingsSearchEngine
import com.kelsuita.starroad.ui.buildSettingsSearchIndex
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Stage3RulesTest {

    @Test
    fun extensionSettingsDefaultAndLegacyBackupCompat() {
        val defaults = ExtensionSettings()
        assertFalse(defaults.urlSchemeEnabled)
        assertFalse(defaults.excludeFromRecents)

        // Legacy backup JSON without excludeFromRecents must decode cleanly with default false.
        val legacyJson = """{"format":"starroad-backup","version":3,"extensionSettings":{"urlSchemeEnabled":true}}"""
        val decoded = BackupData.fromJson(legacyJson)
        assertTrue(decoded.extensionSettings.urlSchemeEnabled)
        assertFalse(decoded.extensionSettings.excludeFromRecents)

        // Round-trip preserves excludeFromRecents = true.
        val updated = BackupData(extensionSettings = ExtensionSettings(urlSchemeEnabled = true, excludeFromRecents = true))
        val roundTripped = BackupData.fromJson(BackupData.toJson(updated))
        assertTrue(roundTripped.extensionSettings.excludeFromRecents)
    }

    @Test
    fun searchIndexFindsExcludeFromRecents() {
        val i18nFile = listOf(
            File("src/main/assets/i18n/zh-CN.json"),
            File("app/src/main/assets/i18n/zh-CN.json"),
        ).first { it.isFile }
        Languages.loadPackFromJson(AppLanguage.SimplifiedChinese, i18nFile.readText(Charsets.UTF_8))

        val index = buildSettingsSearchIndex(developerMode = true, features = FeatureSwitches())
        for (item in index) {
            assertTrue("Expected resolved keywords for ${item.key}", item.keywords.isNotEmpty())
        }
        val entry = index.firstOrNull { it.flashKey == "ext.exclude_from_recents" }
        assertTrue("Expected ext.exclude_from_recents in settings search index", entry != null)
        assertEquals(StarroadRoute.Extension, entry!!.route)

        assertTrue(SettingsSearchEngine.filter(index, "最近任务").any { it.flashKey == "ext.exclude_from_recents" })
        assertTrue(SettingsSearchEngine.filter(index, "后台").any { it.flashKey == "ext.exclude_from_recents" })
        assertTrue(SettingsSearchEngine.filter(index, "recents").any { it.flashKey == "ext.exclude_from_recents" })
        assertTrue(SettingsSearchEngine.filter(index, "满宽").any { it.flashKey == "divider_settings.full_width" })

        val iconCenterHit = SettingsSearchEngine.filter(index, "图标上下居中")
            .firstOrNull { it.flashKey == "detail_style.icon_center_vertical" }
        assertEquals(StarroadRoute.DetailListStyle, iconCenterHit?.route)

        val recordTimeHit = SettingsSearchEngine.filter(index, "显示记账时间")
            .firstOrNull { it.flashKey == "theme.show_record_time" }
        assertEquals(StarroadRoute.DetailListStyle, recordTimeHit?.route)
        assertEquals("时间", recordTimeHit?.title)

        val shortDateHit = SettingsSearchEngine.filter(index, "日期简写")
            .firstOrNull { it.flashKey == "theme.short_date" }
        assertEquals(StarroadRoute.DetailListStyle, shortDateHit?.route)

        assertFalse(DetailListStyleConfig().iconCenterVertical)
        assertTrue(DetailListStyleConfig(iconCenterVertical = true).iconCenterVertical)
    }

    @Test
    fun orphanImageCleanerRetainsActiveAndDeletedRefsOnly() {
        assertTrue(ImageStorageCleaner.isManagedImagePath("covers/book_1.jpg"))
        assertTrue(ImageStorageCleaner.isManagedImagePath("images/bill_1.png"))
        assertFalse(ImageStorageCleaner.isManagedImagePath(""))
        assertFalse(ImageStorageCleaner.isManagedImagePath("covers/"))
        assertFalse(ImageStorageCleaner.isManagedImagePath("/covers/book_1.jpg"))
        assertFalse(ImageStorageCleaner.isManagedImagePath("covers/../secret"))
        assertFalse(ImageStorageCleaner.isManagedImagePath("covers\\book_1.jpg"))
        assertFalse(ImageStorageCleaner.isManagedImagePath("logs/app.txt"))

        val configs = listOf(
            AppConfigEntity(key = "book_cover_1", value = "covers/book_1.jpg"),
            AppConfigEntity(key = "other_key", value = "covers/ignored.jpg"),
            AppConfigEntity(key = "book_cover_2", value = "  covers/../bad.jpg  "),
        )
        val details = listOf(
            DetailEntity(id = 1, bookId = 1, timeMs = 1L, detailType = 0, amountCents = 100L, img = "images/active.jpg", isDeleted = 0),
            DetailEntity(id = 2, bookId = 1, timeMs = 2L, detailType = 0, amountCents = 200L, img = "images/recycled.jpg", isDeleted = 1),
            DetailEntity(id = 3, bookId = 1, timeMs = 3L, detailType = 0, amountCents = 300L, img = null),
        )
        val referenced = ImageStorageCleaner.collectReferencedPaths(configs, details)
        assertEquals(setOf("covers/book_1.jpg", "images/active.jpg", "images/recycled.jpg"), referenced)

        val existing = listOf(
            "covers/book_1.jpg",
            "covers/orphan_cover.jpg",
            "images/active.jpg",
            "images/recycled.jpg",
            "images/orphan_bill.png",
            "other/keep_me.dat",
        )
        val orphans = ImageStorageCleaner.findOrphanRelativePaths(existing, referenced)
        assertEquals(listOf("covers/orphan_cover.jpg", "images/orphan_bill.png"), orphans)
    }
}
