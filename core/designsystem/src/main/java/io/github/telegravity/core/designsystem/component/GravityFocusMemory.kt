package io.github.telegravity.core.designsystem.component

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged

/**
 * Per-route focus memory. It records the stable key of the row or tile that last held focus so
 * re-entering a route can put focus back where the user left it, and it never shares state
 * between routes or accounts. Callers attach [focused] to each item and call [restore] once
 * their data is ready.
 */
@Stable
class GravityFocusMemory internal constructor(private val keyState: MutableState<Long?>) {

    var key: Long?
        get() = keyState.value
        set(value) {
            keyState.value = value
        }

    private val requesters = mutableMapOf<Long, FocusRequester>()

    fun requester(itemKey: Long): FocusRequester = requesters.getOrPut(itemKey) { FocusRequester() }

    /** Records the item whenever it gains focus. Attach to the item's focusable modifier. */
    fun focused(itemKey: Long): Modifier = Modifier
        .focusRequester(requester(itemKey))
        .onFocusChanged { if (it.isFocused) key = itemKey }

    /**
     * Scrolls to the remembered item (or the first one when it is gone) and requests focus for
     * it. A deleted item therefore resolves to its nearest surviving neighbour at the same list
     * position rather than dropping focus.
     */
    suspend fun restore(listState: LazyListState, itemKeys: List<Long>) {
        if (itemKeys.isEmpty()) {
            return
        }
        val target = key?.takeIf { it in itemKeys } ?: itemKeys.first()
        val index = itemKeys.indexOf(target)
        runCatching { listState.scrollToItem(index) }
        // Let the lazy list compose the row before asking it for focus.
        withFrameNanos { }
        runCatching { requester(target).requestFocus() }
    }

    /** The grid counterpart of [restore], used by media shelves and the Library tabs. */
    suspend fun restore(gridState: LazyGridState, itemKeys: List<Long>) {
        if (itemKeys.isEmpty()) {
            return
        }
        val target = key?.takeIf { it in itemKeys } ?: itemKeys.first()
        val index = itemKeys.indexOf(target)
        runCatching { gridState.scrollToItem(index) }
        withFrameNanos { }
        runCatching { requester(target).requestFocus() }
    }
}

@Composable
fun rememberGravityFocusMemory(): GravityFocusMemory = rememberSaveable(saver = FocusMemorySaver) {
    GravityFocusMemory(mutableStateOf(null))
}

// Saveable values cannot be nullable, so "no key yet" travels as a sentinel no item uses.
private const val NO_KEY = Long.MIN_VALUE

private val FocusMemorySaver = Saver<GravityFocusMemory, Long>(
    save = { it.key ?: NO_KEY },
    restore = { GravityFocusMemory(mutableStateOf(it.takeUnless { key -> key == NO_KEY })) }
)
