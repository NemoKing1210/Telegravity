package io.github.telegravity.core.domain.usecase

import io.github.telegravity.core.domain.ChatRepository
import io.github.telegravity.core.domain.FavoritesRepository
import io.github.telegravity.core.domain.MediaRepository
import io.github.telegravity.core.domain.MessageRepository
import io.github.telegravity.core.domain.Outcome
import io.github.telegravity.core.domain.PlaybackProgressRepository
import io.github.telegravity.core.domain.SettingsRepository
import io.github.telegravity.core.model.AccountId
import io.github.telegravity.core.model.AppLanguage
import io.github.telegravity.core.model.AppSettings
import io.github.telegravity.core.model.ChatFilter
import io.github.telegravity.core.model.ChatId
import io.github.telegravity.core.model.ChatSummary
import io.github.telegravity.core.model.MediaItem
import io.github.telegravity.core.model.MediaKey
import io.github.telegravity.core.model.MessageSummary
import io.github.telegravity.core.model.PlaybackProgress
import kotlinx.coroutines.flow.Flow

class ObserveChatsUseCase(private val repository: ChatRepository) {
    operator fun invoke(filter: ChatFilter = ChatFilter.ALL): Flow<List<ChatSummary>> = repository.observeChats(filter)
}

class RefreshChatsUseCase(private val repository: ChatRepository) {
    suspend operator fun invoke(filter: ChatFilter = ChatFilter.ALL): Outcome<Unit> = repository.refresh(filter)
}

class LoadMoreChatsUseCase(private val repository: ChatRepository) {
    suspend operator fun invoke(filter: ChatFilter = ChatFilter.ALL): Outcome<Boolean> = repository.loadMore(filter)
}

class ObserveMessagesUseCase(private val repository: MessageRepository) {
    operator fun invoke(chatId: ChatId): Flow<List<MessageSummary>> = repository.observeMessages(chatId)
}

class LoadOlderMessagesUseCase(private val repository: MessageRepository) {
    suspend operator fun invoke(chatId: ChatId): Outcome<Boolean> = repository.loadOlder(chatId)
}

class ResolveMediaUseCase(private val repository: MediaRepository) {
    suspend operator fun invoke(key: MediaKey): Outcome<MediaItem> = repository.resolve(key)
}

class StartDownloadUseCase(private val repository: MediaRepository) {
    suspend operator fun invoke(key: MediaKey): Outcome<Unit> = repository.startDownload(key)
}

class SavePlaybackProgressUseCase(private val repository: PlaybackProgressRepository) {
    suspend operator fun invoke(progress: PlaybackProgress) = repository.save(progress)
}

class ObserveContinueWatchingUseCase(private val repository: PlaybackProgressRepository) {
    operator fun invoke(limit: Int = 20): Flow<List<PlaybackProgress>> = repository.observeRecent(limit)
}

class ToggleFavoriteUseCase(private val repository: FavoritesRepository) {
    suspend operator fun invoke(key: MediaKey, favorite: Boolean) = repository.setFavorite(key, favorite)
}

class ObserveFavoritesUseCase(private val repository: FavoritesRepository) {
    operator fun invoke(accountId: AccountId) = repository.observe(accountId)
}

class ObserveSettingsUseCase(private val repository: SettingsRepository) {
    operator fun invoke(): Flow<AppSettings> = repository.settings
}

class UpdateLanguageUseCase(private val repository: SettingsRepository) {
    suspend operator fun invoke(language: AppLanguage) = repository.setLanguage(language)
}
