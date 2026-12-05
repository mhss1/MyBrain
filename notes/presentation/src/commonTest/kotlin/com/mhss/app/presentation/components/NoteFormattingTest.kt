package com.mhss.app.presentation.components

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import kotlin.test.Test
import kotlin.test.assertEquals

class NoteFormattingTest {
    @Test
    fun `inline formatting wraps selected text and preserves the surrounding content`() {
        val result = formatNoteText(TextFieldValue("hello world!", TextRange(6, 11)), NoteFormatting.Bold)

        assertEquals("hello **world**!", result.text)
        assertEquals(TextRange(8, 13), result.selection)
    }

    @Test
    fun `bold and italic leave selected trailing spaces outside the markers`() {
        for (formatting in listOf(NoteFormatting.Bold, NoteFormatting.Italic)) {
            val result = formatNoteText(
                TextFieldValue("hello world again", TextRange(6, 12)), formatting
            )

            assertEquals("hello ${formatting.marker}world${formatting.marker} again", result.text)
            assertEquals(TextRange(6 + formatting.marker.length, 11 + formatting.marker.length), result.selection)
        }
    }

    @Test
    fun `bold and italic preserve surrounding whitespace and spaces within the selected text`() {
        val content = "hello  world"
        val surroundingWhitespace = listOf(" " to " ", "\t" to "\n", "\n " to "\t\u00a0")
        for (formatting in listOf(NoteFormatting.Bold, NoteFormatting.Italic)) {
            for ((leading, trailing) in surroundingWhitespace) {
                val text = leading + content + trailing
                val result = formatNoteText(TextFieldValue(text, TextRange(0, text.length)), formatting)
                val selectionStart = leading.length + formatting.marker.length

                assertEquals(leading + formatting.marker + content + formatting.marker + trailing, result.text)
                assertEquals(TextRange(selectionStart, selectionStart + content.length), result.selection)
            }
        }
    }

    @Test
    fun `bold and italic leave whitespace-only selections unchanged`() {
        for (formatting in listOf(NoteFormatting.Bold, NoteFormatting.Italic)) {
            for (text in listOf(" ", "\t\n ", "\u00a0")) {
                val original = TextFieldValue(text, TextRange(0, text.length))

                assertEquals(original, formatNoteText(original, formatting))
            }
        }
    }

    @Test
    fun `trimming surrounding whitespace preserves reversed selections`() {
        for (formatting in listOf(NoteFormatting.Bold, NoteFormatting.Italic)) {
            val result = formatNoteText(TextFieldValue(" world ", TextRange(7, 0)), formatting)

            assertEquals(" ${formatting.marker}world${formatting.marker} ", result.text)
            assertEquals(TextRange(6 + formatting.marker.length, 1 + formatting.marker.length), result.selection)
        }
    }

    @Test
    fun `bold and italic can remove selected markers surrounded by whitespace`() {
        for (formatting in listOf(NoteFormatting.Bold, NoteFormatting.Italic)) {
            val text = " ${formatting.marker}world${formatting.marker} "
            val result = formatNoteText(TextFieldValue(text, TextRange(0, text.length)), formatting)

            assertEquals(" world ", result.text)
            assertEquals(TextRange(1, 6), result.selection)
        }
    }

    @Test
    fun `inline code still includes selected surrounding whitespace`() {
        val result = formatNoteText(TextFieldValue(" code ", TextRange(0, 6)), NoteFormatting.Code)

        assertEquals("` code `", result.text)
        assertEquals(TextRange(1, 7), result.selection)
    }

    @Test
    fun `inline formatting puts the cursor between markers when nothing is selected`() {
        for (formatting in listOf(NoteFormatting.Bold, NoteFormatting.Italic, NoteFormatting.Code)) {
            val result = formatNoteText(TextFieldValue("hello", TextRange(5)), formatting)

            assertEquals("hello${formatting.marker}${formatting.marker}", result.text)
            assertEquals(TextRange(5 + formatting.marker.length), result.selection)
        }
    }

    @Test
    fun `applying inline formatting twice restores the selected text`() {
        val original = TextFieldValue("hello world!", TextRange(6, 11))

        val formatted = formatNoteText(original, NoteFormatting.Bold)
        val restored = formatNoteText(formatted, NoteFormatting.Bold)

        assertEquals(original, restored)
    }

    @Test
    fun `inline formatting can remove markers included in the selection`() {
        val result = formatNoteText(TextFieldValue("**hello**", TextRange(0, 9)), NoteFormatting.Bold)

        assertEquals("hello", result.text)
        assertEquals(TextRange(0, 5), result.selection)
    }

    @Test
    fun `inline formatting preserves a reversed selection`() {
        val result = formatNoteText(TextFieldValue("hello", TextRange(5, 0)), NoteFormatting.Italic)

        assertEquals("_hello_", result.text)
        assertEquals(TextRange(6, 1), result.selection)
    }

    @Test
    fun `block formatting prefixes the current line while preserving indentation and cursor`() {
        val result = formatNoteText(TextFieldValue("first\n  second\nthird", TextRange(12)), NoteFormatting.Checkbox)

        assertEquals("first\n  - [ ] second\nthird", result.text)
        assertEquals(TextRange(18), result.selection)
    }

    @Test
    fun `block formatting starts an empty note with the cursor after its marker`() {
        val result = formatNoteText(TextFieldValue(), NoteFormatting.BulletList)

        assertEquals("- ", result.text)
        assertEquals(TextRange(2), result.selection)
    }

