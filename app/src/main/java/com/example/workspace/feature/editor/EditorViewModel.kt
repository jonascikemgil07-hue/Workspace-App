package com.example.workspace.feature.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.workspace.core.model.AiActionType
import com.example.workspace.core.model.AiChangeProposal
import com.example.workspace.core.model.Block
import com.example.workspace.core.model.BlockType
import com.example.workspace.core.model.DatabaseItemDetail
import com.example.workspace.core.model.DatabasePagePanel
import com.example.workspace.core.model.Page
import com.example.workspace.data.AiProposalResult
import com.example.workspace.data.AiRepository
import com.example.workspace.data.WorkspaceRepository
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EditorUiState(
    val page: Page? = null,
    val blocks: List<Block> = emptyList(),
    val breadcrumb: List<String> = listOf("Privat"),
    val databaseItem: DatabaseItemDetail? = null,
    val databasePanel: DatabasePagePanel? = null,
    val aiProposal: AiChangeProposal? = null,
    val aiError: String? = null,
    val isAiWorking: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val isSaving: Boolean = false,
    val isFavorite: Boolean = false,
)

private data class EditorCoreState(
    val page: Page? = null,
    val blocks: List<Block> = emptyList(),
    val breadcrumb: List<String> = listOf("Privat"),
    val databaseItem: DatabaseItemDetail? = null,
    val isFavorite: Boolean = false,
)

private data class EditorTransientState(
    val aiProposal: AiChangeProposal? = null,
    val aiError: String? = null,
    val isAiWorking: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val isSaving: Boolean = false,
)

private data class EditorUndoChange(
    val pageId: String,
    val blockId: String?,
    val insertedBlockId: String?,
    val insertedType: BlockType?,
    val before: String,
    val after: String,
)

