package io.github.telegravity.core.data.settings

import io.github.telegravity.core.domain.CacheRepository
import io.github.telegravity.core.domain.Outcome
import io.github.telegravity.core.model.AppSettings
import io.github.telegravity.core.telegram.session.TelegramSession
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CacheRepositoryImpl @Inject constructor(
    private val session: TelegramSession
) : CacheRepository {
    override suspend fun clearCache(): Outcome<Unit> = session.optimizeStorage(0L)

    override suspend fun enforceLimit(limitMiB: Int): Outcome<Unit> {
        val bounded = limitMiB.coerceIn(AppSettings.MIN_CACHE_LIMIT_MIB, AppSettings.MAX_CACHE_LIMIT_MIB)
        return session.optimizeStorage(bounded * BYTES_PER_MIB)
    }
}

private const val BYTES_PER_MIB = 1024L * 1024L
