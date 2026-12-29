package top.dingfengbo.mylibrary.ui.assistant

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
import top.dingfengbo.mylibrary.data.model.AssistantBook
import top.dingfengbo.mylibrary.data.model.AssistantCandidate
import top.dingfengbo.mylibrary.data.model.AssistantCommitOutcome
import top.dingfengbo.mylibrary.data.model.AssistantDraft
import top.dingfengbo.mylibrary.data.model.AssistantMessage
import top.dingfengbo.mylibrary.data.model.AssistantPageContext
import top.dingfengbo.mylibrary.data.model.AssistantRole
import top.dingfengbo.mylibrary.data.model.LocalizedText
import top.dingfengbo.mylibrary.data.model.RagAnswerRequestDto
import top.dingfengbo.mylibrary.data.model.RagTurnDto
import top.dingfengbo.mylibrary.data.model.editField
import top.dingfengbo.mylibrary.data.model.looksLikeAction
import top.dingfengbo.mylibrary.data.model.parseAssistantDraft
import top.dingfengbo.mylibrary.data.model.parseStatsTable
import top.dingfengbo.mylibrary.data.net.ApiErrors

data class AssistantUiState(
    val messages: List<AssistantMessage> = emptyList(),
    val loading: Boolean = false,
    val draft: AssistantDraft? = null,
    val draftQueue: List<AssistantDraft> = emptyList(),
    val candidates: List<AssistantCandidate> = emptyList(),
    val committing: Boolean = false,
    val input: String = "",
    val quotedBook: AssistantBook? = null,
    val pageContext: AssistantPageContext? = null,
    /** True until the first question of a conversation has been sent. */
    val pageContextPending: Boolean = false,
    val draftSheetOpen: Boolean = false,
) {
    val canSend: Boolean get() = input.isNotBlank() && !loading
}

/**
 * Client-side conversation state for the assistant, ported from the web panel's
 * `useAssistantChat`: it routes action-like turns to `/assistant/actions`, everything else to
 * `/rag/answer`, and keeps the draft until the user confirms it.
 */
