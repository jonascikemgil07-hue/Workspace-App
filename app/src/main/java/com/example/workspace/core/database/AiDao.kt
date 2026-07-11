package com.example.workspace.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface AiDao {
    @Query("SELECT * FROM ai_chats ORDER BY updatedAt DESC")
    fun observeChats(): Flow<List<AiChatEntity>>

    @Query(
        """
        SELECT * FROM (
            SELECT * FROM ai_messages WHERE chatId = :chatId ORDER BY createdAt DESC LIMIT :limit
        ) ORDER BY createdAt ASC
        """,
    )
    fun observeMessages(chatId: String, limit: Int): Flow<List<AiMessageEntity>>

    @Query(
        """
        SELECT * FROM (
            SELECT * FROM ai_messages WHERE chatId = :chatId ORDER BY createdAt DESC LIMIT :limit
        ) ORDER BY createdAt ASC
        """,
    )
    suspend fun getRecentMessages(chatId: String, limit: Int): List<AiMessageEntity>

    @Query(
        """
        SELECT * FROM (
            SELECT * FROM ai_messages WHERE chatId = :chatId ORDER BY createdAt DESC LIMIT :limit OFFSET :skip
        ) ORDER BY createdAt ASC
        """,
    )
    suspend fun getOlderMessages(chatId: String, skip: Int, limit: Int): List<AiMessageEntity>

    @Query(
        """
        SELECT * FROM (
            SELECT * FROM ai_action_proposals WHERE chatId = :chatId ORDER BY createdAt DESC LIMIT :limit
        ) ORDER BY createdAt ASC
        """,
    )
    fun observeProposals(chatId: String, limit: Int): Flow<List<AiActionProposalEntity>>

    @Query("SELECT * FROM ai_action_proposals WHERE chatId = :chatId ORDER BY createdAt DESC LIMIT :limit")
    suspend fun getRecentProposalsForChat(chatId: String, limit: Int): List<AiActionProposalEntity>

    @Query("SELECT * FROM ai_action_proposals WHERE id = :proposalId LIMIT 1")
    suspend fun getProposal(proposalId: String): AiActionProposalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProposal(proposal: AiActionProposalEntity)

    @Query(
        """
        UPDATE ai_action_proposals
        SET status = :status, resultPageId = :resultPageId, errorMessage = :errorMessage,
            undoJson = :undoJson, updatedAt = :updatedAt
        WHERE id = :proposalId
        """,
    )
    suspend fun updateProposalStatus(
        proposalId: String,
        status: String,
        resultPageId: String?,
        errorMessage: String?,
        undoJson: String?,
        updatedAt: Long,
    )

    @Query(
        """
        UPDATE ai_action_proposals
        SET title = :title, preview = :preview, changesJson = :changesJson, updatedAt = :updatedAt
        WHERE id = :proposalId AND status = 'Proposed'
        """,
    )
    suspend fun updateProposalDraft(
        proposalId: String,
        title: String,
        preview: String,
        changesJson: String,
        updatedAt: Long,
    )

    @Query(
        """
        UPDATE ai_action_proposals
        SET status = 'Failed', errorMessage = :message, updatedAt = :updatedAt
        WHERE status = 'Applying'
        """,
    )
    suspend fun markInterruptedProposalsFailed(message: String, updatedAt: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: AiMessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChat(chat: AiChatEntity)

    @Query("UPDATE ai_chats SET title = :title, updatedAt = :updatedAt WHERE id = :chatId")
    suspend fun renameChat(chatId: String, title: String, updatedAt: Long)

    @Query("DELETE FROM ai_messages WHERE chatId = :chatId")
    suspend fun deleteMessagesForChat(chatId: String)

    @Query("DELETE FROM ai_action_proposals WHERE chatId = :chatId")
    suspend fun deleteProposalsForChat(chatId: String)

    @Query("DELETE FROM ai_chats WHERE id = :chatId")
    suspend fun deleteChatRow(chatId: String)

    @Transaction
    suspend fun deleteChat(chatId: String) {
        deleteProposalsForChat(chatId)
        deleteMessagesForChat(chatId)
        deleteChatRow(chatId)
    }

    @Query("UPDATE ai_chats SET updatedAt = :updatedAt WHERE id = :chatId")
    suspend fun touchChat(chatId: String, updatedAt: Long)

    @Query("SELECT * FROM ai_chats WHERE id = :chatId LIMIT 1")
    suspend fun getChat(chatId: String): AiChatEntity?

    @Query("SELECT * FROM ai_chats ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getMostRecentChat(): AiChatEntity?

    @Query(
        """
        SELECT c.* FROM ai_chats c
        WHERE c.title = 'Neuer Chat'
          AND NOT EXISTS (SELECT 1 FROM ai_messages m WHERE m.chatId = c.id)
        ORDER BY c.updatedAt DESC
        LIMIT 1
        """,
    )
    suspend fun getMostRecentEmptyDefaultChat(): AiChatEntity?

    @Query(
        """
        DELETE FROM ai_chats
        WHERE title = 'Neuer Chat'
          AND id != :keepChatId
          AND NOT EXISTS (SELECT 1 FROM ai_messages m WHERE m.chatId = ai_chats.id)
        """,
    )
    suspend fun deleteOtherEmptyDefaultChats(keepChatId: String)

    @Query(
        """
        SELECT c.* FROM ai_chats c
        WHERE c.title = 'Neuer Chat'
          AND EXISTS (SELECT 1 FROM ai_messages m WHERE m.chatId = c.id)
        ORDER BY c.updatedAt DESC
        """,
    )
    suspend fun getDefaultChatsWithMessages(): List<AiChatEntity>

    @Query(
        """
        SELECT * FROM ai_messages
        WHERE chatId = :chatId AND role = 'User'
        ORDER BY createdAt ASC
        LIMIT 1
        """,
    )
    suspend fun getFirstUserMessage(chatId: String): AiMessageEntity?
}
