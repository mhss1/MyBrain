package com.mhss.app.presentation.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalDensity
import com.mhss.app.ui.Res
import com.mhss.app.ui.components.common.EditorTextField
import com.mhss.app.ui.note_content
import org.jetbrains.compose.resources.stringResource

@Composable
fun NoteContentEditor(
    state: NoteEditorState,
    onContentChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    KeepCursorAboveKeyboard(state, bringIntoViewRequester)
    EditorTextField(
        value = state.value,
        onValueChange = { updated ->
            val previousText = state.value.text
            val content = state.updateValue(updated)
            if (content != previousText) onContentChange(content)
        },
        placeholder = stringResource(Res.string.note_content),
        minLines = 12,
        onTextLayout = { state.textLayoutResult = it },
        modifier = modifier
            .focusRequester(state.focusRequester)
            .onFocusChanged { state.isFocused = it.isFocused }
            .bringIntoViewRequester(bringIntoViewRequester)
    )
}

@Composable
private fun KeepCursorAboveKeyboard(
    state: NoteEditorState,
    bringIntoViewRequester: BringIntoViewRequester
) {
    val imeInsets = WindowInsets.ime
    val density = LocalDensity.current
    LaunchedEffect(state.isFocused) {
        if (!state.isFocused) return@LaunchedEffect
        snapshotFlow { imeInsets.getBottom(density) }.collect {
            state.cursorRect()?.let { bringIntoViewRequester.bringIntoView(it) }
        }
    }
}
