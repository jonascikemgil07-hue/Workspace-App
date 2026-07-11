package com.example.workspace.core.model

enum class AiRole {
    User,
    Assistant,
}

data class AiSource(
    val pageId: String,
    val title: String,
    val snippet: String,
    val path: String = title,
    val databaseName: String? = null,
)

data class AiMessage(
    val id: String,
    val chatId: String,
    val role: AiRole,
    val text: String,
    val sources: List<AiSource>,
    val createdAt: Long,
    val isError: Boolean = false,
)

data class AiChat(
    val id: String,
    val title: String,
    val createdAt: Long,
    val updatedAt: Long,
)

data class AiContextDocument(
    val pageId: String,
    val title: String,
    val path: String,
    val text: String,
    val databaseName: String? = null,
    val updatedAt: Long = 0L,
    val relevanceScore: Double = 0.0,
)

enum class AiGroundingType { Workspace, Inference, General, Uncertain }

enum class AiProgressStage(val label: String) {
    Analyzing("Verstehe deine Frage"),
    Searching("Suche in deinem Workspace"),
    Reading("Lese relevante Inhalte"),
    Preparing("Bereite einen Vorschlag vor"),
    Answering("Formuliere die Antwort"),
}

enum class WorkspaceAiActionType {
    CREATE_PAGE,
    CREATE_STRUCTURED_PAGE,
    APPEND_BLOCKS,
    REPLACE_BLOCK,
    UPDATE_PAGE_TITLE,
    CREATE_TASKS,
    UPDATE_DATABASE_ITEM,
    CREATE_DATABASE_ITEM,
    MOVE_PAGE,
    DELETE_BLOCK,
    DELETE_PAGE,
}

enum class AiChangeKind {
    CREATE_PAGE,
    ADD_BLOCK,
    REPLACE_BLOCK,
    UPDATE_PAGE_TITLE,
    CREATE_DATABASE_ITEM,
    UPDATE_DATABASE_ITEM,
    MOVE_PAGE,
    DELETE_BLOCK,
    DELETE_PAGE,
}

enum class AiProposalRisk { Low, Medium, High }

enum class AiProposalStatus { Proposed, Applying, Applied, Rejected, Undone, Failed }

data class AiProposedChange(
    val changeId: String,
    val kind: AiChangeKind,
    val selected: Boolean = true,
    val targetPageId: String? = null,
    val targetBlockId: String? = null,
    val parentPageId: String? = null,
    val databaseId: String? = null,
    val databaseItemId: String? = null,
    val propertyId: String? = null,
    val blockType: BlockType? = null,
    val title: String? = null,
    val content: String? = null,
    val previousContent: String? = null,
    val value: String? = null,
    val checked: Boolean? = null,
)

data class AiDocumentBlockPlan(
    val blockType: BlockType,
    val content: String,
    val checked: Boolean = false,
)

data class AiDocumentPlan(
    val title: String,
    val purpose: String,
    val suggestedParentPageId: String?,
    val blocks: List<AiDocumentBlockPlan>,
    val sourcePageIds: List<String>,
)

data class WorkspaceAiProposal(
    val actionId: String,
    val chatId: String,
    val messageId: String,
    val actionType: WorkspaceAiActionType,
    val title: String,
    val explanation: String,
    val affectedPageIds: List<String>,
    val affectedBlockIds: List<String>,
    val sourcePageIds: List<String>,
    val preview: String,
    val documentPlan: AiDocumentPlan? = null,
    val changes: List<AiProposedChange>,
    val riskLevel: AiProposalRisk,
    val isDestructive: Boolean,
    val canUndo: Boolean,
    val status: AiProposalStatus = AiProposalStatus.Proposed,
    val resultPageId: String? = null,
    val errorMessage: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

data class AiRetrievalResult(
    val documents: List<AiContextDocument>,
    val searchTerms: List<String>,
)

data class WorkspaceAiExecutionResult(
    val resultPageId: String?,
    val undoJson: String,
)

enum class AiActionType(val label: String) {
    Summarize("Zusammenfassen"),
    Shorten("Kürzen"),
    Improve("Text verbessern"),
    Spellcheck("Rechtschreibung prüfen"),
    Bullets("In Stichpunkte umwandeln"),
    Explain("Einfacher erklären"),
    Heading("Überschrift erzeugen"),
    ExtractTasks("Aufgaben extrahieren"),
    Flashcards("Lernkarten oder Quiz erstellen"),
    Translate("Übersetzen"),
    ContinueText("Text fortsetzen"),
    ProjectStructure("Projektstruktur erstellen"),
}

data class AiChangeProposal(
    val actionType: AiActionType,
    val targetPageId: String,
    val targetBlockId: String?,
    val originalContent: String,
    val proposedContent: String,
    val explanation: String,
    val generatedTasks: List<String>,
    val sourcePageIds: List<String>,
)
