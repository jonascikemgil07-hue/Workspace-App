package com.example.workspace.data

import androidx.room.withTransaction
import com.example.workspace.core.database.BlockDao
import com.example.workspace.core.database.BlockEntity
import com.example.workspace.core.database.DatabaseDao
import com.example.workspace.core.database.DatabaseEntity
import com.example.workspace.core.database.DatabaseItemEntity
import com.example.workspace.core.database.DatabasePropertyEntity
import com.example.workspace.core.database.DatabaseViewEntity
import com.example.workspace.core.database.FavoriteDao
import com.example.workspace.core.database.FavoriteEntity
import com.example.workspace.core.database.PageDao
import com.example.workspace.core.database.PageEntity
import com.example.workspace.core.database.PropertyValueEntity
import com.example.workspace.core.database.RecentPageDao
import com.example.workspace.core.database.RecentPageEntity
import com.example.workspace.core.database.TrashDao
import com.example.workspace.core.database.TrashEntryEntity
import com.example.workspace.core.database.WorkspaceDatabase
import com.example.workspace.core.database.WorkspaceEntity
import com.example.workspace.core.database.asDatabaseValue
import com.example.workspace.core.database.asModel
import com.example.workspace.core.model.AiContextDocument
import com.example.workspace.core.model.AiChangeKind
import com.example.workspace.core.model.AiProposedChange
import com.example.workspace.core.model.AiRetrievalResult
import com.example.workspace.core.model.Block
import com.example.workspace.core.model.BlockType
import com.example.workspace.core.model.DatabaseItemDetail
import com.example.workspace.core.model.DatabaseItemSummary
import com.example.workspace.core.model.DatabasePagePanel
import com.example.workspace.core.model.DatabaseProperty
import com.example.workspace.core.model.DatabasePropertyType
import com.example.workspace.core.model.DatabaseView
import com.example.workspace.core.model.DatabaseViewType
import com.example.workspace.core.model.Page
import com.example.workspace.core.model.PageSummary
import com.example.workspace.core.model.PageTemplate
import com.example.workspace.core.model.PropertyValue
import com.example.workspace.core.model.SearchResult
import com.example.workspace.core.model.TrashPage
import com.example.workspace.core.model.WorkspaceDatabaseType
import com.example.workspace.core.model.WorkspaceAiCapabilityRegistry
import com.example.workspace.core.model.WorkspaceAiExecutionResult
import com.example.workspace.core.model.WorkspaceDatabase as WorkspaceDb
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.Dispatchers
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