class AssistantViewModel(
    private val repository: AssistantRepository,
    private val libraryEvents: LibraryEvents,
    pageContext: AssistantPageContext? = null,
) : ViewModel() {

    private val _ui =
        MutableStateFlow(
            AssistantUiState(
                pageContext = pageContext,
                pageContextPending = pageContext != null,
            )
        )
    val ui: StateFlow<AssistantUiState> = _ui.asStateFlow()

    fun onInputChange(value: String) = _ui.update { it.copy(input = value) }

    /** Mirrors the web panel: a new detail page starts a fresh one-question context window. */
    fun updatePageContext(context: AssistantPageContext?) {
        _ui.update { state ->
            if (state.pageContext == context) state
            else state.copy(pageContext = context, pageContextPending = context != null)
        }
    }

    fun quoteBook(book: AssistantBook) = _ui.update { it.copy(quotedBook = book) }

    fun clearQuote() = _ui.update { it.copy(quotedBook = null) }

    fun setDraftSheetOpen(open: Boolean) = _ui.update { it.copy(draftSheetOpen = open && it.draft != null) }

    fun submit(queryOverride: String? = null) {
        val state = _ui.value
        val query = (queryOverride ?: state.input).trim()
        if (query.isEmpty() || state.loading) return
        val focusBookId = state.quotedBook?.bookId
        _ui.update { it.copy(input = "", quotedBook = null) }
        viewModelScope.launch { send(query, focusBookId) }
    }

    private suspend fun send(query: String, focusBookId: Int?) {
        val snapshot = _ui.value
        val actionLike = snapshot.draft != null || looksLikeAction(query, focusBookId)
        val pendingContext = snapshot.pageContext?.takeIf { snapshot.pageContextPending }
        if (pendingContext != null) _ui.update { it.copy(pageContextPending = false) }

        if (actionLike) {
            _ui.update { it.copy(loading = true) }
            val result =
                repository.actions(
                    AssistantActionsRequestDto(
                        message = query,
                        draft = snapshot.draft?.raw,
                        focusBookId = focusBookId,
                        pageContext = pendingContext,
                    )
                )
            val response = result.getOrNull()
            if (response == null) {
                val httpCode = result.exceptionOrNull()?.let { ApiErrors.map(it).httpCode }
                val failure =
                    if (httpCode == 401) {
                        localMessage(R.string.assistant_action_login_required, action = true)
                    } else {
                        localMessage(R.string.assistant_draft_failed, action = true, error = true)
                    }
                _ui.update { it.copy(messages = it.messages + failure, loading = false) }
                return
            }
            if (response.intent != "none") {
                val appended = mutableListOf<AssistantMessage>()
                appended.add(AssistantMessage(role = AssistantRole.User, text = query, action = true))
                if (response.intent == "revise_draft") {
                    appended.add(localMessage(R.string.assistant_draft_updated, action = true))
                } else if (response.message.isNotBlank() && response.drafts == null) {
                    appended.add(AssistantMessage(role = AssistantRole.Assistant, text = response.message, action = true))
                }
                if (response.drafts != null) {
                    val drafts = response.drafts.map { parseAssistantDraft(it) }
                    if (drafts.size > 1) {
                        appended.add(localMessage(R.string.assistant_batch_drafts, drafts.size, action = true))
                    }
                    _ui.update {
                        it.copy(
                            messages = it.messages + appended,
                            draft = drafts.firstOrNull(),
                            draftQueue = drafts.drop(1),
                            draftSheetOpen = drafts.isNotEmpty(),
                            candidates = emptyList(),
                            loading = false,
                        )
                    }
                } else {
                    val draft = response.draft?.let { parseAssistantDraft(it) }
                    _ui.update {
                        it.copy(
                            messages = it.messages + appended,
                            draft = draft,
                            draftQueue = emptyList(),
                            draftSheetOpen = draft != null,
                            candidates = response.candidates.map { candidate -> candidate.toModel() },
                            loading = false,
                        )
                    }
                }
                return
            }
        }

        val current = _ui.value
        val history = buildAssistantHistory(current.messages)
        val seenBookIds = current.messages.flatMap { it.books }.map { it.bookId }.distinct()
        _ui.update {
            it.copy(
                messages = it.messages + AssistantMessage(role = AssistantRole.User, text = query),
                loading = true,
            )
        }
        val result =
            repository.answer(
                RagAnswerRequestDto(
                    query = query,
                    topK = 5,
                    history = history,
                    seenBookIds = seenBookIds,
                    focusBookId = focusBookId,
                    pageContext = pendingContext,
                )
            )
        result
            .onSuccess { data ->
                val sources = data.sources.map { it.toModel() }
                val more = data.more.map { it.toModel() }
                val isMore = more.isNotEmpty()
                val message =
                    AssistantMessage(
                        role = AssistantRole.Assistant,
                        text = data.answer,
                        localText =
                            if (data.noAnswer) {
                                LocalizedText(
                                    if (data.reason == "no_more") R.string.assistant_no_more
                                    else R.string.assistant_no_answer
                                )
                            } else {
                                null
                            },
                        books = if (isMore) more else sources,
                        isMore = isMore,
                        focused = focusBookId != null || data.scope == "book",
                        scope = data.scope.orEmpty(),
                        hasMore = data.hasMore,
                        noAnswer = data.noAnswer,
                        rewritten = data.rewrittenQuery,
                        statsTable = parseStatsTable(data.stats),
                    )
                _ui.update { it.copy(messages = it.messages + message, loading = false) }
            }
            .onFailure { throwable ->
                val api = ApiErrors.map(throwable)
                val res =
                    if (api.httpCode == 503) R.string.assistant_error_unavailable
                    else R.string.assistant_error_network
                val failure = AssistantMessage(role = AssistantRole.Assistant, localText = LocalizedText(res), error = true)
                _ui.update { it.copy(messages = it.messages + failure, loading = false) }
            }
    }

    fun updateDraftField(field: String, value: String) {
        _ui.update { state ->
            val draft = state.draft ?: return@update state
            if (state.committing) state else state.copy(draft = draft.editField(field, value))
        }
    }

    fun commitDraft(duplicateChoice: String? = null) {
        val state = _ui.value
        val draft = state.draft ?: return
        if (state.committing) return
        viewModelScope.launch {
            _ui.update { it.copy(committing = true) }
            val title = draft.displayTitle
            val result = repository.commit(draft.raw, duplicateChoice)
            val outcome = result.getOrNull()
            if (outcome == null) {
                val api = result.exceptionOrNull()?.let { ApiErrors.map(it) }
                val detail = api?.detail?.takeIf { it.isNotBlank() }
                when {
                    api?.httpCode == 401 ->
                        append(localMessage(R.string.assistant_action_login_required, action = true))
                    detail != null ->
                        append(AssistantMessage(role = AssistantRole.Assistant, text = detail, error = true))
                    else ->
                        append(localMessage(R.string.assistant_draft_failed, error = true))
                }
                _ui.update { it.copy(committing = false) }
                return@launch
            }
            when (outcome) {
                is AssistantCommitOutcome.Stale -> {
                    if (draft.bookId != null) {
                        val refreshed =
                            repository.actions(
                                AssistantActionsRequestDto(
                                    action = "refresh_draft",
                                    draft = draft.raw,
                                    focusBookId = draft.bookId,
                                )
                            )
                        if (refreshed.isSuccess) {
                            val data = refreshed.getOrThrow()
                            val newDraft = data.draft?.let { parseAssistantDraft(it) }
                            _ui.update {
                                it.copy(
                                    draft = newDraft,
                                    draftSheetOpen = newDraft != null,
                                    candidates = data.candidates.map { candidate -> candidate.toModel() },
                                    committing = false,
                                )
                            }
                            append(localMessage(R.string.assistant_draft_refreshed, action = true))
                            return@launch
                        }
                    }
                    val message = outcome.message?.takeIf { it.isNotBlank() }
                    if (message != null) {
                        append(AssistantMessage(role = AssistantRole.Assistant, text = message, error = true))
                    } else {
                        append(localMessage(R.string.assistant_draft_failed, error = true))
                    }
                    _ui.update { it.copy(committing = false) }
                }
                is AssistantCommitOutcome.DuplicateIsbn -> {
                    val message = outcome.message?.takeIf { it.isNotBlank() }
                    if (message != null) {
                        append(AssistantMessage(role = AssistantRole.Assistant, text = message, error = true))
                    } else {
                        append(localMessage(R.string.assistant_draft_failed, error = true))
                    }
                    _ui.update { it.copy(committing = false) }
                }
                is AssistantCommitOutcome.Committed -> {
                    val remaining = state.draftQueue
                    _ui.update {
                        it.copy(
                            draft = remaining.firstOrNull(),
                            draftQueue = remaining.drop(1),
                            draftSheetOpen = remaining.isNotEmpty(),
                            candidates = emptyList(),
                        )
                    }
                    if (outcome.status == "abandoned") {
                        append(localMessage(R.string.assistant_draft_abandoned))
                    } else {
                        val res =
                            if (outcome.status == "updated") R.string.assistant_book_updated
                            else R.string.assistant_book_created
                        append(localMessage(res, title))
                        libraryEvents.bump()
                    }
                    if (remaining.isNotEmpty()) {
                        append(localMessage(R.string.assistant_batch_progress, title, remaining.size, action = true))
                    }
                    _ui.update { it.copy(committing = false) }
                }
            }
        }
    }

    fun cancelDraft() =
        _ui.update {
            it.copy(
                draft = null,
                draftQueue = emptyList(),
                candidates = emptyList(),
                draftSheetOpen = false,
            )
        }

    fun fillMissing() {
        val state = _ui.value
        val bookId = state.draft?.bookId ?: return
        if (state.loading) return
        viewModelScope.launch { runBookAction("fill_missing", bookId) }
    }

    fun chooseCandidate(bookId: Int) {
        if (_ui.value.loading) return
        viewModelScope.launch { runBookAction("edit_book", bookId) }
    }

    private suspend fun runBookAction(action: String, bookId: Int) {
        _ui.update { it.copy(loading = true) }
        repository
            .actions(AssistantActionsRequestDto(action = action, focusBookId = bookId))
            .onSuccess { data ->
                val draft = data.draft?.let { parseAssistantDraft(it) }
                _ui.update {
                    it.copy(
                        draft = draft,
                        draftSheetOpen = draft != null,
                        candidates = data.candidates.map { candidate -> candidate.toModel() },
                        loading = false,
                    )
                }
                val message = draft?.message.orEmpty()
                if (message.isNotBlank()) {
                    append(AssistantMessage(role = AssistantRole.Assistant, text = message, action = true))
                }
            }
            .onFailure {
                append(localMessage(R.string.assistant_draft_failed, error = true))
                _ui.update { it.copy(loading = false) }
            }
    }

    fun reset() =
        _ui.update {
            it.copy(
                messages = emptyList(),
                loading = false,
                draft = null,
                draftQueue = emptyList(),
                candidates = emptyList(),
                committing = false,
                input = "",
                quotedBook = null,
                pageContextPending = it.pageContext != null,
                draftSheetOpen = false,
            )
        }

    private fun append(vararg messages: AssistantMessage) =
        _ui.update { it.copy(messages = it.messages + messages) }

    private fun localMessage(
        res: Int,
        vararg args: Any,
        action: Boolean = false,
        error: Boolean = false,
    ): AssistantMessage =
        AssistantMessage(
            role = AssistantRole.Assistant,
            localText = LocalizedText(res, args.toList()),
            action = action,
            error = error,
        )
}

/**
 * Turns the rendered conversation into RAG history: action turns are ignored, and failed or
 * empty answers drop their question too so the rewriter never sees a dangling user turn.
 */
internal fun buildAssistantHistory(messages: List<AssistantMessage>): List<RagTurnDto> {
    val history = mutableListOf<RagTurnDto>()
    for (message in messages) {
        if (message.action) continue
        when (message.role) {
            AssistantRole.User ->
                history.add(RagTurnDto(role = "user", content = message.text.take(MAX_HISTORY_TURN_CHARS)))
            AssistantRole.Assistant -> {
                if (!message.error && !message.noAnswer && message.text.isNotEmpty()) {
                    history.add(
                        RagTurnDto(role = "assistant", content = message.text.take(MAX_HISTORY_TURN_CHARS))
                    )
                } else if (history.isNotEmpty()) {
                    history.removeAt(history.lastIndex)
                }
            }
        }
    }
    return history.takeLast(MAX_HISTORY_MESSAGES)
}

private const val MAX_HISTORY_MESSAGES = 40
private const val MAX_HISTORY_TURN_CHARS = 4000
