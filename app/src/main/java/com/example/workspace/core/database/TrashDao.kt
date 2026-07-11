package com.example.workspace.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TrashDao {
    @Query(
        """
        SELECT * FROM trash_entries
        ORDER BY deletedAt DESC
        """,
    )
    fun observeTrashEntries(): Flow<List<TrashEntryEntity>>

    @Query(
        """
        SELECT
            t.pageId AS pageId,
            p.title AS title,
            p.icon AS icon,
            parent.title AS parentTitle,
            (
                SELECT b.content
                FROM blocks b
                WHERE b.pageId = p.id AND b.type != 'Divider' AND length(trim(b.content)) > 0
                ORDER BY b.position ASC
                LIMIT 1
            ) AS snippet,
            t.deletedAt AS deletedAt
        FROM trash_entries t
        INNER JOIN pages p ON p.id = t.pageId
        LEFT JOIN pages parent ON parent.id = p.parentPageId
        WHERE p.isDeleted = 1
        ORDER BY t.deletedAt DESC
        """,
    )
    fun observeTrashPages(): Flow<List<TrashPageEntity>>

    @Query("SELECT * FROM trash_entries ORDER BY deletedAt DESC")
    suspend fun getAllTrashEntriesForBackup(): List<TrashEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(trashEntry: TrashEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<TrashEntryEntity>)

    @Query("DELETE FROM trash_entries WHERE pageId = :pageId")
    suspend fun delete(pageId: String)
}
