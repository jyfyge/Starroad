package com.kelsuita.starroad.domain

/**
 * Pure form models and validator for creating/editing details.
 * Strictly implements all 9 sequential validation rules from `replica/01_C1功能规格.md` §3.3.
 */
data class AccountAllocation(
    val accountId: Long,
    val amountCents: Long,
)

data class RefundDraft(
    val amountCents: Long,
    val accountId: Long,
    val timeMs: Long,
    val remark: String = "",
    val currencyId: Int = 0,
    val accountAmountCents: Long? = null,
)

data class DetailForm(
    val editId: Long? = null,
    val bookId: Long,
    val detailType: Int, // 0 expense, 1 income, 2 transfer, 3 borrow
    val source: Int = 0,
    val amountCents: Long,
    val currencyId: Int = 0,
    val overrideBookAmountCents: Long? = null,
    val overrideAccountAmountCents: Long? = null,
    val overrideAccount2AmountCents: Long? = null,
    val timeMs: Long,
    val bigTypeId: Long = 0L,
    val smallTypeId: Long = 0L,
    val smallTypeDetailType: Int? = null,
    val accountId: Long = 0L,
    val account2Id: Long = 0L,
    val multiAccounts: List<AccountAllocation> = emptyList(),
    val tagId: Long = 0L,
    val tagIds: List<Long> = emptyList(),
    val shopId: Long = 0L,
    val memberId: Long = 0L,
    val memberSplits: List<Pair<Long, Long>> = emptyList(),
    val img: String? = null,
    val locationId: Long = 0L,
    val remark: String = "",
    val preferentialCents: Long = 0L,
    val handlingFeeCents: Long = 0L,
    val outIncludeHandlingFee: Boolean = true,
    val interestCents: Long = 0L,
    val isPre: Boolean = false,
    val bx: Int = 0,
    val isReimbursement: Boolean = false,
    val isNotInclude: Boolean = false,
    val borrowDateMs: Long = 0L,
    val refunds: List<RefundDraft> = emptyList(),
    val activeAccountIds: Set<Long> = emptySet(),
    val memberSplitSumCents: Long? = null,
    val smallTypeName: String? = null,
    val accountBooks: Map<Long, String?> = emptyMap(),
    val accountTypes: Map<Long, Int> = emptyMap(),
    val currencyRates: Map<Int, Double> = emptyMap(),
    val shopBookId: Long? = null,
)

enum class DetailValidationError(val messageKey: String) {
    INVALID_AMOUNT("detail.error.invalid_amount"),
    AMOUNT_TOO_LARGE("detail.error.amount_too_large"),
    MISSING_BOOK("detail.error.missing_book"),
    MISSING_CATEGORY("detail.error.missing_category"),
    CATEGORY_TYPE_MISMATCH("detail.error.category_mismatch"),
    MULTI_ACCOUNT_TOO_FEW("detail.error.multi_too_few"),
    MULTI_ACCOUNT_SUM_MISMATCH("detail.error.multi_sum_mismatch"),
    MULTI_ACCOUNT_INVALID("detail.error.multi_invalid"),
    MISSING_ACCOUNT("detail.error.missing_account"),
    ACCOUNT_INACTIVE("detail.error.account_inactive"),
    ACCOUNT_BOOK_MISMATCH("detail.error.account_book_mismatch"),
    SHOP_BOOK_MISMATCH("detail.error.shop_book_mismatch"),
    BORROW_ACCOUNT_TYPE_MISMATCH("detail.error.borrow_account_type"),
    PRE_WITH_REFUND("detail.error.pre_with_refund"),
    PRE_WITH_REIMBURSE("detail.error.pre_with_reimburse"),
    REIMBURSE_EXPENSE_ONLY("detail.error.reimburse_expense_only"),
    MEMBER_SPLIT_MISMATCH("detail.error.member_split_mismatch"),
    SAME_TRANSFER_ACCOUNT("detail.error.same_account"),
    MISSING_BORROW_DATE("detail.error.missing_borrow_date"),
    INVALID_REFUND_AMOUNT("detail.error.invalid_refund"),
    REFUND_EXCEEDS_AMOUNT("detail.error.refund_exceeds"),
}

object DetailValidator {
    /** Max allowed single amount: 10^10 yuan = 10_000_000_000_00 cents. */
    const val MAX_AMOUNT_CENTS = 10_000_000_000_00L

    private fun rate(rates: Map<Int, Double>, currencyId: Int): Double =
        rates[currencyId]?.takeIf { it.isFinite() && it > 0.0 } ?: 1.0

