package com.mhss.app.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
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
    EditorTextField(
        value = state.value,
        onValueChange = { updated ->
            val previousText = state.value.text
            val content = state.updateValue(updated)
            if (content != previousText) onContentChange(content)
        },
        placeholder = stringResource(Res.string.note_content),
        minLines = 12,
        modifier = modifier
            .focusRequester(state.focusRequester)
            .onFocusChanged { state.isFocused = it.isFocused }
    )
}
