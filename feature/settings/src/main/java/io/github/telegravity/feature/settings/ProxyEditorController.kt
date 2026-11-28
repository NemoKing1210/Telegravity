package io.github.telegravity.feature.settings

import io.github.telegravity.core.domain.Outcome
import io.github.telegravity.core.domain.ProxyRepository
import io.github.telegravity.core.model.AppError
import io.github.telegravity.core.model.ProxyConfig
import io.github.telegravity.core.model.ProxyDraft
import io.github.telegravity.core.model.ProxyValidation
import io.github.telegravity.core.model.ProxyValidator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/**
 * Owns the proxy form: its draft, validation and the save/test requests. Saving applies the
 * choice to the running session, so the form stays open and reports the outcome while the
 * screen keeps showing the persisted choice from [SettingsUiState.proxy].
 */
internal class ProxyEditorController(
    private val proxies: ProxyRepository,
    private val scope: CoroutineScope,
    private val onError: (AppError?) -> Unit
) {

    val state = MutableStateFlow(ProxyEditorUiState())

    /** Seeds the form from the choice the session is running with right now. */
    fun open(config: ProxyConfig) {
        state.value = ProxyEditorUiState(editing = true, draft = ProxyDraft.from(config))
        onError(null)
    }

    fun close() {
        state.value = ProxyEditorUiState()
    }

    fun edit(draft: ProxyDraft) {
        state.value = state.value.copy(draft = draft, issue = null, latencyMs = null, saved = false)
    }

    fun save() {
        val config = validatedOrReport() ?: return
        scope.launch {
            val result = proxies.save(config)
            state.value = state.value.copy(busy = false, saved = result is Outcome.Success)
            onError((result as? Outcome.Failure)?.error)
        }
    }

    fun test() {
        val config = validatedOrReport() ?: return
        scope.launch {
            val result = proxies.test(config)
            state.value = state.value.copy(
                busy = false,
                latencyMs = (result as? Outcome.Success)?.value
            )
            onError((result as? Outcome.Failure)?.error)
        }
    }

    /** Returns the draft to submit, or reports the validation issue and returns null. */
    private fun validatedOrReport(): ProxyConfig? {
        val editor = state.value
        if (editor.busy) {
            return null
        }
        val config = editor.draft.toConfig()
        val invalid = ProxyValidator.validate(config) as? ProxyValidation.Invalid
        if (invalid != null) {
            state.value = editor.copy(issue = invalid.reason)
            return null
        }
        state.value = editor.copy(busy = true, issue = null, latencyMs = null, saved = false)
        onError(null)
        return config
    }
}
