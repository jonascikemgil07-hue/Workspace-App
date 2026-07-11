package com.example.workspace.feature.ai

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.workspace.core.model.AiChat
import com.example.workspace.core.model.AiMessage
import com.example.workspace.core.model.AiProgressStage
import com.example.workspace.core.model.AiProposedChange
import com.example.workspace.core.model.GeminiModel
import com.example.workspace.core.model.Page
import com.example.workspace.core.model.WorkspaceAiProposal
import com.example.workspace.data.AiRepository
import com.example.workspace.data.AiRequestResult
import com.example.workspace.data.WorkspaceAiActionResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AiUiState(
    val input: String = "",
    val chats: List<AiChat> = emptyList(),
    val selectedChatId: String? = null,
    val messages: List<AiMessage> = emptyList(),
    val proposals: List<WorkspaceAiProposal> = emptyList(),
    val contextPages: List<Page> = emptyList(),
    val selectedContextPageIds: List<String> = emptyList(),
    val isLoading: Boolean = false,
    val progressStage: AiProgressStage? = null,
    val proposalActionIds: Set<String> = emptySet(),
    val errorMessage: String? = null,
    val hasApiKey: Boolean = false,
    val aiModel: GeminiModel = GeminiModel.Flash,
    val reduceMotion: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class AiViewModel(
    private val repository: AiRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(AiUiState(hasApiKey = repository.hasApiKey()))
    val uiState: StateFlow<AiUiState> = _uiState

    private var requestJob: Job? = null
    private var chatCreationJob: Job? = null
    private var bootstrapChatJob: Job? = null

    init {
        viewModelScope.launch {
            repository.chats.collect { chats ->
                _uiState.update {
                    val selected = it.selectedChatId
                        ?.takeIf { chatId -> chats.any { chat -> chat.id == chatId } }
                        ?: chats.firstOrNull()?.id
                    it.copy(
                        chats = chats,
                        selectedChatId = selected,
                        hasApiKey = repository.hasApiKey(),
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.aiModel.collect { model ->
                _uiState.update { it.copy(aiModel = model) }
            }
        }
        viewModelScope.launch {
            repository.reduceMotion.collect { reduceMotion ->
                _uiState.update { it.copy(reduceMotion = reduceMotion) }
            }
        }
        viewModelScope.launch {
            repository.contextPages.collect { pages ->
                _uiState.update { state ->
                    state.copy(
                        contextPages = pages,
                        selectedContextPageIds = state.selectedContextPageIds.filter { pageId ->
                            pages.any { page -> page.id == pageId }
                        },
                    )
                }
            }
        }
        viewModelScope.launch {
            _uiState
                .map { it.selectedChatId }
                .distinctUntilChanged()
                .flatMapLatest { chatId -> chatId?.let(repository::observeMessages) ?: flowOf(emptyList()) }
                .collect { messages ->
                _uiState.update { it.copy(messages = messages) }
            }
        }
        viewModelScope.launch {
            _uiState
                .map { it.selectedChatId }
                .distinctUntilChanged()
                .flatMapLatest { chatId -> chatId?.let(repository::observeWorkspaceProposals) ?: flowOf(emptyList()) }
                .collect { proposals ->
                    _uiState.update { it.copy(proposals = proposals) }
                }
        }
        bootstrapChatJob = viewModelScope.launch {
            val chatId = repository.getOrCreateMostRecentChat()
            _uiState.update { state ->
                if (state.selectedChatId == null) state.copy(selectedChatId = chatId) else state
            }
        }
    }

    fun updateInput(value: String) {
        _uiState.update { it.copy(input = value, errorMessage = null) }
    }

    fun selectAiModel(model: GeminiModel) {
        if (_uiState.value.isLoading || _uiState.value.aiModel == model) return
        _uiState.update { it.copy(aiModel = model) }
        viewModelScope.launch {
            repository.updateAiModel(model)
        }
    }

    fun setEntryContext(pageId: String?) {
        if (pageId == null) return
        _uiState.update { state ->
            state.copy(
                selectedContextPageIds = (state.selectedContextPageIds + pageId).distinct(),
                errorMessage = null,
            )
        }
    }

    fun toggleContextPage(pageId: String) {
        _uiState.update { state ->
            val selected = if (pageId in state.selectedContextPageIds) {
                state.selectedContextPageIds - pageId
            } else {
                (state.selectedContextPageIds + pageId).distinct()
            }
            state.copy(
                selectedContextPageIds = selected,
                errorMessage = null,
            )
        }
    }

    fun clearSelectedContext() {
        _uiState.update {
            it.copy(
                selectedContextPageIds = emptyList(),
                errorMessage = null,
            )
        }
    }

    fun send() {
        val state = _uiState.value
        val text = state.input.trim()
        if (text.isBlank() || state.isLoading) return
        val chatId = state.selectedChatId ?: return
        if (!repository.hasApiKey()) {
            _uiState.update {
                it.copy(
                    hasApiKey = false,
                    errorMessage = "Hinterlege unter Einstellungen > KI zuerst deinen API-Key. Deine Frage bleibt hier stehen.",
                )
            }
            return
        }
        _uiState.update {
            it.copy(
                input = "",
                isLoading = true,
                progressStage = AiProgressStage.Analyzing,
                errorMessage = null,
                hasApiKey = repository.hasApiKey(),
            )
        }
        requestJob = viewModelScope.launch {
            when (val result = repository.ask(
                chatId = chatId,
                question = text,
                selectedPageIds = state.selectedContextPageIds,
                model = state.aiModel,
                onProgress = { stage -> _uiState.update { it.copy(progressStage = stage) } },
            )) {
                is AiRequestResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            progressStage = null,
                            hasApiKey = repository.hasApiKey(),
                        )
                    }
                }
                is AiRequestResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            progressStage = null,
                            errorMessage = result.message,
                            hasApiKey = repository.hasApiKey(),
                        )
                    }
                }
            }
        }
    }

    fun cancel() {
        requestJob?.cancel()
        _uiState.update { it.copy(isLoading = false, progressStage = null, errorMessage = "Anfrage abgebrochen.") }
    }

    fun cancelForNavigation() {
        if (requestJob?.isActive != true) return
        requestJob?.cancel()
        _uiState.update { it.copy(isLoading = false, progressStage = null, errorMessage = null) }
    }

    fun applyProposal(proposalId: String) = runProposalAction(proposalId) {
        repository.applyWorkspaceProposal(proposalId)
    }

    fun rejectProposal(proposalId: String) = runProposalAction(proposalId) {
        repository.rejectWorkspaceProposal(proposalId)
    }

    fun undoProposal(proposalId: String) = runProposalAction(proposalId) {
        repository.undoWorkspaceProposal(proposalId)
    }

    fun updateProposal(
        proposalId: String,
        title: String,
        preview: String,
        changes: List<AiProposedChange>,
    ) = runProposalAction(proposalId) {
        repository.updateWorkspaceProposalDraft(proposalId, title, preview, changes)
    }

    private fun runProposalAction(
        proposalId: String,
        action: suspend () -> WorkspaceAiActionResult,
    ) {
        if (proposalId in _uiState.value.proposalActionIds) return
        _uiState.update { it.copy(proposalActionIds = it.proposalActionIds + proposalId, errorMessage = null) }
        viewModelScope.launch {
            val result = withContext(NonCancellable) {
                runCatching { action() }.getOrElse {
                    WorkspaceAiActionResult.Error("Die Aktion konnte nicht abgeschlossen werden. Versuch es noch einmal.")
                }
            }
            _uiState.update { state ->
                state.copy(
                    proposalActionIds = state.proposalActionIds - proposalId,
                    errorMessage = (result as? WorkspaceAiActionResult.Error)?.message,
                )
            }
        }
    }

    fun selectChat(chatId: String) {
        if (_uiState.value.isLoading) return
        _uiState.update { it.copy(selectedChatId = chatId, errorMessage = null) }
    }

    fun createChatIfIdle(onCreated: () -> Unit = {}) {
        if (_uiState.value.isLoading || chatCreationJob?.isActive == true) return
        bootstrapChatJob?.cancel()
        chatCreationJob = viewModelScope.launch {
            val chatId = repository.createChat()
            _uiState.update { it.copy(selectedChatId = chatId, input = "", errorMessage = null) }
            onCreated()
        }
    }

    fun renameSelectedChat(title: String) {
        val chatId = _uiState.value.selectedChatId ?: return
        renameChat(chatId, title)
    }

    fun renameChat(chatId: String, title: String) {
        viewModelScope.launch {
            repository.renameChat(chatId, title)
        }
    }

    fun deleteChat(chatId: String) {
        if (_uiState.value.isLoading && _uiState.value.selectedChatId == chatId) return
        viewModelScope.launch {
            repository.deleteChat(chatId)
            _uiState.update {
                val nextSelected = if (it.selectedChatId == chatId) {
                    it.chats.firstOrNull { chat -> chat.id != chatId }?.id
                } else {
                    it.selectedChatId
                }
                it.copy(
                    selectedChatId = nextSelected,
                    input = if (it.selectedChatId == chatId) "" else it.input,
                    errorMessage = null,
                )
            }
        }
    }

    class Factory(
        private val repository: AiRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AiViewModel(repository) as T
        }
    }
}
