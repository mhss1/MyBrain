package com.mhss.app.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

@Stable
class NoteEditorState(initialContent: String, initialSelection: TextRange = TextRange.Zero) {
    val focusRequester = FocusRequester()
    var value by mutableStateOf(TextFieldValue(initialContent, initialSelection))
        private set
    var isFocused by mutableStateOf(false)

    fun updateValue(updated: TextFieldValue): String {
        value = continueNoteList(value, updated)
        return value.text
    }

    fun applyFormatting(formatting: NoteFormatting): String {
        value = formatNoteText(value, formatting)
        return value.text
    }

    fun insertLink(selection: TextRange, text: String, url: String): String {
        value = insertNoteLink(value.copy(selection = selection), text, url)
        return value.text
    }

    fun synchronizeContent(content: String) {
        if (content != value.text) {
            value = value.copy(text = content, composition = null)
        }
    }
}

@Composable
fun rememberNoteEditorState(content: String): NoteEditorState {
    val state = rememberSaveable(
        saver = listSaver(
            save = { listOf(it.value.selection.start, it.value.selection.end) },
            restore = { NoteEditorState(content, TextRange(it[0], it[1])) }
        )
    ) { NoteEditorState(content) }
    LaunchedEffect(content) {
        state.synchronizeContent(content)
    }
    return state
}
