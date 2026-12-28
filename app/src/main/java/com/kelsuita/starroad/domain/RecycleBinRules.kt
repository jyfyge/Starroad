package com.kelsuita.starroad.domain

import com.kelsuita.starroad.data.db.AccountEntity

/**
 * Pure domain rules mirroring Xiaoxing 4.0.8 recycle-bin book deletion behavior:
 * - `c3.j`: soft-delete book details, soft-delete accounts bound exclusively to the book,
 *   remove the deleted book from shared accounts' applicable books, and prune `chartBooks`
 *   on other books (falling back to the owning book id when empty).
 */
object RecycleBinRules {
    sealed interface BookDeleteAccountAction {
        data object Keep : BookDeleteAccountAction
        data object SoftDelete : BookDeleteAccountAction
        data class RemoveBook(val updatedBooks: String?) : BookDeleteAccountAction
    }

    /**
     * Decides how an account row changes when [deletedBookId] is soft-deleted.
     * - Already inactive accounts are untouched.
     * - Unrestricted accounts (`books` empty/null) or accounts not bound to [deletedBookId] are kept.
     * - Accounts bound exclusively to [deletedBookId] are soft-deleted (recycled, `delete_state = 1`).
     * - Accounts shared across multiple books have [deletedBookId] removed from `books`.
     */
    fun accountActionOnBookDelete(
        account: AccountEntity,
        deletedBookId: Long,
    ): BookDeleteAccountAction {
        if (account.isDeleted != 0) return BookDeleteAccountAction.Keep
        val applicable = AccountLinkRules.parseApplicableBookIds(account.books)
        if (deletedBookId !in applicable) return BookDeleteAccountAction.Keep
        val remaining = applicable - deletedBookId
        return if (remaining.isEmpty()) {
            BookDeleteAccountAction.SoftDelete
        } else {
            BookDeleteAccountAction.RemoveBook(AccountLinkRules.formatApplicableBookIds(remaining))
        }
    }

    /**
     * Returns the updated `chartBooks` string for [ownerBookId] after [deletedBookId] is soft-deleted.
     * Mirrors Xiaoxing `c3.j`: if the deleted book was listed, remove it; if nothing remains,
     * fall back to the owning book's own id. Returns [currentChartBooks] unchanged when not listed.
     */
    fun chartBooksAfterBookDelete(
        ownerBookId: Long,
        currentChartBooks: String?,
        deletedBookId: Long,
    ): String? {
        val parsed = IdListCodec.parse(currentChartBooks)
        if (deletedBookId !in parsed) return currentChartBooks
        val remaining = parsed.filter { it != deletedBookId }
        return IdListCodec.encode(remaining.ifEmpty { listOf(ownerBookId) })
    }
}
