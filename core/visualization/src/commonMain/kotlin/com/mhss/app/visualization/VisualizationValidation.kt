package com.mhss.app.visualization

import kotlin.math.abs
import kotlin.math.floor

fun Visualization.validate() {
    require(title.isNotBlank() && title.length <= MAX_TITLE_LENGTH) {
        "A title of at most $MAX_TITLE_LENGTH characters is required"
    }
    require(components.size in 1..MAX_COMPONENTS) { "Use between 1 and $MAX_COMPONENTS components" }
    val componentsById = components.associateBy { it.id }
    require(componentsById.size == components.size) { "Component ids must be unique" }
    require(ROOT_COMPONENT_ID in componentsById) { "The root component id must be $ROOT_COMPONENT_ID" }
    components.forEach { it.validate(componentsById) }
    validateTree(componentsById)
    validateCalculationReferences(componentsById)
}

private fun VisualComponent.validate(componentsById: Map<String, VisualComponent>) {
    validateText()
    validateNumbers()
    validateChildren(componentsById)
    validateCollections()
    validateTypeRules()
    source?.let { validateSource(it) }
    calculation?.let { validateCalculation(it, componentsById) }
}

private fun VisualComponent.validateText() {
    require(id.isNotBlank() && id.length <= MAX_ID_LENGTH) { "Invalid component id" }
    require(text.length <= MAX_TEXT_LENGTH && subtitle.length <= MAX_TEXT_LENGTH) { "Text of $id is too long" }
}

private fun VisualComponent.validateNumbers() {
    require(value.isFinite() && min.isFinite() && max.isFinite() && step.isFinite()) {
        "Numbers of $id must be finite"
    }
    require(values.all { it.isFinite() }) { "Values of $id must be finite" }
    require(limit in 1..MAX_LIST_ITEMS) { "List limit of $id must be between 1 and $MAX_LIST_ITEMS" }
}

private fun VisualComponent.validateChildren(componentsById: Map<String, VisualComponent>) {
    if (children.isEmpty()) return
    require(type.isContainer) { "Only Card, Row and Column accept children" }
    require(children.size <= MAX_ITEMS && children.toSet().size == children.size) {
        "Children of $id must be unique"
    }
    require(children.all { it in componentsById }) { "A child of $id does not exist" }
}

private fun VisualComponent.validateCollections() {
    require(
        labels.size <= MAX_ITEMS && values.size <= MAX_ITEMS && rows.size <= MAX_ITEMS &&
            items.size <= MAX_ITEMS && edges.size <= MAX_ITEMS
    ) { "$id has more than $MAX_ITEMS entries" }
    require(labels.all { it.length <= MAX_LABEL_LENGTH }) { "Labels of $id are too long" }
    require(rows.all { row -> row.size == labels.size && row.all { it.length <= MAX_CELL_LENGTH } }) {
        "Each row of $id must match the header count"
    }
    require(items.all { it.isWithinLimits() }) { "Items of $id are too long" }
    if (edges.isNotEmpty()) {
        val itemIds = items.mapTo(HashSet()) { it.id }
        require(edges.all { it.from in itemIds && it.to in itemIds && it.label.length <= MAX_LABEL_LENGTH }) {
            "Edges of $id must connect existing items"
        }
    }
}

private fun VisualItem.isWithinLimits() = id.length <= MAX_ID_LENGTH &&
    title.length <= MAX_ITEM_TITLE_LENGTH &&
    detail.length <= MAX_ITEM_DETAIL_LENGTH

private fun VisualComponent.validateTypeRules() {
    when (type) {
        VisualType.Button -> require(action != null) { "Button $id requires an action" }
        VisualType.Table -> require(labels.size in 1..MAX_TABLE_COLUMNS) {
            "Table $id needs 1 to $MAX_TABLE_COLUMNS column headers"
        }
        VisualType.Diagram -> require(items.all { it.id.isNotBlank() } && items.distinctBy { it.id }.size == items.size) {
            "Diagram $id nodes need unique ids"
        }
        VisualType.Chart -> validateChart()
        VisualType.Progress -> validateRange()
        VisualType.Slider -> validateSlider()
        VisualType.Select -> require(labels.isNotEmpty() && value == floor(value) && value.toInt() in labels.indices) {
            "Select $id needs options and a valid initial index"
        }
        VisualType.Toggle -> require(value == 0.0 || value == 1.0) { "Toggle $id value must be 0 or 1" }
        VisualType.Card, VisualType.Row, VisualType.Column, VisualType.Text, VisualType.Metric,
        VisualType.Timeline, VisualType.TaskList, VisualType.EventList, VisualType.NoteList,
        VisualType.BookmarkList -> Unit
    }
}

