package com.mhss.app.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.mhss.app.ui.Res
import com.mhss.app.ui.cancel
import com.mhss.app.ui.insert
import com.mhss.app.ui.note_format_link
import com.mhss.app.ui.note_link_text
import com.mhss.app.ui.url
import org.jetbrains.compose.resources.stringResource

@Composable
fun NoteLinkDialog(
    initialText: String,
    onDismiss: () -> Unit,
    onInsert: (String, String) -> Unit
) {
    var text by rememberSaveable { mutableStateOf(initialText) }
    var url by rememberSaveable { mutableStateOf("") }
    val textFocusRequester = remember { FocusRequester() }
    val urlFocusRequester = remember { FocusRequester() }
    val canInsert = text.isNotBlank() && url.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.note_format_link)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text(stringResource(Res.string.note_link_text)) },
                    modifier = Modifier.fillMaxWidth().focusRequester(textFocusRequester),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { urlFocusRequester.requestFocus() }),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text(stringResource(Res.string.url)) },
                    modifier = Modifier.fillMaxWidth().focusRequester(urlFocusRequester),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = {
                        if (canInsert) onInsert(text, url)
                    }),
                    shape = RoundedCornerShape(12.dp)
                )
                LaunchedEffect(Unit) {
                    if (initialText.isNotBlank()) urlFocusRequester.requestFocus()
                    else textFocusRequester.requestFocus()
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onInsert(text, url) }, enabled = canInsert) {
                Text(stringResource(Res.string.insert))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.cancel))
            }
        }
    )
}
