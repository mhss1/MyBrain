package com.mhss.app.mybrain.presentation.navigation

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDragHandle
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.layout.PaneExpansionState
import androidx.compose.material3.adaptive.layout.PaneScaffoldDirective
import androidx.compose.material3.adaptive.layout.ThreePaneScaffoldScope
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirectiveWithTwoPanesOnMediumWidth
import androidx.compose.material3.adaptive.layout.rememberPaneExpansionState
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.LocalListDetailSceneScope
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavMetadataKey
import androidx.navigation3.runtime.get
import androidx.navigation3.runtime.metadata
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope
import com.mhss.app.ui.components.adaptive.TWO_PANE_MIN_WIDTH
import com.mhss.app.ui.navigation.Screen
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private object ListPaneKey : NavMetadataKey<Boolean>

private object DetailPaneKey : NavMetadataKey<Boolean>

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
internal fun rememberListDetailStrategy(): SceneStrategy<Screen> {
    val listDetailStrategy = rememberListDetailSceneStrategy<Screen>(
        directive = calculateListDetailDirective(),
        paneExpansionState = rememberPaneExpansionState(),
        paneExpansionDragHandle = { state -> PaneDragHandle(state) }
    )
    return remember(listDetailStrategy) { ListDetailWithListStrategy(listDetailStrategy) }
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
private fun calculateListDetailDirective(): PaneScaffoldDirective {
    val adaptiveInfo = currentWindowAdaptiveInfoV2()
    val windowWidth = LocalWindowInfo.current.containerDpSize.width
    return if (windowWidth >= TWO_PANE_MIN_WIDTH.dp) {
        calculatePaneScaffoldDirectiveWithTwoPanesOnMediumWidth(adaptiveInfo)
    } else {
        calculatePaneScaffoldDirective(adaptiveInfo)
    }
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
internal fun listPane(placeholder: StringResource): Map<String, Any> =
    ListDetailSceneStrategy.listPane(detailPlaceholder = { DetailPlaceholder(placeholder) }) +
        metadata { put(ListPaneKey, true) }

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
internal fun detailPane(): Map<String, Any> =
    ListDetailSceneStrategy.detailPane() + metadata { put(DetailPaneKey, true) }

private class ListDetailWithListStrategy(
    private val listDetailStrategy: SceneStrategy<Screen>
) : SceneStrategy<Screen> {
    override fun SceneStrategyScope<Screen>.calculateScene(entries: List<NavEntry<Screen>>): Scene<Screen>? {
        if (!entries.hasListBelowDetails()) return null
        return with(listDetailStrategy) { calculateScene(entries) }
    }

    private fun List<NavEntry<Screen>>.hasListBelowDetails(): Boolean {
        val entryBelowDetails = lastOrNull { it.metadata[DetailPaneKey] != true }
        return entryBelowDetails?.metadata[ListPaneKey] == true
    }
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
internal fun isShownInPanes(): Boolean = LocalListDetailSceneScope.current != null

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
private fun ThreePaneScaffoldScope.PaneDragHandle(state: PaneExpansionState) {
    val interactionSource = remember { MutableInteractionSource() }
    VerticalDragHandle(
        modifier = Modifier.paneExpansionDraggable(
            state = state,
            minTouchTargetSize = LocalMinimumInteractiveComponentSize.current,
            interactionSource = interactionSource
        ),
        interactionSource = interactionSource
    )
}

@Composable
private fun DetailPlaceholder(text: StringResource) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(
            text = stringResource(text),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
