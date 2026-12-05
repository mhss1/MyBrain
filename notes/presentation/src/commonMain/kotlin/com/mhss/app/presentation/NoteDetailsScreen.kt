package com.mhss.app.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mhss.app.datetime.LocalDateTimeFormatter
import com.mhss.app.presentation.components.AiResultSheet
import com.mhss.app.presentation.components.GradientIconButton
import com.mhss.app.presentation.components.NoteContentEditor
import com.mhss.app.presentation.components.NoteFolderPickerDialog
import com.mhss.app.presentation.components.NoteFormattingBar
import com.mhss.app.presentation.components.ShareNoteAsPlainTextOption
import com.mhss.app.presentation.components.rememberNoteEditorState
import com.mhss.app.ui.Res
import com.mhss.app.ui.auto_format
import com.mhss.app.ui.cancel
import com.mhss.app.ui.change_folder
import com.mhss.app.ui.components.adaptive.readableContentWidth
import com.mhss.app.ui.components.common.DetailAppBar
import com.mhss.app.ui.components.common.EditorTextField
import com.mhss.app.ui.components.common.defaultMarkdownTypography
import com.mhss.app.ui.components.common.withHardLineBreaks
import com.mhss.app.ui.correct_spelling
import com.mhss.app.ui.delete_note
import com.mhss.app.ui.delete_note_confirmation_message
import com.mhss.app.ui.delete_note_confirmation_title
import com.mhss.app.ui.ic_auto_format
import com.mhss.app.ui.ic_delete
import com.mhss.app.ui.ic_folder
import com.mhss.app.ui.ic_pin
import com.mhss.app.ui.ic_pin_filled
import com.mhss.app.ui.ic_read_mode
import com.mhss.app.ui.ic_share
import com.mhss.app.ui.ic_spelling
import com.mhss.app.ui.ic_summarize
import com.mhss.app.ui.navigation.Navigator
import com.mhss.app.ui.note_word_count
import com.mhss.app.ui.pin_note
import com.mhss.app.ui.reading_mode
import com.mhss.app.ui.share_note
import com.mhss.app.ui.snackbar.LocalisedSnackbarHost
import com.mhss.app.ui.summarize
import com.mhss.app.ui.title
import com.mhss.app.util.clipboard.copyText
import com.mikepenz.markdown.coil2.Coil2ImageTransformerImpl
import com.mikepenz.markdown.m3.Markdown
import com.mikepenz.markdown.model.markdownDimens
import com.mikepenz.markdown.model.parseMarkdown
import io.github.fletchmckee.liquid.liquefiable
import io.github.fletchmckee.liquid.rememberLiquidState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun NoteDetailsScreen(
    navigator: Navigator,
    noteId: String?,
    folderId: String?,
    showBackButton: Boolean = true,
    onCurrentNoteIdAvailable: (() -> String?) -> Unit = {},
    viewModel: NoteDetailsViewModel = koinViewModel(
        parameters = { parametersOf(noteId.orEmpty(), folderId.orEmpty()) }
    ),
) {
    val state by viewModel.noteUiState.collectAsStateWithLifecycle()
    val currentNoteId = remember(viewModel) { { viewModel.noteUiState.value.note?.id } }
    val reportNoteId by rememberUpdatedState(onCurrentNoteIdAvailable)
    LaunchedEffect(state.note?.id, currentNoteId) { reportNoteId(currentNoteId) }
    var openDeleteDialog by rememberSaveable { mutableStateOf(false) }
    var openFolderDialog by rememberSaveable { mutableStateOf(false) }
    var showShareMenu by rememberSaveable { mutableStateOf(false) }

    val formatter = LocalDateTimeFormatter.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val clipboard = LocalClipboard.current

    val scope = rememberCoroutineScope()

    val title = viewModel.title
    val content = viewModel.content
    val editorState = rememberNoteEditorState(content)
    val pinned = state.pinned
    val readingMode = state.readingMode
    val folder = state.folder
    val lastModified by remember(state.note?.updatedDate) {
        derivedStateOf {
            state.note?.updatedDate?.let { formatter.formatDateDependingOnDay(it) } ?: ""
        }
    }
    var wordCountString by remember { mutableStateOf("0") }
    val aiEnabled by viewModel.aiEnabled.collectAsStateWithLifecycle()
    val aiState = viewModel.aiState
    val showAiSheet = aiState.showAiSheet

    val liquidState = rememberLiquidState()
    LaunchedEffect(content) {
        delay(500)
        wordCountString = content.countWords().toString()
    }
    LaunchedEffect(state.navigateUp) {
        if (state.navigateUp) {
            openDeleteDialog = false
            navigator.goBack()
        }
    }
    LifecycleStartEffect(Unit) {
        onStopOrDispose {
            viewModel.onEvent(NoteDetailsEvent.ScreenOnStop)
        }
    }
    Scaffold(
        topBar = {
            DetailAppBar(
                onNavigateBack = { navigator.goBack() },
                showBackButton = showBackButton,
                actions = {
                    IconButton(onClick = { showShareMenu = true }) {
                        Icon(
                            painterResource(Res.drawable.ic_share),
                            stringResource(Res.string.share_note),
                            modifier = Modifier.size(20.dp),
                        )
                        DropdownMenu(
                            expanded = showShareMenu,
                            onDismissRequest = { showShareMenu = false }
                        ) {
                            ShareNoteAsPlainTextOption(
                                title = title,
                                content = content,
                                onOptionSelected = { showShareMenu = false }
                            )
                        }
                    }
                    if (state.note != null) IconButton(onClick = { openDeleteDialog = true }) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_delete),
                            contentDescription = stringResource(Res.string.delete_note),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(onClick = {
                        viewModel.onEvent(NoteDetailsEvent.UpdatePinned(!pinned))
                    }) {
                        Icon(
                            painter = if (pinned) painterResource(Res.drawable.ic_pin_filled)
                            else painterResource(Res.drawable.ic_pin),
                            contentDescription = stringResource(Res.string.pin_note),
                            modifier = Modifier.size(20.dp),
                            tint = if (pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = {
                        viewModel.onEvent(NoteDetailsEvent.ToggleReadingMode)
                    }) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_read_mode),
                            contentDescription = stringResource(Res.string.reading_mode),
                            modifier = Modifier.size(20.dp),
                            tint = if (readingMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        },
        bottomBar = {
            NoteFormattingBar(
                state = editorState,
                enabled = !readingMode && !showAiSheet,
                onContentChange = { viewModel.onEvent(NoteDetailsEvent.UpdateContent(it)) }
            )
        },
        snackbarHost = {
            LocalisedSnackbarHost(state.snackbarHostState)
        }
    ) { paddingValues ->
        Column(
            Modifier
                .fillMaxSize()
                .readableContentWidth()
                .padding(paddingValues)
                .consumeWindowInsets(paddingValues)
                .liquefiable(liquidState)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 32.dp)
        ) {
            AssistChip(
                onClick = { openFolderDialog = true },
                label = {
                    Text(
                        text = folder?.name ?: stringResource(Res.string.change_folder),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(painterResource(Res.drawable.ic_folder), null, Modifier.size(16.dp))
                }
            )
            Spacer(Modifier.height(12.dp))
            EditorTextField(
                value = title,
                onValueChange = { viewModel.onEvent(NoteDetailsEvent.UpdateTitle(it)) },
                placeholder = stringResource(Res.string.title),
                textStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                readOnly = readingMode
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = lastModified,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(Res.string.note_word_count, wordCountString),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(Modifier.height(12.dp))
            AnimatedVisibility(aiEnabled) {
                LazyRow(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item {
                        GradientIconButton(
                            text = stringResource(Res.string.summarize),
                            iconPainter = painterResource(Res.drawable.ic_summarize),
                        ) {
                            viewModel.onEvent(NoteDetailsEvent.Summarize(content))
                            keyboardController?.hide()
                        }
                    }
                    item {
                        GradientIconButton(
                            text = stringResource(Res.string.auto_format),
                            iconPainter = painterResource(Res.drawable.ic_auto_format),
                        ) {
                            viewModel.onEvent(NoteDetailsEvent.AutoFormat(content))
                            keyboardController?.hide()
                        }
                    }
                    item {
                        GradientIconButton(
                            text = stringResource(Res.string.correct_spelling),
                            iconPainter = painterResource(Res.drawable.ic_spelling),
                        ) {
                            viewModel.onEvent(NoteDetailsEvent.CorrectSpelling(content))
                            keyboardController?.hide()
                        }
                    }
                }
            }
            if (readingMode)
                SelectionContainer {
                    Markdown(
                        state = remember(content) { parseMarkdown(content.withHardLineBreaks()) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        imageTransformer = Coil2ImageTransformerImpl,
                        dimens = markdownDimens(
                            tableCellPadding = 8.dp
                        ),
                        typography = defaultMarkdownTypography()
                    )
                }
            else
                NoteContentEditor(
                    state = editorState,
                    onContentChange = { viewModel.onEvent(NoteDetailsEvent.UpdateContent(it)) },
                    modifier = Modifier.padding(vertical = 8.dp)
                )
        }
        AnimatedVisibility(
            visible = showAiSheet,
            enter = slideInVertically(
                initialOffsetY = { it }, animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessVeryLow
                )
            ),
            exit = slideOutVertically(targetOffsetY = { it }, animationSpec = tween(700))
        ) {
            val interactionSource = remember { MutableInteractionSource() }
            Box(
                Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null
                    ) {
                        viewModel.onEvent(NoteDetailsEvent.AiResultHandled)
                    }, contentAlignment = Alignment.BottomCenter
            ) {
                AiResultSheet(
                    loading = aiState.loading,
                    result = aiState.result,
                    error = aiState.error?.toUserMessage(),
                    onCopyClick = {
                        scope.launch {
                            clipboard.copyText("ai result", aiState.result.toString())
                        }
                        viewModel.onEvent(NoteDetailsEvent.AiResultHandled)
                    },
                    onReplaceClick = {
                        viewModel.onEvent(NoteDetailsEvent.UpdateContent(aiState.result.toString()))
                        viewModel.onEvent(NoteDetailsEvent.AiResultHandled)
                    },
                    liquidState = liquidState,
                    onAddToNoteClick = {
                        viewModel.onEvent(NoteDetailsEvent.UpdateContent(aiState.result + "\n" + content))
                        viewModel.onEvent(NoteDetailsEvent.AiResultHandled)
                    }
                )
            }
        }
        if (openDeleteDialog)
            AlertDialog(
                shape = RoundedCornerShape(25.dp),
                onDismissRequest = { openDeleteDialog = false },
                title = { Text(stringResource(Res.string.delete_note_confirmation_title)) },
                text = {
                    Text(
                        stringResource(
                            Res.string.delete_note_confirmation_message,
                            state.note?.title!!
                        )
                    )
                },
                confirmButton = {
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                        shape = RoundedCornerShape(25.dp),
                        onClick = {
                            viewModel.onEvent(NoteDetailsEvent.DeleteNote(state.note!!))
                        },
                    ) {
                        Text(stringResource(Res.string.delete_note), color = Color.White)
                    }
                },
                dismissButton = {
                    Button(
                        shape = RoundedCornerShape(25.dp),
                        onClick = {
                            openDeleteDialog = false
                        }) {
                        Text(stringResource(Res.string.cancel), color = Color.White)
                    }
                }
            )
        if (openFolderDialog) {
            NoteFolderPickerDialog(
                folders = state.folders,
                selectedFolderId = folder?.id,
                onDismiss = { openFolderDialog = false },
                onFolderSelected = {
                    viewModel.onEvent(NoteDetailsEvent.UpdateFolder(it))
                    openFolderDialog = false
                }
            )
        }
    }
}

private fun String.countWords(): Int {
    var count = 0
    var inWord = false

    forEach { char ->
        if (char == ' ' || char == '\n') {
            inWord = false
        } else if (!inWord) {
            count++
            inWord = true
        }
    }

    return count
}