    @Test
    fun `changing block formatting replaces the existing marker`() {
        val result = formatNoteText(TextFieldValue("- [x] done", TextRange(10)), NoteFormatting.Heading)

        assertEquals("## done", result.text)
        assertEquals(TextRange(7), result.selection)
    }

    @Test
    fun `applying checkbox formatting again removes checked and unchecked markers`() {
        val result = formatNoteText(TextFieldValue("- [x] done\n- [ ] todo", TextRange(0, 21)), NoteFormatting.Checkbox)

        assertEquals("done\ntodo", result.text)
        assertEquals(TextRange(0, 9), result.selection)
    }

    @Test
    fun `numbered formatting numbers selected lines and excludes the next unselected line`() {
        val result = formatNoteText(TextFieldValue("one\ntwo\nthree", TextRange(0, 8)), NoteFormatting.NumberedList)

        assertEquals("1. one\n2. two\nthree", result.text)
        assertEquals(TextRange(3, 14), result.selection)
    }

    @Test
    fun `block formatting preserves reversed multiline selection offsets`() {
        val result = formatNoteText(TextFieldValue("one\ntwo", TextRange(7, 0)), NoteFormatting.BulletList)

        assertEquals("- one\n- two", result.text)
        assertEquals(TextRange(11, 2), result.selection)
    }

    @Test
    fun `bullet formatting toggles off alternate bullet markers`() {
        val result = formatNoteText(TextFieldValue("+ one\n* two", TextRange(0, 11)), NoteFormatting.BulletList)

        assertEquals("one\ntwo", result.text)
        assertEquals(TextRange(0, 7), result.selection)
    }

    @Test
    fun `enter continues each bullet style and keeps indentation`() {
        for (marker in listOf("-", "+", "*")) {
            val result = pressEnter("  $marker item")

            assertEquals("  $marker item\n  $marker ", result.text)
            assertEquals(TextRange(result.text.length), result.selection)
        }
    }

    @Test
    fun `enter continues checked and unchecked lists with an unchecked item`() {
        for (checked in listOf(" ", "x", "X")) {
            val result = pressEnter("  * [$checked] item")

            assertEquals("  * [$checked] item\n  * [ ] ", result.text)
            assertEquals(TextRange(result.text.length), result.selection)
        }
    }

    @Test
    fun `enter increments numbered lists and preserves their delimiter`() {
        for (delimiter in listOf(".", ")")) {
            val result = pressEnter("9$delimiter item")

            assertEquals("9$delimiter item\n10$delimiter ", result.text)
            assertEquals(TextRange(result.text.length), result.selection)
        }
    }

    @Test
    fun `enter on an empty list item exits the list without an extra line`() {
        for (marker in listOf("- ", "+ ", "* ", "- [ ] ", "- [x] ", "1. ", "> ")) {
            val result = pressEnter("before\n$marker\nafter", 7 + marker.length)

            assertEquals("before\n\nafter", result.text)
            assertEquals(TextRange(7), result.selection)
        }
    }

    @Test
    fun `exiting a nested empty item preserves indentation`() {
        val result = pressEnter("  - [ ] ")

        assertEquals("  ", result.text)
        assertEquals(TextRange(2), result.selection)
    }

    @Test
    fun `enter in the middle of an item moves remaining text into the next item`() {
        val result = pressEnter("- first second\n- third", 8)

        assertEquals("- first \n- second\n- third", result.text)
        assertEquals(TextRange(11), result.selection)
    }

    @Test
    fun `enter before item content creates a new item instead of exiting`() {
        val result = pressEnter("- item", 2)

        assertEquals("- \n- item", result.text)
        assertEquals(TextRange(5), result.selection)
    }

    @Test
    fun `ordinary newlines and headings do not add list markers`() {
        for (text in listOf("plain text", "## heading", "---", "")) {
            val result = pressEnter(text)

            assertEquals("$text\n", result.text)
            assertEquals(TextRange(text.length + 1), result.selection)
        }
    }

    @Test
    fun `enter continues quotes`() {
        val result = pressEnter("> quoted text")

        assertEquals("> quoted text\n> ", result.text)
    }

    @Test
    fun `multiline pasted text and selection changes remain untouched`() {
        val previous = TextFieldValue("- item", TextRange(6))
        val pasted = TextFieldValue("- item\npasted\ntext", TextRange(18))
        val selectionChange = previous.copy(selection = TextRange(2))

        assertEquals(pasted, continueNoteList(previous, pasted))
        assertEquals(selectionChange, continueNoteList(previous, selectionChange))
    }

    @Test
    fun `replacing selected content with a newline remains untouched`() {
        val previous = TextFieldValue("- item", TextRange(2, 6))
        val updated = TextFieldValue("- \n", TextRange(3))

        assertEquals(updated, continueNoteList(previous, updated))
    }

    @Test
    fun `oversized numbered lists do not overflow or change text unexpectedly`() {
        for (number in listOf(Long.MAX_VALUE.toString(), "999999999999999999999")) {
            val text = "$number. item"

            assertEquals("$text\n", pressEnter(text).text)
        }
    }

    private fun pressEnter(text: String, cursor: Int = text.length): TextFieldValue {
        return continueNoteList(
            previous = TextFieldValue(text, TextRange(cursor)),
            updated = TextFieldValue(text.replaceRange(cursor, cursor, "\n"), TextRange(cursor + 1))
        )
    }
}
