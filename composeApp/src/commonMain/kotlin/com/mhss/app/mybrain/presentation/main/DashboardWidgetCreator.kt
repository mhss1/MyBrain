package com.mhss.app.mybrain.presentation.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.mhss.app.mybrain.presentation.main.DashboardViewModel.WidgetCreatorState
import com.mhss.app.presentation.components.drawAnimatedGradient
import com.mhss.app.presentation.visualization.VisualizationCard
import com.mhss.app.ui.Res
import com.mhss.app.ui.add_to_dashboard
import com.mhss.app.ui.close
import com.mhss.app.ui.components.common.frostedGlass
import com.mhss.app.ui.describe_widget
import com.mhss.app.ui.generate_widget
import com.mhss.app.ui.ic_remove
import com.mhss.app.ui.ic_send_message
import com.mhss.app.ui.ic_stop
import com.mhss.app.ui.widget_ai_disabled
import com.mhss.app.ui.widget_generation_error
import com.mhss.app.ui.widget_suggestion_events_timeline
import com.mhss.app.ui.widget_suggestion_next_tasks
import com.mhss.app.ui.widget_suggestion_recent_notes
import com.mhss.app.ui.widget_suggestion_routine_diagram
import com.mhss.app.ui.widget_suggestion_savings_calculator
import com.mhss.app.ui.widget_suggestion_task_chart
import com.mhss.app.ui.widget_suggestion_task_progress
import com.mhss.app.ui.widget_suggestion_workout_table
import com.mhss.app.visualization.VisualInteraction
import io.github.fletchmckee.liquid.LiquidState
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val widgetSuggestions: List<StringResource> = listOf(
    Res.string.widget_suggestion_task_progress,
    Res.string.widget_suggestion_next_tasks,
    Res.string.widget_suggestion_events_timeline,
    Res.string.widget_suggestion_task_chart,
    Res.string.widget_suggestion_recent_notes,
    Res.string.widget_suggestion_savings_calculator,
    Res.string.widget_suggestion_workout_table,
    Res.string.widget_suggestion_routine_diagram
)

private val CreatorShape = RoundedCornerShape(24.dp)

@Composable
fun DashboardWidgetCreator(
    state: WidgetCreatorState,
    aiEnabled: Boolean,
    liquidState: LiquidState,
    onEvent: (DashboardEvent) -> Unit,
    onInteraction: (VisualInteraction) -> Unit,
    modifier: Modifier = Modifier
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    fun generate() {
        keyboardController?.hide()
        onEvent(DashboardEvent.Generate)
    }

    Column(
        modifier = modifier.widthIn(max = 560.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        state.preview?.let { preview ->
            Box(
                Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .dropShadow(CreatorShape) {
                        alpha = 0.05f
                        spread = 7f
                        radius = 36f
                    }
                    .frostedGlass(
                        liquidState = liquidState,
                        shape = CreatorShape,
                        tint = MaterialTheme.colorScheme.surface.copy(alpha = 0.3f),
                        refraction = 0.40f,
                        frost = 9.dp,
                        curve = 0.05f,
                        edge = 0.015f
                    )
                    .clip(CreatorShape)
                    .drawAnimatedGradient(loading = state.generating)
                    .padding(8.dp)
            ) {
                Box(Modifier.verticalScroll(rememberScrollState())) {
                    VisualizationCard(
                        visualization = preview,
                        instanceId = PREVIEW_INSTANCE_ID,
                        onInteraction = onInteraction
                    )
                }
            }
        }
        AnimatedVisibility(
            visible = aiEnabled && !state.submitted,
            exit = fadeOut() + shrinkVertically()
        ) {
            WidgetSuggestions(
                liquidState = liquidState,
                onSuggestionClick = { suggestion ->
                    onEvent(DashboardEvent.PromptChanged(suggestion))
                    focusRequester.requestFocus()
                }
            )
        }
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 12.dp)
                .dropShadow(CreatorShape) {
                    alpha = 0.05f
                    spread = 7f
                    radius = 36f
                }
                .frostedGlass(
                    liquidState = liquidState,
                    shape = CreatorShape,
                    tint = MaterialTheme.colorScheme.surface.copy(alpha = 0.3f),
                    refraction = 0.40f,
                    frost = 9.dp,
                    curve = 0.05f,
                    edge = 0.015f
                )
                .clip(CreatorShape)
                .drawAnimatedGradient(loading = state.generating)
                .padding(16.dp)
                .animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.Top) {
                PromptField(
                    prompt = state.prompt,
                    enabled = aiEnabled && !state.isBusy,
                    focusRequester = focusRequester,
                    onPromptChange = { onEvent(DashboardEvent.PromptChanged(it)) },
                    onSubmit = ::generate,
                    modifier = Modifier.weight(1f)
                )
                CloseCreatorButton(
                    enabled = !state.saving,
                    onClick = {
                        keyboardController?.hide()
                        onEvent(DashboardEvent.CloseCreator)
                    }
                )
            }
            CreatorMessage(
                aiEnabled = aiEnabled,
                generationFailed = state.generationFailed
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (state.preview != null && !state.generating) {
                    AddToDashboardButton(saving = state.saving, onClick = { onEvent(DashboardEvent.SaveWidget) })
                    Spacer(Modifier.size(4.dp))
                }
                GenerateButton(
                    generating = state.generating,
                    enabled = aiEnabled && state.prompt.isNotBlank() && !state.saving,
                    onGenerate = ::generate,
                    onStop = { onEvent(DashboardEvent.StopGeneration) }
                )
            }
        }
    }

    LaunchedEffect(aiEnabled) {
        if (aiEnabled) {
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }
}

