package com.mhss.app.presentation.components

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

enum class NoteFormatting(val marker: String, val inline: Boolean = false) {
    Bold("**", inline = true),
    Italic("_", inline = true),
    Heading("## "),
    BulletList("- "),
    NumberedList("1. "),
    Checkbox("- [ ] "),
    Quote("> "),
    Code("`", inline = true)
}

fun formatNoteText(value: TextFieldValue, formatting: NoteFormatting): TextFieldValue {
    if (!formatting.inline) {
        return toggleNoteLineFormatting(value, formatting)
    }

    val adjustedValue = when (formatting) {
        NoteFormatting.Bold, NoteFormatting.Italic ->
            trimSelectionWhitespace(value) ?: return value
        else -> value
    }

    return toggleInlineFormatting(adjustedValue, formatting.marker)
}

fun insertNoteLink(value: TextFieldValue, text: String, url: String): TextFieldValue {
    val start = value.selection.min
    val end = value.selection.max
    val label = text.replace("\\", "\\\\").replace("[", "\\[").replace("]", "\\]")
    val destination = url.trim()
        .replace("\\", "\\\\")
        .replace("(", "\\(")
        .replace(")", "\\)")
        .replace(" ", "%20")
    val link = "[$label]($destination)"

    return TextFieldValue(
        text = value.text.replaceRange(start, end, link),
        selection = TextRange(start + link.length)
    )
}

private fun trimSelectionWhitespace(value: TextFieldValue): TextFieldValue? {
    if (value.selection.collapsed) return value

    var start = value.selection.min
    var end = value.selection.max

    while (start < end && value.text[start].isWhitespace()) start++
    while (end > start && value.text[end - 1].isWhitespace()) end--

    if (start == end) return null

    val selection = if (value.selection.start > value.selection.end) {
        TextRange(end, start)
    } else {
        TextRange(start, end)
    }

    return value.copy(selection = selection)
}

private fun toggleInlineFormatting(value: TextFieldValue, marker: String): TextFieldValue {
    val start = value.selection.min
    val end = value.selection.max
    val text = value.text
    val selectedText = text.substring(start, end)
    if (selectedText.isWrappedWith(marker)) {
        val unwrapped = selectedText.substring(marker.length, selectedText.length - marker.length)
        return TextFieldValue(
            text = text.replaceRange(start, end, unwrapped),
            selection = TextRange(start, start + unwrapped.length)
        )
    }
    if (text.hasMarkersAround(value.selection, marker)) {
        return TextFieldValue(
            text = text.replaceRange(start - marker.length, end + marker.length, selectedText),
            selection = TextRange(start - marker.length, end - marker.length)
        )
    }
    return TextFieldValue(
        text = text.replaceRange(start, end, marker + selectedText + marker),
        selection = TextRange(value.selection.start + marker.length, value.selection.end + marker.length)
    )
}

private fun String.isWrappedWith(marker: String): Boolean {
    return length >= marker.length * 2 && startsWith(marker) && endsWith(marker)
}

private fun String.hasMarkersAround(selection: TextRange, marker: String): Boolean {
    val openingMarkerStart = selection.min - marker.length
    val closingMarkerEnd = selection.max + marker.length
    if (openingMarkerStart < 0 || closingMarkerEnd > length) return false

    return regionMatches(openingMarkerStart, marker, 0, marker.length) &&
        regionMatches(selection.max, marker, 0, marker.length)
}
