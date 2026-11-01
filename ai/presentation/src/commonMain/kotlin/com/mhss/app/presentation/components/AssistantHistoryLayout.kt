package com.mhss.app.presentation.components

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.VerticalDragHandle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.mhss.app.ui.Res
import com.mhss.app.ui.components.adaptive.TWO_PANE_MIN_WIDTH
import com.mhss.app.ui.resize_chat_history
import org.jetbrains.compose.resources.stringResource

@Composable
fun AssistantHistoryLayout(
    drawerState: DrawerState,
    history: @Composable () -> Unit,
    content: @Composable (showHistorySidebar: Boolean) -> Unit,
) {
    val currentHistory by rememberUpdatedState(history)
    val currentContent by rememberUpdatedState(content)
    val historyContent = remember { movableContentOf { currentHistory() } }
    val chatContent = remember {
        movableContentOf<Boolean> { showHistorySidebar -> currentContent(showHistorySidebar) }
    }
    var preferredSidebarWidth by rememberSaveable { mutableFloatStateOf(300f) }

    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds()) {
        val showHistorySidebar = maxWidth >= TWO_PANE_MIN_WIDTH.dp

        LaunchedEffect(showHistorySidebar) {
            if (showHistorySidebar) drawerState.snapTo(DrawerValue.Closed)
        }

        if (showHistorySidebar) {
            val widthRange = 240f..minOf(400f, (maxWidth - 360.dp - 48.dp).value)
            val sidebarWidth = preferredSidebarWidth.coerceIn(widthRange)
            val density = LocalDensity.current
            val layoutDirection = LocalLayoutDirection.current
            val interactionSource = remember { MutableInteractionSource() }
            val resizeDescription = stringResource(Res.string.resize_chat_history)

            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                PermanentDrawerSheet(Modifier.width(sidebarWidth.dp)) {
                    historyContent()
                }
                VerticalDragHandle(
                    modifier = Modifier
                        .width(48.dp)
                        .draggable(
                            state = rememberDraggableState { delta ->
                                preferredSidebarWidth =
                                    (preferredSidebarWidth.coerceIn(widthRange) +
                                        with(density) { delta.toDp().value })
                                        .coerceIn(widthRange)
                            },
                            orientation = Orientation.Horizontal,
                            reverseDirection = layoutDirection == LayoutDirection.Rtl,
                            interactionSource = interactionSource
                        )
                        .semantics {
                            contentDescription = resizeDescription
                            progressBarRangeInfo = ProgressBarRangeInfo(sidebarWidth, widthRange)
                            setProgress { width ->
                                preferredSidebarWidth = width.coerceIn(widthRange)
                                true
                            }
                        },
                    interactionSource = interactionSource
                )
                Box(Modifier.weight(1f)) {
                    chatContent(true)
                }
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = { ModalDrawerSheet { historyContent() } },
                modifier = Modifier.fillMaxSize()
            ) {
                chatContent(false)
            }
        }
    }
}