@OptIn(FlowPreview::class)
class EditorViewModel(
    private val pageId: String,
    private val repository: WorkspaceRepository,
    private val aiRepository: AiRepository,
) : ViewModel() {
    private val transientState = MutableStateFlow(EditorTransientState())
    private val undoStack = ArrayDeque<EditorUndoChange>()
    private val redoStack = ArrayDeque<EditorUndoChange>()

    // Coalesces the page's updatedAt refresh so fast typing doesn't re-touch (and
    // re-query every page) on every keystroke; the latest edit wins after a short pause.
    private val touchRequests = MutableSharedFlow<Unit>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    private val completedWrites = MutableSharedFlow<Unit>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    init {
        viewModelScope.launch {
            touchRequests.debounce(600).collect {
                repository.touchPage(pageId)
            }
        }
        viewModelScope.launch {
            completedWrites.debounce(360).collect {
                transientState.update { it.copy(isSaving = false) }
            }
        }
    }

    private fun requestTouch() {
        touchRequests.tryEmit(Unit)
    }

    private val coreState: Flow<EditorCoreState> = combine(
        repository.observePage(pageId),
        repository.observeBlocks(pageId),
        repository.observePages(),
        repository.observeDatabaseItemForPage(pageId),
        repository.observeFavoriteIds(),
    ) { page, blocks, pages, databaseItem, favoriteIds ->
        EditorCoreState(
            page = page,
            blocks = blocks,
            breadcrumb = buildBreadcrumb(page, pages),
            databaseItem = databaseItem,
            isFavorite = pageId in favoriteIds,
        )
    }

    val uiState: StateFlow<EditorUiState> = combine(
        coreState,
        repository.observeDatabasePanelForPage(pageId),
        transientState,
    ) { core, databasePanel, transient ->
        EditorUiState(
            page = core.page,
            blocks = core.blocks,
            breadcrumb = core.breadcrumb,
            databaseItem = core.databaseItem,
            databasePanel = databasePanel,
            aiProposal = transient.aiProposal,
            aiError = transient.aiError,
            isAiWorking = transient.isAiWorking,
            canUndo = transient.canUndo,
            canRedo = transient.canRedo,
            isSaving = transient.isSaving,
            isFavorite = core.isFavorite,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = EditorUiState(),
    )

    fun markOpened() {
        viewModelScope.launch {
            repository.openPage(pageId)
        }
    }

    fun updateTitle(title: String) {
        launchPersistedChange {
            repository.updatePageTitle(pageId, title)
        }
    }

    private fun updateBlockContentInternal(blockId: String, content: String) {
        launchPersistedChange {
            repository.updateBlockContent(blockId, content)
            requestTouch()
        }
    }

    fun addBlock(type: BlockType) {
        launchPersistedChange {
            repository.addBlock(pageId, type)
        }
    }

    fun addBlockAfter(afterBlockId: String?, type: BlockType) {
        launchPersistedChange {
            repository.addBlockAfter(pageId, afterBlockId, type)
        }
    }

    fun updateBlockContent(blockId: String, content: String) {
        updateBlockContentInternal(blockId, content)
    }

    fun updateBlockChecked(blockId: String, checked: Boolean) {
        launchPersistedChange {
            repository.updateBlockChecked(blockId, checked)
        }
    }

    fun replaceBlockType(blockId: String, type: BlockType) {
        launchPersistedChange {
            repository.updateBlockType(blockId, type)
            repository.updateBlockContent(blockId, "")
        }
    }

    fun duplicateBlock(blockId: String) {
        launchPersistedChange {
            repository.duplicateBlock(blockId)
        }
    }

    fun moveBlock(blockId: String, direction: Int) {
        launchPersistedChange {
            repository.moveBlock(blockId, direction)
        }
    }

    fun deleteBlock(blockId: String) {
        launchPersistedChange {
            repository.deleteBlock(blockId)
        }
    }

    fun duplicatePage(onCreated: (String) -> Unit) {
        viewModelScope.launch {
            repository.duplicatePage(pageId)?.let(onCreated)
        }
    }

    fun toggleFavorite() {
        viewModelScope.launch {
            repository.toggleFavorite(pageId)
        }
    }

    fun deletePage(onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.softDeletePage(pageId)
            onDeleted()
        }
    }

    fun updatePropertyValue(itemId: String, propertyId: String, value: String) {
        launchPersistedChange {
            repository.updatePropertyValue(itemId, propertyId, value)
        }
    }

    fun updatePropertyChecked(itemId: String, propertyId: String, checked: Boolean) {
        launchPersistedChange {
            repository.updatePropertyValue(itemId, propertyId, null, checked = checked)
        }
    }

    // Aufgaben-Panel (nur für Seiten, die eine Datenbank tragen, z. B. Aufgaben-Datenbank).
    fun quickAddTask(title: String) {
        val databaseId = uiState.value.databasePanel?.database?.id ?: return
        val trimmed = title.trim()
        if (trimmed.isBlank()) return
        launchPersistedChange {
            repository.createDatabaseItem(databaseId, trimmed)
        }
    }

    fun toggleTaskChecked(itemId: String, checked: Boolean) {
        launchPersistedChange {
            repository.updateItemChecked(itemId, checked)
        }
    }

    fun cycleTaskStatus(itemId: String) {
        launchPersistedChange {
            repository.cycleItemStatus(itemId)
        }
    }

    fun cycleTaskPriority(itemId: String) {
        launchPersistedChange {
            repository.cycleItemPriority(itemId)
        }
    }

    fun requestAiPageAction(actionType: AiActionType) {
        viewModelScope.launch {
            transientState.update { it.copy(isAiWorking = true, aiError = null, aiProposal = null) }
            when (val result = aiRepository.proposePageAction(pageId, actionType)) {
                is AiProposalResult.Success -> transientState.update {
                    it.copy(isAiWorking = false, aiProposal = result.proposal)
                }
                is AiProposalResult.Error -> transientState.update {
                    it.copy(isAiWorking = false, aiError = result.message)
                }
            }
        }
    }

    fun requestAiBlockAction(blockId: String, actionType: AiActionType) {
        viewModelScope.launch {
            transientState.update { it.copy(isAiWorking = true, aiError = null, aiProposal = null) }
            when (val result = aiRepository.proposeBlockAction(pageId, blockId, actionType)) {
                is AiProposalResult.Success -> transientState.update {
                    it.copy(isAiWorking = false, aiProposal = result.proposal)
                }
                is AiProposalResult.Error -> transientState.update {
                    it.copy(isAiWorking = false, aiError = result.message)
                }
            }
        }
    }

    fun updateAiProposalContent(value: String) {
        transientState.update { state ->
            state.copy(aiProposal = state.aiProposal?.copy(proposedContent = value))
        }
    }

    fun dismissAiProposal() {
        transientState.update { it.copy(aiProposal = null, aiError = null, isAiWorking = false) }
    }

    fun applyAiProposal() {
        val proposal = transientState.value.aiProposal ?: return
        viewModelScope.launch {
            val insertedOrChangedBlockId = aiRepository.applyProposal(proposal)
            if (insertedOrChangedBlockId != null) {
                val insertedBlockId = if (proposal.targetBlockId == null) insertedOrChangedBlockId else null
                pushUndo(
                    EditorUndoChange(
                        pageId = proposal.targetPageId,
                        blockId = proposal.targetBlockId,
                        insertedBlockId = insertedBlockId,
                        insertedType = insertedBlockId?.let { repository.getBlock(it)?.type },
                        before = proposal.originalContent,
                        after = proposal.proposedContent,
                    ),
                )
            }
            transientState.update { it.copy(aiProposal = null, aiError = null) }
        }
    }

    fun undo() {
        val change = undoStack.removeLastOrNull() ?: return
        viewModelScope.launch {
            if (change.insertedBlockId != null) {
                repository.deleteBlock(change.insertedBlockId)
            } else if (change.blockId != null) {
                repository.updateBlockContent(change.blockId, change.before)
                requestTouch()
            }
            redoStack.addLast(change)
            refreshUndoState()
        }
    }

    fun redo() {
        val change = redoStack.removeLastOrNull() ?: return
        viewModelScope.launch {
            var redoneChange = change
            if (change.insertedBlockId != null) {
                val blockId = repository.addBlock(change.pageId, change.insertedType ?: BlockType.Paragraph)
                repository.updateBlockContent(blockId, change.after)
                redoneChange = change.copy(insertedBlockId = blockId)
            } else if (change.blockId != null) {
                repository.updateBlockContent(change.blockId, change.after)
                requestTouch()
            }
            undoStack.addLast(redoneChange)
            refreshUndoState()
        }
    }

    fun clearAiError() {
        transientState.update { it.copy(aiError = null) }
    }

    private fun launchPersistedChange(change: suspend () -> Unit) {
        transientState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            try {
                change()
            } finally {
                completedWrites.tryEmit(Unit)
            }
        }
    }

    private fun pushUndo(change: EditorUndoChange) {
        undoStack.addLast(change)
        redoStack.clear()
        refreshUndoState()
    }

    private fun refreshUndoState() {
        transientState.update {
            it.copy(
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
    }

    private fun buildBreadcrumb(page: Page?, pages: List<Page>): List<String> {
        if (page == null) return listOf("Privat")
        val byId = pages.associateBy { it.id }
        val titles = mutableListOf<String>()
        var cursor = page.parentPageId?.let { byId[it] }
        while (cursor != null) {
            titles += cursor.title
            cursor = cursor.parentPageId?.let { byId[it] }
        }
        return listOf("Privat") + titles.reversed()
    }

    class Factory(
        private val pageId: String,
        private val repository: WorkspaceRepository,
        private val aiRepository: AiRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return EditorViewModel(pageId, repository, aiRepository) as T
        }
    }
}
