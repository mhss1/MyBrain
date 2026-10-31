package com.mhss.app.presentation

import androidx.compose.material3.SnackbarHostState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mhss.app.datetime.now
import com.mhss.app.domain.model.DiaryEntry
import com.mhss.app.domain.model.Mood
import com.mhss.app.domain.use_case.AddDiaryEntryUseCase
import com.mhss.app.domain.use_case.DeleteDiaryEntryUseCase
import com.mhss.app.domain.use_case.GetDiaryEntryUseCase
import com.mhss.app.domain.use_case.UpdateDiaryEntryUseCase
import com.mhss.app.ui.Res
import com.mhss.app.ui.error_item_not_found
import com.mhss.app.ui.snackbar.showSnackbar
import com.mhss.app.ui.unexpected_error
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Named
import org.koin.core.annotation.Provided
import kotlin.uuid.Uuid

@KoinViewModel
class DiaryDetailsViewModel(
    private val getEntry: GetDiaryEntryUseCase,
    private val addEntry: AddDiaryEntryUseCase,
    private val updateEntry: UpdateDiaryEntryUseCase,
    private val deleteEntry: DeleteDiaryEntryUseCase,
    @Named("applicationScope") private val applicationScope: CoroutineScope,
    @Provided entryId: String,
    @Provided newEntryKey: String
) : ViewModel() {

    private val _uiState = MutableStateFlow(UiState())
    val uiState = _uiState.asStateFlow()

    private var savedEntry: DiaryEntry? = null
    private var autoSaveJob: Job? = null
    private val saveMutex = Mutex()
    private val exceptionHandler = CoroutineExceptionHandler { _, _ ->
        viewModelScope.launch {
            uiState.value.snackbarHostState.showSnackbar(Res.string.unexpected_error)
        }
    }

    init {
        viewModelScope.launch(exceptionHandler) {
            val storedEntryId = entryId.ifBlank { newEntryKey }
            val entry = if (storedEntryId.isNotBlank()) getEntry(storedEntryId) else null
            savedEntry = entry
            _uiState.update {
                it.copy(
                    entry = entry ?: if (entryId.isBlank()) {
                        DiaryEntry(
                            createdDate = now(),
                            mood = Mood.OKAY,
                            id = newEntryKey.ifBlank { Uuid.generateV7().toString() }
                        )
                    } else null,
                    isSaved = entry != null,
                    readingMode = entry != null
                )
            }
            if (entryId.isNotBlank() && entry == null) {
                uiState.value.snackbarHostState.showSnackbar(Res.string.error_item_not_found)
            }
        }
    }

    fun onEvent(event: DiaryDetailsEvent) {
        when (event) {
            DiaryDetailsEvent.DeleteEntry -> deleteCurrentEntry()
            DiaryDetailsEvent.ToggleReadingMode -> {
                _uiState.update { it.copy(readingMode = !it.readingMode) }
            }
            is DiaryDetailsEvent.UpdateTitle -> editEntry(DIARY_TEXT_AUTO_SAVE_DELAY_MILLIS) { copy(title = event.title) }
            is DiaryDetailsEvent.UpdateContent -> editEntry(DIARY_TEXT_AUTO_SAVE_DELAY_MILLIS) { copy(content = event.content) }
            is DiaryDetailsEvent.UpdateMood -> editEntry { copy(mood = event.mood) }
            is DiaryDetailsEvent.UpdateDate -> editEntry { copy(createdDate = event.date) }
            DiaryDetailsEvent.ScreenOnStop -> applicationScope.launch(exceptionHandler) { saveNow() }
        }
    }

    private fun editEntry(
        autoSaveDelayMillis: Long = DIARY_IMMEDIATE_AUTO_SAVE_DELAY_MILLIS,
        edit: DiaryEntry.() -> DiaryEntry
    ) {
        if (uiState.value.isDeleting || uiState.value.navigateUp) return
        _uiState.update { state ->
            val entry = state.entry ?: return@update state
            state.copy(entry = entry.edit())
        }
        autoSaveJob?.cancel()
        autoSaveJob = applicationScope.launch(exceptionHandler) {
            delay(autoSaveDelayMillis)
            saveMutex.withLock { saveEntry() }
        }
    }

    private suspend fun saveNow() {
        autoSaveJob?.cancel()
        saveMutex.withLock { saveEntry() }
    }

    private suspend fun saveEntry() = withContext(NonCancellable) {
        if (uiState.value.isDeleting || uiState.value.navigateUp) return@withContext
        val entry = uiState.value.entry ?: return@withContext
        val previousEntry = savedEntry
        if (previousEntry == null) {
            if (entry.title.isBlank() && entry.content.isBlank()) return@withContext
        } else if (!entryChanged(previousEntry, entry)) {
            return@withContext
        }

        val entryToSave = entry.copy(updatedDate = now())
        if (previousEntry == null) addEntry(entryToSave) else updateEntry(entryToSave)
        savedEntry = entryToSave
        _uiState.update { state ->
            state.copy(
                entry = state.entry?.copy(updatedDate = entryToSave.updatedDate),
                isSaved = true
            )
        }
    }

    private fun deleteCurrentEntry() {
        if (uiState.value.isDeleting || !uiState.value.isSaved || uiState.value.navigateUp) return
        _uiState.update { it.copy(isDeleting = true) }
        autoSaveJob?.cancel()
        applicationScope.launch(exceptionHandler) {
            try {
                saveMutex.withLock {
                    val entry = savedEntry ?: return@withLock
                    withContext(NonCancellable) {
                        deleteEntry(entry)
                        _uiState.update { it.copy(navigateUp = true) }
                    }
                }
            } finally {
                _uiState.update { it.copy(isDeleting = false) }
            }
        }
    }

    private fun entryChanged(entry: DiaryEntry, newEntry: DiaryEntry): Boolean {
        return entry.title != newEntry.title ||
                entry.content != newEntry.content ||
                entry.mood != newEntry.mood ||
                entry.createdDate != newEntry.createdDate
    }

    data class UiState(
        val entry: DiaryEntry? = null,
        val isSaved: Boolean = false,
        val isDeleting: Boolean = false,
        val navigateUp: Boolean = false,
        val readingMode: Boolean = false,
        val snackbarHostState: SnackbarHostState = SnackbarHostState()
    )
}
