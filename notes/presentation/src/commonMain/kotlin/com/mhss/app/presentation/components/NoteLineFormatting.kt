package com.mhss.app.presentation.components

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

private val lineMarkers = listOf(
    NoteFormatting.Checkbox to Regex("""^[-+*] \[[ xX]] """),
    NoteFormatting.BulletList to Regex("""^[-+*] """),
    NoteFormatting.NumberedList to Regex("""^[0-9]+[.)] """),
    NoteFormatting.Heading to Regex("""^#{1,6} """),
    NoteFormatting.Quote to Regex("""^> """)
)

internal data class NoteLine(
    val indentation: String,
    val marker: String,
    val content: String,
    val formatting: NoteFormatting? = null
) {
    val prefixLength: Int get() = indentation.length + marker.length

    fun hasFormatting(requested: NoteFormatting): Boolean {
        if (formatting != requested) return false
        return requested != NoteFormatting.Heading || marker == requested.marker
    }
}

internal fun parseNoteLine(text: String): NoteLine {
    val indentation = text.takeWhile { it == ' ' || it == '\t' }
    val body = text.substring(indentation.length)

    for ((formatting, pattern) in lineMarkers) {
        val marker = pattern.find(body)?.value ?: continue
        return NoteLine(indentation, marker, body.substring(marker.length), formatting)
    }
    return NoteLine(indentation, marker = "", content = body)
}

internal fun toggleNoteLineFormatting(value: TextFieldValue, formatting: NoteFormatting): TextFieldValue {
    val range = selectedLineRange(value)
    val lines = value.text.substring(range.start, range.end).split('\n').map(::parseNoteLine)
    val removeFormatting = lines.all { it.hasFormatting(formatting) }
    var selection = value.selection

    val text = buildString {
        append(value.text, 0, range.start)
        for ((index, line) in lines.withIndex()) {
            val marker = when {
                removeFormatting -> ""
                formatting == NoteFormatting.NumberedList -> "${index + 1}. "
                else -> formatting.marker
            }
            val markerStart = length + line.indentation.length
            selection = selection.afterReplacingMarker(markerStart, line.marker.length, marker.length)
            append(line.indentation)
            append(marker)
            append(line.content)
            if (index < lines.lastIndex) append('\n')
        }
        append(value.text, range.end, value.text.length)
    }
    return TextFieldValue(text, selection)
}

private fun selectedLineRange(value: TextFieldValue): TextRange {
    var lastPosition = value.selection.max
    if (!value.selection.collapsed && value.text[lastPosition - 1] == '\n') {
        lastPosition--
    }
    return TextRange(
        start = value.text.lineStartAt(value.selection.min),
        end = value.text.lineEndAt(lastPosition)
    )
}

private fun TextRange.afterReplacingMarker(start: Int, oldLength: Int, newLength: Int): TextRange {
    fun movePosition(position: Int): Int = when {
        position < start -> position
        position <= start + oldLength -> start + newLength
        else -> position + newLength - oldLength
    }
    return TextRange(movePosition(this.start), movePosition(end))
}

internal fun String.lineStartAt(position: Int): Int = lastIndexOf('\n', position - 1) + 1

internal fun String.lineEndAt(position: Int): Int {
    val end = indexOf('\n', position)
    return if (end < 0) length else end
}
