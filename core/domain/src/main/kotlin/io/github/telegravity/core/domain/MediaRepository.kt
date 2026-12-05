package io.github.telegravity.core.domain

import io.github.telegravity.core.model.AccountId
import io.github.telegravity.core.model.ChatId
import io.github.telegravity.core.model.FileDownload
import io.github.telegravity.core.model.MediaItem
import io.github.telegravity.core.model.MediaKey
import io.github.telegravity.core.model.PlaybackProgress
import io.github.telegravity.core.model.PlaybackProgressRules
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

interface MediaRepository {
    fun observeDownload(key: MediaKey): Flow<FileDownload>

    suspend fun resolve(key: MediaKey): Outcome<MediaItem>
    suspend fun startDownload(key: MediaKey): Outcome<Unit>
    suspend fun cancelDownload(key: MediaKey): Outcome<Unit>

    /** Local path of a fully downloaded file, or null when it is not available yet. */
    suspend fun localPath(key: MediaKey): String?

    /** A bounded, complete thumbnail file for a visible tile when one is available. */
    fun observePreviewPath(key: MediaKey): Flow<String?> = flowOf(null)

    /** Keeps already-resolved favorites hidden when saving becomes restricted. */
    fun observeSavableFavorites(keys: Set<MediaKey>): Flow<Set<MediaKey>> = flowOf(emptySet())
}

interface PlaybackProgressRepository {
    fun observe(key: MediaKey): Flow<PlaybackProgress?>
    fun observeForChat(chatId: ChatId): Flow<List<PlaybackProgress>>
    fun observeRecent(limit: Int): Flow<List<PlaybackProgress>>
    fun observeResumable(chatIds: Set<ChatId>, limit: Int): Flow<List<PlaybackProgress>> =
        observeRecent(limit).map { entries ->
            entries.filter { it.chatId in chatIds && PlaybackProgressRules.resumePositionMs(it) > 0L }.take(limit)
        }

    suspend fun save(progress: PlaybackProgress)
    suspend fun clear(accountId: AccountId)
}

interface FavoritesRepository {
    fun observe(accountId: AccountId): Flow<Set<MediaKey>>
    fun isFavorite(key: MediaKey): Flow<Boolean>

    suspend fun setFavorite(key: MediaKey, favorite: Boolean)
    suspend fun clear(accountId: AccountId)
}