@Composable
private fun PromptField(
    prompt: String,
    enabled: Boolean,
    focusRequester: FocusRequester,
    onPromptChange: (String) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier
) {
    var fieldValue by remember { mutableStateOf(TextFieldValue(prompt, TextRange(prompt.length))) }
    LaunchedEffect(prompt) {
        if (prompt != fieldValue.text) fieldValue = TextFieldValue(prompt, TextRange(prompt.length))
    }
    BasicTextField(
        value = fieldValue,
        onValueChange = {
            fieldValue = it
            if (it.text != prompt) onPromptChange(it.text)
        },
        enabled = enabled,
        modifier = modifier
            .focusRequester(focusRequester)
            .padding(vertical = 8.dp),
        textStyle = MaterialTheme.typography.titleMedium.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
        keyboardActions = KeyboardActions(onSend = { onSubmit() }),
        maxLines = 4,
        decorationBox = { innerTextField ->
            if (fieldValue.text.isEmpty()) {
                Text(
                    text = stringResource(Res.string.describe_widget),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                )
            }
            innerTextField()
        }
    )
}

@Composable
private fun WidgetSuggestions(
    liquidState: LiquidState,
    onSuggestionClick: (String) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        widgetSuggestions.forEach { suggestionRes ->
            val suggestion = stringResource(suggestionRes)
            Text(
                text = suggestion,
                modifier = Modifier
                    .frostedGlass(
                        liquidState = liquidState,
                        shape = CircleShape,
                        tint = MaterialTheme.colorScheme.surface.copy(alpha = 0.35f),
                        frost = 6.dp
                    )
                    .clip(CircleShape)
                    .clickable { onSuggestionClick(suggestion) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun CreatorMessage(aiEnabled: Boolean, generationFailed: Boolean) {
    val message = when {
        !aiEnabled -> Res.string.widget_ai_disabled
        generationFailed -> Res.string.widget_generation_error
        else -> null
    } ?: return
    Text(
        text = stringResource(message),
        style = MaterialTheme.typography.bodySmall,
        color = if (aiEnabled) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun CloseCreatorButton(enabled: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(32.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(Res.drawable.ic_remove),
                contentDescription = stringResource(Res.string.close),
                modifier = Modifier.size(12.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AddToDashboardButton(saving: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = !saving,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary
    ) {
        Box(Modifier.padding(PaddingValues(horizontal = 18.dp, vertical = 10.dp)), contentAlignment = Alignment.Center) {
            if (saving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
            } else {
                Text(
                    text = stringResource(Res.string.add_to_dashboard),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
}

@Composable
private fun GenerateButton(
    generating: Boolean,
    enabled: Boolean,
    onGenerate: () -> Unit,
    onStop: () -> Unit
) {
    if (generating) {
        IconButton(onClick = onStop, modifier = Modifier.size(44.dp)) {
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(32.dp), strokeWidth = 2.dp)
                Icon(
                    painter = painterResource(Res.drawable.ic_stop),
                    contentDescription = null,
                    modifier = Modifier.size(12.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    } else {
        IconButton(onClick = onGenerate, enabled = enabled, modifier = Modifier.size(44.dp)) {
            Icon(
                painter = painterResource(Res.drawable.ic_send_message),
                contentDescription = stringResource(Res.string.generate_widget),
                tint = if (enabled) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                },
                modifier = Modifier.size(36.dp)
            )
        }
    }
}

private const val PREVIEW_INSTANCE_ID = "dashboard-widget-preview"
