package io.github.telegravity.core.designsystem.component

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import kotlin.math.abs
import kotlinx.coroutines.launch

/**
 * Per-route focus memory. It records the stable key of the row or tile that last held focus so
 * re-entering a route can put focus back where the user left it, and it never shares state
 * between routes or accounts. Callers attach [focused] to each item and call [restore] once
 * their data is ready.
 */
@Stable
class GravityFocusMemory internal constructor(
    key: String? = null,
    private var index: Int = 0
) {
    var key: String? = key
        private set

    private var activeKey: String? = null
    private val requesters = mutableMapOf<String, FocusRequester>()

    fun clear() {
        key = null
        activeKey = null
        index = 0
    }

    fun lostFocusedItem(itemKeys: List<String>): Boolean = activeKey?.let { it !in itemKeys } == true

    /** Capture during composition, before a lazy layout moves focus after a removal. */
    fun removedItemIndex(itemKeys: List<String>): Int? = index.takeIf { lostFocusedItem(itemKeys) }

    /** Records the item whenever it gains focus. Attach to the item's focusable modifier. */
    @Composable
    fun focused(itemKey: String, itemIndex: Int): Modifier {
        val requester = remember(this, itemKey) { FocusRequester() }
        DisposableEffect(this, itemKey) {
            requesters[itemKey] = requester
            onDispose { requesters.remove(itemKey, requester) }
        }
        val scope = rememberCoroutineScope()
        val focus = remember(itemKey) { ItemFocus() }
        SideEffect {
            if (focus.isFocused) index = itemIndex
        }
        return Modifier.focusRequester(requester).onFocusChanged {
            focus.isFocused = it.isFocused
            if (it.isFocused) {
                key = itemKey
                activeKey = itemKey
                index = itemIndex
            } else if (activeKey == itemKey) {
                // Detaching a focused lazy item also reports blur. Keep its identity if the
                // item was removed and the item scope was cancelled before this frame.
                scope.launch {
                    withFrameNanos { }
                    if (!focus.isFocused && activeKey == itemKey) activeKey = null
                }
            }
        }
    }

    /**
     * Preserves the visible scroll anchor when possible. A deleted item falls back to the
     * surviving item at its previous list position.
     */
    suspend fun restore(listState: LazyListState, itemKeys: List<String>) {
        restore(
            itemKeys = itemKeys,
            isVisible = { target -> listState.layoutInfo.visibleItemsInfo.any { it.key == target } },
            scrollTo = { listState.scrollToItem(it) }
        )
    }

    /** The grid counterpart of [restore], used by media shelves and the Library tabs. */
    suspend fun restore(
        gridState: LazyGridState,
        itemKeys: List<String>,
        removedItemIndex: Int? = null,
        isFocusable: (String) -> Boolean = { true }
    ) {
        restore(
            itemKeys = itemKeys,
            isVisible = { target -> gridState.layoutInfo.visibleItemsInfo.any { it.key == target } },
            scrollTo = { gridState.scrollToItem(it) },
            removedItemIndex = removedItemIndex,
            isFocusable = isFocusable
        )
    }

    private suspend fun restore(
        itemKeys: List<String>,
        isVisible: (String) -> Boolean,
        scrollTo: suspend (Int) -> Unit,
        removedItemIndex: Int? = null,
        isFocusable: (String) -> Boolean = { true }
    ) {
        val previousIndex = removedItemIndex ?: index
        val matchingKey = key.takeIf { removedItemIndex == null }
        val targetIndex = itemKeys.indexOf(matchingKey).takeIf { it >= 0 && isFocusable(itemKeys[it]) }
            ?: itemKeys.indices.filter { isFocusable(itemKeys[it]) }.minByOrNull { abs(it - previousIndex) }
            ?: return
        val target = itemKeys[targetIndex]
        withFrameNanos { }
        if (!isVisible(target)) {
            scrollTo(targetIndex)
            withFrameNanos { }
        }
        requesters[target]?.requestFocus()
    }

    private class ItemFocus(var isFocused: Boolean = false)

    companion object {
        internal val Saver = listSaver(
            save = { memory: GravityFocusMemory -> listOf(memory.key.orEmpty(), memory.index) },
            restore = { GravityFocusMemory((it[0] as String).ifEmpty { null }, it[1] as Int) }
        )
    }
}

@Composable
fun rememberGravityFocusMemory(): GravityFocusMemory = rememberSaveable(saver = GravityFocusMemory.Saver) {
    GravityFocusMemory()
}
