package com.mhss.app.ui.components.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp

@Composable
fun EditorTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge.copy(
        lineHeight = MaterialTheme.typography.bodyLarge.fontSize * 1.6f
    ),
    minLines: Int = 1,
    readOnly: Boolean = false
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp).semantics { contentDescription = placeholder },
        textStyle = textStyle.copy(color = MaterialTheme.colorScheme.onSurface, textDirection = TextDirection.Content),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        minLines = minLines,
        readOnly = readOnly,
        decorationBox = { EditorDecorationBox(value, placeholder, textStyle, it) }
    )
}

@Composable
fun EditorTextField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge.copy(
        lineHeight = MaterialTheme.typography.bodyLarge.fontSize * 1.6f
    ),
    minLines: Int = 1,
    readOnly: Boolean = false,
    onTextLayout: (TextLayoutResult) -> Unit = {}
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp).semantics { contentDescription = placeholder },
        textStyle = textStyle.copy(color = MaterialTheme.colorScheme.onSurface, textDirection = TextDirection.Content),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        minLines = minLines,
        readOnly = readOnly,
        onTextLayout = onTextLayout,
        decorationBox = { EditorDecorationBox(value.text, placeholder, textStyle, it) }
    )
}

@Composable
private fun EditorDecorationBox(
    value: String,
    placeholder: String,
    textStyle: TextStyle,
    innerTextField: @Composable () -> Unit
) {
    Box {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                style = textStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
            )
        }
        innerTextField()
    }
}
