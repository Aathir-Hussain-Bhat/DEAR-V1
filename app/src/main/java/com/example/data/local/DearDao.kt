package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DearDao {
    // Users
    @Query("SELECT * FROM users")
    fun observeUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users")
    suspend fun getAllUsers(): List<UserEntity>

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: String): UserEntity?

    @Query("SELECT * FROM users WHERE LOWER(username) = LOWER(:username) LIMIT 1")
    suspend fun getUserByUsername(username: String): UserEntity?

    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun getUserByEmail(email: String): UserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUser(user: UserEntity)

    // Presence
    @Query("SELECT * FROM presence")
    fun observePresence(): Flow<List<PresenceEntity>>

    @Query("SELECT * FROM presence")
    suspend fun getAllPresence(): List<PresenceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPresence(presence: PresenceEntity)

    // Contacts
    @Query("SELECT * FROM contacts")
    fun observeContacts(): Flow<List<ContactEntity>>

    @Query("SELECT * FROM contacts")
    suspend fun getAllContacts(): List<ContactEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertContact(contact: ContactEntity)

    // Contact Requests
    @Query("SELECT * FROM contact_requests")
    fun observeContactRequests(): Flow<List<ContactRequestEntity>>

    @Query("SELECT * FROM contact_requests")
    suspend fun getAllContactRequests(): List<ContactRequestEntity>

    @Query("SELECT * FROM contact_requests WHERE id = :id LIMIT 1")
    suspend fun getContactRequestById(id: String): ContactRequestEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertContactRequest(request: ContactRequestEntity)

    // Groups
    @Query("SELECT * FROM groups")
    fun observeGroups(): Flow<List<GroupEntity>>

    @Query("SELECT * FROM groups WHERE id = :id LIMIT 1")
    suspend fun getGroupById(id: String): GroupEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGroup(group: GroupEntity)

    // Conversations
    @Query("SELECT * FROM conversations ORDER BY updatedAt DESC")
    fun observeConversations(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations")
    suspend fun getAllConversations(): List<ConversationEntity>

    @Query("SELECT * FROM conversations WHERE id = :id LIMIT 1")
    suspend fun getConversationById(id: String): ConversationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConversation(conversation: ConversationEntity)

    // Messages
    @Query("SELECT * FROM messages ORDER BY createdAt ASC")
    fun observeAllMessages(): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY createdAt ASC")
    fun observeMessagesForConversation(conversationId: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE id = :id LIMIT 1")
    suspend fun getMessageById(id: String): MessageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessage(message: MessageEntity)

    @Query("DELETE FROM messages WHERE conversationId = :conversationId")
    suspend fun deleteMessagesForConversation(conversationId: String)

    // Statuses
    @Query("SELECT * FROM statuses ORDER BY createdAt ASC")
    fun observeStatuses(): Flow<List<StatusEntity>>

    @Query("SELECT * FROM statuses WHERE id = :id LIMIT 1")
    suspend fun getStatusById(id: String): StatusEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStatus(status: StatusEntity)

    @Query("DELETE FROM statuses WHERE id = :id")
    suspend fun deleteStatusById(id: String)

    @Query("DELETE FROM statuses WHERE expiresAt <= :now")
    suspend fun deleteExpiredStatuses(now: Long)

    // Drafts
    @Query("SELECT * FROM drafts")
    fun observeDrafts(): Flow<List<DraftEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDraft(draft: DraftEntity)

    @Query("DELETE FROM drafts WHERE conversationId = :conversationId")
    suspend fun deleteDraft(conversationId: String)

    // Outbox
    @Query("SELECT * FROM outbox ORDER BY createdAt ASC")
    fun observeOutbox(): Flow<List<OutboxEntity>>

    @Query("SELECT * FROM outbox WHERE userId = :userId ORDER BY createdAt ASC")
    suspend fun getOutboxForUser(userId: String): List<OutboxEntity>

    @Query("SELECT * FROM outbox WHERE id = :id LIMIT 1")
    suspend fun getOutboxById(id: String): OutboxEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOutbox(item: OutboxEntity)

    @Query("DELETE FROM outbox WHERE id = :id")
    suspend fun deleteOutboxById(id: String)

    // Clear All
    @Query("DELETE FROM users")
    suspend fun clearUsers()

    @Query("DELETE FROM presence")
    suspend fun clearPresence()

    @Query("DELETE FROM contacts")
    suspend fun clearContacts()

    @Query("DELETE FROM contact_requests")
    suspend fun clearContactRequests()

    @Query("DELETE FROM groups")
    suspend fun clearGroups()

    @Query("DELETE FROM conversations")
    suspend fun clearConversations()

    @Query("DELETE FROM messages")
    suspend fun clearMessages()

    @Query("DELETE FROM statuses")
    suspend fun clearStatuses()

    @Query("DELETE FROM drafts")
    suspend fun clearDrafts()

    @Query("DELETE FROM outbox")
    suspend fun clearOutbox()
}
