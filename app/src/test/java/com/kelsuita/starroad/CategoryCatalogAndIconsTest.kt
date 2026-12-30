package com.kelsuita.starroad

import com.kelsuita.starroad.data.AccountPageModuleIds
import com.kelsuita.starroad.data.HomeModuleIds
import com.kelsuita.starroad.data.ImageStorageCleaner
import com.kelsuita.starroad.data.db.AccountEntity
import com.kelsuita.starroad.data.db.CategorySmallEntity
import com.kelsuita.starroad.data.db.DatabaseSeeder
import com.kelsuita.starroad.data.db.DetailEntity
import com.kelsuita.starroad.data.db.MemberEntity
import com.kelsuita.starroad.data.db.ShopEntity
import com.kelsuita.starroad.domain.DetailFilterCriteria
import com.kelsuita.starroad.domain.DetailFilterEngine
import com.kelsuita.starroad.ui.AccountIconRegistry
import com.kelsuita.starroad.ui.CategoryIcons
import com.kelsuita.starroad.ui.MemberAvatarRegistry
import com.kelsuita.starroad.ui.resolveInitialEditIcon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryCatalogAndIconsTest {
    @Test
    fun defaultCategoriesMatchXiaoxingCatalogCounts() {
        val (bigs, smalls) = DatabaseSeeder.defaultCategoriesForBook(bookId = 1L)
        assertEquals(14, bigs.size)
        assertEquals(168, smalls.size)

        assertEquals(10, bigs.count { it.detailType == 0 })
        assertEquals(136, smalls.count { it.detailType == 0 })

        assertEquals(1, bigs.count { it.detailType == 1 })
        assertEquals(21, smalls.count { it.detailType == 1 })

        assertEquals(1, bigs.count { it.detailType == 2 })
        assertEquals(4, smalls.count { it.detailType == 2 })

        assertEquals(1, bigs.count { it.detailType == 3 })
        assertEquals(4, smalls.count { it.detailType == 3 })

        assertEquals(1, bigs.count { it.detailType == 4 && it.isSystem == 1 })
        assertEquals(3, smalls.count { it.detailType == 4 && it.isSystem == 1 })

        // Unique IDs across big and small categories
        assertEquals(bigs.size, bigs.map { it.id }.toSet().size)
        assertEquals(smalls.size, smalls.map { it.id }.toSet().size)
    }

    @Test
    fun categoryIconsCoverAllSeededCategoriesAndKeywords() {
        val (bigs, smalls) = DatabaseSeeder.defaultCategoriesForBook(bookId = 1L)
        val bigById = bigs.associateBy { it.id }

        // Every built-in category resolves cleanly without throwing, and non-fallback categories map semantically.
        val distinctIcons = smalls.map { sm ->
            CategoryIcons.resolve(sm.icon, sm.name, bigById[sm.bigTypeId]?.name, sm.detailType)
        }.toSet()
        assertTrue("Expected rich icon diversity, got ${distinctIcons.size}", distinctIcons.size >= 40)

        assertEquals(CategoryIcons.coffee, CategoryIcons.resolve(null, "星巴克咖啡", "餐饮", 0))
        assertEquals(CategoryIcons.train, CategoryIcons.resolve(null, "地铁通勤", "交通", 0))
        assertEquals(CategoryIcons.plane, CategoryIcons.resolve(null, "机票", "交通", 0))
        assertEquals(CategoryIcons.banknote, CategoryIcons.resolve(null, "工资薪水", "收入", 1))
        assertEquals(CategoryIcons.arrowLeftRight, CategoryIcons.resolve("Transfer", "账户互转", "转账", 2))
        assertEquals(CategoryIcons.scale, CategoryIcons.resolve("Borrow", "借入", "借贷", 3))
        assertNotEquals(CategoryIcons.utensils, CategoryIcons.train)
        assertTrue(CategoryIcons.pickerChoices.size >= 50)
    }

    @Test
    fun homeActiveModulesAreCleanAndNonEmpty() {
        assertEquals(
            listOf(
                HomeModuleIds.COVER,
                HomeModuleIds.TODAY_CALENDAR,
                HomeModuleIds.QUICK_ENTRY,
                HomeModuleIds.BUDGET,
                HomeModuleIds.EXPENSE_CHART,
                HomeModuleIds.INCOME_CHART,
                HomeModuleIds.COMPARE_CHART,
                HomeModuleIds.REPORT_SUMMARY,
                HomeModuleIds.DETAIL_LIST,
            ),
            HomeModuleIds.activeModules,
        )
        assertEquals(HomeModuleIds.activeModules, HomeModuleIds.defaultOrder)
        // Legacy orders saved before the cover module existed keep cover at the top.
        val legacy = HomeModuleIds.activeModules - HomeModuleIds.COVER
        val normalizedLegacy = HomeModuleIds.normalizeOrder(legacy)
        assertEquals(HomeModuleIds.COVER, normalizedLegacy.first())
        assertEquals(legacy, normalizedLegacy.drop(1))
        // User-defined positions are preserved.
        val custom = listOf(HomeModuleIds.DETAIL_LIST, HomeModuleIds.COVER, HomeModuleIds.BUDGET)
        val normalizedCustom = HomeModuleIds.normalizeOrder(custom)
        assertEquals(
            listOf(HomeModuleIds.DETAIL_LIST, HomeModuleIds.COVER, HomeModuleIds.BUDGET),
            normalizedCustom.take(3),
        )
        assertEquals(HomeModuleIds.activeModules.toSet(), normalizedCustom.toSet())
    }

    @Test
    fun accountPageModuleIdsNormalizeAndPreserveHiddenGroups() {
        // Empty / default order puts cover and reimburse ahead of groups.
        assertEquals(
            listOf(AccountPageModuleIds.COVER, AccountPageModuleIds.REIMBURSE, "group:1", "group:2"),
            AccountPageModuleIds.normalize(emptyList(), listOf(1L, 2L)),
        )
        // Legacy order missing cover / reimburse prepends them instead of appending to the bottom.
        assertEquals(
            listOf(AccountPageModuleIds.COVER, AccountPageModuleIds.REIMBURSE, "group:2", "group:1"),
            AccountPageModuleIds.normalize(listOf("group:2", "group:1"), listOf(1L, 2L)),
        )
        // Custom interleaved positions are preserved and newly added groups append at the end.
        assertEquals(
            listOf("group:1", AccountPageModuleIds.COVER, "group:2", AccountPageModuleIds.REIMBURSE, "group:3"),
            AccountPageModuleIds.normalize(
                listOf("group:1", AccountPageModuleIds.COVER, "group:2", AccountPageModuleIds.REIMBURSE, "group:999"),
                listOf(1L, 2L, 3L),
            ),
        )
        // Reordering currently visible modules preserves unseen hidden group slots.
        assertEquals(
            listOf(AccountPageModuleIds.COVER, AccountPageModuleIds.REIMBURSE, "group:2", "group:1", "group:3"),
            AccountPageModuleIds.mergeVisibleReorder(
                previousOrder = listOf(AccountPageModuleIds.COVER, "group:1", "group:2", AccountPageModuleIds.REIMBURSE, "group:3"),
                reorderedVisible = listOf(AccountPageModuleIds.COVER, AccountPageModuleIds.REIMBURSE, "group:1", "group:3"),
            ),
        )
        // First-time reorder from default leading-only order saves exact visible order.
        assertEquals(
            listOf("group:1", AccountPageModuleIds.COVER, AccountPageModuleIds.REIMBURSE, "group:2"),
            AccountPageModuleIds.mergeVisibleReorder(
                previousOrder = AccountPageModuleIds.leading,
                reorderedVisible = listOf("group:1", AccountPageModuleIds.COVER, AccountPageModuleIds.REIMBURSE, "group:2"),
            ),
        )
    }

    @Test
    fun accountIconRegistryIsConsistentAndLchCompatible() {
        val specs = AccountIconRegistry.all
        assertEquals(126, specs.size)
        // Unique drawable resource names, all prefixed with ic_acc_ so keep.xml retains them.
        assertEquals(specs.size, specs.map { it.resName }.toSet().size)
        assertTrue(specs.all { it.resName.startsWith("ic_acc_") })

        // Unique iconRes codes (when defined)
        val codes = specs.mapNotNull { it.iconResCode }
        assertEquals(codes.size, codes.toSet().size)

        // LCH name & alias & legacy iconRes resolution
        assertEquals("ic_acc_bank_cmb", AccountIconRegistry.resolveSpec("招商银行", 0, 1).resName)
        assertEquals("ic_acc_bank_cmb", AccountIconRegistry.resolveSpec(null, 24, 1).resName)
        assertEquals("ic_acc_wechat", AccountIconRegistry.resolveSpec("微信", 0, 3).resName)
        assertEquals("ic_acc_alipay", AccountIconRegistry.resolveSpec(null, 1000, 3).resName)
        assertEquals("ic_acc_huabei", AccountIconRegistry.resolveSpec("花呗", 500, 2).resName)
        assertEquals("ic_acc_dou_fenqi", AccountIconRegistry.resolveSpec("抖音月付", 503, 2).resName)
        assertEquals("ic_acc_dou_fenqi", AccountIconRegistry.resolveSpec("Dou分期", 0, 2).resName)
        assertEquals("ic_acc_eleme", AccountIconRegistry.resolveSpec("淘宝闪购", 1032, 3).resName)
        assertEquals("ic_acc_eleme", AccountIconRegistry.resolveSpec("饿了么", 0, 3).resName)
        assertEquals("ic_acc_card_unionpay", AccountIconRegistry.resolveSpec("银联", 0, 1).resName)
        assertEquals("ic_acc_bank_scb", AccountIconRegistry.resolveSpec("渣打银行", 0, 1).resName)
        assertEquals("ic_acc_tunion", AccountIconRegistry.resolveSpec("交通联合", 0, 5).resName)
        assertEquals("ic_acc_bank_hrxj", AccountIconRegistry.resolveSpec("华融湘江银行", 0, 1).resName)
        assertEquals("ic_acc_bank_hrxj", AccountIconRegistry.resolveSpec("湖南银行", 112, 1).resName)
        assertEquals("ic_acc_borrow", AccountIconRegistry.resolveSpec("债务", 0, 7).resName)
        assertEquals("借贷", AccountIconRegistry.defaultForType(7).name)
        assertEquals("ic_acc_cash", AccountIconRegistry.resolveSpec(null, 0, 0).resName)

        // All preset lists resolve cleanly to non-fallback entries
        AccountIconRegistry.bankPresets.forEach { (bank, code) ->
            assertEquals(bank, AccountIconRegistry.resolveSpec(bank, code, 1).name)
            // Explicit ASCII pinyin key for deterministic A-Z sorting
            assertTrue(
                "Missing pinyin key for $bank",
                AccountIconRegistry.bankPinyinKey(bank).all { it in 'a'..'z' },
            )
        }
        val allBankNames = AccountIconRegistry.bankPresets.map { it.first }.toSet()
        assertTrue(AccountIconRegistry.popularBankOrder.all { it in allBankNames })
        assertEquals(AccountIconRegistry.popularBankOrder.size, AccountIconRegistry.popularBankOrder.toSet().size)
        AccountIconRegistry.creditTopPresets.forEach { (label, code) ->
            val spec = AccountIconRegistry.resolveSpec(label, code, 2)
            if (code != 0) {
                assertEquals(code, spec.iconResCode)
            } else {
                assertEquals(label, spec.name)
            }
        }
        AccountIconRegistry.internetPresets.forEach { (label, code) ->
            assertEquals(code, AccountIconRegistry.resolveSpec(label, code, 3).iconResCode)
        }

        // Custom gallery account icons are tracked by ImageStorageCleaner
        val refs = ImageStorageCleaner.collectReferencedPaths(
            appConfigs = emptyList(),
            details = emptyList(),
            accounts = listOf(
                AccountEntity(id = 1, name = "自定义", icon = "acc_123.png"),
                AccountEntity(id = 2, name = "招商银行", icon = "招商银行"),
            ),
        )
        assertEquals(setOf("account_icons/acc_123.png"), refs)
    }

    @Test
    fun memberAvatarRegistryAndMasterImageCleanerAreConsistent() {
        val specs = MemberAvatarRegistry.all
        assertEquals(9, specs.size)
        assertEquals(9, specs.map { it.code }.toSet().size)
        assertEquals(9, specs.map { it.resName }.toSet().size)
        assertTrue(specs.all { it.resName.startsWith("ic_member_") })
        assertEquals("ic_member_3", MemberAvatarRegistry.resolveSpec(null).resName)
        assertEquals("ic_member_3", MemberAvatarRegistry.resolveSpec("").resName)
        assertEquals("ic_member_8", MemberAvatarRegistry.resolveSpec("m8").resName)
        assertTrue(MemberAvatarRegistry.isCustomImage("20260124_221503.jpg"))

        val refs = ImageStorageCleaner.collectReferencedPaths(
            appConfigs = emptyList(),
            details = emptyList(),
            members = listOf(
                MemberEntity(id = 1, bookId = 1, name = "Kelsuita", icon = "20260124_221503.jpg"),
                MemberEntity(id = 2, bookId = 1, name = "父母", icon = "m8"),
            ),
            shops = listOf(
                ShopEntity(id = 1, bookId = 1, name = "淘宝", icon = "shop_1.png"),
                ShopEntity(id = 2, bookId = 1, name = "京东", icon = null),
            ),
            smallCategories = listOf(
                CategorySmallEntity(id = 1, bookId = 1, name = "餐饮", detailType = 0, icon = "cat_1.png"),
            ),
        )
        assertEquals(
            setOf("member_avatars/20260124_221503.jpg", "shop_icons/shop_1.png", "category_icons/cat_1.png"),
            refs,
        )

        // Default member filter matches null memberAmount as well as explicit JSON splits
        val dDefault = DetailEntity(id = 1, bookId = 1, timeMs = 1000L, detailType = 0, amountCents = 100L, memberAmount = null)
        val dSplit = DetailEntity(
            id = 2,
            bookId = 1,
            timeMs = 2000L,
            detailType = 0,
            amountCents = 200L,
            memberAmount = """{"data":[{"memberId":1,"amount":1.0},{"memberId":2,"amount":1.0}]}""",
        )
        val dOther = DetailEntity(
            id = 3,
            bookId = 1,
            timeMs = 3000L,
            detailType = 0,
            amountCents = 300L,
            memberAmount = """{"data":[{"memberId":2,"amount":3.0}]}""",
        )
        val matchedDefault = DetailFilterEngine.filter(
            listOf(dDefault, dSplit, dOther),
            DetailFilterCriteria(memberIds = setOf(1L), defaultMemberId = 1L),
        )
        assertEquals(listOf(2L, 1L), matchedDefault.map { it.id })
        val matchedOther = DetailFilterEngine.filter(
            listOf(dDefault, dSplit, dOther),
            DetailFilterCriteria(memberIds = setOf(2L), defaultMemberId = 1L),
        )
        assertEquals(listOf(3L, 2L), matchedOther.map { it.id })
    }

    @Test
    fun lchImportedBankAccountPreservesIconResInEditMode() {
        val initIcon = resolveInitialEditIcon(
            existingIcon = null,
            initialIcon = "",
            resolvedInitIconRes = 4,
            resolvedInitType = 1,
            isEditMode = true,
        )
        assertEquals("", initIcon)
        assertEquals("ic_acc_bank_icbc", AccountIconRegistry.resolveSpec(initIcon, 4, 1).resName)

        // Create mode without preset iconRes still defaults to type icon
        val createDefault = resolveInitialEditIcon(
            existingIcon = null,
            initialIcon = "",
            resolvedInitIconRes = 0,
            resolvedInitType = 1,
            isEditMode = false,
        )
        assertEquals("储蓄卡", createDefault)
    }
}
