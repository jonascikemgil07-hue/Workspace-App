package com.example.workspace.data

import androidx.room.withTransaction
import com.example.workspace.core.database.BlockEntity
import com.example.workspace.core.database.DatabaseEntity
import com.example.workspace.core.database.DatabaseItemEntity
import com.example.workspace.core.database.DatabasePropertyEntity
import com.example.workspace.core.database.DatabaseViewEntity
import com.example.workspace.core.database.PageEntity
import com.example.workspace.core.database.PropertyValueEntity
import com.example.workspace.core.database.TrashEntryEntity
import com.example.workspace.core.database.WorkspaceDatabase
import com.example.workspace.core.database.WorkspaceEntity
import org.json.JSONArray
import org.json.JSONObject

data class BackupResult(
    val pages: Int,
    val blocks: Int,
    val databases: Int,
)

class BackupRepository(
    private val database: WorkspaceDatabase,
) {
    private val workspaceDao = database.workspaceDao()
    private val pageDao = database.pageDao()
    private val blockDao = database.blockDao()
    private val databaseDao = database.databaseDao()
    private val trashDao = database.trashDao()

    suspend fun exportJson(): String {
        val root = JSONObject()
            .put("type", "workspace-backup")
            .put("version", 1)
            .put("exportedAt", System.currentTimeMillis())
            .put("workspaces", JSONArray().also { array ->
                workspaceDao.getAllForBackup().forEach { array.put(it.toJson()) }
            })
            .put("pages", JSONArray().also { array ->
                pageDao.getAllPagesForBackup().forEach { array.put(it.toJson()) }
            })
            .put("blocks", JSONArray().also { array ->
                blockDao.getAllBlocksForBackup().forEach { array.put(it.toJson()) }
            })
            .put("databases", JSONArray().also { array ->
                databaseDao.getAllDatabasesForBackup().forEach { array.put(it.toJson()) }
            })
            .put("databaseProperties", JSONArray().also { array ->
                databaseDao.getAllPropertiesForBackup().forEach { array.put(it.toJson()) }
            })
            .put("databaseItems", JSONArray().also { array ->
                databaseDao.getAllItemsForBackup().forEach { array.put(it.toJson()) }
            })
            .put("propertyValues", JSONArray().also { array ->
                databaseDao.getAllValuesForBackup().forEach { array.put(it.toJson()) }
            })
            .put("databaseViews", JSONArray().also { array ->
                databaseDao.getAllViewsForBackup().forEach { array.put(it.toJson()) }
            })
            .put("trashEntries", JSONArray().also { array ->
                trashDao.getAllTrashEntriesForBackup().forEach { array.put(it.toJson()) }
            })
        return root.toString(2)
    }

    suspend fun importJson(json: String): BackupResult {
        val root = JSONObject(json)
        require(root.optString("type") == "workspace-backup") { "Die Datei ist keine Workspace-Sicherung." }
        var pageCount = 0
        var blockCount = 0
        var databaseCount = 0
        database.withTransaction {
            val workspaces = root.optJSONArray("workspaces").mapObjects { it.toWorkspace() }
            for (workspace in workspaces) {
                workspaceDao.insert(workspace)
            }
            val pages = root.optJSONArray("pages").mapObjects { it.toPage() }
            pageDao.insertAll(pages)
            pageCount = pages.size
            val blocks = root.optJSONArray("blocks").mapObjects { it.toBlock() }
            blockDao.insertAll(blocks)
            blockCount = blocks.size
            val databases = root.optJSONArray("databases").mapObjects { it.toDatabase() }
            databaseDao.insertAll(databases)
            databaseCount = databases.size
            databaseDao.insertProperties(root.optJSONArray("databaseProperties").mapObjects { it.toDatabaseProperty() })
            databaseDao.insertItems(root.optJSONArray("databaseItems").mapObjects { it.toDatabaseItem() })
            databaseDao.upsertPropertyValues(root.optJSONArray("propertyValues").mapObjects { it.toPropertyValue() })
            databaseDao.insertViews(root.optJSONArray("databaseViews").mapObjects { it.toDatabaseView() })
            trashDao.insertAll(root.optJSONArray("trashEntries").mapObjects { it.toTrashEntry() })
        }
        return BackupResult(pageCount, blockCount, databaseCount)
    }

    suspend fun exportPageMarkdown(pageId: String): String {
        val page = pageDao.getPage(pageId) ?: return ""
        val blocks = blockDao.getBlocks(pageId)
        return buildString {
            appendLine("# ${page.title.ifBlank { "Unbenannt" }}")
            appendLine()
            blocks.forEach { block ->
                when (block.type) {
                    "Heading1" -> appendLine("# ${block.content}")
                    "Heading2" -> appendLine("## ${block.content}")
                    "Heading3" -> appendLine("### ${block.content}")
                    "BulletList" -> appendLine("- ${block.content}")
                    "NumberedList" -> appendLine("1. ${block.content}")
                    "Todo" -> appendLine("- [${if (block.checked) "x" else " "}] ${block.content}")
                    "Quote" -> appendLine("> ${block.content}")
                    "Divider" -> appendLine("---")
                    "Code" -> appendLine("`${block.content}`")
                    else -> appendLine(block.content)
                }
            }
        }
    }
}

private fun WorkspaceEntity.toJson() = JSONObject()
    .put("id", id)
    .put("name", name)
    .put("createdAt", createdAt)

private fun PageEntity.toJson() = JSONObject()
    .put("id", id)
    .put("workspaceId", workspaceId)
    .put("parentPageId", parentPageId)
    .put("title", title)
    .put("icon", icon)
    .put("sortOrder", sortOrder)
    .put("isArchived", isArchived)
    .put("isDeleted", isDeleted)
    .put("createdAt", createdAt)
    .put("updatedAt", updatedAt)
    .put("lastOpenedAt", lastOpenedAt)

