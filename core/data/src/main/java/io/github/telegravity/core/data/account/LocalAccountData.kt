package io.github.telegravity.core.data.account

import io.github.telegravity.core.database.dao.FavoriteDao
import io.github.telegravity.core.database.dao.PlaybackProgressDao
import io.github.telegravity.core.model.AccountId
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Local rows that belong to one Telegram account. Isolated behind a port so account removal can
 * be tested without a Room database, and so every table that gains an `account_id` column has
 * exactly one place to be cleaned up.
 */
interface LocalAccountData {
    suspend fun clear(accountId: AccountId)
}

@Singleton
class RoomLocalAccountData @Inject constructor(
    private val playback: PlaybackProgressDao,
    private val favorites: FavoriteDao
) : LocalAccountData {
    override suspend fun clear(accountId: AccountId) = withContext(Dispatchers.IO) {
        playback.clearAccount(accountId.value)
        favorites.clearAccount(accountId.value)
    }
}
