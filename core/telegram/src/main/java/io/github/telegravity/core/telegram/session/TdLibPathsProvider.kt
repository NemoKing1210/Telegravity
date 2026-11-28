package io.github.telegravity.core.telegram.session

import io.github.telegravity.core.telegram.TdLibPaths
import java.io.File

/**
 * Resolves the TDLib directories of an account slot. Every slot gets its own database and
 * files directory, so two accounts can never read each other's session.
 */
interface TdLibPathsProvider {
    fun pathsFor(slotId: String): TdLibPaths

    /** Deletes the slot's database and files directories; returns whether anything was removed. */
    fun delete(slotId: String): Boolean
}

/** Places slot [slotId] under `<root>/<slotId>/{database,files}` and creates both directories. */
class FileTdLibPathsProvider(private val root: File) : TdLibPathsProvider {

    override fun pathsFor(slotId: String): TdLibPaths {
        require(isValidSlotId(slotId)) { "Invalid account slot id" }
        val slot = File(root, slotId)
        return TdLibPaths(
            databaseDirectory = File(slot, DATABASE).ensureDirectory(),
            filesDirectory = File(slot, FILES).ensureDirectory()
        )
    }

    override fun delete(slotId: String): Boolean {
        require(isValidSlotId(slotId)) { "Invalid account slot id" }
        return File(root, slotId).deleteRecursively()
    }

    /**
     * Slot ids are persisted, so they are validated before they become path segments: no
     * separators, no parent traversal and no empty segment.
     */
    private fun isValidSlotId(slotId: String): Boolean {
        val trimmed = slotId.trim()
        return slotId.isNotBlank() &&
            slotId == trimmed &&
            slotId.none { it == '/' || it == '\\' || it == '.' } &&
            slotId.all { it.isLetterOrDigit() || it == '-' || it == '_' }
    }

    private fun File.ensureDirectory(): String {
        if (!exists()) {
            mkdirs()
        }
        return absolutePath
    }

    private companion object {
        const val DATABASE = "database"
        const val FILES = "files"
    }
}
