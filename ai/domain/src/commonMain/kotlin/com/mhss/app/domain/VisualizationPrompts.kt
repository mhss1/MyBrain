package com.mhss.app.domain

import com.mhss.app.visualization.CalculationOperation
import com.mhss.app.visualization.MAX_COMPONENTS
import com.mhss.app.visualization.MAX_DEPTH
import com.mhss.app.visualization.MAX_ITEMS
import com.mhss.app.visualization.MAX_LIST_ITEMS
import com.mhss.app.visualization.ROOT_COMPONENT_ID
import com.mhss.app.visualization.VISUALIZATION_CATALOG_TOOL_NAME
import com.mhss.app.visualization.VISUALIZE_TOOL_NAME
import com.mhss.app.visualization.VisualAction
import com.mhss.app.visualization.VisualSource
import com.mhss.app.visualization.VisualType

val visualizationCatalogInstructions = buildString {
    appendLine("Visualize using the My Brain catalog. Return a JSON object with a title and components, a flat array.")
    appendLine("Every component needs a unique id and a type. The root component id MUST be $ROOT_COMPONENT_ID. Containers reference child ids in children.")
    appendLine("Use at most $MAX_COMPONENTS components, depth $MAX_DEPTH, $MAX_ITEMS data items and $MAX_LIST_ITEMS items per app list. Include only used properties.")
    appendLine("The app already shows the title inside a card: make the root a Column and never repeat the title in components.")
    appendLine("Use Card only to separate two or more sections; never wrap a single component, a list or the whole content in a Card. Lists already render their items as cards.")
    appendLine("Component types and their properties:")
    VisualType.entries.forEach { appendLine("${it.name}: ${it.promptDescription}") }
    appendLine("Button actions: ${VisualAction.entries.joinToString()}.")
    appendLine("Metric and Progress can use calculation: {operation: ${CalculationOperation.entries.joinToString("|")}, inputs: [{control: \"slider-id\"}, {component: \"metric-id\"}, {number: 10}]}.")
    appendLine("The operation is applied to the inputs from left to right; Power raises the first input to the next one.")
    appendLine("An input is a Slider, Select (numeric option index) or Toggle (0/1) id, another calculated Metric or Progress id, or a number. Chain calculated Metrics to build multi-step formulas without cycles. No scripts or arbitrary expressions.")
    appendLine("Calculations update live as controls change: never add Calculate or Submit buttons.")
    appendLine("Never output placeholder results; if a formula cannot be expressed with these operations, explain it in a Text instead.")
    appendLine("Live app sources, set with source=<name> on the listed types:")
    VisualSource.entries.forEach { appendLine("${it.name} (${it.supportedTypeNames}): ${it.promptDescription}") }
    appendLine("Live sources are refreshed locally; do not invent app records or claim unsupported filtering or aggregations.")
    appendLine("Lists of the user's app records (tasks, notes, calendar events and bookmarks) must use a supported live source by default. Do not fetch records and copy them into static items; omit items when using a live source.")
    appendLine("Live TaskList, NoteList, EventList and BookmarkList components refresh automatically and let users open individual records. Live TaskList components also let users complete tasks.")
    appendLine("Use static items only when the user explicitly requests a snapshot, example or list unrelated to stored app records. Static lists cannot open or modify app records.")
    appendLine("If the requested filtering has no supported live source, explain that limitation instead of silently creating a static list.")
    appendLine("Live task list example: {\"title\":\"My tasks\",\"components\":[{\"id\":\"root\",\"type\":\"Column\",\"children\":[\"tasks\"]},{\"id\":\"tasks\",\"type\":\"TaskList\",\"source\":\"Tasks\",\"limit\":10}]}")
    appendLine("Charts with a live source get their values and localized labels automatically; omit values and labels.")
    appendLine("For other questions use values supplied by the user or established facts; label hypothetical numbers as examples.")
    appendLine("Use the user's language for all titles, labels and text. Keep results readable on a phone. No HTML or code.")
    append("Example: {\"title\":\"Task progress\",\"components\":[{\"id\":\"root\",\"type\":\"Column\",\"children\":[\"summary\"]},{\"id\":\"summary\",\"type\":\"Progress\",\"text\":\"Completed tasks\",\"source\":\"TaskSummary\"}]}")
}

val visualizationToolInstructions = """
    |When a chart, table, diagram, timeline, calculator or other visual would help, call $VISUALIZATION_CATALOG_TOOL_NAME once per conversation to get the component catalog, then call $VISUALIZE_TOOL_NAME with a definition that follows it.
    |Keep ordinary chat replies in natural language; do not print visualization JSON in chat.
""".trimMargin()

fun visualizationGenerationPrompt(request: String) = """
    |$visualizationCatalogInstructions
    |Return ONLY the JSON object.
    |User request: $request
""".trimMargin()

fun visualizationCorrectionPrompt(request: String, invalidResponse: String, error: String?) = """
    |$visualizationCatalogInstructions
    |Return ONLY corrected JSON.
    |User request: $request
    |Invalid response: $invalidResponse
    |Validation error: $error
""".trimMargin()
