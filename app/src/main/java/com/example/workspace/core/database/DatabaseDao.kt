package com.example.workspace.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DatabaseDao {
    @Query("SELECT COUNT(*) FROM databases")
    suspend fun count(): Int

    @Query("SELECT * FROM databases ORDER BY name ASC")
    fun observeDatabasesInternal(): Flow<List<DatabaseEntity>>

    @Query(
        """
        SELECT d.id AS databaseId, COUNT(i.id) AS itemCount
        FROM databases d
        LEFT JOIN database_items i ON i.databaseId = d.id
        LEFT JOIN pages p ON p.id = i.pageId
        WHERE i.id IS NULL OR p.isDeleted = 0
        GROUP BY d.id
        """,
    )
    fun observeDatabaseItemCounts(): Flow<List<DatabaseItemCountEntity>>

    @Query("SELECT * FROM databases WHERE id = :databaseId LIMIT 1")
    fun observeDatabase(databaseId: String): Flow<DatabaseEntity?>

    @Query("SELECT * FROM databases WHERE pageId = :pageId LIMIT 1")
    fun observeDatabaseForPage(pageId: String): Flow<DatabaseEntity?>

    @Query("SELECT * FROM databases WHERE pageId = :pageId LIMIT 1")
    suspend fun getDatabaseForPage(pageId: String): DatabaseEntity?

    @Query("SELECT * FROM databases WHERE id = :databaseId LIMIT 1")
    suspend fun getDatabase(databaseId: String): DatabaseEntity?

    @Query("SELECT * FROM databases ORDER BY createdAt ASC")
    suspend fun getAllDatabasesForBackup(): List<DatabaseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(database: DatabaseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(databases: List<DatabaseEntity>)

    @Query("SELECT * FROM database_properties WHERE databaseId = :databaseId ORDER BY sortOrder ASC")
    fun observeProperties(databaseId: String): Flow<List<DatabasePropertyEntity>>

    @Query("SELECT * FROM database_properties WHERE databaseId = :databaseId ORDER BY sortOrder ASC")
    suspend fun getProperties(databaseId: String): List<DatabasePropertyEntity>

    @Query("SELECT * FROM database_properties ORDER BY databaseId ASC, sortOrder ASC")
    suspend fun getAllPropertiesForBackup(): List<DatabasePropertyEntity>

    @Query("SELECT * FROM database_properties WHERE databaseId = :databaseId AND name = :name LIMIT 1")
    suspend fun getPropertyByName(databaseId: String, name: String): DatabasePropertyEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProperties(properties: List<DatabasePropertyEntity>)

    @Query("SELECT * FROM database_views WHERE databaseId = :databaseId ORDER BY sortOrder ASC")
    fun observeViews(databaseId: String): Flow<List<DatabaseViewEntity>>

    @Query("SELECT * FROM database_views ORDER BY databaseId ASC, sortOrder ASC")
    suspend fun getAllViewsForBackup(): List<DatabaseViewEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertViews(views: List<DatabaseViewEntity>)

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM database_items WHERE databaseId = :databaseId")
    suspend fun nextItemSortOrder(databaseId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: DatabaseItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<DatabaseItemEntity>)

    @Query("SELECT * FROM database_items WHERE id = :itemId LIMIT 1")
    suspend fun getItem(itemId: String): DatabaseItemEntity?

    @Query("SELECT * FROM database_items ORDER BY databaseId ASC, sortOrder ASC")
    suspend fun getAllItemsForBackup(): List<DatabaseItemEntity>

    @Query("SELECT * FROM database_items WHERE pageId = :pageId LIMIT 1")
    suspend fun getItemForPage(pageId: String): DatabaseItemEntity?

    @Query(
        """
        SELECT i.pageId FROM database_items i
        INNER JOIN pages p ON p.id = i.pageId
        WHERE i.databaseId = :databaseId AND p.isDeleted = 0
        ORDER BY i.updatedAt DESC
        LIMIT :limit
        """,
    )
    suspend fun getItemPageIds(databaseId: String, limit: Int): List<String>

    @Query("SELECT * FROM database_items WHERE pageId = :pageId LIMIT 1")
    fun observeItemForPage(pageId: String): Flow<DatabaseItemEntity?>

    @Query("UPDATE database_items SET updatedAt = :updatedAt WHERE id = :itemId")
    suspend fun touchItem(itemId: String, updatedAt: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPropertyValue(value: PropertyValueEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPropertyValues(values: List<PropertyValueEntity>)

    @Query("SELECT * FROM property_values WHERE itemId = :itemId AND propertyId = :propertyId LIMIT 1")
    suspend fun getPropertyValue(itemId: String, propertyId: String): PropertyValueEntity?

    @Query("DELETE FROM property_values WHERE itemId = :itemId AND propertyId = :propertyId")
    suspend fun deletePropertyValue(itemId: String, propertyId: String)

    @Query("SELECT * FROM property_values ORDER BY itemId ASC")
    suspend fun getAllValuesForBackup(): List<PropertyValueEntity>

    @Query(
        """
        SELECT
            pv.propertyId AS propertyId,
            dp.name AS propertyName,
            dp.type AS propertyType,
            pv.value AS value,
            pv.checked AS checked,
            pv.numberValue AS numberValue,
            pv.dateValue AS dateValue
        FROM property_values pv
        INNER JOIN database_properties dp ON dp.id = pv.propertyId
        WHERE pv.itemId = :itemId
        ORDER BY dp.sortOrder ASC
        """,
    )
    fun observePropertyValues(itemId: String): Flow<List<PropertyValueWithPropertyEntity>>

    @Query(
        """
        SELECT
            pv.propertyId AS propertyId,
            dp.name AS propertyName,
            dp.type AS propertyType,
            pv.value AS value,
            pv.checked AS checked,
            pv.numberValue AS numberValue,
            pv.dateValue AS dateValue
        FROM property_values pv
        INNER JOIN database_properties dp ON dp.id = pv.propertyId
        WHERE pv.itemId = :itemId
        ORDER BY dp.sortOrder ASC
        """,
    )
    suspend fun getPropertyValuesSnapshot(itemId: String): List<PropertyValueWithPropertyEntity>

    @Query(
        """
        SELECT
            i.id AS id,
            i.databaseId AS databaseId,
            i.pageId AS pageId,
            p.title AS title,
            p.icon AS icon,
            (SELECT pv.value FROM property_values pv INNER JOIN database_properties dp ON dp.id = pv.propertyId WHERE pv.itemId = i.id AND dp.name = 'Status' LIMIT 1) AS status,
            (SELECT pv.value FROM property_values pv INNER JOIN database_properties dp ON dp.id = pv.propertyId WHERE pv.itemId = i.id AND dp.name = 'Priorität' LIMIT 1) AS priority,
            (SELECT pv.value FROM property_values pv INNER JOIN database_properties dp ON dp.id = pv.propertyId WHERE pv.itemId = i.id AND dp.name = 'Tags' LIMIT 1) AS tags,
            (SELECT pv.value FROM property_values pv INNER JOIN database_properties dp ON dp.id = pv.propertyId WHERE pv.itemId = i.id AND dp.name = 'Datum' LIMIT 1) AS date,
            COALESCE((SELECT pv.checked FROM property_values pv INNER JOIN database_properties dp ON dp.id = pv.propertyId WHERE pv.itemId = i.id AND dp.type = 'Checkbox' LIMIT 1), 0) AS checked,
            (SELECT pv.numberValue FROM property_values pv INNER JOIN database_properties dp ON dp.id = pv.propertyId WHERE pv.itemId = i.id AND dp.type = 'Number' LIMIT 1) AS numberValue,
            (SELECT pv.value FROM property_values pv INNER JOIN database_properties dp ON dp.id = pv.propertyId WHERE pv.itemId = i.id AND dp.type = 'Text' LIMIT 1) AS textValue,
            (SELECT pv.value FROM property_values pv INNER JOIN database_properties dp ON dp.id = pv.propertyId WHERE pv.itemId = i.id AND dp.type = 'Url' LIMIT 1) AS url,
            i.createdAt AS createdAt,
            i.updatedAt AS updatedAt
        FROM database_items i
        INNER JOIN pages p ON p.id = i.pageId
        WHERE i.databaseId = :databaseId AND p.isDeleted = 0
        ORDER BY i.updatedAt DESC
        """,
    )
    fun observeItemSummaries(databaseId: String): Flow<List<DatabaseItemSummaryEntity>>

    @Query(
        """
        SELECT
            i.id AS id,
            i.databaseId AS databaseId,
            i.pageId AS pageId,
            p.title AS title,
            p.icon AS icon,
            (SELECT pv.value FROM property_values pv INNER JOIN database_properties dp ON dp.id = pv.propertyId WHERE pv.itemId = i.id AND dp.name = 'Status' LIMIT 1) AS status,
            (SELECT pv.value FROM property_values pv INNER JOIN database_properties dp ON dp.id = pv.propertyId WHERE pv.itemId = i.id AND dp.name = 'Priorität' LIMIT 1) AS priority,
            (SELECT pv.value FROM property_values pv INNER JOIN database_properties dp ON dp.id = pv.propertyId WHERE pv.itemId = i.id AND dp.name = 'Tags' LIMIT 1) AS tags,
            (SELECT pv.value FROM property_values pv INNER JOIN database_properties dp ON dp.id = pv.propertyId WHERE pv.itemId = i.id AND dp.name = 'Datum' LIMIT 1) AS date,
            COALESCE((SELECT pv.checked FROM property_values pv INNER JOIN database_properties dp ON dp.id = pv.propertyId WHERE pv.itemId = i.id AND dp.type = 'Checkbox' LIMIT 1), 0) AS checked,
            (SELECT pv.numberValue FROM property_values pv INNER JOIN database_properties dp ON dp.id = pv.propertyId WHERE pv.itemId = i.id AND dp.type = 'Number' LIMIT 1) AS numberValue,
            (SELECT pv.value FROM property_values pv INNER JOIN database_properties dp ON dp.id = pv.propertyId WHERE pv.itemId = i.id AND dp.type = 'Text' LIMIT 1) AS textValue,
            (SELECT pv.value FROM property_values pv INNER JOIN database_properties dp ON dp.id = pv.propertyId WHERE pv.itemId = i.id AND dp.type = 'Url' LIMIT 1) AS url,
            i.createdAt AS createdAt,
            i.updatedAt AS updatedAt
        FROM database_items i
        INNER JOIN pages p ON p.id = i.pageId
        WHERE i.id = :itemId AND p.isDeleted = 0
        LIMIT 1
        """,
    )
    fun observeItemSummary(itemId: String): Flow<DatabaseItemSummaryEntity?>

    @Query(
        """
        SELECT
            i.id AS id,
            i.databaseId AS databaseId,
            i.pageId AS pageId,
            p.title AS title,
            p.icon AS icon,
            (SELECT pv.value FROM property_values pv INNER JOIN database_properties dp ON dp.id = pv.propertyId WHERE pv.itemId = i.id AND dp.name = 'Status' LIMIT 1) AS status,
            (SELECT pv.value FROM property_values pv INNER JOIN database_properties dp ON dp.id = pv.propertyId WHERE pv.itemId = i.id AND dp.name = 'Priorität' LIMIT 1) AS priority,
            (SELECT pv.value FROM property_values pv INNER JOIN database_properties dp ON dp.id = pv.propertyId WHERE pv.itemId = i.id AND dp.name = 'Tags' LIMIT 1) AS tags,
            (SELECT pv.value FROM property_values pv INNER JOIN database_properties dp ON dp.id = pv.propertyId WHERE pv.itemId = i.id AND dp.name = 'Datum' LIMIT 1) AS date,
            COALESCE((SELECT pv.checked FROM property_values pv INNER JOIN database_properties dp ON dp.id = pv.propertyId WHERE pv.itemId = i.id AND dp.type = 'Checkbox' LIMIT 1), 0) AS checked,
            (SELECT pv.numberValue FROM property_values pv INNER JOIN database_properties dp ON dp.id = pv.propertyId WHERE pv.itemId = i.id AND dp.type = 'Number' LIMIT 1) AS numberValue,
            (SELECT pv.value FROM property_values pv INNER JOIN database_properties dp ON dp.id = pv.propertyId WHERE pv.itemId = i.id AND dp.type = 'Text' LIMIT 1) AS textValue,
            (SELECT pv.value FROM property_values pv INNER JOIN database_properties dp ON dp.id = pv.propertyId WHERE pv.itemId = i.id AND dp.type = 'Url' LIMIT 1) AS url,
            i.createdAt AS createdAt,
            i.updatedAt AS updatedAt
        FROM database_items i
        INNER JOIN pages p ON p.id = i.pageId
        INNER JOIN databases d ON d.id = i.databaseId
        WHERE d.type = :databaseType AND p.isDeleted = 0
        ORDER BY i.updatedAt DESC
        LIMIT :limit
        """,
    )
    fun observeItemsByDatabaseType(databaseType: String, limit: Int): Flow<List<DatabaseItemSummaryEntity>>
}
