package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
data class AttachmentData(
    val id: String,
    val name: String,
    val mimeType: String,
    val size: Long,
    val kind: String, // "image" | "video" | "file"
    val localUri: String
)

@Entity(
    tableName = "users",
    indices = [
        Index(value = ["username"], unique = true),
        Index(value = ["email"], unique = true)
    ]
)
data class UserEntity(
    @PrimaryKey val id: String,
    val email: String,
    val password: String,
    val displayName: String,
    val username: String,
    val bio: String = "",
    val avatarColor: String = "#2E7D5B",
    val avatarUri: String? = null,
    val createdAt: Long
)

@Entity(tableName = "presence")
data class PresenceEntity(
    @PrimaryKey val userId: String,
    val status: String, // "online" | "offline"
    val lastSeen: Long
)

@Entity(tableName = "contacts")
data class ContactEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val contactUserId: String,
    val createdAt: Long
)

@Entity(tableName = "contact_requests")
data class ContactRequestEntity(
    @PrimaryKey val id: String,
    val fromUserId: String,
    val toUserId: String,
    val status: String, // "pending" | "accepted" | "declined"
    val message: String,
    val createdAt: Long
)

@Entity(tableName = "groups")
data class GroupEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val avatarColor: String,
    val createdBy: String,
    val memberIdsJson: String, // JSON list of user IDs
    val createdAt: Long
)

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey val id: String,
    val type: String, // "direct" | "group" | "self"
    val participantIdsJson: String, // JSON list of user IDs
    val groupId: String? = null,
    val updatedAt: Long,
    val unreadCountByUserJson: String // JSON map<String, Int>
)

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val senderId: String,
    val text: String,
    val attachmentsJson: String, // JSON list of AttachmentData
    val reactionsJson: String, // JSON map<String, List<String>>
    val replyToId: String? = null,
    val status: String, // "pending" | "failed" | "sent" | "delivered" | "read"
    val editedAt: Long? = null,
    val deleted: Boolean = false,
    val createdAt: Long
)

@Entity(tableName = "statuses")
data class StatusEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val type: String, // "text" | "photo" | "video"
    val text: String,
    val mediaUri: String? = null,
    val bgGradientIndex: Int = 0,
    val likesJson: String, // JSON list of user IDs
    val createdAt: Long,
    val expiresAt: Long
)

@Entity(tableName = "drafts")
data class DraftEntity(
    @PrimaryKey val conversationId: String,
    val text: String,
    val updatedAt: Long
)

@Entity(tableName = "outbox")
data class OutboxEntity(
    @PrimaryKey val id: String,
    val type: String, // "send_message"
    val userId: String,
    val messageId: String,
    val conversationId: String,
    val attempts: Int = 0,
    val status: String = "pending", // "pending" | "failed"
    val error: String? = null,
    val createdAt: Long
)
