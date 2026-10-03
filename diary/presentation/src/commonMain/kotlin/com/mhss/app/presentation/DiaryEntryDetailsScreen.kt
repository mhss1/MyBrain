package com.mhss.app.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.navigation.NavHostController
import com.mhss.app.datetime.LocalDateTimeFormatter
import com.mhss.app.datetime.now
import com.mhss.app.domain.model.DiaryEntry
import com.mhss.app.domain.model.Mood
import com.mhss.app.ui.Res
import com.mhss.app.ui.cancel
import com.mhss.app.ui.components.common.DateTimeDialog
import com.mhss.app.ui.components.common.DetailAppBar
import com.mhss.app.ui.components.common.EditorTextField
import com.mhss.app.ui.components.common.defaultMarkdownTypography
import com.mhss.app.ui.components.common.withHardLineBreaks
import com.mhss.app.ui.content
import com.mhss.app.ui.delete_diary_entry_confirmation_message
import com.mhss.app.ui.delete_diary_entry_confirmation_title
import com.mhss.app.ui.delete_entry
import com.mhss.app.ui.ic_calendar
import com.mhss.app.ui.ic_delete
import com.mhss.app.ui.ic_read_mode
import com.mhss.app.ui.mood
import com.mhss.app.ui.reading_mode
import com.mhss.app.ui.snackbar.LocalisedSnackbarHost
import com.mhss.app.ui.title
import com.mikepenz.markdown.coil2.Coil2ImageTransformerImpl
import com.mikepenz.markdown.m3.Markdown
import kotlin.uuid.Uuid
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun DiaryEntryDetailsScreen(
    navController: NavHostController,
    entryId: String?,
    viewModel: DiaryDetailsViewModel = koinViewModel(parameters = { parametersOf(entryId.orEmpty()) })
) {
    val state by viewModel.uiState.collectAsState()
    var openDialog by rememberSaveable { mutableStateOf(false) }

    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var mood by remember { mutableStateOf(Mood.OKAY) }
    var date by remember { mutableLongStateOf(now()) }
    val readingMode = state.readingMode
    var showDateDialog by remember {
        mutableStateOf(false)
    }

    LaunchedEffect(state.entry) {
        val entry = state.entry
        if (entry != null) {
            title = entry.title
            content = entry.content
            date = entry.createdDate
            mood = entry.mood
        }
    }
    LaunchedEffect(state.navigateUp) {
        if (state.navigateUp) {
            openDialog = false
            navController.navigateUp()
        }
    }
    LifecycleStartEffect(Unit) {
        onStopOrDispose {
            viewModel.onEvent(
                DiaryDetailsEvent.ScreenOnStop(
                    DiaryEntry(
                        title = title,
                        content = content,
                        mood = mood,
                        createdDate = date,
                        id = entryId ?: Uuid.generateV7().toString()
                    )
                )
            )
        }
    }
    Scaffold(
        snackbarHost = { LocalisedSnackbarHost(state.snackbarHostState) },
        topBar = {
            DetailAppBar(
                onNavigateBack = { navController.navigateUp() },
                actions = {
                    IconButton(onClick = {
                        viewModel.onEvent(DiaryDetailsEvent.ToggleReadingMode)
                    }) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_read_mode),
                            contentDescription = stringResource(Res.string.reading_mode),
                            modifier = Modifier.size(24.dp),
                            tint = if (readingMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (state.entry != null) IconButton(onClick = { openDialog = true }) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_delete),
                            contentDescription = stringResource(Res.string.delete_entry)
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .consumeWindowInsets(paddingValues)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp)
                .padding(bottom = 32.dp)
        ) {
            TextButton(onClick = { showDateDialog = true }) {
                Icon(painterResource(Res.drawable.ic_calendar), null, Modifier.size(18.dp))
                Text(
                    text = LocalDateTimeFormatter.current.fullDate(date),
                    modifier = Modifier.padding(start = 8.dp),
                    style = MaterialTheme.typography.labelLarge
                )
            }
            Spacer(Modifier.height(4.dp))
            EditorTextField(
                value = title,
                onValueChange = { title = it },
                placeholder = stringResource(Res.string.title),
                textStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                readOnly = readingMode
            )
            Spacer(Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(Modifier.fillMaxWidth().padding(8.dp)) {
                    Text(
                        text = stringResource(Res.string.mood),
                        modifier = Modifier.padding(horizontal = 4.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    EntryMoodSection(currentMood = mood) { mood = it }
                }
            }
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(Modifier.height(12.dp))
            if (readingMode) {
                SelectionContainer {
                    Markdown(
                        content = content.withHardLineBreaks(),
                        modifier = Modifier.fillMaxWidth(),
                        imageTransformer = Coil2ImageTransformerImpl,
                        typography = defaultMarkdownTypography()
                    )
                }
            } else {
                EditorTextField(
                    value = content,
                    onValueChange = { content = it },
                    placeholder = stringResource(Res.string.content),
                    minLines = 12
                )
            }
        }
        if (showDateDialog) DateTimeDialog(
            onDismissRequest = { showDateDialog = false },
            initialDate = date
        ) {
            date = it
            showDateDialog = false
        }
        if (openDialog)
            AlertDialog(
                shape = RoundedCornerShape(25.dp),
                onDismissRequest = { openDialog = false },
                title = { Text(stringResource(Res.string.delete_diary_entry_confirmation_title)) },
                text = {
                    Text(
                        stringResource(
                            Res.string.delete_diary_entry_confirmation_message
                        )
                    )
                },
                confirmButton = {
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                        shape = RoundedCornerShape(25.dp),
                        onClick = {
                            viewModel.onEvent(DiaryDetailsEvent.DeleteEntry)
                        },
                    ) {
                        Text(
                            stringResource(Res.string.delete_entry),
                            color = Color.White
                        )
                    }
                },
                dismissButton = {
                    Button(
                        shape = RoundedCornerShape(25.dp),
                        onClick = {
                            openDialog = false
                        }) {
                        Text(
                            stringResource(Res.string.cancel),
                            color = Color.White
                        )
                    }
                }
            )
    }
}

@Composable
fun EntryMoodSection(
    currentMood: Mood,
    onMoodChange: (Mood) -> Unit
) {
    val moods = listOf(Mood.AWESOME, Mood.GOOD, Mood.OKAY, Mood.BAD, Mood.TERRIBLE)
    Row(
        Modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        moods.forEach { mood ->
            MoodItem(
                mood = mood,
                modifier = Modifier.weight(1f),
                chosen = mood == currentMood,
                onMoodChange = { onMoodChange(mood) }
            )
        }
    }
}

@Composable
private fun MoodItem(
    mood: Mood,
    chosen: Boolean,
    modifier: Modifier = Modifier,
    onMoodChange: () -> Unit
) {
    val shape = MaterialTheme.shapes.large
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = 48.dp)
            .aspectRatio(1f)
            .clip(shape)
            .background(
                if (chosen) mood.color.copy(alpha = 0.16f)
                else Color.Transparent
            )
            .border(
                width = 1.dp,
                color = if (chosen) mood.color.copy(alpha = 0.3f) else Color.Transparent,
                shape = shape
            )
            .selectable(selected = chosen, role = Role.RadioButton, onClick = onMoodChange)
            .padding(8.dp)
    ) {
        Icon(
            painter = painterResource(mood.iconRes),
            contentDescription = stringResource(mood.titleRes),
            tint = if (chosen) mood.color else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxSize()
        )
    }
}