private fun BlockEntity.toJson() = JSONObject()
    .put("id", id)
    .put("pageId", pageId)
    .put("type", type)
    .put("content", content)
    .put("checked", checked)
    .put("position", position)
    .put("createdAt", createdAt)
    .put("updatedAt", updatedAt)

private fun DatabaseEntity.toJson() = JSONObject()
    .put("id", id)
    .put("workspaceId", workspaceId)
    .put("name", name)
    .put("type", type)
    .put("pageId", pageId)
    .put("createdAt", createdAt)
    .put("updatedAt", updatedAt)

private fun DatabasePropertyEntity.toJson() = JSONObject()
    .put("id", id)
    .put("databaseId", databaseId)
    .put("name", name)
    .put("type", type)
    .put("sortOrder", sortOrder)
    .put("options", options)

private fun DatabaseItemEntity.toJson() = JSONObject()
    .put("id", id)
    .put("databaseId", databaseId)
    .put("pageId", pageId)
    .put("sortOrder", sortOrder)
    .put("createdAt", createdAt)
    .put("updatedAt", updatedAt)

private fun PropertyValueEntity.toJson() = JSONObject()
    .put("id", id)
    .put("itemId", itemId)
    .put("propertyId", propertyId)
    .put("value", value)
    .put("checked", checked)
    .put("numberValue", numberValue)
    .put("dateValue", dateValue)
    .put("updatedAt", updatedAt)

private fun DatabaseViewEntity.toJson() = JSONObject()
    .put("id", id)
    .put("databaseId", databaseId)
    .put("name", name)
    .put("type", type)
    .put("groupByPropertyId", groupByPropertyId)
    .put("sortOrder", sortOrder)

private fun TrashEntryEntity.toJson() = JSONObject()
    .put("pageId", pageId)
    .put("deletedAt", deletedAt)

private fun JSONObject.toWorkspace() = WorkspaceEntity(
    id = getString("id"),
    name = getString("name"),
    createdAt = getLong("createdAt"),
)

private fun JSONObject.toPage() = PageEntity(
    id = getString("id"),
    workspaceId = getString("workspaceId"),
    parentPageId = nullableString("parentPageId"),
    title = getString("title"),
    icon = nullableString("icon"),
    sortOrder = getInt("sortOrder"),
    isArchived = getBoolean("isArchived"),
    isDeleted = getBoolean("isDeleted"),
    createdAt = getLong("createdAt"),
    updatedAt = getLong("updatedAt"),
    lastOpenedAt = nullableLong("lastOpenedAt"),
)

private fun JSONObject.toBlock() = BlockEntity(
    id = getString("id"),
    pageId = getString("pageId"),
    type = getString("type"),
    content = optString("content"),
    checked = optBoolean("checked"),
    position = getInt("position"),
    createdAt = getLong("createdAt"),
    updatedAt = getLong("updatedAt"),
)

private fun JSONObject.toDatabase() = DatabaseEntity(
    id = getString("id"),
    workspaceId = getString("workspaceId"),
    name = getString("name"),
    type = getString("type"),
    pageId = nullableString("pageId"),
    createdAt = getLong("createdAt"),
    updatedAt = getLong("updatedAt"),
)

private fun JSONObject.toDatabaseProperty() = DatabasePropertyEntity(
    id = getString("id"),
    databaseId = getString("databaseId"),
    name = getString("name"),
    type = getString("type"),
    sortOrder = getInt("sortOrder"),
    options = nullableString("options"),
)

private fun JSONObject.toDatabaseItem() = DatabaseItemEntity(
    id = getString("id"),
    databaseId = getString("databaseId"),
    pageId = getString("pageId"),
    sortOrder = getInt("sortOrder"),
    createdAt = getLong("createdAt"),
    updatedAt = getLong("updatedAt"),
)

private fun JSONObject.toPropertyValue() = PropertyValueEntity(
    id = getString("id"),
    itemId = getString("itemId"),
    propertyId = getString("propertyId"),
    value = nullableString("value"),
    checked = optBoolean("checked"),
    numberValue = nullableDouble("numberValue"),
    dateValue = nullableLong("dateValue"),
    updatedAt = getLong("updatedAt"),
)

private fun JSONObject.toDatabaseView() = DatabaseViewEntity(
    id = getString("id"),
    databaseId = getString("databaseId"),
    name = getString("name"),
    type = getString("type"),
    groupByPropertyId = nullableString("groupByPropertyId"),
    sortOrder = getInt("sortOrder"),
)

private fun JSONObject.toTrashEntry() = TrashEntryEntity(
    pageId = getString("pageId"),
    deletedAt = getLong("deletedAt"),
)

private fun JSONArray?.forEachObject(block: (JSONObject) -> Unit) {
    if (this == null) return
    for (index in 0 until length()) {
        optJSONObject(index)?.let(block)
    }
}

private fun <T> JSONArray?.mapObjects(block: (JSONObject) -> T): List<T> {
    if (this == null) return emptyList()
    return buildList {
        for (index in 0 until length()) {
            optJSONObject(index)?.let { add(block(it)) }
        }
    }
}

private fun JSONObject.nullableString(key: String): String? =
    if (isNull(key)) null else optString(key)

private fun JSONObject.nullableLong(key: String): Long? =
    if (isNull(key)) null else optLong(key)

private fun JSONObject.nullableDouble(key: String): Double? =
    if (isNull(key)) null else optDouble(key)
