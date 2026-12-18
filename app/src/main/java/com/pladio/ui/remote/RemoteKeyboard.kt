package com.pladio.ui.remote

import com.pladio.data.remote.RemoteMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * ([RemoteMessage.Field]), it opens by itself with what the field holds; what's typed goes to the
 * field as it's typed ([RemoteMessage.Edit]), and Enter runs it. When the field loses the focus,
 * stays closed until the field gets the focus again (or the keyboard button opens it).
 */
class RemoteKeyboard(private val send: (RemoteMessage) -> Unit) {
    data class State(
        /** Showing on the phone. */
        val open: Boolean = false,
        val text: String = "",
        /** What the field says when it's empty. */
        val hint: String? = null,
        val focused: Boolean = false,
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    fun onField(field: RemoteMessage.Field?) {
        val now = _state.value
        _state.value = when {
            field == null || !field.focused -> State()
            // A field just got the focus: open on what it holds, ready to type.
            !now.focused -> State(open = true, text = field.text.take(MAX), hint = field.hint, focused = true)
            else -> now.copy(text = field.text.take(MAX), hint = field.hint)
        }
    }

    fun type(text: String) {
        val t = text.take(MAX)
        if (t == _state.value.text) return
        _state.value = _state.value.copy(text = t)
        send(RemoteMessage.Edit(t))
    }

    fun submit() {
        val s = _state.value
        send(RemoteMessage.Edit(s.text, submit = true))
        _state.value = s.copy(open = false)
    }

    fun dismiss() { _state.value = _state.value.copy(open = false) }

    fun open(): Boolean {
        if (!_state.value.focused) return false
        _state.value = _state.value.copy(open = true)
        return true
    }

    companion object {
        const val MAX = 200
    }
}
