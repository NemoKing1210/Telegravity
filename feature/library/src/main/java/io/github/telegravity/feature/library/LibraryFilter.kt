package io.github.telegravity.feature.library

import io.github.telegravity.core.model.MediaKind

enum class LibraryFilter {
    ALL,
    VIDEO,
    PHOTO,
    AUDIO,
    FILES,
    IN_PROGRESS,
    COMPLETED;

    internal fun matches(entry: LibraryEntry): Boolean = when (this) {
        ALL -> true
        VIDEO -> entry.kind == MediaKind.VIDEO
        PHOTO -> entry.kind == MediaKind.PHOTO
        AUDIO -> entry.kind == MediaKind.AUDIO
        FILES -> entry.kind == MediaKind.DOCUMENT || entry.kind == MediaKind.UNKNOWN
        IN_PROGRESS -> !entry.completed
        COMPLETED -> entry.completed
    }

    companion object {
        internal fun forTab(tab: LibraryTab): List<LibraryFilter> = when (tab) {
            LibraryTab.FAVORITES -> listOf(ALL, VIDEO, PHOTO, AUDIO, FILES)
            LibraryTab.HISTORY -> listOf(ALL, IN_PROGRESS, COMPLETED)
        }
    }
}
