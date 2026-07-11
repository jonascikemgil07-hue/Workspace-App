package com.example.workspace.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PageDao {
    @Query("SELECT COUNT(*) FROM pages")
    suspend fun count(): Int

    @Query("SELECT * FROM pages WHERE isDeleted = 0 ORDER BY sortOrder ASC, updatedAt DESC")
    fun observeActivePages(): Flow<List<PageEntity>>

    @Query("SELECT * FROM pages WHERE id = :pageId LIMIT 1")
    fun observePage(pageId: String): Flow<PageEntity?>

    @Query("SELECT * FROM pages WHERE id = :pageId LIMIT 1")
    suspend fun getPage(pageId: String): PageEntity?

    @Query("SELECT * FROM pages ORDER BY createdAt ASC")
    suspend fun getAllPagesForBackup(): List<PageEntity>

    @Query("SELECT * FROM pages WHERE parentPageId = :parentPageId ORDER BY sortOrder ASC, updatedAt DESC")
    suspend fun getChildren(parentPageId: String): List<PageEntity>

    @Query(
        """
        SELECT COALESCE(MAX(sortOrder), -1) + 1
        FROM pages
        WHERE isDeleted = 0
        AND ((:parentPageId IS NULL AND parentPageId IS NULL) OR parentPageId = :parentPageId)
        """,
    )
    suspend fun nextSortOrder(parentPageId: String?): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(page: PageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(pages: List<PageEntity>)

    @Update
    suspend fun update(page: PageEntity)

    @Query("UPDATE pages SET title = :title, updatedAt = :updatedAt WHERE id = :pageId")
    suspend fun updateTitle(pageId: String, title: String, updatedAt: Long)

    @Query("UPDATE pages SET parentPageId = :parentPageId, sortOrder = :sortOrder, updatedAt = :updatedAt WHERE id = :pageId")
    suspend fun movePage(pageId: String, parentPageId: String?, sortOrder: Int, updatedAt: Long)

    @Query("UPDATE pages SET isDeleted = 1, updatedAt = :updatedAt WHERE id = :pageId")
    suspend fun softDelete(pageId: String, updatedAt: Long)

    @Query("UPDATE pages SET isDeleted = 0, updatedAt = :updatedAt WHERE id = :pageId")
    suspend fun restore(pageId: String, updatedAt: Long)

    @Query("DELETE FROM pages WHERE id = :pageId")
    suspend fun deletePermanent(pageId: String)

    @Query("UPDATE pages SET lastOpenedAt = :openedAt, updatedAt = :openedAt WHERE id = :pageId")
    suspend fun markOpened(pageId: String, openedAt: Long)

    @Query("UPDATE pages SET updatedAt = :updatedAt WHERE id = :pageId")
    suspend fun touch(pageId: String, updatedAt: Long)

    @Query(
        """
        SELECT
            p.id,
            p.title,
            p.icon,
            parent.title AS parentTitle,
            (
                SELECT b.content
                FROM blocks b
                WHERE b.pageId = p.id AND b.type != 'Divider' AND length(trim(b.content)) > 0
                ORDER BY b.position ASC
                LIMIT 1
            ) AS snippet,
            p.updatedAt,
            p.lastOpenedAt,
            CASE WHEN f.pageId IS NOT NULL THEN 1 ELSE 0 END AS isFavorite,
            CASE WHEN EXISTS(
                SELECT 1 FROM pages child WHERE child.parentPageId = p.id AND child.isDeleted = 0
            ) THEN 1 ELSE 0 END AS hasChildren
        FROM recent_pages r
        INNER JOIN pages p ON p.id = r.pageId
        LEFT JOIN pages parent ON parent.id = p.parentPageId
        LEFT JOIN favorites f ON f.pageId = p.id
        WHERE p.isDeleted = 0
        ORDER BY r.openedAt DESC
        LIMIT :limit
        """,
    )
    fun observeRecentSummaries(limit: Int): Flow<List<PageSummaryEntity>>

    @Query(
        """
        SELECT
            p.id,
            p.title,
            p.icon,
            parent.title AS parentTitle,
            (
                SELECT b.content
                FROM blocks b
                WHERE b.pageId = p.id AND b.type != 'Divider' AND length(trim(b.content)) > 0
                ORDER BY b.position ASC
                LIMIT 1
            ) AS snippet,
            p.updatedAt,
            p.lastOpenedAt,
            1 AS isFavorite,
            CASE WHEN EXISTS(
                SELECT 1 FROM pages child WHERE child.parentPageId = p.id AND child.isDeleted = 0
            ) THEN 1 ELSE 0 END AS hasChildren
        FROM favorites f
        INNER JOIN pages p ON p.id = f.pageId
        LEFT JOIN pages parent ON parent.id = p.parentPageId
        WHERE p.isDeleted = 0
        ORDER BY f.createdAt DESC
        """,
    )
    fun observeFavoriteSummaries(): Flow<List<PageSummaryEntity>>

    @Query(
        """
        SELECT
            p.id AS pageId,
            p.title,
            p.icon,
            parent.title AS parentTitle,
            COALESCE(
                (
                    SELECT b.content
                    FROM blocks b
                    WHERE b.pageId = p.id AND b.content LIKE '%' || :query || '%'
                    ORDER BY b.position ASC
                    LIMIT 1
                ),
                (
                    SELECT b.content
                    FROM blocks b
                    WHERE b.pageId = p.id AND b.type != 'Divider' AND length(trim(b.content)) > 0
                    ORDER BY b.position ASC
                    LIMIT 1
                )
            ) AS snippet,
            p.updatedAt
        FROM pages p
        LEFT JOIN pages parent ON parent.id = p.parentPageId
        WHERE p.isDeleted = 0
        AND (
            p.title LIKE '%' || :query || '%'
            OR EXISTS (
                SELECT 1 FROM blocks b WHERE b.pageId = p.id AND b.content LIKE '%' || :query || '%'
            )
            OR EXISTS (
                SELECT 1
                FROM database_items di
                INNER JOIN property_values pv ON pv.itemId = di.id
                WHERE di.pageId = p.id
                AND pv.value LIKE '%' || :query || '%'
            )
        )
        ORDER BY p.updatedAt DESC
        LIMIT 50
        """,
    )
    fun searchPages(query: String): Flow<List<SearchResultEntity>>
}
