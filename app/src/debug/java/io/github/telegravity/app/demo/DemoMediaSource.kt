package io.github.telegravity.app.demo

import io.github.telegravity.core.telegram.file.TdFileState

/** Supplies locally generated files for the demo session, standing in for TDLib downloads. */
internal interface DemoMediaSource {
    fun fileFor(kind: DemoMediaKind, fileId: Int): TdFileState?
}
