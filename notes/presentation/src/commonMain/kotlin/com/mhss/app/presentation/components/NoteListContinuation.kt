package com.mhss.app.presentation.components

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

fun continueNoteList(previous: TextFieldValue, updated: TextFieldValue): TextFieldValue {
    if (!wasSingleNewlineInserted(previous, updated)) return updated

    val cursor = previous.selection.start
    val lineStart = previous.text.lineStartAt(cursor)
    val lineEnd = previous.text.lineEndAt(cursor)
    val line = parseNoteLine(previous.text.substring(lineStart, lineEnd))
    if (!line.canContinue() || cursor < lineStart + line.prefixLength) return updated

    if (line.content.isBlank()) {
        return TextFieldValue(
            text = updated.text.replaceRange(lineStart, cursor + 1, line.indentation),
            selection = TextRange(lineStart + line.indentation.length)
        )
    }

    val marker = line.nextMarker() ?: return updated
    val prefix = line.indentation + marker
    return TextFieldValue(
        text = updated.text.replaceRange(cursor + 1, cursor + 1, prefix),
        selection = TextRange(cursor + 1 + prefix.length)
    )
}

private fun wasSingleNewlineInserted(previous: TextFieldValue, updated: TextFieldValue): Boolean {
    if (!previous.selection.collapsed || !updated.selection.collapsed) return false
    val cursor = previous.selection.start
    if (updated.selection.start != cursor + 1) return false
    if (updated.text.length != previous.text.length + 1) return false
    if (updated.text.getOrNull(cursor) != '\n') return false

    val beforeCursorUnchanged = updated.text.regionMatches(0, previous.text, 0, cursor)
    val afterCursorUnchanged = updated.text.regionMatches(
        cursor + 1, previous.text, cursor, previous.text.length - cursor
    )
    return beforeCursorUnchanged && afterCursorUnchanged
}

private fun NoteLine.canContinue(): Boolean = when (formatting) {
    NoteFormatting.BulletList, NoteFormatting.NumberedList, NoteFormatting.Checkbox, NoteFormatting.Quote -> true
    else -> false
}

private fun NoteLine.nextMarker(): String? = when (formatting) {
    NoteFormatting.BulletList, NoteFormatting.Quote -> marker
    NoteFormatting.Checkbox -> "${marker.first()} [ ] "
    NoteFormatting.NumberedList -> incrementNumberedMarker(marker)
    else -> null
}

private fun incrementNumberedMarker(marker: String): String? {
    val number = marker.dropLast(2).toLongOrNull() ?: return null
    if (number == Long.MAX_VALUE) return null
    val delimiter = marker.takeLast(2)
    return "${number + 1}$delimiter"
}
