package com.kelsuita.starroad.domain

import com.kelsuita.starroad.data.db.AccountEntity
import com.kelsuita.starroad.ui.mergeAccountNames
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RecycleBinRulesTest {
    private fun account(
        id: Long = 1L,
        name: String = "测试账户",
        books: String? = null,
        isDeleted: Int = 0,
    ) = AccountEntity(
        id = id,
        name = name,
        books = books,
        isDeleted = isDeleted,
    )

    @Test
    fun bookDeleteSoftDeletesExclusiveAccountsAndPrunesSharedAccounts() {
        val exclusive = account(id = 1L, books = "[2]")
        val shared = account(id = 2L, books = "[1]#[2]")
        val unrestricted = account(id = 3L, books = null)
        val otherBook = account(id = 4L, books = "[1]")
        val alreadyDeleted = account(id = 5L, books = "[2]", isDeleted = 1)

        assertEquals(
            RecycleBinRules.BookDeleteAccountAction.SoftDelete,
            RecycleBinRules.accountActionOnBookDelete(exclusive, deletedBookId = 2L),
        )
        assertEquals(
            RecycleBinRules.BookDeleteAccountAction.RemoveBook("[1]"),
            RecycleBinRules.accountActionOnBookDelete(shared, deletedBookId = 2L),
        )
        assertEquals(
            RecycleBinRules.BookDeleteAccountAction.Keep,
            RecycleBinRules.accountActionOnBookDelete(unrestricted, deletedBookId = 2L),
        )
        assertEquals(
            RecycleBinRules.BookDeleteAccountAction.Keep,
            RecycleBinRules.accountActionOnBookDelete(otherBook, deletedBookId = 2L),
        )
        assertEquals(
            RecycleBinRules.BookDeleteAccountAction.Keep,
            RecycleBinRules.accountActionOnBookDelete(alreadyDeleted, deletedBookId = 2L),
        )
    }

    @Test
    fun bookDeletePrunesChartBooksAndFallsBackToOwnerBook() {
        assertEquals(
            "[3]",
            RecycleBinRules.chartBooksAfterBookDelete(ownerBookId = 3L, currentChartBooks = "[2]#[3]", deletedBookId = 2L),
        )
        assertEquals(
            "[3]",
            RecycleBinRules.chartBooksAfterBookDelete(ownerBookId = 3L, currentChartBooks = "[2]", deletedBookId = 2L),
        )
        assertEquals(
            "[3]#[4]",
            RecycleBinRules.chartBooksAfterBookDelete(ownerBookId = 3L, currentChartBooks = "[3]#[4]", deletedBookId = 2L),
        )
        assertNull(
            RecycleBinRules.chartBooksAfterBookDelete(ownerBookId = 3L, currentChartBooks = null, deletedBookId = 2L),
        )
    }

    @Test
    fun mergeAccountNamesKeepsTombstonedAccountNamesAvailable() {
        val tombstoned = account(id = 9L, name = "已彻底删除账户", isDeleted = 1).copy(deleteState = 2)
        val all = listOf(tombstoned).associate { it.id to it.name }
        val merged = mergeAccountNames(all, emptyList())
        assertEquals("已彻底删除账户", merged[9L])

        val active = account(id = 10L, name = "活跃账户")
        val mergedWithActive = mergeAccountNames(all, listOf(active))
        assertEquals("已彻底删除账户", mergedWithActive[9L])
        assertEquals("活跃账户", mergedWithActive[10L])

        val fallbackOnly = mergeAccountNames(emptyMap(), listOf(active))
        assertEquals(mapOf(10L to "活跃账户"), fallbackOnly)
    }
}
