package com.example.workspace.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.ColumnInfo
import androidx.room.PrimaryKey

@Entity(tableName = "workspaces")
data class WorkspaceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val createdAt: Long,
)

@Entity(
    tableName = "pages",
    foreignKeys = [
        ForeignKey(
            entity = WorkspaceEntity::class,
            parentColumns = ["id"],
            childColumns = ["workspaceId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index("workspaceId"),
        Index("parentPageId"),
        Index("isDeleted"),
        Index("updatedAt"),
    ],
)
data class PageEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val parentPageId: String?,
    val title: String,
    val icon: String?,
    val sortOrder: Int,
    val isArchived: Boolean,
    val isDeleted: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val lastOpenedAt: Long?,
)

@Entity(
    tableName = "blocks",
    foreignKeys = [
        ForeignKey(
            entity = PageEntity::class,
            parentColumns = ["id"],
            childColumns = ["pageId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index("pageId"),
        Index("position"),
    ],
)
data class BlockEntity(
    @PrimaryKey val id: String,
    val pageId: String,
    val type: String,
    val content: String,
    val checked: Boolean,
    val position: Int,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(
    tableName = "favorites",
    foreignKeys = [
        ForeignKey(
            entity = PageEntity::class,
            parentColumns = ["id"],
            childColumns = ["pageId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class FavoriteEntity(
    @PrimaryKey val pageId: String,
    val createdAt: Long,
)

@Entity(
    tableName = "recent_pages",
    foreignKeys = [
        ForeignKey(
            entity = PageEntity::class,
            parentColumns = ["id"],
            childColumns = ["pageId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class RecentPageEntity(
    @PrimaryKey val pageId: String,
    val openedAt: Long,
)

@Entity(
    tableName = "trash_entries",
    foreignKeys = [
        ForeignKey(
            entity = PageEntity::class,
            parentColumns = ["id"],
            childColumns = ["pageId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class TrashEntryEntity(
    @PrimaryKey val pageId: String,
    val deletedAt: Long,
)

@Entity(
    tableName = "databases",
    foreignKeys = [
        ForeignKey(
            entity = WorkspaceEntity::class,
            parentColumns = ["id"],
            childColumns = ["workspaceId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = PageEntity::class,
            parentColumns = ["id"],
            childColumns = ["pageId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index("workspaceId"),
        Index("pageId"),
        Index("type"),
    ],
)
data class DatabaseEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val name: String,
    val type: String,
    val pageId: String?,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(
    tableName = "database_properties",
    foreignKeys = [
        ForeignKey(
            entity = DatabaseEntity::class,
            parentColumns = ["id"],
            childColumns = ["databaseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index("databaseId"),
        Index(value = ["databaseId", "name"], unique = true),
    ],
)
data class DatabasePropertyEntity(
    @PrimaryKey val id: String,
    val databaseId: String,
    val name: String,
    val type: String,
    val sortOrder: Int,
    val options: String?,
)

@Entity(
    tableName = "database_items",
    foreignKeys = [
        ForeignKey(
            entity = DatabaseEntity::class,
            parentColumns = ["id"],
            childColumns = ["databaseId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = PageEntity::class,
            parentColumns = ["id"],
            childColumns = ["pageId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index("databaseId"),
        Index(value = ["pageId"], unique = true),
        Index("updatedAt"),
    ],
)
data class DatabaseItemEntity(
    @PrimaryKey val id: String,
    val databaseId: String,
    val pageId: String,
    val sortOrder: Int,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(
    tableName = "property_values",
    foreignKeys = [
        ForeignKey(
            entity = DatabaseItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["itemId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = DatabasePropertyEntity::class,
            parentColumns = ["id"],
            childColumns = ["propertyId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index("itemId"),
        Index("propertyId"),
        Index(value = ["itemId", "propertyId"], unique = true),
        Index("value"),
    ],
)
data class PropertyValueEntity(
    @PrimaryKey val id: String,
    val itemId: String,
    val propertyId: String,
    val value: String?,
    val checked: Boolean,
    val numberValue: Double?,
    val dateValue: Long?,
    val updatedAt: Long,
)

@Entity(
    tableName = "database_views",
    foreignKeys = [
        ForeignKey(
            entity = DatabaseEntity::class,
            parentColumns = ["id"],
            childColumns = ["databaseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index("databaseId"),
    ],
)
data class DatabaseViewEntity(
    @PrimaryKey val id: String,
    val databaseId: String,
    val name: String,
    val type: String,
    val groupByPropertyId: String?,
    val sortOrder: Int,
)

@Entity(
    tableName = "ai_chats",
    indices = [
        Index("updatedAt"),
    ],
)
data class AiChatEntity(
    @PrimaryKey val id: String,
    val title: String,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(
    tableName = "ai_messages",
    indices = [
        Index("chatId"),
        Index("createdAt"),
    ],
)
data class AiMessageEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(defaultValue = "'default-ai-chat'")
    val chatId: String,
    val role: String,
    val text: String,
    val sourcesJson: String,
    val createdAt: Long,
    val isError: Boolean,
)

@Entity(
    tableName = "ai_action_proposals",
    foreignKeys = [
        ForeignKey(
            entity = AiChatEntity::class,
            parentColumns = ["id"],
            childColumns = ["chatId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("chatId"), Index("messageId"), Index("status")],
)
data class AiActionProposalEntity(
    @PrimaryKey val id: String,
    val chatId: String,
    val messageId: String,
    val actionType: String,
    val title: String,
    val explanation: String,
    val affectedPageIdsJson: String,
    val affectedBlockIdsJson: String,
    val sourcePageIdsJson: String,
    val preview: String,
    val documentPlanJson: String?,
    val changesJson: String,
    val riskLevel: String,
    val isDestructive: Boolean,
    val canUndo: Boolean,
    val status: String,
    val resultPageId: String?,
    val errorMessage: String?,
    val undoJson: String?,
    val createdAt: Long,
    val updatedAt: Long,
)

data class PageSummaryEntity(
    val id: String,
    val title: String,
    val icon: String?,
    val parentTitle: String?,
    val snippet: String?,
    val updatedAt: Long,
    val lastOpenedAt: Long?,
    val isFavorite: Boolean,
    val hasChildren: Boolean,
)

data class SearchResultEntity(
    val pageId: String,
    val title: String,
    val icon: String?,
    val parentTitle: String?,
    val snippet: String?,
    val updatedAt: Long,
)

data class DatabaseItemSummaryEntity(
    val id: String,
    val databaseId: String,
    val pageId: String,
    val title: String,
    val icon: String?,
    val status: String?,
    val priority: String?,
    val tags: String?,
    val date: String?,
    val checked: Boolean,
    val numberValue: Double?,
    val textValue: String?,
    val url: String?,
    val createdAt: Long,
    val updatedAt: Long,
)

data class DatabaseItemCountEntity(
    val databaseId: String,
    val itemCount: Int,
)

data class PropertyValueWithPropertyEntity(
    val propertyId: String,
    val propertyName: String,
    val propertyType: String,
    val value: String?,
    val checked: Boolean,
    val numberValue: Double?,
    val dateValue: Long?,
)

data class TrashPageEntity(
    val pageId: String,
    val title: String,
    val icon: String?,
    val parentTitle: String?,
    val snippet: String?,
    val deletedAt: Long,
)