private fun VisualComponent.validateChart() {
    val source = source
    if (source != null) {
        val seriesSize = source.seriesSize
        if (seriesSize == null) {
            require(labels.isEmpty()) { "Chart $id gets its labels from the ${source.name} source; omit labels" }
        } else {
            require(labels.isEmpty() || labels.size == seriesSize) {
                "Chart $id with the ${source.name} source needs $seriesSize labels or none"
            }
        }
        return
    }
    require(labels.size == values.size) { "Each value of chart $id needs a label" }
    if (chartType == ChartType.Donut) require(values.all { it >= 0 }) { "Donut chart $id values must not be negative" }
}

private fun VisualComponent.validateRange() {
    require(max > min && (max - min).isFinite()) { "Maximum of $id must exceed its minimum" }
}

private fun VisualComponent.validateSlider() {
    validateRange()
    require(abs(min) <= MAX_SLIDER_MAGNITUDE && abs(max) <= MAX_SLIDER_MAGNITUDE) { "Slider $id range is too large" }
    require(step > 0 && (max - min) / step in 1.0..MAX_SLIDER_STEPS.toDouble()) {
        "Slider $id needs a positive step with at most $MAX_SLIDER_STEPS steps"
    }
    require(value in min..max) { "Slider $id value must be within its range" }
}

private fun VisualComponent.validateSource(source: VisualSource) {
    require(source.supports(type)) { "$type cannot use the ${source.name} source" }
    require(items.isEmpty() && values.isEmpty()) { "Component $id with a live source must not contain snapshot data" }
}

private fun VisualComponent.validateCalculation(
    calculation: VisualCalculation,
    componentsById: Map<String, VisualComponent>
) {
    require(type == VisualType.Metric || type == VisualType.Progress) {
        "Only Metric and Progress support calculations"
    }
    require(calculation.inputs.size in 1..MAX_CALCULATION_INPUTS) {
        "Calculation of $id needs 1 to $MAX_CALCULATION_INPUTS inputs"
    }
    calculation.inputs.forEach { operand ->
        require(operand.number.isFinite()) { "Calculation numbers of $id must be finite" }
        require(operand.control == null || operand.component == null) {
            "Each calculation input of $id must use either control, component or number"
        }
        operand.control?.let { controlId ->
            require(componentsById[controlId]?.type?.isControl == true) {
                "Calculation control inputs of $id must reference a Slider, Select or Toggle"
            }
        }
        operand.component?.let { componentId ->
            require(componentsById[componentId]?.calculation != null) {
                "Calculation component inputs of $id must reference a calculated Metric or Progress"
            }
        }
    }
}

private fun validateCalculationReferences(componentsById: Map<String, VisualComponent>) {
    val resolved = HashSet<String>()
    fun visit(id: String, path: Set<String>) {
        if (id in resolved) return
        require(id !in path) { "Calculations must not reference each other in a cycle" }
        componentsById.getValue(id).calculation?.inputs?.forEach { operand ->
            operand.component?.let { visit(it, path + id) }
        }
        resolved.add(id)
    }
    componentsById.values.filter { it.calculation != null }.forEach { visit(it.id, emptySet()) }
}

private fun validateTree(componentsById: Map<String, VisualComponent>) {
    val visited = HashSet<String>(componentsById.size)
    fun visit(id: String, depth: Int) {
        require(depth <= MAX_DEPTH) { "Component tree is deeper than $MAX_DEPTH levels" }
        require(visited.add(id)) { "Component $id has more than one parent or is part of a cycle" }
        componentsById.getValue(id).children.forEach { visit(it, depth + 1) }
    }
    visit(ROOT_COMPONENT_ID, 0)
    require(visited.size == componentsById.size) { "All components must be reachable from $ROOT_COMPONENT_ID" }
}
