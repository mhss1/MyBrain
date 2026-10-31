package com.mhss.app.ui.visualization

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import com.mhss.app.visualization.ROOT_COMPONENT_ID
import com.mhss.app.visualization.VisualComponent
import com.mhss.app.visualization.VisualData
import com.mhss.app.visualization.VisualInteraction
import com.mhss.app.visualization.VisualType
import com.mhss.app.visualization.Visualization
import com.mhss.app.visualization.calculateAll

@Composable
fun VisualizationSurface(
    visualization: Visualization,
    controls: SnapshotStateMap<String, Double>,
    modifier: Modifier = Modifier,
    data: Map<String, VisualData> = emptyMap(),
    onInteraction: (VisualInteraction) -> Unit = {}
) {
    val componentsById = remember(visualization) { visualization.components.associateBy { it.id } }
    val cardLayout = remember(componentsById) { resolveCardLayout(componentsById) }
    val calculatedValues = remember(componentsById, controls) {
        derivedStateOf { calculateAll(componentsById, controls) }
    }
    val currentOnInteraction by rememberUpdatedState(onInteraction)
    val context = remember(visualization.title, componentsById, cardLayout, data, controls, calculatedValues) {
        VisualizationContext(visualization.title, componentsById, cardLayout, data, controls, calculatedValues) {
            currentOnInteraction(it)
        }
    }
    CompositionLocalProvider(LocalVisualizationContext provides context) {
        VisualNode(ROOT_COMPONENT_ID, modifier)
    }
}

@Composable
internal fun VisualNode(id: String, modifier: Modifier = Modifier) {
    val context = LocalVisualizationContext.current
    val component = context.components.getValue(id)
    when (component.type) {
        VisualType.Card -> if (id in context.cardLayout.flatCardIds) VisualColumn(component, modifier) else VisualCard(component, modifier)
        VisualType.Row -> VisualRow(component, modifier)
        VisualType.Column -> VisualColumn(component, modifier)
        VisualType.Text -> VisualText(component, modifier)
        VisualType.Button -> VisualButton(component, modifier)
        VisualType.Metric -> VisualMetric(component, modifier)
        VisualType.Progress -> VisualProgress(component, modifier)
        VisualType.Chart -> VisualChart(component, modifier)
        VisualType.Table -> VisualTable(component, modifier)
        VisualType.Timeline -> VisualTimeline(component, modifier)
        VisualType.Diagram -> VisualDiagram(component, modifier)
        VisualType.TaskList, VisualType.EventList, VisualType.NoteList, VisualType.BookmarkList ->
            VisualItemList(component, modifier)
        VisualType.Select -> VisualSelect(component, modifier)
        VisualType.Slider -> VisualSlider(component, modifier)
        VisualType.Toggle -> VisualToggle(component, modifier)
    }
}

@Stable
internal class VisualizationContext(
    private val title: String,
    val components: Map<String, VisualComponent>,
    val cardLayout: CardLayout,
    val data: Map<String, VisualData>,
    val controls: SnapshotStateMap<String, Double>,
    private val calculatedValues: State<Map<String, Double?>>,
    val onInteraction: (VisualInteraction) -> Unit
) {
    fun repeatsTitle(text: String) = text.trim().equals(title.trim(), ignoreCase = true)

    fun calculatedValue(id: String): Double? = calculatedValues.value[id]
}

internal val LocalVisualizationContext = staticCompositionLocalOf<VisualizationContext> {
    error("VisualizationContext is only available inside VisualizationSurface")
}

internal class CardLayout(
    val flatCardIds: Set<String>,
    val insideCardIds: Set<String>
)

private fun resolveCardLayout(componentsById: Map<String, VisualComponent>): CardLayout {
    val flatCardIds = HashSet<String>()
    val insideCardIds = HashSet<String>()
    fun visit(id: String, isSoleContent: Boolean, isInsideCard: Boolean) {
        val component = componentsById.getValue(id)
        val isCard = component.type == VisualType.Card
        val isFlat = isCard && (isSoleContent || isInsideCard)
        if (isFlat) flatCardIds.add(id)
        if (isInsideCard) insideCardIds.add(id)
        val childIsSoleContent = isSoleContent && component.children.size == 1
        val childIsInsideCard = isInsideCard || (isCard && !isFlat)
        component.children.forEach { visit(it, childIsSoleContent, childIsInsideCard) }
    }
    visit(ROOT_COMPONENT_ID, isSoleContent = true, isInsideCard = false)
    return CardLayout(flatCardIds, insideCardIds)
}