    fun validate(form: DetailForm): DetailValidationError? {
        // Rule 1: Positive amount required for non-system entries
        if (form.amountCents <= 0L) return DetailValidationError.INVALID_AMOUNT

        // Rule 2: Upper bound check
        if (form.amountCents > MAX_AMOUNT_CENTS) return DetailValidationError.AMOUNT_TOO_LARGE

        // Rule 3: Book & category checks
        if (form.bookId <= 0L) return DetailValidationError.MISSING_BOOK
        if (form.detailType == 0 || form.detailType == 1) {
            if (form.smallTypeId <= 0L || form.bigTypeId <= 0L) {
                return DetailValidationError.MISSING_CATEGORY
            }
            if (form.smallTypeDetailType != null && form.smallTypeDetailType != form.detailType) {
                return DetailValidationError.CATEGORY_TYPE_MISMATCH
            }
            if (form.shopId > 0L && form.shopBookId != null && form.shopBookId > 0L && form.shopBookId != form.bookId) {
                return DetailValidationError.SHOP_BOOK_MISMATCH
            }
        }

        fun accountApplicable(accountId: Long): Boolean {
            val books = form.accountBooks[accountId] ?: return true
            return AccountLinkRules.isApplicableToBook(books, form.bookId)
        }

        // Rule 4: Multi-account split validation (when active)
        if (form.multiAccounts.isNotEmpty()) {
            if (form.multiAccounts.size < 2) return DetailValidationError.MULTI_ACCOUNT_TOO_FEW
            if (form.multiAccounts.any {
                    it.accountId <= 0L || it.amountCents <= 0L ||
                        (form.activeAccountIds.isNotEmpty() && it.accountId !in form.activeAccountIds)
                }
            ) {
                return DetailValidationError.MULTI_ACCOUNT_INVALID
            }
            if (form.multiAccounts.map { it.accountId }.distinct().size != form.multiAccounts.size) {
                return DetailValidationError.MULTI_ACCOUNT_INVALID
            }
            if (form.multiAccounts.any { !accountApplicable(it.accountId) }) {
                return DetailValidationError.ACCOUNT_BOOK_MISMATCH
            }
            if (form.multiAccounts.sumOf { it.amountCents } != form.amountCents) {
                return DetailValidationError.MULTI_ACCOUNT_SUM_MISMATCH
            }
        } else {
            // Rule 5: Expense / Income require an active account
            if (form.accountId <= 0L) return DetailValidationError.MISSING_ACCOUNT
            if (form.activeAccountIds.isNotEmpty() && form.accountId !in form.activeAccountIds) {
                return DetailValidationError.ACCOUNT_INACTIVE
            }
            if (!accountApplicable(form.accountId)) {
                return DetailValidationError.ACCOUNT_BOOK_MISMATCH
            }
        }

        // Rule 6: Pre-recorded entries cannot carry refunds or reimbursement flags; reimbursement is expense-only
        if (form.bx != 0 && form.detailType != 0) {
            return DetailValidationError.REIMBURSE_EXPENSE_ONLY
        }
        if (form.isPre && form.bx != 0) {
            return DetailValidationError.PRE_WITH_REIMBURSE
        }
        if (form.isPre && form.refunds.isNotEmpty()) {
            return DetailValidationError.PRE_WITH_REFUND
        }

        // Rule 7: Member split sum check (net of refunds in detail input currency)
        val inputRate = rate(form.currencyRates, form.currencyId)
        val refundTotal = form.refunds.sumOf { r ->
            val rRate = rate(form.currencyRates, r.currencyId)
            if (form.currencyRates.isEmpty() || r.currencyId == form.currencyId) {
                r.amountCents
            } else {
                Money.convert(r.amountCents, rRate, inputRate)
            }
        }
        val memberSplitSum = when {
            form.memberSplits.size >= 2 -> {
                if (form.memberSplits.any { it.first <= 0L || it.second < 0L } ||
                    form.memberSplits.map { it.first }.distinct().size != form.memberSplits.size
                ) {
                    return DetailValidationError.MEMBER_SPLIT_MISMATCH
                }
                form.memberSplits.sumOf { it.second }
            }
            else -> form.memberSplitSumCents
        }
        if (memberSplitSum != null) {
            if (memberSplitSum != form.amountCents - refundTotal) {
                return DetailValidationError.MEMBER_SPLIT_MISMATCH
            }
        }

        // Rule 8: Transfer / Borrow require two distinct active accounts (+ borrow account types)
        if (form.detailType == 2 || form.detailType == 3) {
            if (form.account2Id <= 0L) return DetailValidationError.MISSING_ACCOUNT
            if (form.activeAccountIds.isNotEmpty() && form.account2Id !in form.activeAccountIds) {
                return DetailValidationError.ACCOUNT_INACTIVE
            }
            if (!accountApplicable(form.account2Id)) {
                return DetailValidationError.ACCOUNT_BOOK_MISMATCH
            }
            if (form.accountId == form.account2Id) return DetailValidationError.SAME_TRANSFER_ACCOUNT
            if (form.detailType == 3) {
                val smallName = form.smallTypeName.orEmpty()
                val borrowIn = smallName == "借入" || smallName == "收款"
                val borrowOut = smallName == "借出" || smallName == "还款"
                if (borrowIn) {
                    val accType = form.accountTypes[form.accountId]
                    if (accType != null && accType != 7) {
                        return DetailValidationError.BORROW_ACCOUNT_TYPE_MISMATCH
                    }
                }
                if (borrowOut) {
                    val accType2 = form.accountTypes[form.account2Id]
                    if (accType2 != null && accType2 != 7) {
                        return DetailValidationError.BORROW_ACCOUNT_TYPE_MISMATCH
                    }
                }
            }
        }

        // Rule 9: Refunds (only 0/1; reject over-refund explicitly instead of truncating silently)
        if (form.refunds.isNotEmpty()) {
            if (form.detailType != 0 && form.detailType != 1) {
                return DetailValidationError.INVALID_REFUND_AMOUNT
            }
            if (form.refunds.any { it.amountCents <= 0L }) {
                return DetailValidationError.INVALID_REFUND_AMOUNT
            }
            if (refundTotal > form.amountCents) {
                return DetailValidationError.REFUND_EXCEEDS_AMOUNT
            }
        }

        return null
    }
}
