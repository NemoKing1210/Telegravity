package io.github.telegravity.core.domain

/** Application-managed view of the TDLib cache. Files are never deleted outside TDLib. */
interface CacheRepository {
    /** Deletes eligible TDLib cache files and keeps protected thumbnails and stickers. */
    suspend fun clearCache(): Outcome<Unit>

    /**
     * Trims the cache down to [limitMiB] through TDLib's storage optimizer. TDLib treats the
     * cap as a cleanup target, not a hard guarantee, and protects small media.
     */
    suspend fun enforceLimit(limitMiB: Int): Outcome<Unit>
}
