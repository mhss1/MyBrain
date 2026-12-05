package com.mhss.app.ui.components.common

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import com.mikepenz.markdown.m3.markdownTypography
import com.mikepenz.markdown.model.MarkdownTypography


/**
 * Preserves blank-line spacing for the Markdown renderer by inserting
 * non-breaking-space paragraphs for consecutive blank lines (which Markdown normally
 * collapses into one). Regular newlines between content lines are left untouched.
 * Fenced code blocks are passed through unchanged.
 */
fun String.withHardLineBreaks(): String = buildString(length + length / 2) {
    val content = this@withHardLineBreaks
    var inFencedBlock = false
    var pendingBlanks = 0
    var isFirst = true
    var previousLineWasTable = false
    var i = 0

    fun flushBlanks() {
        append("\n\n")
        repeat(maxOf(0, pendingBlanks - 1)) { append("\u00A0\n\n") }
        pendingBlanks = 0
    }

    while (i <= content.length) {
        val eol = content.indexOf('\n', i).let { if (it == -1) content.length else it }
        val isFence = content.isFenceAt(i, eol)
        val isTableLine = !inFencedBlock && content.isTableLineAt(i, eol)

        if (inFencedBlock) {
            append('\n')
            append(content, i, eol)
            if (isFence) inFencedBlock = false
        } else if (i == eol) {
            pendingBlanks++
            previousLineWasTable = false
        } else {
            if (!isFirst) {
                appendLine()
                if (pendingBlanks > 0) {
                    flushBlanks()
                } else if (!previousLineWasTable || !isTableLine) {
                    append('\n')
                }
            }
            isFirst = false
            append(content, i, eol)
            if (isFence) inFencedBlock = true
            previousLineWasTable = isTableLine
        }

        i = eol + 1
    }

    if (pendingBlanks > 0) flushBlanks()
}

/** Checks if the line at [start]..[end] starts with a ``` fence marker (ignoring leading spaces). */
private fun String.isFenceAt(start: Int, end: Int): Boolean {
    var i = start
    while (i < end && this[i] == ' ') i++
    return i + 3 <= end && this[i] == '`' && this[i + 1] == '`' && this[i + 2] == '`'
}

private fun String.isTableLineAt(start: Int, end: Int): Boolean {
    var hasPipe = false
    var hasNonSpace = false
    var i = start
    while (i < end) {
        when (this[i]) {
            '|' -> hasPipe = true
            ' ', '\t' -> Unit
            else -> hasNonSpace = true
        }
        i++
    }
    return hasPipe && hasNonSpace
}

@Composable
fun defaultMarkdownTypography(): MarkdownTypography {
    val typography = MaterialTheme.typography
    val body = typography.bodyMedium.withContentDirection()
    return markdownTypography(
        text = body,
        bullet = body,
        ordered = body,
        list = body,
        code = body,
        paragraph = typography.bodyLarge.withContentDirection(),
        quote = typography.bodyMedium.copy(
            fontStyle = FontStyle.Italic,
            textDirection = TextDirection.Content
        ),
        alertTitle = typography.bodyLarge.toMarkdownHeading(),
        h1 = typography.headlineLarge.toMarkdownHeading(),
        h2 = typography.headlineMedium.toMarkdownHeading(),
        h3 = typography.headlineSmall.toMarkdownHeading(),
        h4 = typography.titleLarge.toMarkdownHeading(),
        h5 = typography.titleMedium.toMarkdownHeading(),
        h6 = typography.titleSmall.toMarkdownHeading(),
        textLink = TextLinkStyles(
            body.copy(
                fontWeight = FontWeight.Bold,
                color = Color.Blue
            ).toSpanStyle()
        ),
    )
}

private fun TextStyle.withContentDirection() = copy(textDirection = TextDirection.Content)

private fun TextStyle.toMarkdownHeading() = copy(
    fontWeight = FontWeight.Bold,
    textDirection = TextDirection.Content
)


@Composable
fun previewMarkdownTypography() = markdownTypography(
    text = MaterialTheme.typography.labelMedium,
    bullet = MaterialTheme.typography.labelMedium,
    ordered = MaterialTheme.typography.labelMedium,
    list = MaterialTheme.typography.labelMedium,
    code = MaterialTheme.typography.labelMedium,
    h1 = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
    h2 = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
    h3 = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
    h4 = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
    h5 = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
    h6 = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
    textLink = TextLinkStyles(
        MaterialTheme.typography.labelMedium.copy(
            fontWeight = FontWeight.Bold,
            color = Color.Blue
        ).toSpanStyle()
    )
)