class WorkspaceRepository(
    private val database: WorkspaceDatabase,
) {
    private val workspaceDao = database.workspaceDao()
    private val pageDao: PageDao = database.pageDao()
    private val blockDao: BlockDao = database.blockDao()
    private val favoriteDao: FavoriteDao = database.favoriteDao()
    private val recentPageDao: RecentPageDao = database.recentPageDao()
    private val trashDao: TrashDao = database.trashDao()
    private val databaseDao: DatabaseDao = database.databaseDao()

    fun observePages(): Flow<List<Page>> =
        pageDao.observeActivePages()
            .map { pages -> pages.map { it.asModel() } }
            .flowOn(Dispatchers.Default)

    fun observePage(pageId: String): Flow<Page?> =
        pageDao.observePage(pageId).map { it?.asModel() }

    fun observeBlocks(pageId: String): Flow<List<Block>> =
        blockDao.observeBlocks(pageId)
            .map { blocks -> blocks.map { it.asModel() } }
            .flowOn(Dispatchers.Default)

    fun observeRecentPages(limit: Int = 4): Flow<List<PageSummary>> =
        pageDao.observeRecentSummaries(limit).map { pages -> pages.map { it.asModel() } }

    fun observeFavorites(): Flow<List<PageSummary>> =
        pageDao.observeFavoriteSummaries().map { pages -> pages.map { it.asModel() } }

    fun observeFavoriteIds(): Flow<Set<String>> =
        favoriteDao.observeFavoriteIds().map { it.toSet() }

    fun searchPages(query: String): Flow<List<SearchResult>> =
        pageDao.searchPages(query.trim())
            .map { results -> results.map { it.asModel() } }
            .flowOn(Dispatchers.Default)

    fun observeTrashPages(): Flow<List<TrashPage>> =
        trashDao.observeTrashPages().map { pages -> pages.map { it.asModel() } }

    suspend fun getBlock(blockId: String): Block? =
        blockDao.getBlock(blockId)?.asModel()

    suspend fun getPage(pageId: String): Page? =
        pageDao.getPage(pageId)?.takeUnless { it.isDeleted }?.asModel()

    suspend fun getBlocks(pageId: String): List<Block> =
        blockDao.getBlocks(pageId).map { it.asModel() }

    suspend fun getDatabase(databaseId: String): WorkspaceDb? =
        databaseDao.getDatabase(databaseId)?.asModel()

    suspend fun getDatabaseProperties(databaseId: String): List<DatabaseProperty> =
        databaseDao.getProperties(databaseId).map { it.asModel() }

    suspend fun getDatabaseItemPageId(databaseId: String, itemId: String): String? =
        databaseDao.getItem(itemId)?.takeIf { it.databaseId == databaseId }?.pageId

    suspend fun hasDatabaseProperty(databaseId: String, propertyId: String): Boolean =
        databaseDao.getProperties(databaseId).any { it.id == propertyId }

    suspend fun isValidAiPageMove(pageId: String, parentPageId: String?): Boolean {
        val page = pageDao.getPage(pageId)?.takeUnless { it.isDeleted } ?: return false
        if (parentPageId == null) return true
        if (page.id == parentPageId) return false
        val parent = pageDao.getPage(parentPageId)?.takeUnless { it.isDeleted } ?: return false
        return !isDescendant(parent.id, page.id)
    }

    suspend fun executeWorkspaceAiChanges(changes: List<AiProposedChange>): WorkspaceAiExecutionResult =
        database.withTransaction {
            val selectedChanges = changes.filter { it.selected }
            require(selectedChanges.isNotEmpty()) { "Es ist keine Teiländerung ausgewählt." }
            val now = System.currentTimeMillis()
            val undo = JSONArray()
            var generatedPageId: String? = null
            var resultPageId: String? = null

            selectedChanges.forEach { change ->
                when (change.kind) {
                    AiChangeKind.CREATE_PAGE -> {
                        val parentId = change.parentPageId
                        if (parentId != null) requireActivePage(parentId)
                        val pageId = newId()
                        pageDao.insert(
                            PageEntity(
                                id = pageId,
                                workspaceId = LOCAL_WORKSPACE_ID,
                                parentPageId = parentId,
                                title = change.title.orEmpty().trim().ifBlank { "Neue Seite" },
                                icon = "note",
                                sortOrder = pageDao.nextSortOrder(parentId),
                                isArchived = false,
                                isDeleted = false,
                                createdAt = now,
                                updatedAt = now,
                                lastOpenedAt = now,
                            ),
                        )
                        recentPageDao.insert(RecentPageEntity(pageId, now))
                        generatedPageId = pageId
                        resultPageId = pageId
                        undo.put(JSONObject().put("kind", "DELETE_PERMANENT_PAGE").put("pageId", pageId))
                    }

                    AiChangeKind.ADD_BLOCK -> {
                        val pageId = change.targetPageId ?: generatedPageId
                            ?: error("Für den neuen Block fehlt eine Zielseite.")
                        requireActivePage(pageId)
                        val blockType = requireNotNull(change.blockType) { "Für den Block fehlt ein unterstützter Typ." }
                        require(blockType in WorkspaceAiCapabilityRegistry.supportedGeneratedBlockTypes) { "Dieser Blocktyp wird nicht unterstützt." }
                        val blockId = newId()
                        blockDao.insert(
                            BlockEntity(
                                id = blockId,
                                pageId = pageId,
                                type = blockType.asDatabaseValue(),
                                content = change.content.orEmpty(),
                                checked = change.checked ?: false,
                                position = blockDao.nextPosition(pageId),
                                createdAt = now,
                                updatedAt = now,
                            ),
                        )
                        pageDao.touch(pageId, now)
                        resultPageId = resultPageId ?: pageId
                        undo.put(JSONObject().put("kind", "DELETE_BLOCK").put("blockId", blockId))
                    }

                    AiChangeKind.REPLACE_BLOCK -> {
                        val block = requireNotNull(change.targetBlockId?.let { blockDao.getBlock(it) }) { "Der zu ändernde Block existiert nicht mehr." }
                        requireActivePage(block.pageId)
                        undo.put(JSONObject().put("kind", "RESTORE_BLOCK").put("block", block.toUndoJson()))
                        blockDao.update(
                            block.copy(
                                type = change.blockType?.asDatabaseValue() ?: block.type,
                                content = change.content ?: block.content,
                                checked = change.checked ?: block.checked,
                                updatedAt = now,
                            ),
                        )
                        pageDao.touch(block.pageId, now)
                        resultPageId = resultPageId ?: block.pageId
                    }

                    AiChangeKind.UPDATE_PAGE_TITLE -> {
                        val page = requireActivePage(requireNotNull(change.targetPageId))
                        undo.put(JSONObject().put("kind", "RESTORE_PAGE_TITLE").put("pageId", page.id).put("title", page.title))
                        pageDao.updateTitle(page.id, change.title.orEmpty().trim(), now)
                        resultPageId = resultPageId ?: page.id
                    }

                    AiChangeKind.CREATE_DATABASE_ITEM -> {
                        val databaseId = requireNotNull(change.databaseId) { "Die Zieldatenbank fehlt." }
                        val targetDatabase = requireNotNull(databaseDao.getDatabase(databaseId)) { "Die Zieldatenbank existiert nicht mehr." }
                        val pageId = newId()
                        val itemId = newId()
                        pageDao.insert(
                            PageEntity(
                                id = pageId,
                                workspaceId = LOCAL_WORKSPACE_ID,
                                parentPageId = targetDatabase.pageId,
                                title = change.title.orEmpty().trim().ifBlank { "Neuer Eintrag" },
                                icon = iconForDatabaseType(targetDatabase.type),
                                sortOrder = pageDao.nextSortOrder(targetDatabase.pageId),
                                isArchived = false,
                                isDeleted = false,
                                createdAt = now,
                                updatedAt = now,
                                lastOpenedAt = now,
                            ),
                        )
                        databaseDao.insertItem(DatabaseItemEntity(itemId, databaseId, pageId, databaseDao.nextItemSortOrder(databaseId), now, now))
                        insertDefaultValuesForItem(databaseId, itemId, now)
                        recentPageDao.insert(RecentPageEntity(pageId, now))
                        generatedPageId = pageId
                        resultPageId = pageId
                        undo.put(JSONObject().put("kind", "DELETE_PERMANENT_PAGE").put("pageId", pageId))
                    }

                    AiChangeKind.UPDATE_DATABASE_ITEM -> {
                        val databaseId = requireNotNull(change.databaseId) { "Die Datenbank-ID fehlt." }
                        val itemId = requireNotNull(change.databaseItemId) { "Die Eintrags-ID fehlt." }
                        val propertyId = requireNotNull(change.propertyId) { "Die Property-ID fehlt." }
                        val item = requireNotNull(databaseDao.getItem(itemId)?.takeIf { it.databaseId == databaseId }) { "Der Datenbankeintrag existiert nicht mehr." }
                        val properties = databaseDao.getProperties(databaseId)
                        val property = requireNotNull(properties.firstOrNull { it.id == propertyId }) { "Die Datenbankeigenschaft existiert nicht mehr." }
                        putPropertyUndo(undo, itemId, propertyId, databaseDao.getPropertyValue(itemId, propertyId))
                        val existing = databaseDao.getPropertyValue(itemId, propertyId)
                        val nextValue = propertyValueForChange(existing, itemId, property, change, now)
                        databaseDao.upsertPropertyValue(nextValue)

                        if (property.name == "Status" && change.value != null) {
                            properties.firstOrNull { it.type == DatabasePropertyType.Checkbox.asDatabaseValue() }?.let { checkbox ->
                                val old = databaseDao.getPropertyValue(itemId, checkbox.id)
                                putPropertyUndo(undo, itemId, checkbox.id, old)
                                databaseDao.upsertPropertyValue(
                                    (old ?: PropertyValueEntity(newId(), itemId, checkbox.id, null, false, null, null, now))
                                        .copy(checked = change.value == "Erledigt", updatedAt = now),
                                )
                            }
                        } else if (property.type == DatabasePropertyType.Checkbox.asDatabaseValue()) {
                            properties.firstOrNull { it.name == "Status" }?.let { status ->
                                val old = databaseDao.getPropertyValue(itemId, status.id)
                                val checked = change.checked ?: change.value?.toBooleanStrictOrNull() ?: false
                                val nextStatus = if (checked) "Erledigt" else old?.value?.takeUnless { it == "Erledigt" } ?: "Nicht begonnen"
                                putPropertyUndo(undo, itemId, status.id, old)
                                databaseDao.upsertPropertyValue(
                                    (old ?: PropertyValueEntity(newId(), itemId, status.id, null, false, null, null, now))
                                        .copy(value = nextStatus, updatedAt = now),
                                )
                            }
                        }
                        databaseDao.touchItem(itemId, now)
                        pageDao.touch(item.pageId, now)
                        resultPageId = resultPageId ?: item.pageId
                    }

                    AiChangeKind.MOVE_PAGE -> {
                        val pageId = requireNotNull(change.targetPageId)
                        require(isValidAiPageMove(pageId, change.parentPageId)) { "Die Seite kann nicht an dieses Ziel verschoben werden." }
                        val page = requireActivePage(pageId)
                        undo.put(
                            JSONObject().put("kind", "RESTORE_PAGE_MOVE").put("pageId", page.id)
                                .put("parentPageId", page.parentPageId ?: JSONObject.NULL).put("sortOrder", page.sortOrder),
                        )
                        pageDao.movePage(page.id, change.parentPageId, pageDao.nextSortOrder(change.parentPageId), now)
                        resultPageId = resultPageId ?: page.id
                    }

                    AiChangeKind.DELETE_BLOCK -> {
                        val block = requireNotNull(change.targetBlockId?.let { blockDao.getBlock(it) }) { "Der Block existiert nicht mehr." }
                        undo.put(JSONObject().put("kind", "RESTORE_BLOCK").put("block", block.toUndoJson()))
                        blockDao.delete(block.id)
                        pageDao.touch(block.pageId, now)
                        resultPageId = resultPageId ?: block.pageId
                    }

                    AiChangeKind.DELETE_PAGE -> {
                        val page = requireActivePage(requireNotNull(change.targetPageId))
                        undo.put(JSONObject().put("kind", "RESTORE_PAGE_TREE").put("pageId", page.id))
                        softDeleteTree(page.id, now)
                    }
                }
            }
            WorkspaceAiExecutionResult(resultPageId = resultPageId, undoJson = undo.toString())
        }

    suspend fun undoWorkspaceAiChanges(undoJson: String) {
        database.withTransaction {
            val actions = JSONArray(undoJson)
            val now = System.currentTimeMillis()
            for (index in actions.length() - 1 downTo 0) {
                val action = actions.getJSONObject(index)
                when (action.getString("kind")) {
                    "DELETE_PERMANENT_PAGE" -> deletePermanentTree(action.getString("pageId"))
                    "DELETE_BLOCK" -> blockDao.delete(action.getString("blockId"))
                    "RESTORE_BLOCK" -> {
                        val block = action.getJSONObject("block").toBlockEntity()
                        blockDao.insert(block)
                        pageDao.touch(block.pageId, now)
                    }
                    "RESTORE_PAGE_TITLE" -> pageDao.updateTitle(action.getString("pageId"), action.getString("title"), now)
                    "RESTORE_PAGE_MOVE" -> pageDao.movePage(
                        action.getString("pageId"),
                        action.optStringOrNull("parentPageId"),
                        action.getInt("sortOrder"),
                        now,
                    )
                    "RESTORE_PAGE_TREE" -> restoreTree(action.getString("pageId"), now)
                    "RESTORE_PROPERTY_VALUE" -> {
                        val itemId = action.getString("itemId")
                        val propertyId = action.getString("propertyId")
                        if (action.isNull("value")) {
                            databaseDao.deletePropertyValue(itemId, propertyId)
                        } else {
                            databaseDao.upsertPropertyValue(action.getJSONObject("value").toPropertyValueEntity())
                        }
                        databaseDao.getItem(itemId)?.let { item ->
                            databaseDao.touchItem(itemId, now)
                            pageDao.touch(item.pageId, now)
                        }
                    }
                    else -> error("Unbekannte Rückgängig-Aktion.")
                }
            }
        }
    }

    suspend fun retrieveAiContext(
        query: String,
        explicitPageIds: List<String> = emptyList(),
        explicitBlockIds: List<String> = emptyList(),
        databaseId: String? = null,
        limit: Int = 8,
        maxCharacters: Int = 14_000,
    ): AiRetrievalResult {
        val searchTerms = extractAiSearchTerms(query)
        if (explicitBlockIds.isNotEmpty()) {
            val documents = buildSelectedBlockContext(explicitBlockIds, limit, maxCharacters)
            return AiRetrievalResult(documents, searchTerms)
        }

        val candidateScores = linkedMapOf<String, Double>()
        explicitPageIds.distinct().forEachIndexed { index, pageId ->
            candidateScores[pageId] = 100.0 - index
        }
        if (databaseId != null) {
            databaseDao.getDatabase(databaseId)?.pageId?.let { candidateScores[it] = 120.0 }
            databaseDao.getItemPageIds(databaseId, limit * 2).forEachIndexed { index, pageId ->
                candidateScores[pageId] = maxOf(candidateScores[pageId] ?: 0.0, 90.0 - index)
            }
        }
        if (candidateScores.isEmpty()) {
            val queries = buildList {
                query.trim().takeIf { it.length in 3..120 }?.let(::add)
                addAll(searchTerms)
            }.distinct().take(7)
            queries.forEachIndexed { queryIndex, term ->
                pageDao.searchPages(term).first().take(18).forEachIndexed { resultIndex, result ->
                    val titleMatch = result.title.contains(term, ignoreCase = true)
                    val snippetMatch = result.snippet?.contains(term, ignoreCase = true) == true
                    val score = (if (titleMatch) 8.0 else if (snippetMatch) 4.0 else 2.0) +
                        (queries.size - queryIndex) * 0.7 +
                        (18 - resultIndex) * 0.05 +
                        recencyScore(result.updatedAt)
                    candidateScores[result.pageId] = (candidateScores[result.pageId] ?: 0.0) + score
                }
            }
        }

        var remainingCharacters = maxCharacters.coerceAtLeast(2_000)
        val documents = buildList {
            candidateScores.entries
                .sortedByDescending { it.value }
                .take(limit.coerceIn(1, 12))
                .forEach { (pageId, score) ->
                    if (remainingCharacters <= 0) return@forEach
                    buildPageContextDocument(pageId, remainingCharacters.coerceAtMost(3_200), score)?.let { document ->
                        add(document)
                        remainingCharacters -= document.text.length
                    }
                }
        }
        return AiRetrievalResult(documents = documents.distinctBy { it.pageId }, searchTerms = searchTerms)
    }

    suspend fun buildAiContext(
        query: String,
        explicitPageId: String? = null,
        includeChildren: Boolean = false,
        limit: Int = 5,
    ): List<AiContextDocument> {
        val explicitIds = explicitPageId?.let { collectContextPageIds(it, includeChildren, limit) }.orEmpty()
        return retrieveAiContext(query = query, explicitPageIds = explicitIds, limit = limit).documents
    }

    suspend fun buildAiContextForPages(pageIds: List<String>, limit: Int = 6): List<AiContextDocument> =
        retrieveAiContext(query = "", explicitPageIds = pageIds, limit = limit).documents

    fun observeDatabases(): Flow<List<WorkspaceDb>> =
        databaseDao.observeDatabasesInternal()
            .map { databases -> databases.map { it.asModel() } }
            .flowOn(Dispatchers.Default)

    fun observeDatabaseItemCounts(): Flow<Map<String, Int>> =
        databaseDao.observeDatabaseItemCounts()
            .map { counts -> counts.associate { it.databaseId to it.itemCount } }

    fun observeDatabase(databaseId: String): Flow<WorkspaceDb?> =
        databaseDao.observeDatabase(databaseId).map { it?.asModel() }

    fun observeDatabaseProperties(databaseId: String): Flow<List<DatabaseProperty>> =
        databaseDao.observeProperties(databaseId).map { properties -> properties.map { it.asModel() } }

    fun observeDatabaseViews(databaseId: String): Flow<List<DatabaseView>> =
        databaseDao.observeViews(databaseId).map { views -> views.map { it.asModel() } }

    fun observeDatabaseItems(databaseId: String): Flow<List<DatabaseItemSummary>> =
        databaseDao.observeItemSummaries(databaseId)
            .map { items -> items.map { it.asModel() } }
            .flowOn(Dispatchers.Default)

    fun observeTaskItems(limit: Int = 20): Flow<List<DatabaseItemSummary>> =
        databaseDao.observeItemsByDatabaseType(WorkspaceDatabaseType.Tasks.asDatabaseValue(), limit)
            .map { items -> items.map { it.asModel() } }
            .flowOn(Dispatchers.Default)

    fun observeProjectItems(limit: Int = 20): Flow<List<DatabaseItemSummary>> =
        databaseDao.observeItemsByDatabaseType(WorkspaceDatabaseType.Projects.asDatabaseValue(), limit)
            .map { items -> items.map { it.asModel() } }
            .flowOn(Dispatchers.Default)

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeDatabasePanelForPage(pageId: String): Flow<DatabasePagePanel?> =
        databaseDao.observeDatabaseForPage(pageId).flatMapLatest { database ->
            if (database == null) {
                flowOf(null)
            } else {
                databaseDao.observeItemSummaries(database.id).map { items ->
                    DatabasePagePanel(
                        database = database.asModel(),
                        items = items.map { it.asModel() },
                    )
                }
            }
        }.flowOn(Dispatchers.Default)

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeDatabaseItemForPage(pageId: String): Flow<DatabaseItemDetail?> =
        databaseDao.observeItemForPage(pageId).flatMapLatest { item ->
            if (item == null) {
                flowOf(null)
            } else {
                combine(
                    databaseDao.observeItemSummary(item.id),
                    databaseDao.observePropertyValues(item.id),
                    databaseDao.observeDatabase(item.databaseId),
                ) { summary, values, db ->
                    if (summary == null || db == null) {
                        null
                    } else {
                        DatabaseItemDetail(
                            item = summary.asModel(),
                            databaseName = db.name,
                            databaseType = db.asModel().type,
                            properties = values.map { it.asModel() },
                        )
                    }
                }
            }
        }

    suspend fun ensureSeedData() {
        if (workspaceDao.count() == 0) {
            workspaceDao.insert(
                WorkspaceEntity(
                    id = LOCAL_WORKSPACE_ID,
                    name = "Workspace",
                    createdAt = System.currentTimeMillis(),
                ),
            )
        }

        if (pageDao.count() == 0) {
            database.withTransaction {
                val now = System.currentTimeMillis()
                val pages = SamplePages.create(now)
                pageDao.insertAll(pages.pages)
                blockDao.insertAll(pages.blocks)
                pages.favoritePageIds.forEachIndexed { index, pageId ->
                    favoriteDao.insert(FavoriteEntity(pageId = pageId, createdAt = now + index))
                }
                pages.recentPageIds.forEachIndexed { index, pageId ->
                    recentPageDao.insert(RecentPageEntity(pageId = pageId, openedAt = now + index))
                }
            }
        }

        if (databaseDao.count() == 0) {
            database.withTransaction {
                seedDatabases(System.currentTimeMillis())
            }
        }

        repairTaskCompletionConsistency()
    }

    suspend fun openPage(pageId: String) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            pageDao.markOpened(pageId, now)
            recentPageDao.insert(RecentPageEntity(pageId = pageId, openedAt = now))
        }
    }

    suspend fun createPage(
        parentPageId: String?,
        template: PageTemplate = PageTemplate.Empty,
    ): String = database.withTransaction {
        val now = System.currentTimeMillis()
        val pageId = newId()
        val title = when (template) {
            PageTemplate.Empty -> "Neue Seite"
            else -> template.title
        }
        pageDao.insert(
            PageEntity(
                id = pageId,
                workspaceId = LOCAL_WORKSPACE_ID,
                parentPageId = parentPageId,
                title = title,
                icon = iconFor(template),
                sortOrder = pageDao.nextSortOrder(parentPageId),
                isArchived = false,
                isDeleted = false,
                createdAt = now,
                updatedAt = now,
                lastOpenedAt = now,
            ),
        )
        blockDao.insertAll(templateBlocks(pageId, template, now))
        if (template == PageTemplate.TaskDatabase || template == PageTemplate.CustomDatabase) {
            createDatabaseInternal(
                id = newId(),
                pageId = pageId,
                name = if (template == PageTemplate.TaskDatabase) "Aufgaben" else title,
                type = if (template == PageTemplate.TaskDatabase) WorkspaceDatabaseType.Tasks else WorkspaceDatabaseType.Custom,
                now = now,
                seedItems = false,
            )
        }
        recentPageDao.insert(RecentPageEntity(pageId = pageId, openedAt = now))
        pageId
    }

    suspend fun createDatabase(
        name: String,
        type: WorkspaceDatabaseType = WorkspaceDatabaseType.Custom,
    ): String = database.withTransaction {
        val now = System.currentTimeMillis()
        val pageId = createDatabasePage(name, iconForDatabase(type), now)
        createDatabaseInternal(
            id = newId(),
            pageId = pageId,
            name = name,
            type = type,
            now = now,
            seedItems = false,
        )
    }

    suspend fun createDatabaseItem(databaseId: String, title: String): String? = database.withTransaction {
        val db = databaseDao.getDatabase(databaseId) ?: return@withTransaction null
        val now = System.currentTimeMillis()
        val pageId = newId()
        val itemId = newId()
        pageDao.insert(
            PageEntity(
                id = pageId,
                workspaceId = LOCAL_WORKSPACE_ID,
                parentPageId = db.pageId,
                title = title.ifBlank { "Neue Aufgabe" },
                icon = iconForDatabaseType(db.type),
                sortOrder = pageDao.nextSortOrder(db.pageId),
                isArchived = false,
                isDeleted = false,
                createdAt = now,
                updatedAt = now,
                lastOpenedAt = now,
            ),
        )
        blockDao.insertAll(
            listOf(
                block(pageId, BlockType.Heading1, "Notizen", 0, now),
                block(pageId, BlockType.Paragraph, "", 1, now + 1),
            ),
        )
        databaseDao.insertItem(
            DatabaseItemEntity(
                id = itemId,
                databaseId = databaseId,
                pageId = pageId,
                sortOrder = databaseDao.nextItemSortOrder(databaseId),
                createdAt = now,
                updatedAt = now,
            ),
        )
        insertDefaultValuesForItem(databaseId, itemId, now)
        recentPageDao.insert(RecentPageEntity(pageId = pageId, openedAt = now))
        pageId
    }

    suspend fun updatePageTitle(pageId: String, title: String) {
        pageDao.updateTitle(
            pageId = pageId,
            title = title,
            updatedAt = System.currentTimeMillis(),
        )
    }

    suspend fun duplicatePage(pageId: String): String? = database.withTransaction {
        val source = pageDao.getPage(pageId) ?: return@withTransaction null
        val now = System.currentTimeMillis()
        val copyId = copyPageTree(
            source = source,
            parentPageId = source.parentPageId,
            now = now,
            titleOverride = "${source.title} Kopie",
        )
        recentPageDao.insert(RecentPageEntity(pageId = copyId, openedAt = now))
        copyId
    }

    suspend fun movePage(pageId: String, parentPageId: String?) {
        if (pageId == parentPageId) return
        if (parentPageId != null && isDescendant(parentPageId, pageId)) return
        val now = System.currentTimeMillis()
        pageDao.movePage(
            pageId = pageId,
            parentPageId = parentPageId,
            sortOrder = pageDao.nextSortOrder(parentPageId),
            updatedAt = now,
        )
    }

    suspend fun toggleFavorite(pageId: String) {
        if (favoriteDao.isFavorite(pageId)) {
            favoriteDao.delete(pageId)
        } else {
            favoriteDao.insert(
                FavoriteEntity(
                    pageId = pageId,
                    createdAt = System.currentTimeMillis(),
                ),
            )
        }
    }

    suspend fun softDeletePage(pageId: String) {
        database.withTransaction {
            softDeleteTree(pageId, System.currentTimeMillis())
        }
    }

    suspend fun restorePage(pageId: String) {
        database.withTransaction {
            restoreTree(pageId, System.currentTimeMillis())
        }
    }

    suspend fun deletePagePermanently(pageId: String) {
        database.withTransaction {
            deletePermanentTree(pageId)
        }
    }

    suspend fun addBlock(pageId: String, type: BlockType): String =
        addBlockAfter(pageId = pageId, afterBlockId = null, type = type)

    suspend fun addBlockAfter(pageId: String, afterBlockId: String?, type: BlockType): String =
        database.withTransaction {
            val now = System.currentTimeMillis()
            val insertPosition = afterBlockId
                ?.let { blockDao.getBlock(it)?.position?.plus(1) }
                ?: blockDao.nextPosition(pageId)
            blockDao.shiftPositionsFrom(pageId, insertPosition)
            val block = BlockEntity(
                id = newId(),
                pageId = pageId,
                type = type.asDatabaseValue(),
                content = defaultContentFor(type),
                checked = false,
                position = insertPosition,
                createdAt = now,
                updatedAt = now,
            )
            blockDao.insert(block)
            pageDao.touch(pageId, now)
            block.id
        }

    suspend fun duplicateBlock(blockId: String) {
        database.withTransaction {
            val source = blockDao.getBlock(blockId) ?: return@withTransaction
            val now = System.currentTimeMillis()
            val insertPosition = source.position + 1
            blockDao.shiftPositionsFrom(source.pageId, insertPosition)
            blockDao.insert(
                source.copy(
                    id = newId(),
                    position = insertPosition,
                    createdAt = now,
                    updatedAt = now,
                ),
            )
            pageDao.touch(source.pageId, now)
        }
    }

    suspend fun moveBlock(blockId: String, direction: Int) {
        database.withTransaction {
            val block = blockDao.getBlock(blockId) ?: return@withTransaction
            val blocks = blockDao.getBlocks(block.pageId)
            val index = blocks.indexOfFirst { it.id == blockId }
            val targetIndex = (index + direction).coerceIn(0, blocks.lastIndex)
            if (index < 0 || index == targetIndex) return@withTransaction
            val target = blocks[targetIndex]
            val now = System.currentTimeMillis()
            blockDao.updatePosition(block.id, target.position, now)
            blockDao.updatePosition(target.id, block.position, now)
            pageDao.touch(block.pageId, now)
        }
    }

    // Hot path while typing: a single indexed UPDATE, no extra SELECT/transaction.
    // The owning page's updatedAt is refreshed separately (and debounced) via touchPage().
    suspend fun updateBlockContent(blockId: String, content: String) {
        blockDao.updateContent(blockId, content, System.currentTimeMillis())
    }

    suspend fun touchPage(pageId: String) {
        pageDao.touch(pageId, System.currentTimeMillis())
    }

    suspend fun updateBlockChecked(blockId: String, checked: Boolean) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            blockDao.updateChecked(blockId, checked, now)
            blockDao.getBlock(blockId)?.let { pageDao.touch(it.pageId, now) }
        }
    }

    suspend fun updateBlockType(blockId: String, type: BlockType) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            blockDao.updateType(blockId, type.asDatabaseValue(), now)
            blockDao.getBlock(blockId)?.let { pageDao.touch(it.pageId, now) }
        }
    }

    suspend fun deleteBlock(blockId: String) {
        database.withTransaction {
            val block = blockDao.getBlock(blockId)
            blockDao.delete(blockId)
            block?.let { pageDao.touch(it.pageId, System.currentTimeMillis()) }
        }
    }

    suspend fun updatePropertyValue(
        itemId: String,
        propertyId: String,
        value: String?,
        checked: Boolean? = null,
        numberValue: Double? = null,
        dateValue: Long? = null,
    ) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            val item = databaseDao.getItem(itemId) ?: return@withTransaction
            val properties = databaseDao.getProperties(item.databaseId)
            val property = properties.firstOrNull { it.id == propertyId }
            val existing = databaseDao.getPropertyValue(itemId, propertyId)
            databaseDao.upsertPropertyValue(
                PropertyValueEntity(
                    id = existing?.id ?: newId(),
                    itemId = itemId,
                    propertyId = propertyId,
                    value = value,
                    checked = checked ?: existing?.checked ?: false,
                    numberValue = numberValue,
                    dateValue = dateValue,
                    updatedAt = now,
                ),
            )

            when {
                property?.name == "Status" && value != null -> {
                    val checkboxProperty = properties.firstOrNull {
                        it.type == DatabasePropertyType.Checkbox.asDatabaseValue()
                    }
                    checkboxProperty?.let {
                        val checkboxValue = databaseDao.getPropertyValue(itemId, it.id)
                        val completed = value == "Erledigt"
                        if (checkboxValue?.checked != completed) {
                            databaseDao.upsertPropertyValue(
                                PropertyValueEntity(
                                    id = checkboxValue?.id ?: newId(),
                                    itemId = itemId,
                                    propertyId = it.id,
                                    value = checkboxValue?.value,
                                    checked = completed,
                                    numberValue = checkboxValue?.numberValue,
                                    dateValue = checkboxValue?.dateValue,
                                    updatedAt = now,
                                ),
                            )
                        }
                    }
                }

                property?.type == DatabasePropertyType.Checkbox.asDatabaseValue() && checked != null -> {
                    val statusProperty = properties.firstOrNull { it.name == "Status" }
                    statusProperty?.let {
                        val statusValue = databaseDao.getPropertyValue(itemId, it.id)
                        val nextStatus = when {
                            checked -> "Erledigt"
                            statusValue?.value == "Erledigt" -> "Nicht begonnen"
                            else -> statusValue?.value
                        }
                        if (nextStatus != null && statusValue?.value != nextStatus) {
                            databaseDao.upsertPropertyValue(
                                PropertyValueEntity(
                                    id = statusValue?.id ?: newId(),
                                    itemId = itemId,
                                    propertyId = it.id,
                                    value = nextStatus,
                                    checked = statusValue?.checked ?: false,
                                    numberValue = statusValue?.numberValue,
                                    dateValue = statusValue?.dateValue,
                                    updatedAt = now,
                                ),
                            )
                        }
                    }
                }
            }
            databaseDao.touchItem(itemId, now)
            pageDao.touch(item.pageId, now)
        }
    }

    private suspend fun repairTaskCompletionConsistency() {
        database.withTransaction {
            val propertyCache = mutableMapOf<String, List<DatabasePropertyEntity>>()
            val databaseCache = mutableMapOf<String, DatabaseEntity?>()
            databaseDao.getAllItemsForBackup().forEach { item ->
                val owningDatabase = databaseCache.getOrPut(item.databaseId) {
                    databaseDao.getDatabase(item.databaseId)
                }
                if (owningDatabase?.type != WorkspaceDatabaseType.Tasks.asDatabaseValue()) return@forEach

                val properties = propertyCache.getOrPut(item.databaseId) {
                    databaseDao.getProperties(item.databaseId)
                }
                val statusProperty = properties.firstOrNull { it.name == "Status" } ?: return@forEach
                val checkboxProperty = properties.firstOrNull {
                    it.type == DatabasePropertyType.Checkbox.asDatabaseValue()
                } ?: return@forEach
                val statusValue = databaseDao.getPropertyValue(item.id, statusProperty.id) ?: return@forEach
                val checkboxValue = databaseDao.getPropertyValue(item.id, checkboxProperty.id) ?: return@forEach
                val statusCompleted = statusValue.value == "Erledigt"
                if (statusCompleted == checkboxValue.checked) return@forEach

                val completed = when {
                    checkboxValue.updatedAt > statusValue.updatedAt -> checkboxValue.checked
                    statusValue.updatedAt > checkboxValue.updatedAt -> statusCompleted
                    else -> checkboxValue.checked || statusCompleted
                }
                val repairedAt = maxOf(statusValue.updatedAt, checkboxValue.updatedAt)
                databaseDao.upsertPropertyValue(
                    statusValue.copy(
                        value = if (completed) {
                            "Erledigt"
                        } else {
                            statusValue.value.takeUnless { it == "Erledigt" } ?: "Nicht begonnen"
                        },
                        updatedAt = repairedAt,
                    ),
                )
                databaseDao.upsertPropertyValue(
                    checkboxValue.copy(checked = completed, updatedAt = repairedAt),
                )
            }
        }
    }

    suspend fun updateItemStatus(itemId: String, status: String) {
        updateItemPropertyByName(itemId, "Status", status)
    }

    suspend fun cycleItemStatus(itemId: String) {
        val item = databaseDao.getItem(itemId) ?: return
        val statusProperty = databaseDao.getPropertyByName(item.databaseId, "Status") ?: return
        val current = databaseDao.getPropertyValue(itemId, statusProperty.id)?.value
        val options = statusOptions
        val currentIndex = options.indexOf(current)
        val next = options[(currentIndex + 1).floorMod(options.size)]
        updatePropertyValue(itemId, statusProperty.id, next)
    }

    suspend fun cycleItemPriority(itemId: String) {
        val item = databaseDao.getItem(itemId) ?: return
        val priorityProperty = databaseDao.getPropertyByName(item.databaseId, "Priorität") ?: return
        val current = databaseDao.getPropertyValue(itemId, priorityProperty.id)?.value
        val currentIndex = priorityOptions.indexOf(current)
        val next = priorityOptions[(currentIndex + 1).floorMod(priorityOptions.size)]
        updatePropertyValue(itemId, priorityProperty.id, next)
    }

    suspend fun updateItemChecked(itemId: String, checked: Boolean) {
        val item = databaseDao.getItem(itemId) ?: return
        val checkboxProperty = databaseDao.getProperties(item.databaseId)
            .firstOrNull { it.type == DatabasePropertyType.Checkbox.asDatabaseValue() }
            ?: return
        updatePropertyValue(itemId, checkboxProperty.id, null, checked = checked)
    }

    /**
     * Markiert einen Eintrag als erledigt: setzt den Status auf "Erledigt" und das Erledigt-Häkchen.
     * Dadurch verschwindet die Aufgabe aus den offenen Dashboard-Listen (Filter status != Erledigt),
     * wandert im Board in die Erledigt-Spalte und erscheint in Liste/Tabelle abgehakt – alles konsistent.
     */
    suspend fun completeItem(itemId: String) {
        updateItemStatus(itemId, "Erledigt")
    }

    suspend fun updateItemPropertyByName(itemId: String, propertyName: String, value: String) {
        val item = databaseDao.getItem(itemId) ?: return
        val property = databaseDao.getPropertyByName(item.databaseId, propertyName) ?: return
        updatePropertyValue(itemId, property.id, value)
    }

    private suspend fun copyPageTree(
        source: PageEntity,
        parentPageId: String?,
        now: Long,
        titleOverride: String? = null,
    ): String {
        val copyId = newId()
        pageDao.insert(
            source.copy(
                id = copyId,
                parentPageId = parentPageId,
                title = titleOverride ?: source.title,
                sortOrder = pageDao.nextSortOrder(parentPageId),
                createdAt = now,
                updatedAt = now,
                lastOpenedAt = now,
                isDeleted = false,
            ),
        )
        val copiedBlocks = blockDao.getBlocks(source.id).mapIndexed { index, block ->
            block.copy(
                id = newId(),
                pageId = copyId,
                position = index,
                createdAt = now,
                updatedAt = now,
            )
        }
        blockDao.insertAll(copiedBlocks)
        pageDao.getChildren(source.id).forEach { child ->
            copyPageTree(source = child, parentPageId = copyId, now = now)
        }
        return copyId
    }

    private suspend fun isDescendant(candidatePageId: String, ancestorPageId: String): Boolean {
        var current = pageDao.getPage(candidatePageId)
        while (current != null) {
            if (current.parentPageId == ancestorPageId) return true
            current = current.parentPageId?.let { pageDao.getPage(it) }
        }
        return false
    }

    private suspend fun requireActivePage(pageId: String): PageEntity =
        requireNotNull(pageDao.getPage(pageId)?.takeUnless { it.isDeleted }) { "Die Zielseite existiert nicht mehr." }

    private fun putPropertyUndo(
        undo: JSONArray,
        itemId: String,
        propertyId: String,
        value: PropertyValueEntity?,
    ) {
        undo.put(
            JSONObject()
                .put("kind", "RESTORE_PROPERTY_VALUE")
                .put("itemId", itemId)
                .put("propertyId", propertyId)
                .put("value", value?.toUndoJson() ?: JSONObject.NULL),
        )
    }

    private fun propertyValueForChange(
        existing: PropertyValueEntity?,
        itemId: String,
        property: DatabasePropertyEntity,
        change: AiProposedChange,
        now: Long,
    ): PropertyValueEntity {
        val base = existing ?: PropertyValueEntity(
            id = newId(),
            itemId = itemId,
            propertyId = property.id,
            value = null,
            checked = false,
            numberValue = null,
            dateValue = null,
            updatedAt = now,
        )
        return when (property.type) {
            DatabasePropertyType.Checkbox.asDatabaseValue() -> base.copy(
                checked = change.checked ?: change.value?.toBooleanStrictOrNull()
                    ?: error("Für die Checkbox fehlt ein gültiger Wert."),
                updatedAt = now,
            )
            DatabasePropertyType.Number.asDatabaseValue() -> base.copy(
                numberValue = change.value?.toDoubleOrNull()
                    ?: error("Für die Zahl fehlt ein gültiger Wert."),
                updatedAt = now,
            )
            DatabasePropertyType.Date.asDatabaseValue() -> base.copy(
                value = change.value,
                dateValue = change.value?.toLongOrNull(),
                updatedAt = now,
            )
            else -> base.copy(value = change.value, updatedAt = now)
        }
    }

    private fun BlockEntity.toUndoJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("pageId", pageId)
        .put("type", type)
        .put("content", content)
        .put("checked", checked)
        .put("position", position)
        .put("createdAt", createdAt)
        .put("updatedAt", updatedAt)

    private fun JSONObject.toBlockEntity(): BlockEntity = BlockEntity(
        id = getString("id"),
        pageId = getString("pageId"),
        type = getString("type"),
        content = getString("content"),
        checked = getBoolean("checked"),
        position = getInt("position"),
        createdAt = getLong("createdAt"),
        updatedAt = getLong("updatedAt"),
    )

    private fun PropertyValueEntity.toUndoJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("itemId", itemId)
        .put("propertyId", propertyId)
        .put("value", value ?: JSONObject.NULL)
        .put("checked", checked)
        .put("numberValue", numberValue ?: JSONObject.NULL)
        .put("dateValue", dateValue ?: JSONObject.NULL)
        .put("updatedAt", updatedAt)

    private fun JSONObject.toPropertyValueEntity(): PropertyValueEntity = PropertyValueEntity(
        id = getString("id"),
        itemId = getString("itemId"),
        propertyId = getString("propertyId"),
        value = optStringOrNull("value"),
        checked = getBoolean("checked"),
        numberValue = if (isNull("numberValue")) null else getDouble("numberValue"),
        dateValue = if (isNull("dateValue")) null else getLong("dateValue"),
        updatedAt = getLong("updatedAt"),
    )

    private fun JSONObject.optStringOrNull(name: String): String? =
        if (isNull(name)) null else optString(name).takeIf { it.isNotBlank() }

    private suspend fun collectContextPageIds(pageId: String, includeChildren: Boolean, limit: Int): List<String> {
        if (!includeChildren) return listOf(pageId)
        val ids = mutableListOf(pageId)
        suspend fun walk(parentId: String) {
            if (ids.size >= limit) return
            pageDao.getChildren(parentId).forEach { child ->
                if (ids.size >= limit) return@forEach
                if (!child.isDeleted) {
                    ids += child.id
                    walk(child.id)
                }
            }
        }
        walk(pageId)
        return ids
    }

    private suspend fun buildPageContextDocument(
        pageId: String,
        maxCharacters: Int = 3_200,
        score: Double = 0.0,
    ): AiContextDocument? {
        val page = pageDao.getPage(pageId)?.takeUnless { it.isDeleted } ?: return null
        val path = buildPagePath(page)
        val databaseItem = databaseDao.getItemForPage(pageId)
        val itemDatabase = databaseItem?.let { databaseDao.getDatabase(it.databaseId) }
        val pageDatabase = databaseDao.getDatabaseForPage(pageId)
        val text = buildString {
            appendLine("# ${page.title.ifBlank { "Unbenannt" }}")
            blockDao.getBlocks(pageId)
                .filter { it.type != BlockType.Divider.asDatabaseValue() }
                .filter { it.content.isNotBlank() }
                .take(30)
                .forEach { block ->
                    appendLine("- blockId=${block.id}; type=${block.type}; checked=${block.checked}: ${block.content.take(700)}")
                }
            if (databaseItem != null && itemDatabase != null) {
                appendLine("Datenbankeintrag: ${itemDatabase.name} (databaseId=${itemDatabase.id}, itemId=${databaseItem.id})")
                databaseDao.getPropertyValuesSnapshot(databaseItem.id).forEach { value ->
                    appendLine("- propertyId=${value.propertyId}; ${value.propertyName} [${value.propertyType}]: ${value.value ?: value.numberValue ?: value.checked}")
                }
            }
            if (pageDatabase != null) {
                appendLine("Datenbankschema: ${pageDatabase.name} (databaseId=${pageDatabase.id}, type=${pageDatabase.type})")
                databaseDao.getProperties(pageDatabase.id).forEach { property ->
                    appendLine("- propertyId=${property.id}; ${property.name} [${property.type}]; options=${property.options.orEmpty()}")
                }
            }
        }.take(maxCharacters)
        return AiContextDocument(
            pageId = page.id,
            title = page.title.ifBlank { "Unbenannt" },
            path = path,
            text = text,
            databaseName = itemDatabase?.name ?: pageDatabase?.name,
            updatedAt = page.updatedAt,
            relevanceScore = score,
        )
    }

    private suspend fun buildSelectedBlockContext(
        blockIds: List<String>,
        limit: Int,
        maxCharacters: Int,
    ): List<AiContextDocument> {
        val blocks = blockDao.getBlocksByIds(blockIds.distinct().take(40))
        var remaining = maxCharacters
        return blocks.groupBy { it.pageId }.entries.take(limit).mapNotNull { (pageId, pageBlocks) ->
            val page = pageDao.getPage(pageId)?.takeUnless { it.isDeleted } ?: return@mapNotNull null
            val text = buildString {
                appendLine("# ${page.title.ifBlank { "Unbenannt" }}")
                pageBlocks.sortedBy { it.position }.forEach { block ->
                    appendLine("- blockId=${block.id}; type=${block.type}; checked=${block.checked}: ${block.content.take(1_200)}")
                }
            }.take(remaining.coerceAtMost(3_200))
            remaining -= text.length
            AiContextDocument(page.id, page.title, buildPagePath(page), text, updatedAt = page.updatedAt, relevanceScore = 100.0)
        }
    }

    private fun extractAiSearchTerms(query: String): List<String> {
        val stopWords = setOf(
            "aber", "alle", "auch", "aus", "bei", "bitte", "daraus", "das", "dass", "deine", "der", "die", "dieser",
            "eine", "einen", "einer", "erstelle", "etwas", "für", "habe", "hier", "ich", "ist", "kann", "mach", "meine",
            "dokument", "inhalt", "mit", "nach", "noch", "oder", "schon", "sein", "seite", "soll", "steht", "über", "und", "von", "war", "was", "welche", "wie", "zu",
        )
        return Regex("[\\p{L}\\p{N}][\\p{L}\\p{N}\\-]{2,}")
            .findAll(query.lowercase(Locale.GERMAN))
            .map { it.value }
            .filterNot { it in stopWords }
            .distinct()
            .sortedByDescending { it.length }
            .take(6)
            .toList()
    }

    private fun recencyScore(updatedAt: Long): Double {
        val ageDays = ((System.currentTimeMillis() - updatedAt).coerceAtLeast(0L) / 86_400_000.0)
        return (3.0 - ageDays / 90.0).coerceIn(0.0, 3.0)
    }

    private suspend fun buildPagePath(page: PageEntity): String {
        val titles = mutableListOf(page.title.ifBlank { "Unbenannt" })
        var cursor = page.parentPageId?.let { pageDao.getPage(it) }
        while (cursor != null) {
            titles += cursor.title.ifBlank { "Unbenannt" }
            cursor = cursor.parentPageId?.let { pageDao.getPage(it) }
        }
        return (listOf("Privat") + titles.reversed()).joinToString(" / ")
    }

    private suspend fun softDeleteTree(pageId: String, now: Long) {
        pageDao.softDelete(pageId, now)
        trashDao.insert(TrashEntryEntity(pageId = pageId, deletedAt = now))
        pageDao.getChildren(pageId).forEach { child ->
            softDeleteTree(child.id, now)
        }
    }

    private suspend fun restoreTree(pageId: String, now: Long) {
        pageDao.restore(pageId, now)
        trashDao.delete(pageId)
        pageDao.getChildren(pageId).forEach { child ->
            restoreTree(child.id, now)
        }
    }

    private suspend fun deletePermanentTree(pageId: String) {
        pageDao.getChildren(pageId).forEach { child ->
            deletePermanentTree(child.id)
        }
        trashDao.delete(pageId)
        pageDao.deletePermanent(pageId)
    }

    private suspend fun createDatabasePage(name: String, icon: String, now: Long): String {
        val pageId = newId()
        pageDao.insert(
            PageEntity(
                id = pageId,
                workspaceId = LOCAL_WORKSPACE_ID,
                parentPageId = null,
                title = name,
                icon = icon,
                sortOrder = pageDao.nextSortOrder(null),
                isArchived = false,
                isDeleted = false,
                createdAt = now,
                updatedAt = now,
                lastOpenedAt = now,
            ),
        )
        blockDao.insertAll(
            listOf(
                block(pageId, BlockType.Callout, "Diese Datenbank ist vollständig lokal und offline nutzbar.", 0, now),
                block(pageId, BlockType.Paragraph, "Einträge öffnen sich als eigene Seiten mit Notizen und Eigenschaften.", 1, now + 1),
            ),
        )
        return pageId
    }

    private suspend fun createDatabaseInternal(
        id: String,
        pageId: String,
        name: String,
        type: WorkspaceDatabaseType,
        now: Long,
        seedItems: Boolean,
    ): String {
        databaseDao.insert(
            DatabaseEntity(
                id = id,
                workspaceId = LOCAL_WORKSPACE_ID,
                name = name,
                type = type.asDatabaseValue(),
                pageId = pageId,
                createdAt = now,
                updatedAt = now,
            ),
        )
        val properties = defaultProperties(id)
        databaseDao.insertProperties(properties)
        databaseDao.insertViews(
            listOf(
                DatabaseViewEntity(newId(), id, "Tabelle", DatabaseViewType.Table.asDatabaseValue(), null, 0),
                DatabaseViewEntity(newId(), id, "Liste", DatabaseViewType.List.asDatabaseValue(), null, 1),
                DatabaseViewEntity(newId(), id, "Board", DatabaseViewType.Kanban.asDatabaseValue(), properties.first { it.name == "Status" }.id, 2),
            ),
        )
        if (seedItems) {
            seedItemsForDatabase(id, type, pageId, now)
        }
        return id
    }

    private suspend fun seedDatabases(now: Long) {
        val tasksPage = createDatabasePage("Aufgaben", "tasks", now)
        val tasksDb = createDatabaseInternal("db-tasks", tasksPage, "Aufgaben", WorkspaceDatabaseType.Tasks, now, seedItems = false)
        val projectsPage = createDatabasePage("Projekte", "project", now + 100)
        createDatabaseInternal("db-projects", projectsPage, "Projekte", WorkspaceDatabaseType.Projects, now + 100, seedItems = false)
        val habitsPage = createDatabasePage("Trainingslog", "calendar", now + 200)
        createDatabaseInternal("db-habits", habitsPage, "Trainingslog", WorkspaceDatabaseType.Habits, now + 200, seedItems = false)
        favoriteDao.insert(FavoriteEntity(tasksPage, now + 300))
        recentPageDao.insert(RecentPageEntity(tasksPage, now + 300))
        databaseDao.getDatabase(tasksDb)?.pageId?.let { recentPageDao.insert(RecentPageEntity(it, now + 301)) }
    }

    private suspend fun seedItemsForDatabase(databaseId: String, type: WorkspaceDatabaseType, parentPageId: String, now: Long) {
        val items = when (type) {
            WorkspaceDatabaseType.Tasks -> listOf(
                SeedItem("Mathe-Aufgaben fertigstellen", "In Arbeit", "Hoch", "Schule", false),
                SeedItem("Lauftraining planen", "Nicht begonnen", "Mittel", "Training", false),
                SeedItem("Workspace V2 testen", "Wartet", "Hoch", "Projekt", false),
                SeedItem("Wochenreview schreiben", "Erledigt", "Niedrig", "Privat", true),
            )
            WorkspaceDatabaseType.Projects -> listOf(
                SeedItem("Workspace App", "In Arbeit", "Hoch", "App,Privat", false),
                SeedItem("Schulorganisation", "Nicht begonnen", "Mittel", "Schule", false),
                SeedItem("10-km Trainingsplan", "In Arbeit", "Mittel", "Training", false),
            )
            WorkspaceDatabaseType.Habits -> listOf(
                SeedItem("Morgenlauf", "In Arbeit", "Mittel", "Laufen", false),
                SeedItem("Lernen 45 Minuten", "Nicht begonnen", "Hoch", "Schule", false),
                SeedItem("Abendnotiz", "Erledigt", "Niedrig", "Reflexion", true),
            )
            WorkspaceDatabaseType.Custom -> emptyList()
        }
        items.forEachIndexed { index, seed ->
            val pageId = "${databaseId}-page-$index"
            val itemId = "${databaseId}-item-$index"
            pageDao.insert(
                PageEntity(
                    id = pageId,
                    workspaceId = LOCAL_WORKSPACE_ID,
                    parentPageId = parentPageId,
                    title = seed.title,
                    icon = iconForDatabase(type),
                    sortOrder = index,
                    isArchived = false,
                    isDeleted = false,
                    createdAt = now + index,
                    updatedAt = now + index,
                    lastOpenedAt = now + index,
                ),
            )
            blockDao.insertAll(
                listOf(
                    block(pageId, BlockType.Heading1, "Notizen", 0, now + index),
                    block(pageId, BlockType.Paragraph, "Kurzer Kontext zu ${seed.title}.", 1, now + index + 1),
                    block(pageId, BlockType.Todo, "Nächster sinnvoller Schritt", 2, now + index + 2),
                ),
            )
            databaseDao.insertItem(
                DatabaseItemEntity(
                    id = itemId,
                    databaseId = databaseId,
                    pageId = pageId,
                    sortOrder = index,
                    createdAt = now + index,
                    updatedAt = now + index,
                ),
            )
            insertDefaultValuesForItem(databaseId, itemId, now + index, seed)
        }
    }

    private suspend fun insertDefaultValuesForItem(
        databaseId: String,
        itemId: String,
        now: Long,
        seed: SeedItem = SeedItem("Neue Aufgabe", "Nicht begonnen", "Mittel", "", false),
    ) {
        val properties = databaseDao.getProperties(databaseId)
        val values = properties.mapNotNull { property ->
            val value = when (property.name) {
                "Status" -> seed.status
                "Priorität" -> seed.priority
                "Tags" -> seed.tags
                "Datum" -> today()
                "Erledigt" -> null
                "Notiz" -> ""
                "URL" -> ""
                else -> null
            }
            if (property.type == DatabasePropertyType.Title.asDatabaseValue() ||
                property.type == DatabasePropertyType.CreatedAt.asDatabaseValue() ||
                property.type == DatabasePropertyType.UpdatedAt.asDatabaseValue()
            ) {
                null
            } else {
                PropertyValueEntity(
                    id = newId(),
                    itemId = itemId,
                    propertyId = property.id,
                    value = value,
                    checked = if (property.name == "Erledigt") seed.checked else false,
                    numberValue = null,
                    dateValue = if (property.name == "Datum") now else null,
                    updatedAt = now,
                )
            }
        }
        databaseDao.upsertPropertyValues(values)
    }

    private fun defaultProperties(databaseId: String): List<DatabasePropertyEntity> {
        val specs = listOf(
            "Titel" to DatabasePropertyType.Title,
            "Status" to DatabasePropertyType.Status,
            "Priorität" to DatabasePropertyType.Priority,
            "Tags" to DatabasePropertyType.Tags,
            "Datum" to DatabasePropertyType.Date,
            "Erledigt" to DatabasePropertyType.Checkbox,
            "Zahl" to DatabasePropertyType.Number,
            "Notiz" to DatabasePropertyType.Text,
            "URL" to DatabasePropertyType.Url,
            "Erstellt" to DatabasePropertyType.CreatedAt,
            "Geändert" to DatabasePropertyType.UpdatedAt,
        )
        return specs.mapIndexed { index, (name, type) ->
            DatabasePropertyEntity(
                id = "$databaseId-property-$index",
                databaseId = databaseId,
                name = name,
                type = type.asDatabaseValue(),
                sortOrder = index,
                options = when (type) {
                    DatabasePropertyType.Status -> statusOptions.joinToString(",")
                    DatabasePropertyType.Priority -> priorityOptions.joinToString(",")
                    else -> null
                },
            )
        }
    }

    private fun templateBlocks(pageId: String, template: PageTemplate, now: Long): List<BlockEntity> =
        productiveTemplateSpecs(template).mapIndexed { index, (type, content) ->
            block(pageId, type, content, index, now + index)
        }

    private fun productiveTemplateSpecs(template: PageTemplate): List<Pair<BlockType, String>> = when (template) {
        PageTemplate.Empty -> listOf(BlockType.Paragraph to "")
        // Schnelle Notiz: capture-first. Der erste Absatz ist der große Hero-Schreibbereich
        // (Auto-Fokus, vom Note-Layout hervorgehoben). Danach nur eine ruhige, kurze Struktur:
        // ein „Nächster Schritt"-To-do und ein einklappbarer „Später ansehen"-Bereich.
        PageTemplate.Note -> listOf(
            BlockType.Paragraph to "",
            BlockType.Todo to "",
            BlockType.Paragraph to "",
        )
        PageTemplate.Tasks -> listOf(
            BlockType.Callout to "Was ist heute wirklich wichtig?",
            BlockType.Heading1 to "Heute",
            BlockType.Todo to "Wichtigste Aufgabe des Tages",
            BlockType.Todo to "Kleine Aufgabe, die schnell erledigt ist",
            BlockType.Heading2 to "Diese Woche",
            BlockType.Todo to "Offene Sache einordnen",
            BlockType.Todo to "Termin oder Vorbereitung prüfen",
            BlockType.Heading2 to "Später",
            BlockType.Todo to "Idee parken, ohne sie heute zu verfolgen",
            BlockType.Paragraph to "Wenn es zu viel wird, verschiebe bewusst etwas nach später.",
        )
        PageTemplate.Project -> listOf(
            BlockType.Callout to "Woran erkennst du, dass dieses Projekt gelungen ist?",
            BlockType.BulletList to "In Planung",
            BlockType.Paragraph to "",
            BlockType.Heading3 to "Offene Aufgaben",
            BlockType.Todo to "",
            BlockType.Heading3 to "Meilensteine",
            BlockType.Todo to "",
            BlockType.Heading3 to "Blocker & offene Punkte",
            BlockType.BulletList to "",
            BlockType.Heading3 to "Entscheidungen",
            BlockType.BulletList to "",
            BlockType.Heading3 to "Projektnotizen",
            BlockType.Paragraph to "",
        )
        // Wochenplanung: Das Weekly-Layout rendert diese Blöcke als unterschiedlich gestaltete
        // Zonen-Karten. Der führende Callout wird zur Fokus-Karte; jede Heading3 startet eine
        // eigene Zonen-Karte, deren Körper sich nach Blocktyp unterscheidet (nummeriert = Rang-
        // Badges, Bullet = Termin-Zeilen, To-do = Aufgaben, Toggle = einklappbarer Rückblick).
        // Bewusst ohne Divider (die Karten trennen selbst) und ohne starre Mo–So-Kopie.
        PageTemplate.Weekly -> listOf(
            BlockType.Callout to "Was soll am Ende der Woche erreicht oder leichter sein?",
            BlockType.Heading3 to "Die wichtigsten drei",
            BlockType.NumberedList to "Wichtigster Abschluss",
            BlockType.NumberedList to "Was vorbereitet werden muss",
            BlockType.NumberedList to "Etwas, das klein bleiben darf",
            BlockType.Heading3 to "Termine & Deadlines",
            BlockType.BulletList to "",
            BlockType.Heading3 to "Aufgaben nach Bereichen",
            BlockType.Todo to "Schule oder Arbeit",
            BlockType.Todo to "Projekt",
            BlockType.Todo to "Alltag",
            BlockType.Heading3 to "Rückblick",
            BlockType.Paragraph to "",
        )
        PageTemplate.HabitTracker -> listOf(
            BlockType.Heading1 to "Diese Woche",
            BlockType.Callout to "Wähle wenige Gewohnheiten, die wirklich wichtig sind. Es geht um Sichtbarkeit, nicht um Perfektion.",
            BlockType.Heading2 to "Gewohnheiten",
            BlockType.Todo to "Bewegung oder frische Luft",
            BlockType.Todo to "Konzentrierte Lern- oder Arbeitszeit",
            BlockType.Todo to "Abends kurz reflektieren",
            BlockType.Heading2 to "Check-ins",
            BlockType.Todo to "Montag bewusst abhaken",
            BlockType.Todo to "Dienstag bewusst abhaken",
            BlockType.Todo to "Mittwoch bewusst abhaken",
            BlockType.Todo to "Donnerstag bewusst abhaken",
            BlockType.Todo to "Freitag bewusst abhaken",
            BlockType.Todo to "Wochenende kurz prüfen",
            BlockType.Heading2 to "Wie lief die Woche?",
            BlockType.Paragraph to "Was hat geholfen, was war zu viel, was passt du an?",
        )
        PageTemplate.ProjectPlan -> listOf(
            BlockType.Heading1 to "Plan",
            BlockType.Callout to "Welche Schritte bringen dieses Projekt sichtbar voran?",
            BlockType.Heading2 to "Zielbild",
            BlockType.Paragraph to "Wie sieht ein gutes Ergebnis aus?",
            BlockType.Heading2 to "Meilensteine",
            BlockType.NumberedList to "Erste greifbare Version",
            BlockType.NumberedList to "Feedback oder Prüfung",
            BlockType.NumberedList to "Abschluss oder Übergabe",
            BlockType.Heading2 to "Aufgaben",
            BlockType.Todo to "Nächsten Schritt vorbereiten",
            BlockType.Todo to "Blocker oder Abhängigkeit klären",
            BlockType.Heading2 to "Entscheidungen",
            BlockType.BulletList to "Was wurde entschieden und warum?",
            BlockType.Heading2 to "Risiken und offene Fragen",
            BlockType.Toggle to "Was könnte das Projekt verzögern?",
            BlockType.Heading2 to "Nächster Review",
            BlockType.Paragraph to "Wann schaust du wieder bewusst auf diesen Plan?",
        )
        // Aufgaben-Datenbank: nur eine kurze, nicht dominante Einführung als Block. Das echte,
        // funktionsfähige Aufgaben-Panel (Schnell-Erfassung, Ansichten, Item-Liste) rendert der
        // Editor darunter aus der verknüpften Datenbank – keine Attrappe, sondern echte Funktion.
        PageTemplate.TaskDatabase -> emptyList()
        PageTemplate.CustomDatabase -> listOf(
            BlockType.Heading1 to "Freie Datenbank",
            BlockType.Callout to "Ein flexibler Startpunkt für Sammlungen, Listen oder kleine Inventare.",
            BlockType.Paragraph to "Passe Eigenschaften und Ansichten erst an, wenn klar ist, was du sammeln möchtest.",
        )
        PageTemplate.LearningPlan -> listOf(
            BlockType.Callout to "Was möchtest du am Ende sicher erklären oder anwenden können?",
            BlockType.Paragraph to "",
            BlockType.BulletList to "",
            BlockType.Heading3 to "Themen & Lerneinheiten",
            BlockType.Todo to "",
            BlockType.Heading3 to "Wiederholen",
            BlockType.Todo to "",
            BlockType.Heading3 to "Offene Fragen",
            BlockType.BulletList to "",
            BlockType.Heading3 to "Material",
            BlockType.BulletList to "",
            BlockType.Heading3 to "Lernnotizen",
            BlockType.Paragraph to "",
        )
        PageTemplate.TrainingLog -> listOf(
            BlockType.BulletList to "",
            BlockType.BulletList to "",
            BlockType.BulletList to "",
            BlockType.BulletList to "",
            BlockType.BulletList to "",
            BlockType.Heading3 to "Wie hat es sich angefühlt?",
            BlockType.Paragraph to "",
            BlockType.Heading3 to "Was lief gut?",
            BlockType.BulletList to "",
            BlockType.Heading3 to "Beschwerden & Besonderheiten",
            BlockType.BulletList to "",
            BlockType.Heading3 to "Nächste Einheit",
            BlockType.Todo to "",
        )
        PageTemplate.Journal -> listOf(
            BlockType.Heading1 to "Was beschäftigt dich gerade?",
            BlockType.Paragraph to "Schreibe kurz auf, was gerade präsent ist.",
            BlockType.Heading2 to "Was war heute gut?",
            BlockType.Paragraph to "Ein Moment, der funktioniert hat.",
            BlockType.Heading2 to "Was war schwierig?",
            BlockType.Paragraph to "Etwas, das Energie gekostet hat.",
            BlockType.Heading2 to "Wofür bist du dankbar?",
            BlockType.BulletList to "Eine kleine, konkrete Sache",
            BlockType.Heading2 to "Was möchtest du morgen mitnehmen?",
            BlockType.Paragraph to "Ein Gedanke oder ein nächster Schritt.",
        )
        PageTemplate.MeetingNote -> listOf(
            BlockType.Heading1 to "Thema",
            BlockType.Paragraph to "Worum geht es?",
            BlockType.Heading2 to "Teilnehmer",
            BlockType.BulletList to "Name oder Rolle",
            BlockType.Heading2 to "Agenda",
            BlockType.NumberedList to "Punkt, der geklärt werden soll",
            BlockType.NumberedList to "Entscheidung oder Austausch",
            BlockType.Heading2 to "Notizen",
            BlockType.Paragraph to "Wichtige Aussagen, Kontext oder Fragen.",
            BlockType.Heading2 to "Entscheidungen",
            BlockType.BulletList to "Was wurde entschieden?",
            BlockType.Heading2 to "Nächste Schritte",
            BlockType.Todo to "Konkreten nächsten Schritt festhalten",
            BlockType.Todo to "Zuständigkeit und Termin ergänzen",
            BlockType.Heading2 to "Zuständigkeiten",
            BlockType.BulletList to "Wer übernimmt was?",
        )
    }

    private fun block(pageId: String, type: BlockType, content: String, position: Int, now: Long): BlockEntity =
        BlockEntity(
            id = newId(),
            pageId = pageId,
            type = type.asDatabaseValue(),
            content = content,
            checked = false,
            position = position,
            createdAt = now,
            updatedAt = now,
        )

    private fun defaultContentFor(type: BlockType): String = quietDefaultContentFor(type) ?: when (type) {
        BlockType.Paragraph -> ""
        BlockType.Heading1, BlockType.Heading2, BlockType.Heading3 -> "Neue Überschrift"
        BlockType.BulletList -> "Listenpunkt"
        BlockType.NumberedList -> "Listeneintrag"
        BlockType.Todo -> ""
        BlockType.Quote -> "Zitat"
        BlockType.Callout -> "Hinweis"
        BlockType.Divider -> ""
        BlockType.Toggle -> "Toggle"
        BlockType.ChildPage -> "Neue Unterseite"
        BlockType.Image -> ""
        BlockType.Code -> ""
    }

    private fun quietDefaultContentFor(type: BlockType): String? = when (type) {
        BlockType.ChildPage -> "Neue Unterseite"
        else -> ""
    }

    private fun iconFor(template: PageTemplate): String = when (template) {
        PageTemplate.Empty -> "page"
        // Eigene Icon-Keys für die spezialisierten Vorlagen: der Editor erkennt sie darüber
        // eindeutig und rendert je ein eigenes Layout – ohne Kollision mit anderen Vorlagen, die
        // sich note/calendar/tasks teilen, und ohne Schema-Migration.
        PageTemplate.Note -> "quicknote"
        PageTemplate.Weekly -> "weekplan"
        PageTemplate.TaskDatabase -> "taskdb"
        PageTemplate.Tasks -> "tasks"
        PageTemplate.Project -> "projectspace"
        PageTemplate.ProjectPlan -> "project"
        PageTemplate.HabitTracker -> "calendar"
        PageTemplate.TrainingLog -> "traininglog"
        PageTemplate.LearningPlan -> "learningplan"
        PageTemplate.Journal, PageTemplate.MeetingNote -> "note"
        PageTemplate.CustomDatabase -> "database"
    }

    private fun iconForDatabase(type: WorkspaceDatabaseType): String = when (type) {
        WorkspaceDatabaseType.Tasks -> "tasks"
        WorkspaceDatabaseType.Projects -> "project"
        WorkspaceDatabaseType.Habits -> "calendar"
        WorkspaceDatabaseType.Custom -> "database"
    }

    private fun iconForDatabaseType(type: String): String = iconForDatabase(
        when (type) {
            WorkspaceDatabaseType.Projects.asDatabaseValue() -> WorkspaceDatabaseType.Projects
            WorkspaceDatabaseType.Habits.asDatabaseValue() -> WorkspaceDatabaseType.Habits
            WorkspaceDatabaseType.Custom.asDatabaseValue() -> WorkspaceDatabaseType.Custom
            else -> WorkspaceDatabaseType.Tasks
        },
    )

    private fun today(): String = SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY).format(Date())

    private fun newId(): String = UUID.randomUUID().toString()

    private fun Int.floorMod(other: Int): Int = ((this % other) + other) % other

    companion object {
        const val LOCAL_WORKSPACE_ID = "local-workspace"
        val statusOptions = listOf("Nicht begonnen", "In Arbeit", "Wartet", "Erledigt")
        val priorityOptions = listOf("Niedrig", "Mittel", "Hoch")
    }
}

