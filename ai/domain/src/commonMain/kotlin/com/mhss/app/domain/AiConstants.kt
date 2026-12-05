package com.mhss.app.domain

const val MAX_CONSECUTIVE_TOOL_CALLS = 15
const val MAX_VISUALIZATION_ATTEMPTS = 2
const val MAX_DASHBOARD_WIDGETS = 50
const val LIVE_ITEM_DETAIL_LENGTH = 200
const val MAX_STREAK_DAYS = 365
const val MIN_DAY_CHANGE_DELAY_MILLIS = 1_000L
const val MIN_EVENT_REFRESH_DELAY_MILLIS = 1_000L

val baseChatSystemMessage = """
    You are a personal AI assistant.
    You help users with their questions and requests and provide detailed explanations if needed.
    Reply in the language of the user's latest message.
""".trimIndent()

val toolsSystemMessage = """
    Use tools to fulfill requests without asking permission after each call.
    Use tool names exactly as declared.
    Omit optional arguments unless the user specifies them. Let the app apply their defaults.
    When creating an item, infer a concise title from the user's request. Ask only if the intended task itself is unclear, not because an explicit title is missing.
    Search existing items before asking for titles or IDs. Use returned IDs; never invent them.
    Search matches literal title substrings. Use short, distinctive keywords; retry with fewer or alternative keywords if needed.
    Act when one item clearly matches. Ask only if the target remains ambiguous or required information cannot be found.
    Wait for lookup results before dependent actions; batch only independent calls.
    Example: "Complete the task about testing OTP" → searchTasks(query="otp"), then updateTaskCompleted(id=<returned ID>, completed=true) if one task clearly matches.
    Confirm only successful actions and keep the final response short.
""".trimIndent()


val String.summarizeNotePrompt: String
    get() = """
        Summarize this note in bullet points.
        Respond with the summary only and don't say anything else.
        Use Markdown for formatting.
        Respond using the same language as the original note language.
        Note content:
        $this
        Summary:
    """.trimIndent()

val String.autoFormatNotePrompt: String
    get() = """
        Format this note in a more readable way.
        Include headings, bullet points, and other formatting.
        Respond with the formatted note only and don't say anything else.
        Use Markdown for formatting.
        Respond using the same language as the original note language.
        Note content:
        $this
        Formatted note:
    """.trimIndent()

val String.correctSpellingNotePrompt: String
    get() = """
        Correct the spelling and grammar errors in this note.
        Respond with the corrected note only and don't say anything else.
        Respond using the same language as the original note language.
        Note content:
        $this
        Corrected note:
    """.trimIndent()