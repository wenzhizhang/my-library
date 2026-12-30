package top.dingfengbo.mylibrary.ui.books

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import top.dingfengbo.mylibrary.R
import top.dingfengbo.mylibrary.data.AssistantRepository
import top.dingfengbo.mylibrary.data.LibraryEvents
import top.dingfengbo.mylibrary.data.model.AssistantActionsRequestDto
import top.dingfengbo.mylibrary.data.model.AssistantBookRef
import top.dingfengbo.mylibrary.data.model.AssistantCommitOutcome
import top.dingfengbo.mylibrary.data.model.AssistantDraft
import top.dingfengbo.mylibrary.data.model.parseAssistantDraft

sealed interface BatchScanFeedback {
    data class Saved(val title: String) : BatchScanFeedback
    data class Updated(val title: String) : BatchScanFeedback
    data class Added(val title: String) : BatchScanFeedback
    data class Skipped(val title: String) : BatchScanFeedback
    data class Failed(
        val fallbackRes: Int = R.string.error_unknown,
        val detail: String? = null,
        val error: Throwable? = null,
    ) : BatchScanFeedback
}

data class BatchDuplicate(
    val draft: AssistantDraft,
    val existingTitle: String,
    val isbn: String,
)

data class IsbnBatchScanUiState(
    val busy: Boolean = false,
    val duplicate: BatchDuplicate? = null,
    val feedback: BatchScanFeedback? = null,
) {
    val scanningEnabled: Boolean get() = !busy && duplicate == null
}

private enum class CommitKind { Saved, Updated, Added }

private enum class DuplicateChoice(val wire: String) {
    Update("update"),
    Add("add"),
}

// The assistant backend parses the Chinese action words ("录入 <isbn>") from this message, so the
// wire prompt is a protocol constant rather than localizable UI copy.
private const val EntryPromptPrefix = "录入 "

class IsbnBatchScanViewModel(
    private val assistant: AssistantRepository,
    private val libraryEvents: LibraryEvents,
) : ViewModel() {
    private val _ui = MutableStateFlow(IsbnBatchScanUiState())
    val ui: StateFlow<IsbnBatchScanUiState> = _ui.asStateFlow()

    fun onCode(isbn: String) {
        val code = isbn.trim()
        if (code.isEmpty() || !_ui.value.scanningEnabled) return
        _ui.update { it.copy(busy = true, feedback = null) }
        viewModelScope.launch {
            val result = assistant.actions(AssistantActionsRequestDto(message = "$EntryPromptPrefix$code"))
            val response = result.getOrNull()
            if (response == null) {
                fail(result.exceptionOrNull())
                return@launch
            }
            val raw = response.draft ?: response.drafts?.firstOrNull()
            val draft = raw?.let { runCatching { parseAssistantDraft(it) }.getOrNull() }
            if (response.intent != "create_book" || draft == null) {
                _ui.update {
                    it.copy(
                        busy = false,
                        feedback = BatchScanFeedback.Failed(
                            fallbackRes = R.string.scan_batch_lookup_failed,
                            detail = response.message.takeIf { message -> message.isNotBlank() },
                        ),
                    )
                }
                return@launch
            }
            val existing = draft.existing
            if (existing != null) {
                _ui.update {
                    it.copy(
                        busy = false,
                        duplicate = BatchDuplicate(
                            draft = draft,
                            existingTitle = existing.titleOr(code),
                            isbn = code,
                        ),
                    )
                }
                return@launch
            }
            if (!draft.hasTitle) {
                _ui.update {
                    it.copy(
                        busy = false,
                        feedback = BatchScanFeedback.Failed(
                            fallbackRes = R.string.scan_batch_lookup_failed,
                        ),
                    )
                }
                return@launch
            }
            commit(
                draft = draft,
                isbn = code,
                duplicateChoice = null,
                title = draft.displayTitle.ifBlank { code },
                kind = CommitKind.Saved,
            )
        }
    }

    fun skipDuplicate() {
        val state = _ui.value
        val duplicate = state.duplicate ?: return
        if (state.busy) return
        _ui.update {
            it.copy(
                duplicate = null,
                feedback = BatchScanFeedback.Skipped(duplicate.existingTitle),
            )
        }
    }

    fun updateDuplicate() = resolveDuplicate(DuplicateChoice.Update, CommitKind.Updated)

    fun addDuplicate() = resolveDuplicate(DuplicateChoice.Add, CommitKind.Added)

    private fun resolveDuplicate(choice: DuplicateChoice, kind: CommitKind) {
        val state = _ui.value
        val duplicate = state.duplicate ?: return
        if (state.busy) return
        val title =
            duplicate.draft.displayTitle.ifBlank { duplicate.existingTitle }
        _ui.update { it.copy(busy = true, duplicate = null, feedback = null) }
        viewModelScope.launch {
            commit(
                draft = duplicate.draft,
                isbn = duplicate.isbn,
                duplicateChoice = choice.wire,
                title = title,
                kind = kind,
            )
        }
    }

    private suspend fun commit(
        draft: AssistantDraft,
        isbn: String,
        duplicateChoice: String?,
        title: String,
        kind: CommitKind,
    ) {
        val result = assistant.commit(draft.raw, duplicateChoice)
        val outcome = result.getOrNull()
        if (outcome == null) {
            fail(result.exceptionOrNull())
            return
        }
        when (outcome) {
            is AssistantCommitOutcome.Committed -> {
                libraryEvents.bump()
                _ui.update {
                    it.copy(
                        busy = false,
                        duplicate = null,
                        feedback = when (kind) {
                            CommitKind.Saved -> BatchScanFeedback.Saved(title)
                            CommitKind.Updated -> BatchScanFeedback.Updated(title)
                            CommitKind.Added -> BatchScanFeedback.Added(title)
                        },
                    )
                }
            }
            is AssistantCommitOutcome.DuplicateIsbn -> {
                _ui.update {
                    it.copy(
                        busy = false,
                        duplicate = BatchDuplicate(
                            draft = draft,
                            existingTitle = outcome.existing?.titleOr(isbn) ?: title,
                            isbn = isbn,
                        ),
                    )
                }
            }
            is AssistantCommitOutcome.Stale -> {
                _ui.update {
                    it.copy(
                        busy = false,
                        duplicate = null,
                        feedback = BatchScanFeedback.Failed(detail = outcome.message),
                    )
                }
            }
        }
    }

    private fun fail(throwable: Throwable?) {
        _ui.update {
            it.copy(
                busy = false,
                duplicate = null,
                feedback = BatchScanFeedback.Failed(error = throwable),
            )
        }
    }
}

private fun AssistantBookRef.titleOr(fallback: String): String =
    titleCn?.trim().orEmpty().ifBlank { title.trim() }.ifBlank { fallback }
