@file:OptIn(ExperimentalUuidApi::class, ExperimentalCoroutinesApi::class)

package com.mhss.app.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.cachedIn
import com.mhss.app.datetime.now
import com.mhss.app.datetime.todayPlusDays
import com.mhss.app.domain.model.AiMessage
import com.mhss.app.domain.model.AiMessageAttachment
import com.mhss.app.domain.model.AiRepositoryException
import com.mhss.app.domain.model.AssistantResult
import com.mhss.app.domain.model.AssistantThread
import com.mhss.app.domain.use_case.CalendarEventsDay
import com.mhss.app.domain.use_case.DeleteAllAssistantThreadsUseCase
import com.mhss.app.domain.use_case.DeleteAssistantMessageUseCase
import com.mhss.app.domain.use_case.DeleteAssistantThreadUseCase
import com.mhss.app.domain.use_case.GetAllEventsUseCase
import com.mhss.app.domain.use_case.GetAssistantThreadsUseCase
import com.mhss.app.domain.use_case.GetNoteUseCase
import com.mhss.app.domain.use_case.GetTaskByIdUseCase
import com.mhss.app.domain.use_case.GetThreadMessagesUseCase
import com.mhss.app.domain.use_case.SaveAssistantMessageUseCase
import com.mhss.app.domain.use_case.SaveAssistantThreadUseCase
import com.mhss.app.domain.use_case.SearchNotesUseCase
import com.mhss.app.domain.use_case.SearchTasksUseCase
import com.mhss.app.domain.use_case.SendAiMessageUseCase
import com.mhss.app.preferences.PrefsConstants
import com.mhss.app.preferences.domain.model.AiProvider
import com.mhss.app.preferences.domain.model.intPreferencesKey
import com.mhss.app.preferences.domain.model.stringSetPreferencesKey
import com.mhss.app.preferences.domain.model.toAiProvider
import com.mhss.app.preferences.domain.use_case.GetPreferenceUseCase
import com.mhss.app.ui.ItemView
import com.mhss.app.ui.toIntList
import com.mhss.app.ui.toNotesView
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import org.koin.core.annotation.KoinViewModel
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@KoinViewModel
class AssistantViewModel(
    private val sendAiMessage: SendAiMessageUseCase,
    private val getAssistantThreads: GetAssistantThreadsUseCase,
    private val saveAssistantMessage: SaveAssistantMessageUseCase,
    private val getThreadMessages: GetThreadMessagesUseCase,
    private val deleteAssistantThread: DeleteAssistantThreadUseCase,
    private val deleteAllAssistantThreads: DeleteAllAssistantThreadsUseCase,
    private val saveAssistantThread: SaveAssistantThreadUseCase,
    private val deleteAssistantMessage: DeleteAssistantMessageUseCase,
    private val getPreference: GetPreferenceUseCase,
    private val searchNotes: SearchNotesUseCase,
    private val searchTasks: SearchTasksUseCase,
    private val getCalendarEvents: GetAllEventsUseCase,
    private val getNoteById: GetNoteUseCase,
    private val getTaskById: GetTaskByIdUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    val messages: StateFlow<List<AiMessage>> = _uiState
        .map { it.currentThreadId }
        .distinctUntilChanged()
        .flatMapLatest { id ->
            id?.let { getThreadMessages(it).onStart { emit(emptyList()) } }
                ?: flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val threads = getAssistantThreads.paged().cachedIn(viewModelScope)

    private val exceptionHandler = CoroutineExceptionHandler { _, e ->
        setThreadError(_uiState.value.currentThreadId, e)
    }

    private val noteSearchQuery = MutableStateFlow("")
    val noteSearchResults = noteSearchQuery.flatMapLatest { query ->
        delay(300)
        searchNotes.paged(query)
    }.cachedIn(viewModelScope)

    private val taskSearchQuery = MutableStateFlow("")
    val taskSearchResults = taskSearchQuery.flatMapLatest { query ->
        delay(300)
        searchTasks.paged(query)
    }.cachedIn(viewModelScope)

    private val threadRequests = HashMap<String, ThreadRequest>()
    private val deletingThreadIds = HashSet<String>()
    private var deletingAllThreads = false

    init {
        viewModelScope.launch(exceptionHandler) {
            getPreference(
                intPreferencesKey(PrefsConstants.NOTE_VIEW_KEY),
                ItemView.GRID.value
            ).onEach { value ->
                _uiState.update { it.copy(noteView = value.toNotesView()) }
            }.collect()
        }
        viewModelScope.launch(exceptionHandler) {
            getPreference(intPreferencesKey(PrefsConstants.AI_PROVIDER_KEY), AiProvider.None.id)
                .map { it.toAiProvider() }
                .collect { provider ->
                    _uiState.update { it.copy(aiEnabled = provider != AiProvider.None) }
                }
        }
    }

    fun onEvent(event: AssistantEvent) {
        when (event) {
            is AssistantEvent.SendMessage -> {
                sendMessage(event)
            }

            is AssistantEvent.SearchNotes -> {
                noteSearchQuery.value = event.query
            }

            is AssistantEvent.SearchTasks -> {
                taskSearchQuery.value = event.query
            }

            AssistantEvent.AddAttachmentEvents -> {
                _uiState.update {
                    it.copy(attachments = it.attachments + AiMessageAttachment.CalenderEvents)
                }
            }

            is AssistantEvent.AddAttachmentNote -> viewModelScope.launch {
                val note = getNoteById(event.id) ?: return@launch
                _uiState.update {
                    it.copy(
                        attachments = it.attachments + AiMessageAttachment.Note(
                            note.copy(
                                title = note.title.ifBlank { "Untitled Note" }
                            )
                        )
                    )
                }
            }

            is AssistantEvent.AddAttachmentTask -> viewModelScope.launch {
                val task = getTaskById(event.id) ?: return@launch
                _uiState.update {
                    it.copy(attachments = it.attachments + AiMessageAttachment.Task(task))
                }
            }

            is AssistantEvent.RemoveAttachment -> {
                _uiState.update { s ->
                    val list = s.attachments
                    if (event.index in list.indices) {
                        s.copy(attachments = list.filterIndexed { i, _ -> i != event.index })
                    } else {
                        s
                    }
                }
            }

            AssistantEvent.CancelMessage -> {
                threadRequests[_uiState.value.currentThreadId]?.let { request ->
                    request.removePendingMessageOnCancel = true
                    request.job.cancel()
                }
            }

            AssistantEvent.NewChat -> {
                _uiState.update {
                    it.copy(currentThreadId = null, threadErrors = it.threadErrors - null)
                }
            }

            is AssistantEvent.LoadThread -> {
                if (!deletingAllThreads && event.threadId !in deletingThreadIds) {
                    _uiState.update { it.copy(currentThreadId = event.threadId) }
                }
            }

            is AssistantEvent.DeleteThread -> {
                deleteThread(event.threadId)
            }

            AssistantEvent.DeleteAllThreads -> {
                deleteAllThreads()
            }
        }
    }

    private fun sendMessage(event: AssistantEvent.SendMessage) {
        val currentThreadId = _uiState.value.currentThreadId
        if (deletingAllThreads || currentThreadId in deletingThreadIds ||
            currentThreadId in threadRequests
        ) return

        val threadId = currentThreadId ?: Uuid.generateV7().toString()
        val userMessageId = Uuid.generateV7().toString()
        _uiState.update {
            it.copy(
                currentThreadId = threadId,
                runningThreadIds = it.runningThreadIds + threadId,
                threadErrors = it.threadErrors - threadId,
                attachments = emptyList()
            )
        }

        val requestExceptionHandler = CoroutineExceptionHandler { _, error ->
            setThreadError(threadId, error)
        }
        var threadCreated = currentThreadId != null
        val job = viewModelScope.launch(requestExceptionHandler, start = CoroutineStart.LAZY) {
            try {
                if (currentThreadId == null) {
                    saveAssistantThread(
                        AssistantThread(
                            id = threadId,
                            title = event.content.take(100),
                            createdAt = now(),
                            updatedAt = now()
                        )
                    )
                    threadCreated = true
                }
                val history = getThreadMessages(threadId).first()
                val userMessage = AiMessage.UserMessage(
                    content = event.content,
                    attachments = event.attachments,
                    attachmentsText = getAttachmentText(event.attachments),
                    time = now(),
                    uuid = userMessageId
                )
                saveAssistantMessage(threadId, userMessage)
                val allMessages = listOf(userMessage) + history
                sendAiMessage(allMessages.asReversed()).collect { message ->
                    saveAssistantMessage(threadId, message)
                }
            } catch (error: CancellationException) {
                if (threadRequests[threadId]?.removePendingMessageOnCancel == true) {
                    withContext(NonCancellable) {
                        removePendingUserMessage(threadId, userMessageId)
                    }
                }
                throw error
            } catch (error: Exception) {
                setThreadError(threadId, error)
                if (error !is AiRepositoryException ||
                    error.failure !is AssistantResult.ToolCallLimitExceeded
                ) {
                    removePendingUserMessage(threadId, userMessageId)
                }
            }
        }
        threadRequests[threadId] = ThreadRequest(job)
        job.invokeOnCompletion {
            threadRequests.remove(threadId)
            _uiState.update { state ->
                val resetDraft = !threadCreated && state.currentThreadId == threadId
                val error = state.threadErrors[threadId]
                val errors = if (!threadCreated) state.threadErrors - threadId else state.threadErrors
                state.copy(
                    currentThreadId = if (resetDraft) null else state.currentThreadId,
                    runningThreadIds = state.runningThreadIds - threadId,
                    threadErrors = if (resetDraft && error != null) errors + (null to error) else errors
                )
            }
        }
        job.start()
    }

    private suspend fun removePendingUserMessage(threadId: String, userMessageId: String) {
        val latestMessage = getThreadMessages(threadId).first().firstOrNull()
        if (latestMessage?.uuid == userMessageId) deleteAssistantMessage(userMessageId)
    }

    private fun setThreadError(threadId: String?, error: Throwable) {
        val failure = if (error is AiRepositoryException) error.failure
        else AssistantResult.OtherError(error.message)
        _uiState.update { it.copy(threadErrors = it.threadErrors + (threadId to failure)) }
    }

    private fun deleteThread(threadId: String) {
        if (deletingAllThreads || !deletingThreadIds.add(threadId)) return
        _uiState.update {
            if (it.currentThreadId == threadId) it.copy(currentThreadId = null) else it
        }
        viewModelScope.launch(exceptionHandler) {
            try {
                threadRequests[threadId]?.job?.cancelAndJoin()
                deleteAssistantThread(threadId)
                _uiState.update { it.copy(threadErrors = it.threadErrors - threadId) }
            } finally {
                deletingThreadIds.remove(threadId)
            }
        }
    }

    private fun deleteAllThreads() {
        if (deletingAllThreads) return
        deletingAllThreads = true
        _uiState.update { it.copy(currentThreadId = null) }
        viewModelScope.launch(exceptionHandler) {
            try {
                val jobs = threadRequests.values.map { it.job }
                jobs.forEach { it.cancel() }
                jobs.joinAll()
                deleteAllAssistantThreads()
                _uiState.update { it.copy(threadErrors = emptyMap()) }
            } finally {
                deletingAllThreads = false
            }
        }
    }

    private suspend fun getAttachmentText(attachments: List<AiMessageAttachment>): String =
        withContext(Dispatchers.Default) {
            val builder = StringBuilder()
            if (attachments.isEmpty()) return@withContext ""
            builder.appendLine()
            builder.appendLine("Attached content from the user:")
            for (attachment in attachments) {
                when (attachment) {
                    is AiMessageAttachment.Note -> {
                        builder.appendLine("Attached Note:")
                        builder.appendLine(Json.encodeToString(attachment.note))
                    }

                    is AiMessageAttachment.Task -> {
                        builder.appendLine("Attached Task:")
                        builder.appendLine(Json.encodeToString(attachment.task))
                    }

                    is AiMessageAttachment.CalenderEvents -> {
                        builder.appendLine("Next 7 days events:")
                        builder.appendLine(Json.encodeToString(getEventsForNext7Days()))
                    }
                }
            }
            return@withContext builder.toString()
        }

    private suspend fun getEventsForNext7Days():  List<CalendarEventsDay> {
        val excluded = getPreference(
            stringSetPreferencesKey(PrefsConstants.EXCLUDED_CALENDARS_KEY),
            emptySet()
        ).first()
        return getCalendarEvents(excluded.toIntList(), todayPlusDays(7)).eventDays
    }


    data class UiState(
        val currentThreadId: String? = null,
        val runningThreadIds: Set<String> = emptySet(),
        val threadErrors: Map<String?, AssistantResult.Failure> = emptyMap(),
        val aiEnabled: Boolean = false,
        val noteView: ItemView = ItemView.GRID,
        val attachments: List<AiMessageAttachment> = emptyList(),
    ) {
        val loading: Boolean get() = currentThreadId in runningThreadIds
        val error: AssistantResult.Failure? get() = threadErrors[currentThreadId]
    }

    private data class ThreadRequest(
        val job: Job,
        var removePendingMessageOnCancel: Boolean = false,
    )
}
