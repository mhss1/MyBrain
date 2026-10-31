package com.mhss.app.visualization

import kotlinx.serialization.Serializable

@Serializable
data class Visualization(
    val title: String,
    val components: List<VisualComponent>
) {
    val hasLiveSources: Boolean
        get() = components.any { it.source != null }

    val supportsCompactSize: Boolean
        get() = components.none { it.needsWideLayout }

    val usesCalendar: Boolean
        get() = components.any { it.source?.requiresCalendar == true }

    private val VisualComponent.needsWideLayout: Boolean
        get() = type == VisualType.Table ||
            type == VisualType.Diagram ||
            (type == VisualType.Chart && values.size > MAX_COMPACT_CHART_VALUES)
}

@Serializable
data class VisualComponent(
    val id: String,
    val type: VisualType,
    val text: String = "",
    val subtitle: String = "",
    val style: VisualStyle = VisualStyle.Default,
    val children: List<String> = emptyList(),
    val value: Double = 0.0,
    val min: Double = 0.0,
    val max: Double = 100.0,
    val step: Double = 1.0,
    val chartType: ChartType = ChartType.Bar,
    val labels: List<String> = emptyList(),
    val values: List<Double> = emptyList(),
    val rows: List<List<String>> = emptyList(),
    val items: List<VisualItem> = emptyList(),
    val edges: List<DiagramEdge> = emptyList(),
    val action: VisualAction? = null,
    val source: VisualSource? = null,
    val limit: Int = DEFAULT_LIST_ITEMS,
    val calculation: VisualCalculation? = null
)

@Serializable
enum class VisualType(val promptDescription: String) {
    Card("children (component ids). A rounded container that groups related content."),
    Row("children (component ids). Use at most 3 compact children."),
    Column("children (component ids)."),
    Text("text, style (Default, Primary, Muted), subtitle."),
    Button("text, action. Only opens or adds app items; never use it to calculate, submit or refresh."),
    Metric("text (label), value (number), subtitle (unit). Supports source and calculation."),
    Progress("text, value, min (default 0), max (default 100, must exceed min). Supports source and calculation."),
    Chart("text, chartType (Bar, Line, Donut), labels (strings), values (numbers matching labels)."),
    Table("text, labels (1 to $MAX_TABLE_COLUMNS column headers), rows (arrays of strings matching the header count)."),
    Timeline("text, items [{title, detail}]."),
    Diagram("text, items [{id, title, detail}] as nodes, edges [{from, to, label}] as directed connections."),
    TaskList("text, items [{id, title, detail, checked}], limit (1 to $MAX_LIST_ITEMS, default $DEFAULT_LIST_ITEMS)."),
    EventList("text, items [{id, title, detail}], limit (1 to $MAX_LIST_ITEMS, default $DEFAULT_LIST_ITEMS)."),
    NoteList("text, items [{id, title, detail}], limit (1 to $MAX_LIST_ITEMS, default $DEFAULT_LIST_ITEMS)."),
    BookmarkList("text, items [{id, title, detail}] where detail is the link, limit (1 to $MAX_LIST_ITEMS, default $DEFAULT_LIST_ITEMS)."),
    Select("text, labels (options), value (zero-based initial option index)."),
    Slider("text, min, max, step (positive, at most $MAX_SLIDER_STEPS steps), value (initial number)."),
    Toggle("text, value (0 or 1).");

    val isContainer: Boolean
        get() = this == Card || this == Row || this == Column

    val isControl: Boolean
        get() = this == Select || this == Slider || this == Toggle
}

@Serializable
enum class VisualSource(
    val promptDescription: String,
    private val supportedTypes: Set<VisualType>,
    val itemKind: VisualItemKind? = null,
    val seriesSize: Int? = null
) {
    Tasks("upcoming incomplete tasks.", setOf(VisualType.TaskList), VisualItemKind.Task),
    TodayTasks(
        "incomplete tasks due today. Metric shows how many.",
        setOf(VisualType.TaskList, VisualType.Metric),
        VisualItemKind.Task
    ),
    OverdueTasks(
        "incomplete tasks due before today (tasks due earlier today stay in TodayTasks). Metric shows how many.",
        setOf(VisualType.TaskList, VisualType.Metric),
        VisualItemKind.Task
    ),
    TaskSummary(
        "completion of all tasks. Metric shows the completed count, Progress shows completed out of total, " +
            "Chart shows completed and remaining.",
        setOf(VisualType.Metric, VisualType.Progress, VisualType.Chart),
        seriesSize = TASK_SUMMARY_SERIES_SIZE
    ),
    TasksByPriority(
        "incomplete tasks per priority (Low, Medium, High).",
        setOf(VisualType.Chart),
        seriesSize = PRIORITY_SERIES_SIZE
    ),
    TaskCompletionTrend(
        "tasks completed on each of the last $TREND_DAYS days.",
        setOf(VisualType.Chart)
    ),
    Notes("recently modified notes.", setOf(VisualType.NoteList), VisualItemKind.Note),
    PinnedNotes("pinned notes.", setOf(VisualType.NoteList), VisualItemKind.Note),
    Bookmarks("recently saved bookmarks.", setOf(VisualType.BookmarkList), VisualItemKind.Bookmark),
    Events("upcoming calendar events.", setOf(VisualType.EventList, VisualType.Timeline), VisualItemKind.Event),
    TodayEvents(
        "today's calendar events. Metric shows how many.",
        setOf(VisualType.EventList, VisualType.Timeline, VisualType.Metric),
        VisualItemKind.Event
    ),
    NextEvent("the next upcoming calendar event.", setOf(VisualType.EventList, VisualType.Timeline), VisualItemKind.Event),
    EventsThisWeek(
        "number of calendar events on each of the next $TREND_DAYS days.",
        setOf(VisualType.Chart)
    ),
    MoodTrend(
        "average diary mood (1 terrible to 5 awesome) on each of the last $TREND_DAYS days with entries. Use a Line chart.",
        setOf(VisualType.Chart)
    ),
    MoodDistribution(
        "how often each diary mood was logged in the last $MOOD_DISTRIBUTION_DAYS days (Awesome, Good, Okay, Bad, Terrible). Use a Donut chart.",
        setOf(VisualType.Chart),
        seriesSize = MOOD_SERIES_SIZE
    ),
    DiaryStreak("consecutive days with a diary entry up to today.", setOf(VisualType.Metric));

    val supportedTypeNames: String
        get() = supportedTypes.joinToString()

    val requiresCalendar: Boolean
        get() = itemKind == VisualItemKind.Event || this == EventsThisWeek

    fun supports(type: VisualType) = type in supportedTypes
}

enum class VisualItemKind { Task, Note, Event, Bookmark }

@Serializable
enum class ChartType { Bar, Line, Donut }

@Serializable
enum class VisualStyle { Default, Primary, Muted }

@Serializable
enum class VisualAction { OpenTasks, AddTask, OpenNotes, AddNote, OpenCalendar, AddEvent }

@Serializable
enum class CalculationOperation { Add, Subtract, Multiply, Divide, Power }

@Serializable
data class VisualCalculation(
    val operation: CalculationOperation,
    val inputs: List<VisualOperand>
)

@Serializable
data class VisualOperand(
    val control: String? = null,
    val component: String? = null,
    val number: Double = 0.0
)

@Serializable
data class VisualItem(
    val id: String = "",
    val title: String,
    val detail: String = "",
    val checked: Boolean = false
)

@Serializable
data class DiagramEdge(val from: String, val to: String, val label: String = "")
