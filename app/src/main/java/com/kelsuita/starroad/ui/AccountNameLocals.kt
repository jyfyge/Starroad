package com.kelsuita.starroad.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import com.kelsuita.starroad.data.db.AccountEntity

/**
 * Names of all accounts (active, recycled, and tombstoned `delete_state == 2`) so historical
 * details and charts keep resolving account names after account soft/hard deletion,
 * matching Xiaoxing's persistent account rows.
 */
internal val LocalAccountNames = staticCompositionLocalOf<Map<Long, String>> { emptyMap() }

internal fun mergeAccountNames(
    allAccountNames: Map<Long, String>,
    accounts: List<AccountEntity>,
): Map<Long, String> {
    if (allAccountNames.isEmpty()) return accounts.associate { it.id to it.name }
    if (accounts.isEmpty()) return allAccountNames
    return allAccountNames + accounts.associate { it.id to it.name }
}

@Composable
internal fun rememberAccountNames(accounts: List<AccountEntity>): Map<Long, String> {
    val allAccountNames = LocalAccountNames.current
    return remember(allAccountNames, accounts) {
        mergeAccountNames(allAccountNames, accounts)
    }
}