private object SamplePages {
    fun create(now: Long): SeedData {
        val dashboard = page("page-dashboard", "Mein Dashboard", "home", 0, now)
        val school = page("page-school", "Schule", "school", 1, now + 1)
        val training = page("page-training", "Lauftraining", "run", 2, now + 2)
        val projects = page("page-projects", "Projekte", "project", 3, now + 3)
        val weeklyTasks = page("page-weekly-tasks", "Aufgaben für diese Woche", "tasks", 0, now + 4, dashboard.id)
        val checklist = page("page-checklist", "Checkliste Lauftraining", "checklist", 0, now + 5, weeklyTasks.id)
        val learning = page("page-learning", "Mathe Lernplan", "note", 0, now + 6, school.id)
        val sprint = page("page-sprint", "Workspace App", "project", 0, now + 7, projects.id)

        val blocks = buildList {
            addAll(blocks(dashboard.id, now, BlockType.Heading1 to "Heute", BlockType.Callout to "Ein ruhiger Ort für Notizen, Aufgaben und persönliche Projekte.", BlockType.Todo to "Wochenplanung kurz prüfen", BlockType.Todo to "Neue Ideen in Projekte einsortieren", BlockType.Divider to "", BlockType.Paragraph to "Zuletzt wichtig: Schule, Lauftraining und Workspace App."))
            addAll(blocks(school.id, now, BlockType.Heading1 to "Schule", BlockType.Paragraph to "Unterricht, Lernpläne und offene Abgaben an einem Ort.", BlockType.Todo to "Mathe-Aufgaben bis Mittwoch fertig machen"))
            addAll(blocks(training.id, now, BlockType.Heading1 to "Lauftraining", BlockType.Paragraph to "Ziel: drei ruhige Läufe pro Woche und ein längerer Lauf am Wochenende.", BlockType.Todo to "Schuhe prüfen", BlockType.Todo to "Intervalltraining einplanen"))
            addAll(blocks(projects.id, now, BlockType.Heading1 to "Aktive Projekte", BlockType.Paragraph to "Kleine, klare Projektseiten statt voller Dashboards.", BlockType.Todo to "Workspace App V2 testen"))
            addAll(blocks(weeklyTasks.id, now, BlockType.Heading1 to "Aufgaben für diese Woche", BlockType.Todo to "Schulnotizen nacharbeiten", BlockType.Todo to "Lauftraining planen", BlockType.Todo to "Projektideen priorisieren", BlockType.Divider to "", BlockType.Paragraph to "Alles bleibt lokal auf dem Gerät."))
            addAll(blocks(checklist.id, now, BlockType.Heading1 to "Vor dem Lauf", BlockType.Todo to "Trinkflasche füllen", BlockType.Todo to "Route prüfen", BlockType.Todo to "Kurzes Warm-up"))
            addAll(blocks(learning.id, now, BlockType.Heading1 to "Nächste Lerneinheit", BlockType.Paragraph to "Fokus auf Funktionen, Graphen und Wiederholung der Aufgaben.", BlockType.Todo to "Formelsammlung aktualisieren"))
            addAll(blocks(sprint.id, now, BlockType.Heading1 to "V2", BlockType.Paragraph to "Offline-first Workspace mit Block-Editor, Datenbanken und Dashboard.", BlockType.Todo to "Build ausführen", BlockType.Todo to "Board testen"))
        }

        return SeedData(
            pages = listOf(dashboard, school, training, projects, weeklyTasks, checklist, learning, sprint),
            blocks = blocks,
            favoritePageIds = listOf(dashboard.id, weeklyTasks.id),
            recentPageIds = listOf(dashboard.id, weeklyTasks.id, training.id, sprint.id),
        )
    }

    private fun page(
        id: String,
        title: String,
        icon: String,
        sortOrder: Int,
        now: Long,
        parentPageId: String? = null,
    ) = PageEntity(
        id = id,
        workspaceId = WorkspaceRepository.LOCAL_WORKSPACE_ID,
        parentPageId = parentPageId,
        title = title,
        icon = icon,
        sortOrder = sortOrder,
        isArchived = false,
        isDeleted = false,
        createdAt = now,
        updatedAt = now,
        lastOpenedAt = now,
    )

    private fun blocks(
        pageId: String,
        now: Long,
        vararg specs: Pair<BlockType, String>,
    ): List<BlockEntity> = specs.mapIndexed { index, (type, content) ->
        BlockEntity(
            id = "$pageId-block-$index",
            pageId = pageId,
            type = type.asDatabaseValue(),
            content = content,
            checked = false,
            position = index,
            createdAt = now + index,
            updatedAt = now + index,
        )
    }
}

private data class SeedData(
    val pages: List<PageEntity>,
    val blocks: List<BlockEntity>,
    val favoritePageIds: List<String>,
    val recentPageIds: List<String>,
)

private data class SeedItem(
    val title: String,
    val status: String,
    val priority: String,
    val tags: String,
    val checked: Boolean,
)
