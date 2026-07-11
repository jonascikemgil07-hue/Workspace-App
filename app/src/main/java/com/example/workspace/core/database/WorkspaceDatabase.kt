package com.example.workspace.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        WorkspaceEntity::class,
        PageEntity::class,
        BlockEntity::class,
        FavoriteEntity::class,
        RecentPageEntity::class,
        TrashEntryEntity::class,
        DatabaseEntity::class,
        DatabasePropertyEntity::class,
        DatabaseItemEntity::class,
        PropertyValueEntity::class,
        DatabaseViewEntity::class,
        AiChatEntity::class,
        AiMessageEntity::class,
        AiActionProposalEntity::class,
    ],
    version = 5,
    exportSchema = false,
)
abstract class WorkspaceDatabase : RoomDatabase() {
    abstract fun workspaceDao(): WorkspaceDao
    abstract fun pageDao(): PageDao
    abstract fun blockDao(): BlockDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun recentPageDao(): RecentPageDao
    abstract fun trashDao(): TrashDao
    abstract fun databaseDao(): DatabaseDao
    abstract fun aiDao(): AiDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `databases` (
                        `id` TEXT NOT NULL,
                        `workspaceId` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `pageId` TEXT,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`workspaceId`) REFERENCES `workspaces`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`pageId`) REFERENCES `pages`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_databases_workspaceId` ON `databases` (`workspaceId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_databases_pageId` ON `databases` (`pageId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_databases_type` ON `databases` (`type`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `database_properties` (
                        `id` TEXT NOT NULL,
                        `databaseId` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `options` TEXT,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`databaseId`) REFERENCES `databases`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_database_properties_databaseId` ON `database_properties` (`databaseId`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_database_properties_databaseId_name` ON `database_properties` (`databaseId`, `name`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `database_items` (
                        `id` TEXT NOT NULL,
                        `databaseId` TEXT NOT NULL,
                        `pageId` TEXT NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`databaseId`) REFERENCES `databases`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`pageId`) REFERENCES `pages`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_database_items_databaseId` ON `database_items` (`databaseId`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_database_items_pageId` ON `database_items` (`pageId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_database_items_updatedAt` ON `database_items` (`updatedAt`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `property_values` (
                        `id` TEXT NOT NULL,
                        `itemId` TEXT NOT NULL,
                        `propertyId` TEXT NOT NULL,
                        `value` TEXT,
                        `checked` INTEGER NOT NULL,
                        `numberValue` REAL,
                        `dateValue` INTEGER,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`itemId`) REFERENCES `database_items`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`propertyId`) REFERENCES `database_properties`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_property_values_itemId` ON `property_values` (`itemId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_property_values_propertyId` ON `property_values` (`propertyId`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_property_values_itemId_propertyId` ON `property_values` (`itemId`, `propertyId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_property_values_value` ON `property_values` (`value`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `database_views` (
                        `id` TEXT NOT NULL,
                        `databaseId` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `groupByPropertyId` TEXT,
                        `sortOrder` INTEGER NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`databaseId`) REFERENCES `databases`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_database_views_databaseId` ON `database_views` (`databaseId`)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ai_messages` (
                        `id` TEXT NOT NULL,
                        `role` TEXT NOT NULL,
                        `text` TEXT NOT NULL,
                        `sourcesJson` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `isError` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_ai_messages_createdAt` ON `ai_messages` (`createdAt`)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val now = System.currentTimeMillis()
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ai_chats` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_ai_chats_updatedAt` ON `ai_chats` (`updatedAt`)")
                db.execSQL("ALTER TABLE `ai_messages` ADD COLUMN `chatId` TEXT NOT NULL DEFAULT 'default-ai-chat'")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_ai_messages_chatId` ON `ai_messages` (`chatId`)")
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO `ai_chats` (`id`, `title`, `createdAt`, `updatedAt`)
                    VALUES (
                        'default-ai-chat',
                        'Erster Chat',
                        COALESCE((SELECT MIN(`createdAt`) FROM `ai_messages`), $now),
                        COALESCE((SELECT MAX(`createdAt`) FROM `ai_messages`), $now)
                    )
                    """.trimIndent(),
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ai_action_proposals` (
                        `id` TEXT NOT NULL,
                        `chatId` TEXT NOT NULL,
                        `messageId` TEXT NOT NULL,
                        `actionType` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `explanation` TEXT NOT NULL,
                        `affectedPageIdsJson` TEXT NOT NULL,
                        `affectedBlockIdsJson` TEXT NOT NULL,
                        `sourcePageIdsJson` TEXT NOT NULL,
                        `preview` TEXT NOT NULL,
                        `documentPlanJson` TEXT,
                        `changesJson` TEXT NOT NULL,
                        `riskLevel` TEXT NOT NULL,
                        `isDestructive` INTEGER NOT NULL,
                        `canUndo` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `resultPageId` TEXT,
                        `errorMessage` TEXT,
                        `undoJson` TEXT,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`chatId`) REFERENCES `ai_chats`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_ai_action_proposals_chatId` ON `ai_action_proposals` (`chatId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_ai_action_proposals_messageId` ON `ai_action_proposals` (`messageId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_ai_action_proposals_status` ON `ai_action_proposals` (`status`)")
            }
        }
    }
}
