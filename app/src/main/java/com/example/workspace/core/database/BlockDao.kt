package com.example.workspace.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BlockDao {
    @Query("SELECT * FROM blocks WHERE pageId = :pageId ORDER BY position ASC")
    fun observeBlocks(pageId: String): Flow<List<BlockEntity>>

    @Query("SELECT * FROM blocks WHERE pageId = :pageId ORDER BY position ASC")
    suspend fun getBlocks(pageId: String): List<BlockEntity>

    @Query("SELECT * FROM blocks ORDER BY pageId ASC, position ASC")
    suspend fun getAllBlocksForBackup(): List<BlockEntity>

    @Query("SELECT * FROM blocks WHERE id = :blockId LIMIT 1")
    suspend fun getBlock(blockId: String): BlockEntity?

    @Query("SELECT * FROM blocks WHERE id IN (:blockIds) ORDER BY pageId ASC, position ASC")
    suspend fun getBlocksByIds(blockIds: List<String>): List<BlockEntity>

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM blocks WHERE pageId = :pageId")
    suspend fun nextPosition(pageId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(block: BlockEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(blocks: List<BlockEntity>)

    @Update
    suspend fun update(block: BlockEntity)

    @Query("UPDATE blocks SET content = :content, updatedAt = :updatedAt WHERE id = :blockId")
    suspend fun updateContent(blockId: String, content: String, updatedAt: Long)

    @Query("UPDATE blocks SET checked = :checked, updatedAt = :updatedAt WHERE id = :blockId")
    suspend fun updateChecked(blockId: String, checked: Boolean, updatedAt: Long)

    @Query("UPDATE blocks SET type = :type, updatedAt = :updatedAt WHERE id = :blockId")
    suspend fun updateType(blockId: String, type: String, updatedAt: Long)

    @Query("UPDATE blocks SET position = position + 1 WHERE pageId = :pageId AND position >= :fromPosition")
    suspend fun shiftPositionsFrom(pageId: String, fromPosition: Int)

    @Query("UPDATE blocks SET position = :position, updatedAt = :updatedAt WHERE id = :blockId")
    suspend fun updatePosition(blockId: String, position: Int, updatedAt: Long)

    @Query("DELETE FROM blocks WHERE id = :blockId")
    suspend fun delete(blockId: String)
}
