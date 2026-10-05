package com.mhss.app.presentation.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.mhss.app.ui.Res
import com.mhss.app.ui.ic_bullet_list
import com.mhss.app.ui.ic_code
import com.mhss.app.ui.ic_format_bold
import com.mhss.app.ui.ic_format_checkbox
import com.mhss.app.ui.ic_format_heading
import com.mhss.app.ui.ic_format_italic
import com.mhss.app.ui.ic_format_link
import com.mhss.app.ui.ic_format_numbered_list
import com.mhss.app.ui.ic_format_quote
import com.mhss.app.ui.note_format_bold
import com.mhss.app.ui.note_format_bullet_list
import com.mhss.app.ui.note_format_checkbox
import com.mhss.app.ui.note_format_code
import com.mhss.app.ui.note_format_heading
import com.mhss.app.ui.note_format_italic
import com.mhss.app.ui.note_format_link
import com.mhss.app.ui.note_format_numbered_list
import com.mhss.app.ui.note_format_quote
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun NoteFormattingBar(
    state: NoteEditorState,
    enabled: Boolean,
    onContentChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var linkSelection by remember { mutableStateOf<TextFieldValue?>(null) }
    var restoreEditorFocus by remember { mutableStateOf(false) }

    LaunchedEffect(restoreEditorFocus) {
        if (restoreEditorFocus) {
            state.focusRequester.requestFocus()
            restoreEditorFocus = false
        }
    }

    val selectedValue = linkSelection
    if (selectedValue != null) {
        NoteLinkDialog(
            initialText = selectedValue.text.substring(selectedValue.selection.min, selectedValue.selection.max),
            onDismiss = {
                linkSelection = null
                restoreEditorFocus = true
            },
            onInsert = { text, url ->
                onContentChange(state.insertLink(selectedValue.selection, text, url))
                linkSelection = null
                restoreEditorFocus = true
            }
        )
    }

    val keyboardVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    if (!enabled || !state.isFocused || !keyboardVisible) return

    Surface(
        modifier = modifier.fillMaxWidth().imePadding(),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column {
            HorizontalDivider()
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                NoteFormatting.entries.forEach { formatting ->
                    IconButton(
                        onClick = { onContentChange(state.applyFormatting(formatting)) },
                        modifier = Modifier.focusProperties { canFocus = false }
                    ) {
                        Icon(
                            painter = painterResource(formatting.icon()),
                            contentDescription = stringResource(formatting.label())
                        )
                    }
                }
                IconButton(
                    onClick = { linkSelection = state.value },
                    modifier = Modifier.focusProperties { canFocus = false }
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_format_link),
                        contentDescription = stringResource(Res.string.note_format_link)
                    )
                }
            }
        }
    }
}

private fun NoteFormatting.icon(): DrawableResource = when (this) {
    NoteFormatting.Bold -> Res.drawable.ic_format_bold
    NoteFormatting.Italic -> Res.drawable.ic_format_italic
    NoteFormatting.Heading -> Res.drawable.ic_format_heading
    NoteFormatting.BulletList -> Res.drawable.ic_bullet_list
    NoteFormatting.NumberedList -> Res.drawable.ic_format_numbered_list
    NoteFormatting.Checkbox -> Res.drawable.ic_format_checkbox
    NoteFormatting.Quote -> Res.drawable.ic_format_quote
    NoteFormatting.Code -> Res.drawable.ic_code
}

private fun NoteFormatting.label(): StringResource = when (this) {
    NoteFormatting.Bold -> Res.string.note_format_bold
    NoteFormatting.Italic -> Res.string.note_format_italic
    NoteFormatting.Heading -> Res.string.note_format_heading
    NoteFormatting.BulletList -> Res.string.note_format_bullet_list
    NoteFormatting.NumberedList -> Res.string.note_format_numbered_list
    NoteFormatting.Checkbox -> Res.string.note_format_checkbox
    NoteFormatting.Quote -> Res.string.note_format_quote
    NoteFormatting.Code -> Res.string.note_format_code
}
