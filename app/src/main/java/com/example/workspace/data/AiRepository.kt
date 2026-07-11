package com.example.workspace.data

import com.example.workspace.core.database.AiDao
import com.example.workspace.core.database.AiChatEntity
import com.example.workspace.core.database.AiMessageEntity
import com.example.workspace.core.database.AiActionProposalEntity
import com.example.workspace.core.model.AiActionType
import com.example.workspace.core.model.AiChat
import com.example.workspace.core.model.AiChangeProposal
import com.example.workspace.core.model.AiContextDocument
import com.example.workspace.core.model.AiDocumentBlockPlan
import com.example.workspace.core.model.AiDocumentPlan
import com.example.workspace.core.model.AiGroundingType
import com.example.workspace.core.model.AiMessage
import com.example.workspace.core.model.AiProgressStage
import com.example.workspace.core.model.AiProposalRisk
import com.example.workspace.core.model.AiProposalStatus
import com.example.workspace.core.model.AiProposedChange
import com.example.workspace.core.model.AiChangeKind
import com.example.workspace.core.model.Page
import com.example.workspace.core.model.AiRole
import com.example.workspace.core.model.AiSource
import com.example.workspace.core.model.BlockType
import com.example.workspace.core.model.GeminiModel
import com.example.workspace.core.model.WorkspaceAiActionType
import com.example.workspace.core.model.WorkspaceAiCapabilityRegistry
import com.example.workspace.core.model.WorkspaceAiProposal
import com.example.workspace.core.security.SecureSecretStore
import com.example.workspace.data.ai.GeminiClient
import com.example.workspace.data.ai.GeminiTurn
import com.example.workspace.data.ai.WorkspaceAiPromptCatalog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

sealed interface AiRequestResult {
    data class Success(val text: String, val sources: List<AiSource>) : AiRequestResult
    data class Error(val message: String) : AiRequestResult
}

sealed interface AiProposalResult {
    data class Success(val proposal: AiChangeProposal) : AiProposalResult
    data class Error(val message: String) : AiProposalResult
}

sealed interface WorkspaceAiActionResult {
    data class Success(val resultPageId: String?) : WorkspaceAiActionResult
    data class Error(val message: String) : WorkspaceAiActionResult
}

class AiRepository(
    private val aiDao: AiDao,
    private val workspaceRepository: WorkspaceRepository,
    private val settingsRepository: SettingsRepository,
    private val secureSecretStore: SecureSecretStore,
    private val geminiClient: GeminiClient = GeminiClient(),
) {
    val chats: Flow<List<AiChat>> = aiDao.observeChats()
        .map { chats -> chats.map { it.asModel() } }
        .flowOn(Dispatchers.Default)

    val contextPages: Flow<List<Page>> = workspaceRepository.observePages()

    val aiModel: Flow<GeminiModel> = settingsRepository.settings
        .map { settings -> settings.aiModel }

    val reduceMotion: Flow<Boolean> = settingsRepository.settings
        .map { settings -> settings.reduceMotion }

    suspend fun updateAiModel(model: GeminiModel) {
        settingsRepository.updateAiModel(model)
    }

    fun observeMessages(chatId: String): Flow<List<AiMessage>> =
        aiDao.observeMessages(chatId, 80)
            .map { messages -> messages.map { it.asModel() } }
            .flowOn(Dispatchers.Default)

    fun observeWorkspaceProposals(chatId: String): Flow<List<WorkspaceAiProposal>> =
        aiDao.observeProposals(chatId, 80)
            .map { proposals -> proposals.mapNotNull { it.asWorkspaceProposalOrNull() } }
            .flowOn(Dispatchers.Default)

    fun hasApiKey(): Boolean = secureSecretStore.hasGeminiApiKey()

    fun saveApiKey(value: String) {
        secureSecretStore.saveGeminiApiKey(value)
    }

    fun clearApiKey() {
        secureSecretStore.clearGeminiApiKey()
    }

    suspend fun testConnection(): String? {
        val apiKey = secureSecretStore.readGeminiApiKey()
            ?: return "Bitte speichere zuerst einen Gemini API-Key."
        val model = settingsRepository.settings.first().aiModel
        return geminiClient.generate(
            apiKey = apiKey,
            modelName = model.modelName,
            prompt = "Antworte nur mit OK.",
            maxOutputTokens = 16,
        ).fold(
            onSuccess = { null },
            onFailure = { it.message ?: "Verbindungstest fehlgeschlagen." },
        )
    }

    suspend fun createChat(title: String = "Neuer Chat"): String {
        if (title == "Neuer Chat") {
            aiDao.getMostRecentEmptyDefaultChat()?.let { existing ->
                aiDao.deleteOtherEmptyDefaultChats(existing.id)
                return existing.id
            }
        }
        val now = System.currentTimeMillis()
        val chatId = UUID.randomUUID().toString()
        aiDao.insertChat(
            AiChatEntity(
                id = chatId,
                title = title,
                createdAt = now,
                updatedAt = now,
            ),
        )
        return chatId
    }

    suspend fun getOrCreateMostRecentChat(): String {
        aiDao.markInterruptedProposalsFailed(
            message = "Die App wurde während der Ausführung geschlossen. Es wurden keine weiteren Änderungen vorgenommen.",
            updatedAt = System.currentTimeMillis(),
        )
        repairDefaultChatTitles()
        aiDao.getMostRecentEmptyDefaultChat()?.let { emptyChat ->
            aiDao.deleteOtherEmptyDefaultChats(emptyChat.id)
        }
        return aiDao.getMostRecentChat()?.id ?: createChat()
    }

    suspend fun renameChat(chatId: String, title: String) {
        val cleanTitle = title.trim().ifBlank { "Neuer Chat" }
        aiDao.renameChat(chatId, cleanTitle, System.currentTimeMillis())
    }

    suspend fun deleteChat(chatId: String) {
        aiDao.deleteChat(chatId)
    }

    suspend fun ask(
        chatId: String,
        question: String,
        selectedPageIds: List<String> = emptyList(),
        model: GeminiModel,
        onProgress: (AiProgressStage) -> Unit = {},
    ): AiRequestResult {
        val apiKey = secureSecretStore.readGeminiApiKey()
            ?: return AiRequestResult.Error("Bitte lege in Einstellungen > KI zuerst einen Gemini API-Key an.")
        val cleanQuestion = question.trim()
        if (cleanQuestion.isBlank()) return AiRequestResult.Error("Schreibe zuerst eine Frage.")
        onProgress(AiProgressStage.Analyzing)
        val existingChat = aiDao.getChat(chatId)
        if (existingChat == null) {
            aiDao.insertChat(
                AiChatEntity(
                    id = chatId,
                    title = chatTitleFor(cleanQuestion),
                    createdAt = System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis(),
                ),
            )
        } else if (existingChat.title == "Neuer Chat") {
            aiDao.renameChat(chatId, chatTitleFor(cleanQuestion), System.currentTimeMillis())
        }

        val previousMessages = aiDao.getRecentMessages(chatId, 12)
        val olderMessages = aiDao.getOlderMessages(chatId, skip = 12, limit = 16)
        val proposalStates = aiDao.getRecentProposalsForChat(chatId, 40).associateBy { it.messageId }
        val history = previousMessages.filterNot { it.isError }.map { message ->
            val status = proposalStates[message.id]?.status
            GeminiTurn(
                role = if (message.role == AiRole.Assistant.name) "model" else "user",
                text = if (status == null) message.text else "${message.text}\n[Lokaler Aktionsstatus: $status]",
            )
        }
        onProgress(AiProgressStage.Searching)
        val workspaceContext = workspaceRepository.retrieveAiContext(query = cleanQuestion, limit = 8).documents
        val highlightedPages = selectedPageIds
            .distinct()
            .take(6)
            .takeIf { it.isNotEmpty() }
            ?.let { workspaceRepository.buildAiContextForPages(it, limit = 6) }
            .orEmpty()
        var context = mergeContext(highlightedPages, workspaceContext)
        if (context.isNotEmpty()) onProgress(AiProgressStage.Reading)
        insertMessage(chatId = chatId, role = AiRole.User, text = cleanQuestion, sources = emptyList())
        onProgress(AiProgressStage.Answering)
        val conversationDigest = buildConversationDigest(olderMessages, proposalStates)
        val firstEnvelope = requestWorkspaceEnvelope(apiKey, model, cleanQuestion, context, history, conversationDigest).getOrElse { error ->
            error.rethrowIfCancellation()
            val message = error.message ?: "Die KI-Anfrage ist fehlgeschlagen."
            insertMessage(chatId = chatId, role = AiRole.Assistant, text = message, sources = emptyList(), isError = true)
            return AiRequestResult.Error(message)
        }

        var envelope = firstEnvelope
        if (envelope.needsMoreContext && envelope.followUpQueries.isNotEmpty()) {
            onProgress(AiProgressStage.Searching)
            val additional = workspaceRepository.retrieveAiContext(
                query = envelope.followUpQueries.joinToString(" "),
                limit = 6,
                maxCharacters = 8_000,
            ).documents
            context = mergeContext(context, additional)
            if (additional.isNotEmpty()) {
                onProgress(AiProgressStage.Reading)
                onProgress(AiProgressStage.Answering)
                envelope = requestWorkspaceEnvelope(apiKey, model, cleanQuestion, context, history, conversationDigest).getOrElse { error ->
                    error.rethrowIfCancellation()
                    firstEnvelope
                }
            }
        }

        val sources = if (envelope.grounding == AiGroundingType.Workspace || envelope.grounding == AiGroundingType.Inference) {
            context.filter { it.pageId in envelope.usedSourcePageIds }.toSources()
        } else {
            emptyList()
        }
        val messageId = UUID.randomUUID().toString()
        var messageText = envelope.answer.trim()
        if (envelope.confidenceNote.isNotBlank() && envelope.grounding == AiGroundingType.Uncertain) {
            messageText += "\n\n${envelope.confidenceNote.trim()}"
        }
        val rawProposal: JSONObject? = if (envelope.wantsAction) {
            onProgress(AiProgressStage.Preparing)
            requestWorkspaceProposal(apiKey, model, cleanQuestion, messageText, context, history).fold(
                onSuccess = { it },
                onFailure = { error ->
                    error.rethrowIfCancellation()
                    messageText += "\n\nDen Änderungsvorschlag konnte ich gerade nicht sicher vorbereiten. Es wurde nichts verändert."
                    null
                },
            )
        } else {
            null
        }
        val proposal = rawProposal?.let { safeRawProposal ->
            runCatching {
                validateWorkspaceProposal(safeRawProposal, chatId, messageId, context.map { it.pageId }.toSet())
            }.getOrElse { error ->
                error.rethrowIfCancellation()
                val reason = proposalValidationMessage(error)
                messageText += "\n\nDen Änderungsvorschlag habe ich verworfen, weil er nicht sicher zu deinem aktuellen Workspace passt." +
                    if (reason.isBlank()) "" else " Grund: $reason"
                null
            }
        }
        insertMessage(
            id = messageId,
            chatId = chatId,
            role = AiRole.Assistant,
            text = messageText,
            sources = sources,
        )
        proposal?.let { aiDao.insertProposal(it.asEntity()) }
        return AiRequestResult.Success(messageText, sources)
    }

    private suspend fun requestWorkspaceEnvelope(
        apiKey: String,
        model: GeminiModel,
        question: String,
        context: List<AiContextDocument>,
        history: List<GeminiTurn>,
        conversationDigest: String,
    ): Result<WorkspaceAssistantEnvelope> = runCatching {
        val response = geminiClient.generate(
            apiKey = apiKey,
            modelName = model.modelName,
            prompt = WorkspaceAiPromptCatalog.buildRequest(question, context, conversationDigest),
            systemInstruction = WorkspaceAiPromptCatalog.systemInstruction,
            history = history,
            responseMimeType = "application/json",
            responseJsonSchema = WorkspaceAiPromptCatalog.responseSchema(),
            maxOutputTokens = 4_096,
        ).getOrThrow()
        withContext(Dispatchers.Default) { parseWorkspaceEnvelope(response.text) }
    }

    private suspend fun requestWorkspaceProposal(
        apiKey: String,
        model: GeminiModel,
        question: String,
        answer: String,
        context: List<AiContextDocument>,
        history: List<GeminiTurn>,
    ): Result<JSONObject> = runCatching {
        val response = geminiClient.generate(
            apiKey = apiKey,
            modelName = model.modelName,
            prompt = WorkspaceAiPromptCatalog.buildProposalRequest(question, answer, context),
            systemInstruction = WorkspaceAiPromptCatalog.systemInstruction,
            history = history,
            responseMimeType = "application/json",
            responseJsonSchema = WorkspaceAiPromptCatalog.proposalSchema(),
            maxOutputTokens = 4_096,
        ).getOrThrow()
        withContext(Dispatchers.Default) {
            val outer = JSONObject(cleanJson(response.text))
            val documentPlanRaw = cleanJson(outer.getString("documentPlanJson"))
            JSONObject()
                .put("actionType", outer.getString("actionType"))
                .put("title", outer.getString("title"))
                .put("explanation", outer.getString("explanation"))
                .put("sourcePageIds", outer.getJSONArray("sourcePageIds"))
                .put("preview", outer.getString("preview"))
                .put("riskLevel", outer.getString("riskLevel"))
                .put("documentPlan", if (documentPlanRaw.equals("null", ignoreCase = true)) JSONObject.NULL else JSONObject(documentPlanRaw))
                .put("changes", JSONArray(cleanJson(outer.getString("changesJson"))))
        }
    }

    suspend fun rejectWorkspaceProposal(proposalId: String): WorkspaceAiActionResult {
        val proposal = aiDao.getProposal(proposalId)?.asWorkspaceProposalOrNull()
            ?: return WorkspaceAiActionResult.Error("Der Vorschlag wurde nicht gefunden.")
        if (proposal.status != AiProposalStatus.Proposed && proposal.status != AiProposalStatus.Failed) {
            return WorkspaceAiActionResult.Error("Dieser Vorschlag kann nicht mehr abgelehnt werden.")
        }
        aiDao.updateProposalStatus(
            proposalId = proposalId,
            status = AiProposalStatus.Rejected.name,
            resultPageId = null,
            errorMessage = null,
            undoJson = null,
            updatedAt = System.currentTimeMillis(),
        )
        return WorkspaceAiActionResult.Success(null)
    }

    suspend fun updateWorkspaceProposalDraft(
        proposalId: String,
        title: String,
        preview: String,
        changes: List<AiProposedChange>,
    ): WorkspaceAiActionResult {
        val proposal = aiDao.getProposal(proposalId)?.asWorkspaceProposalOrNull()
            ?: return WorkspaceAiActionResult.Error("Der Vorschlag wurde nicht gefunden.")
        if (proposal.status != AiProposalStatus.Proposed) {
            return WorkspaceAiActionResult.Error("Dieser Vorschlag lässt sich nicht mehr bearbeiten.")
        }
        return runCatching {
            require(title.trim().length in 2..160) { "Der Titel ist zu kurz oder zu lang." }
            require(preview.trim().length in 2..4_000) { "Die Vorschau ist zu kurz oder zu lang." }
            validateChangesForExecution(proposal.actionType, changes)
            aiDao.updateProposalDraft(
                proposalId = proposalId,
                title = title.trim(),
                preview = preview.trim(),
                changesJson = changes.toChangesJson(),
                updatedAt = System.currentTimeMillis(),
            )
            WorkspaceAiActionResult.Success(proposal.resultPageId)
        }.getOrElse { WorkspaceAiActionResult.Error(it.message ?: "Der Vorschlag konnte nicht gespeichert werden.") }
    }

    suspend fun applyWorkspaceProposal(proposalId: String): WorkspaceAiActionResult {
        val proposal = aiDao.getProposal(proposalId)?.asWorkspaceProposalOrNull()
            ?: return WorkspaceAiActionResult.Error("Der Vorschlag wurde nicht gefunden.")
        if (proposal.status != AiProposalStatus.Proposed && proposal.status != AiProposalStatus.Failed) {
            return WorkspaceAiActionResult.Error("Dieser Vorschlag wurde bereits bearbeitet.")
        }
        aiDao.updateProposalStatus(
            proposalId,
            AiProposalStatus.Applying.name,
            null,
            null,
            null,
            System.currentTimeMillis(),
        )
        return runCatching {
            validateChangesForExecution(proposal.actionType, proposal.changes)
            val execution = workspaceRepository.executeWorkspaceAiChanges(proposal.changes)
            aiDao.updateProposalStatus(
                proposalId,
                AiProposalStatus.Applied.name,
                execution.resultPageId,
                null,
                execution.undoJson,
                System.currentTimeMillis(),
            )
            WorkspaceAiActionResult.Success(execution.resultPageId)
        }.getOrElse { error ->
            val message = error.message ?: "Die Änderung konnte nicht übernommen werden. Dein Workspace blieb unverändert."
            aiDao.updateProposalStatus(
                proposalId,
                AiProposalStatus.Failed.name,
                null,
                message,
                null,
                System.currentTimeMillis(),
            )
            WorkspaceAiActionResult.Error(message)
        }
    }

    suspend fun undoWorkspaceProposal(proposalId: String): WorkspaceAiActionResult {
        val entity = aiDao.getProposal(proposalId)
            ?: return WorkspaceAiActionResult.Error("Der Vorschlag wurde nicht gefunden.")
        val proposal = entity.asWorkspaceProposalOrNull()
            ?: return WorkspaceAiActionResult.Error("Der gespeicherte Vorschlag ist beschädigt.")
        if (proposal.status != AiProposalStatus.Applied || entity.undoJson.isNullOrBlank()) {
            return WorkspaceAiActionResult.Error("Für diese Änderung ist kein Rückgängig-Schritt verfügbar.")
        }
        return runCatching {
            workspaceRepository.undoWorkspaceAiChanges(entity.undoJson)
            aiDao.updateProposalStatus(
                proposalId,
                AiProposalStatus.Undone.name,
                null,
                null,
                null,
                System.currentTimeMillis(),
            )
            WorkspaceAiActionResult.Success(null)
        }.getOrElse { error ->
            WorkspaceAiActionResult.Error(error.message ?: "Die Änderung konnte nicht rückgängig gemacht werden.")
        }
    }

    private fun parseWorkspaceEnvelope(raw: String): WorkspaceAssistantEnvelope {
        val json = JSONObject(cleanJson(raw))
        val answer = json.optString("answer").trim()
        require(answer.isNotBlank()) { "Die strukturierte KI-Antwort enthielt keinen Antworttext." }
        val grounding = runCatching { AiGroundingType.valueOf(json.getString("grounding")) }
            .getOrElse { error("Die KI-Antwort enthielt einen unbekannten Quellenstatus.") }
        return WorkspaceAssistantEnvelope(
            answer = answer,
            grounding = grounding,
            confidenceNote = json.optString("confidenceNote").trim(),
            needsMoreContext = json.optBoolean("needsMoreContext", false),
            followUpQueries = json.optJSONArray("followUpQueries").toStringList().map { it.take(120) }.take(3),
            usedSourcePageIds = json.optJSONArray("usedSourcePageIds").toStringList().distinct().take(10),
            wantsAction = json.optBoolean("wantsAction", false),
        )
    }

    private suspend fun validateWorkspaceProposal(
        raw: JSONObject,
        chatId: String,
        messageId: String,
        allowedSourcePageIds: Set<String>,
    ): WorkspaceAiProposal {
        val requestedActionType = parseWorkspaceActionType(raw.getString("actionType"))
        val title = raw.getString("title").trim()
        val explanation = raw.getString("explanation").trim()
        val preview = raw.getString("preview").trim()
        require(title.length in 2..160 && explanation.length in 2..2_000 && preview.length in 2..4_000) {
            "Der Änderungsvorschlag ist unvollständig oder zu groß."
        }
        val changes = parseProposedChanges(raw.getJSONArray("changes")).map { change ->
            when (change.kind) {
                AiChangeKind.REPLACE_BLOCK, AiChangeKind.DELETE_BLOCK -> change.copy(
                    previousContent = change.targetBlockId?.let { workspaceRepository.getBlock(it)?.content },
                )
                AiChangeKind.UPDATE_PAGE_TITLE -> change.copy(
                    previousContent = change.targetPageId?.let { workspaceRepository.getPage(it)?.title },
                )
                else -> change
            }
        }
        val actionType = if (requestedActionType == WorkspaceAiActionType.CREATE_PAGE && changes.any { it.kind == AiChangeKind.ADD_BLOCK }) {
            WorkspaceAiActionType.CREATE_STRUCTURED_PAGE
        } else {
            requestedActionType
        }
        require(WorkspaceAiCapabilityRegistry.capabilities.any { it.id == actionType.name }) { "Diese Aktion wird nicht unterstützt." }
        validateChangesForExecution(actionType, changes)

        val requestedSources = raw.optJSONArray("sourcePageIds").toStringList().distinct()
        val sourcePageIds = requestedSources.filter { it in allowedSourcePageIds }.ifEmpty {
            allowedSourcePageIds.toList().take(12)
        }
        val affectedPages = linkedSetOf<String>()
        val affectedBlocks = linkedSetOf<String>()
        changes.forEach { change ->
            change.targetPageId?.let(affectedPages::add)
            change.targetBlockId?.let { blockId ->
                workspaceRepository.getBlock(blockId)?.let { block ->
                    affectedBlocks += block.id
                    affectedPages += block.pageId
                }
            }
            if (change.kind == AiChangeKind.CREATE_DATABASE_ITEM) {
                change.databaseId?.let { workspaceRepository.getDatabase(it)?.pageId }?.let(affectedPages::add)
            }
            if (change.kind == AiChangeKind.UPDATE_DATABASE_ITEM) {
                val itemPageId = workspaceRepository.getDatabaseItemPageId(
                    requireNotNull(change.databaseId),
                    requireNotNull(change.databaseItemId),
                )
                itemPageId?.let(affectedPages::add)
            }
        }
        val destructive = changes.any { it.kind == AiChangeKind.DELETE_BLOCK || it.kind == AiChangeKind.DELETE_PAGE }
        val documentPlan = raw.optJSONObject("documentPlan")?.let { parseDocumentPlan(it, allowedSourcePageIds) }
            ?: if (actionType == WorkspaceAiActionType.CREATE_STRUCTURED_PAGE) {
                val create = changes.firstOrNull { it.kind == AiChangeKind.CREATE_PAGE }
                val blocks = changes.filter { it.kind == AiChangeKind.ADD_BLOCK }.mapNotNull { change ->
                    change.blockType?.let { AiDocumentBlockPlan(it, change.content.orEmpty(), change.checked ?: false) }
                }
                AiDocumentPlan(
                    title = create?.title.orEmpty().ifBlank { title },
                    purpose = explanation,
                    suggestedParentPageId = create?.parentPageId,
                    blocks = blocks,
                    sourcePageIds = sourcePageIds,
                )
            } else {
                null
            }
        if (actionType == WorkspaceAiActionType.CREATE_STRUCTURED_PAGE) {
            requireNotNull(documentPlan) { "Für ein strukturiertes Dokument fehlt der Dokumentplan." }
            require(documentPlan.blocks.isNotEmpty()) { "Der Dokumentplan enthält keine unterstützten Blöcke." }
        }
        val now = System.currentTimeMillis()
        return WorkspaceAiProposal(
            actionId = UUID.randomUUID().toString(),
            chatId = chatId,
            messageId = messageId,
            actionType = actionType,
            title = title,
            explanation = explanation,
            affectedPageIds = affectedPages.toList(),
            affectedBlockIds = affectedBlocks.toList(),
            sourcePageIds = sourcePageIds,
            preview = preview,
            documentPlan = documentPlan,
            changes = changes,
            riskLevel = if (destructive) AiProposalRisk.High else runCatching {
                AiProposalRisk.valueOf(raw.optString("riskLevel", AiProposalRisk.Low.name))
            }.getOrDefault(AiProposalRisk.Medium),
            isDestructive = destructive,
            canUndo = true,
            createdAt = now,
            updatedAt = now,
        )
    }

    private fun parseDocumentPlan(raw: JSONObject, allowedSourcePageIds: Set<String>): AiDocumentPlan {
        val blocks = raw.getJSONArray("blocks").let { array ->
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.getJSONObject(index)
                    val content = item.optString("content")
                    val type = item.optNullableString("blockType")?.let(::parseBlockType) ?: inferGeneratedBlockType(content)
                    require(type in WorkspaceAiCapabilityRegistry.supportedGeneratedBlockTypes) { "Der Dokumentplan enthält einen nicht unterstützten Blocktyp." }
                    add(AiDocumentBlockPlan(type, content.take(10_000), item.optBoolean("checked", false)))
                }
            }
        }
        require(blocks.isNotEmpty() && blocks.size <= 30) { "Der Dokumentplan enthält keine gültigen Blöcke." }
        return AiDocumentPlan(
            title = raw.getString("title").trim().take(160),
            purpose = raw.getString("purpose").trim().take(1_000),
            suggestedParentPageId = raw.optNullableString("suggestedParentPageId"),
            blocks = blocks,
            sourcePageIds = raw.optJSONArray("sourcePageIds").toStringList().filter { it in allowedSourcePageIds }.distinct(),
        )
    }

    private fun parseProposedChanges(array: JSONArray): List<AiProposedChange> {
        require(array.length() in 1..40) { "Der Vorschlag enthält keine oder zu viele Teiländerungen." }
        return buildList {
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                val kind = parseChangeKind(item.getString("kind"))
                val blockType = item.optNullableString("blockType")?.let(::parseBlockType)
                    ?: if (kind == AiChangeKind.ADD_BLOCK) inferGeneratedBlockType(item.optString("content")) else null
                val rawTargetPageId = item.optNullableString("targetPageId")
                add(
                    AiProposedChange(
                        changeId = item.optString("changeId").trim().ifBlank { UUID.randomUUID().toString() },
                        kind = kind,
                        selected = item.optBoolean("selected", true),
                        targetPageId = rawTargetPageId?.takeUnless { kind == AiChangeKind.ADD_BLOCK && it.isNewPagePlaceholder() },
                        targetBlockId = item.optNullableString("targetBlockId"),
                        parentPageId = item.optNullableString("parentPageId"),
                        databaseId = item.optNullableString("databaseId"),
                        databaseItemId = item.optNullableString("databaseItemId"),
                        propertyId = item.optNullableString("propertyId"),
                        blockType = blockType,
                        title = item.optNullableString("title"),
                        content = item.optNullableString("content"),
                        previousContent = item.optNullableString("previousContent"),
                        value = item.optNullableString("value"),
                        checked = if (item.isNull("checked")) null else item.optBoolean("checked"),
                    ),
                )
            }
        }
    }

    private suspend fun validateChangesForExecution(
        actionType: WorkspaceAiActionType,
        changes: List<AiProposedChange>,
    ) {
        require(changes.size in 1..40) { "Der Vorschlag enthält keine gültigen Teiländerungen." }
        require(changes.map { it.changeId }.all { it.isNotBlank() } && changes.map { it.changeId }.distinct().size == changes.size) {
            "Teiländerungs-IDs fehlen oder sind doppelt."
        }
        val selected = changes.filter { it.selected }
        require(selected.isNotEmpty()) { "Wähle mindestens eine Teiländerung aus." }
        require(selected.sumOf { (it.content?.length ?: 0) + (it.title?.length ?: 0) + (it.value?.length ?: 0) } <= 40_000) {
            "Der Änderungsvorschlag ist zu groß."
        }
        val allowedKinds = when (actionType) {
            WorkspaceAiActionType.CREATE_PAGE -> setOf(AiChangeKind.CREATE_PAGE)
            WorkspaceAiActionType.CREATE_STRUCTURED_PAGE -> setOf(AiChangeKind.CREATE_PAGE, AiChangeKind.ADD_BLOCK)
            WorkspaceAiActionType.APPEND_BLOCKS -> setOf(AiChangeKind.ADD_BLOCK)
            WorkspaceAiActionType.REPLACE_BLOCK -> setOf(AiChangeKind.REPLACE_BLOCK)
            WorkspaceAiActionType.UPDATE_PAGE_TITLE -> setOf(AiChangeKind.UPDATE_PAGE_TITLE)
            WorkspaceAiActionType.CREATE_TASKS -> setOf(AiChangeKind.CREATE_DATABASE_ITEM, AiChangeKind.ADD_BLOCK)
            WorkspaceAiActionType.UPDATE_DATABASE_ITEM -> setOf(AiChangeKind.UPDATE_DATABASE_ITEM)
            WorkspaceAiActionType.CREATE_DATABASE_ITEM -> setOf(AiChangeKind.CREATE_DATABASE_ITEM, AiChangeKind.ADD_BLOCK)
            WorkspaceAiActionType.MOVE_PAGE -> setOf(AiChangeKind.MOVE_PAGE)
            WorkspaceAiActionType.DELETE_BLOCK -> setOf(AiChangeKind.DELETE_BLOCK)
            WorkspaceAiActionType.DELETE_PAGE -> setOf(AiChangeKind.DELETE_PAGE)
        }
        require(selected.all { it.kind in allowedKinds }) { "Der Vorschlag mischt nicht zusammengehörige Aktionen." }
        if (actionType == WorkspaceAiActionType.CREATE_STRUCTURED_PAGE) {
            require(selected.count { it.kind == AiChangeKind.CREATE_PAGE } == 1 && selected.any { it.kind == AiChangeKind.ADD_BLOCK }) {
                "Ein strukturiertes Dokument braucht genau eine neue Seite und mindestens einen Block."
            }
        }
        val createsPage = selected.any { it.kind == AiChangeKind.CREATE_PAGE || it.kind == AiChangeKind.CREATE_DATABASE_ITEM }
        require(selected.count { it.kind == AiChangeKind.CREATE_PAGE } <= 1) { "Pro Vorschlag kann nur eine neue Seite erzeugt werden." }
        selected.forEach { change ->
            require((change.title?.length ?: 0) <= 160 && (change.content?.length ?: 0) <= 10_000 && (change.value?.length ?: 0) <= 2_000) {
                "Eine Teiländerung überschreitet die erlaubte Größe."
            }
            when (change.kind) {
                AiChangeKind.CREATE_PAGE -> {
                    require(!change.title.isNullOrBlank()) { "Der neuen Seite fehlt ein Titel." }
                    change.parentPageId?.let { requireNotNull(workspaceRepository.getPage(it)) { "Die übergeordnete Seite existiert nicht." } }
                }
                AiChangeKind.ADD_BLOCK -> {
                    require(change.targetPageId != null || createsPage) { "Für einen neuen Block fehlt die Zielseite." }
                    change.targetPageId?.let { requireNotNull(workspaceRepository.getPage(it)) { "Die Zielseite existiert nicht." } }
                    require(change.blockType in WorkspaceAiCapabilityRegistry.supportedGeneratedBlockTypes) { "Der Blocktyp wird nicht unterstützt." }
                }
                AiChangeKind.REPLACE_BLOCK, AiChangeKind.DELETE_BLOCK -> {
                    val block = requireNotNull(change.targetBlockId?.let { workspaceRepository.getBlock(it) }) { "Ein betroffener Block existiert nicht mehr." }
                    require(change.targetPageId == null || change.targetPageId == block.pageId) { "Block und Seite passen nicht zusammen." }
                }
                AiChangeKind.UPDATE_PAGE_TITLE -> {
                    requireNotNull(change.targetPageId?.let { workspaceRepository.getPage(it) }) { "Die Zielseite existiert nicht." }
                    require(!change.title.isNullOrBlank()) { "Der neue Seitentitel fehlt." }
                }
                AiChangeKind.CREATE_DATABASE_ITEM -> {
                    requireNotNull(change.databaseId?.let { workspaceRepository.getDatabase(it) }) { "Die Zieldatenbank existiert nicht." }
                    require(!change.title.isNullOrBlank()) { "Dem Datenbankeintrag fehlt ein Titel." }
                }
                AiChangeKind.UPDATE_DATABASE_ITEM -> {
                    val databaseId = requireNotNull(change.databaseId) { "Die Datenbank-ID fehlt." }
                    val itemId = requireNotNull(change.databaseItemId) { "Die Eintrags-ID fehlt." }
                    val propertyId = requireNotNull(change.propertyId) { "Die Property-ID fehlt." }
                    requireNotNull(workspaceRepository.getDatabaseItemPageId(databaseId, itemId)) { "Der Datenbankeintrag existiert nicht." }
                    require(workspaceRepository.hasDatabaseProperty(databaseId, propertyId)) { "Die Datenbankeigenschaft existiert nicht." }
                    require(change.value != null || change.checked != null) { "Der neue Property-Wert fehlt." }
                }
                AiChangeKind.MOVE_PAGE -> {
                    val pageId = requireNotNull(change.targetPageId) { "Die zu verschiebende Seite fehlt." }
                    require(workspaceRepository.isValidAiPageMove(pageId, change.parentPageId)) { "Das Verschiebeziel ist ungültig." }
                }
                AiChangeKind.DELETE_PAGE -> requireNotNull(change.targetPageId?.let { workspaceRepository.getPage(it) }) { "Die zu löschende Seite existiert nicht." }
            }
        }
    }

    suspend fun proposePageAction(pageId: String, actionType: AiActionType): AiProposalResult {
        val apiKey = secureSecretStore.readGeminiApiKey()
            ?: return AiProposalResult.Error("Bitte richte zuerst in Einstellungen > KI einen Gemini API-Key ein.")
        val context = workspaceRepository.buildAiContext(
            query = "",
            explicitPageId = pageId,
            includeChildren = actionType == AiActionType.ProjectStructure,
            limit = 8,
        )
        if (context.isEmpty()) return AiProposalResult.Error("Für diese Seite wurde kein verwertbarer Kontext gefunden.")
        val page = context.first()
        val prompt = buildProposalPrompt(
            actionType = actionType,
            targetPageId = pageId,
            targetBlockId = null,
            originalContent = page.text,
            context = context,
        )
        return requestProposal(apiKey, prompt, actionType, pageId, null, page.text)
    }

    suspend fun proposeBlockAction(pageId: String, blockId: String, actionType: AiActionType): AiProposalResult {
        val apiKey = secureSecretStore.readGeminiApiKey()
            ?: return AiProposalResult.Error("Bitte richte zuerst in Einstellungen > KI einen Gemini API-Key ein.")
        val block = workspaceRepository.getBlock(blockId)
            ?: return AiProposalResult.Error("Der Block wurde nicht gefunden.")
        if (block.content.isBlank() && actionType != AiActionType.ContinueText) {
            return AiProposalResult.Error("Dieser Block ist leer.")
        }
        val context = workspaceRepository.buildAiContext("", explicitPageId = pageId, limit = 1)
        val prompt = buildProposalPrompt(actionType, pageId, blockId, block.content, context)
        return requestProposal(apiKey, prompt, actionType, pageId, blockId, block.content)
    }

    suspend fun applyProposal(proposal: AiChangeProposal): String? {
        val cleanContent = proposal.proposedContent.trim()
        if (cleanContent.isBlank()) return null
        return if (proposal.targetBlockId != null) {
            workspaceRepository.updateBlockContent(proposal.targetBlockId, cleanContent)
            workspaceRepository.touchPage(proposal.targetPageId)
            proposal.targetBlockId
        } else {
            val blockId = workspaceRepository.addBlock(proposal.targetPageId, BlockType.Callout)
            workspaceRepository.updateBlockContent(blockId, cleanContent)
            blockId
        }
    }

    private suspend fun requestProposal(
        apiKey: String,
        prompt: String,
        actionType: AiActionType,
        targetPageId: String,
        targetBlockId: String?,
        originalContent: String,
    ): AiProposalResult {
        val model = settingsRepository.settings.first().aiModel
        return geminiClient.generate(
            apiKey = apiKey,
            modelName = model.modelName,
            prompt = prompt,
            responseMimeType = "application/json",
            maxOutputTokens = 2048,
        ).fold(
            onSuccess = { response ->
                parseProposal(response.text, actionType, targetPageId, targetBlockId, originalContent)
            },
            onFailure = { error ->
                AiProposalResult.Error(error.message ?: "Die KI-Aktion ist fehlgeschlagen.")
            },
        )
    }

    private fun parseProposal(
        raw: String,
        actionType: AiActionType,
        targetPageId: String,
        targetBlockId: String?,
        originalContent: String,
    ): AiProposalResult {
        return runCatching {
            val json = JSONObject(cleanJson(raw))
            val responseAction = runCatching {
                AiActionType.valueOf(json.optString("actionType", actionType.name))
            }.getOrDefault(actionType)
            val responsePageId = json.optString("targetPageId", targetPageId)
            val responseBlockId = json.optString("targetBlockId", targetBlockId.orEmpty()).ifBlank { null }
            val proposedContent = json.optString("proposedContent").trim()
            require(responsePageId == targetPageId) { "Die KI-Antwort passt nicht zur aktuellen Seite." }
            require(responseBlockId == targetBlockId) { "Die KI-Antwort passt nicht zum aktuellen Block." }
            require(proposedContent.isNotBlank()) { "Die KI-Antwort enthält keinen Änderungsvorschlag." }
            AiProposalResult.Success(
                AiChangeProposal(
                    actionType = responseAction,
                    targetPageId = responsePageId,
                    targetBlockId = responseBlockId,
                    originalContent = json.optString("originalContent", originalContent),
                    proposedContent = proposedContent,
                    explanation = json.optString("explanation", "Vorschlag von Gemini."),
                    generatedTasks = json.optJSONArray("generatedTasks").toStringList(),
                    sourcePageIds = json.optJSONArray("sourcePageIds").toStringList(),
                ),
            )
        }.getOrElse { error ->
            AiProposalResult.Error(error.message ?: "Die KI-Antwort war unvollständig und wurde verworfen.")
        }
    }

    private suspend fun insertMessage(
        id: String = UUID.randomUUID().toString(),
        chatId: String,
        role: AiRole,
        text: String,
        sources: List<AiSource>,
        isError: Boolean = false,
    ): String {
        aiDao.insert(
            AiMessageEntity(
                id = id,
                chatId = chatId,
                role = role.name,
                text = text,
                sourcesJson = sources.toJson(),
                createdAt = System.currentTimeMillis(),
                isError = isError,
            ),
        )
        aiDao.touchChat(chatId, System.currentTimeMillis())
        return id
    }

    private fun buildProposalPrompt(
        actionType: AiActionType,
        targetPageId: String,
        targetBlockId: String?,
        originalContent: String,
        context: List<AiContextDocument>,
    ): String = buildString {
        appendLine("Du bist Workspace-KI. Erzeuge eine sichere Änderungsbeschreibung als JSON.")
        appendLine("Gib ausschließlich gültiges JSON zurück, ohne Markdown und ohne Kommentar.")
        appendLine("actionType muss '${actionType.name}' sein.")
        appendLine("targetPageId muss '$targetPageId' sein.")
        appendLine("targetBlockId muss ${targetBlockId?.let { "'$it'" } ?: "null"} sein.")
        appendLine("Felder: actionType, targetPageId, targetBlockId, originalContent, proposedContent, explanation, generatedTasks, sourcePageIds.")
        appendLine("Die App schreibt nichts automatisch. proposedContent muss komplett sein.")
        appendLine("Aktion: ${actionType.label}")
        appendLine("Original:")
        appendLine(originalContent.take(6_000))
        if (context.isNotEmpty()) {
            appendLine("Kontextseiten:")
            context.forEach { doc ->
                appendLine("${doc.title} (${doc.pageId})")
                appendLine(doc.text.take(1_500))
            }
        }
    }

    private fun AiMessageEntity.asModel(): AiMessage =
        AiMessage(
            id = id,
            chatId = chatId,
            role = runCatching { AiRole.valueOf(role) }.getOrDefault(AiRole.Assistant),
            text = text,
            sources = sourcesJson.toSources(),
            createdAt = createdAt,
            isError = isError,
        )

    private fun AiChatEntity.asModel(): AiChat =
        AiChat(
            id = id,
            title = title,
            createdAt = createdAt,
            updatedAt = updatedAt,
        )

    private fun List<AiContextDocument>.toSources(): List<AiSource> =
        map {
            AiSource(
                pageId = it.pageId,
                title = it.title,
                snippet = it.text.lines().drop(1).firstOrNull { line -> line.isNotBlank() }.orEmpty().take(120),
                path = it.path,
                databaseName = it.databaseName,
            )
        }

    private fun List<AiSource>.toJson(): String {
        val array = JSONArray()
        forEach { source ->
            array.put(
                JSONObject()
                    .put("pageId", source.pageId)
                    .put("title", source.title)
                    .put("snippet", source.snippet)
                    .put("path", source.path)
                    .put("databaseName", source.databaseName ?: JSONObject.NULL),
            )
        }
        return array.toString()
    }

    private fun String.toSources(): List<AiSource> = runCatching {
        val array = JSONArray(this)
        buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                add(
                    AiSource(
                        pageId = item.optString("pageId"),
                        title = item.optString("title", "Seite"),
                        snippet = item.optString("snippet"),
                        path = item.optString("path", item.optString("title", "Seite")),
                        databaseName = item.optNullableString("databaseName"),
                    ),
                )
            }
        }
    }.getOrDefault(emptyList())

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return buildList {
            for (index in 0 until length()) {
                optString(index).takeIf { it.isNotBlank() }?.let(::add)
            }
        }
    }

    private suspend fun repairDefaultChatTitles() {
        aiDao.getDefaultChatsWithMessages().forEach { chat ->
            val firstQuestion = aiDao.getFirstUserMessage(chat.id)?.text ?: return@forEach
            aiDao.renameChat(chat.id, chatTitleFor(firstQuestion), chat.updatedAt)
        }
    }

    private fun chatTitleFor(question: String): String =
        question.trim().replace(Regex("\\s+"), " ").take(36).ifBlank { "Neuer Chat" }

    private fun mergeContext(
        first: List<AiContextDocument>,
        second: List<AiContextDocument>,
        maxCharacters: Int = 14_000,
    ): List<AiContextDocument> {
        var remaining = maxCharacters
        return buildList {
            (first + second)
                .distinctBy { it.pageId }
                .sortedByDescending { it.relevanceScore }
                .forEach { document ->
                    if (remaining <= 0 || size >= 10) return@forEach
                    val clipped = if (document.text.length <= remaining) document else document.copy(text = document.text.take(remaining))
                    if (clipped.text.isNotBlank()) {
                        add(clipped)
                        remaining -= clipped.text.length
                    }
                }
        }
    }

    private fun buildConversationDigest(
        olderMessages: List<AiMessageEntity>,
        proposalStates: Map<String, AiActionProposalEntity>,
    ): String = buildString {
        olderMessages.takeLast(12).forEach { message ->
            val role = if (message.role == AiRole.User.name) "Nutzer" else "Workspace-KI"
            val compact = message.text.replace(Regex("\\s+"), " ").take(220)
            appendLine("- $role: $compact")
            proposalStates[message.id]?.let { proposal ->
                appendLine("  Aktionsvorschlag '${proposal.title}': ${proposal.status}")
            }
        }
    }.take(2_000)

    private fun WorkspaceAiProposal.asEntity(): AiActionProposalEntity = AiActionProposalEntity(
        id = actionId,
        chatId = chatId,
        messageId = messageId,
        actionType = actionType.name,
        title = title,
        explanation = explanation,
        affectedPageIdsJson = affectedPageIds.toJsonArray(),
        affectedBlockIdsJson = affectedBlockIds.toJsonArray(),
        sourcePageIdsJson = sourcePageIds.toJsonArray(),
        preview = preview,
        documentPlanJson = documentPlan?.toJson()?.toString(),
        changesJson = changes.toChangesJson(),
        riskLevel = riskLevel.name,
        isDestructive = isDestructive,
        canUndo = canUndo,
        status = status.name,
        resultPageId = resultPageId,
        errorMessage = errorMessage,
        undoJson = null,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

    private fun AiActionProposalEntity.asWorkspaceProposalOrNull(): WorkspaceAiProposal? = runCatching {
        WorkspaceAiProposal(
            actionId = id,
            chatId = chatId,
            messageId = messageId,
            actionType = WorkspaceAiActionType.valueOf(actionType),
            title = title,
            explanation = explanation,
            affectedPageIds = JSONArray(affectedPageIdsJson).toStringList(),
            affectedBlockIds = JSONArray(affectedBlockIdsJson).toStringList(),
            sourcePageIds = JSONArray(sourcePageIdsJson).toStringList(),
            preview = preview,
            documentPlan = documentPlanJson?.takeIf { it.isNotBlank() }?.let { raw ->
                val json = JSONObject(raw)
                parseDocumentPlan(json, json.optJSONArray("sourcePageIds").toStringList().toSet())
            },
            changes = parseProposedChanges(JSONArray(changesJson)),
            riskLevel = runCatching { AiProposalRisk.valueOf(riskLevel) }.getOrDefault(AiProposalRisk.Medium),
            isDestructive = isDestructive,
            canUndo = canUndo,
            status = runCatching { AiProposalStatus.valueOf(status) }.getOrDefault(AiProposalStatus.Failed),
            resultPageId = resultPageId,
            errorMessage = errorMessage,
            createdAt = createdAt,
            updatedAt = updatedAt,
        )
    }.getOrNull()

    private fun List<AiProposedChange>.toChangesJson(): String = JSONArray().also { array ->
        forEach { change ->
            array.put(
                JSONObject()
                    .put("changeId", change.changeId)
                    .put("kind", change.kind.name)
                    .put("selected", change.selected)
                    .put("targetPageId", change.targetPageId ?: JSONObject.NULL)
                    .put("targetBlockId", change.targetBlockId ?: JSONObject.NULL)
                    .put("parentPageId", change.parentPageId ?: JSONObject.NULL)
                    .put("databaseId", change.databaseId ?: JSONObject.NULL)
                    .put("databaseItemId", change.databaseItemId ?: JSONObject.NULL)
                    .put("propertyId", change.propertyId ?: JSONObject.NULL)
                    .put("blockType", change.blockType?.name ?: JSONObject.NULL)
                    .put("title", change.title ?: JSONObject.NULL)
                    .put("content", change.content ?: JSONObject.NULL)
                    .put("previousContent", change.previousContent ?: JSONObject.NULL)
                    .put("value", change.value ?: JSONObject.NULL)
                    .put("checked", change.checked ?: JSONObject.NULL),
            )
        }
    }.toString()

    private fun AiDocumentPlan.toJson(): JSONObject = JSONObject()
        .put("title", title)
        .put("purpose", purpose)
        .put("suggestedParentPageId", suggestedParentPageId ?: JSONObject.NULL)
        .put(
            "blocks",
            JSONArray().also { array ->
                blocks.forEach { block ->
                    array.put(
                        JSONObject()
                            .put("blockType", block.blockType.name)
                            .put("content", block.content)
                            .put("checked", block.checked),
                    )
                }
            },
        )
        .put("sourcePageIds", sourcePageIds.toJsonArrayObject())

    private fun List<String>.toJsonArray(): String = toJsonArrayObject().toString()

    private fun List<String>.toJsonArrayObject(): JSONArray = JSONArray().also { array -> forEach(array::put) }

    private fun JSONObject.optNullableString(name: String): String? =
        if (isNull(name)) null else optString(name).trim().takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }

    private fun parseWorkspaceActionType(value: String): WorkspaceAiActionType =
        WorkspaceAiActionType.entries.firstOrNull { it.name.equals(value.trim(), ignoreCase = true) }
            ?: error("Diese Aktion wird nicht unterstützt.")

    private fun parseChangeKind(value: String): AiChangeKind {
        val normalized = value.filter(Char::isLetterOrDigit)
        return AiChangeKind.entries.firstOrNull { it.name.filter(Char::isLetterOrDigit).equals(normalized, ignoreCase = true) }
            ?: error("Der Vorschlag enthielt eine nicht unterstützte Änderung.")
    }

    private fun parseBlockType(value: String): BlockType {
        val normalized = value.filter(Char::isLetterOrDigit)
        return BlockType.entries.firstOrNull { it.name.filter(Char::isLetterOrDigit).equals(normalized, ignoreCase = true) }
            ?: error("Ein vorgeschlagener Blocktyp wird nicht unterstützt.")
    }

    private fun inferGeneratedBlockType(content: String): BlockType =
        if (content.trim().length in 1..80 && !content.trim().endsWith('.')) BlockType.Heading2 else BlockType.Paragraph

    private fun String.isNewPagePlaceholder(): Boolean =
        filter(Char::isLetterOrDigit).lowercase() in setOf("new", "newpage", "createdpage", "neuepage", "neueseite")

    private fun Throwable.rethrowIfCancellation() {
        if (this is CancellationException) throw this
    }

    private fun proposalValidationMessage(error: Throwable): String {
        val message = error.message.orEmpty()
        return when {
            message.isBlank() -> ""
            message.startsWith("No value for", ignoreCase = true) -> "Der Vorschlag war unvollständig."
            message.contains("JSONObject", ignoreCase = true) || message.contains("JSONArray", ignoreCase = true) ->
                "Der Vorschlag hatte ein ungültiges Format."
            message.contains("Teiländerung", ignoreCase = true) -> "Der Vorschlag war intern nicht eindeutig."
            message.contains("Blocktyp", ignoreCase = true) -> "Ein vorgeschlagener Inhaltstyp wird noch nicht unterstützt."
            else -> message.take(180)
        }
    }

    private fun cleanJson(raw: String): String =
        raw.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
}

private data class WorkspaceAssistantEnvelope(
    val answer: String,
    val grounding: AiGroundingType,
    val confidenceNote: String,
    val needsMoreContext: Boolean,
    val followUpQueries: List<String>,
    val usedSourcePageIds: List<String>,
    val wantsAction: Boolean,
)
