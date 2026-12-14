package com.example.data.model

import com.example.data.local.AttachmentData
import com.example.data.local.PresenceEntity
import com.example.data.local.UserEntity

data class GroupModel(
    val id: String,
    val name: String,
    val description: String,
    val avatarColor: String,
    val createdBy: String,
    val memberIds: List<String>,
    val createdAt: Long
)

data class MessageModel(
    val id: String,
    val conversationId: String,
    val senderId: String,
    val text: String,
    val attachments: List<AttachmentData>,
    val reactions: Map<String, List<String>>,
    val replyToId: String?,
    val status: String,
    val editedAt: Long?,
    val deleted: Boolean,
    val createdAt: Long
)

data class ConversationModel(
    val id: String,
    val type: String, // "direct" | "group" | "self"
    val participantIds: List<String>,
    val groupId: String?,
    val updatedAt: Long,
    val unreadCount: Int,
    val isSelf: Boolean,
    val peer: UserEntity?,
    val group: GroupModel?,
    val lastMessage: MessageModel?
)

data class ContactItem(
    val id: String,
    val user: UserEntity,
    val createdAt: Long
)

data class IncomingRequestItem(
    val id: String,
    val fromUser: UserEntity,
    val message: String,
    val createdAt: Long
)

data class OutgoingRequestItem(
    val id: String,
    val toUser: UserEntity,
    val message: String,
    val createdAt: Long
)

data class StatusItem(
    val id: String,
    val userId: String,
    val type: String, // "text" | "photo" | "video"
    val text: String,
    val mediaUri: String?,
    val bgGradientIndex: Int,
    val likes: List<String>,
    val createdAt: Long,
    val expiresAt: Long
)

data class PendingAttachment(
    val id: String,
    val name: String,
    val mimeType: String,
    val size: Long,
    val kind: String, // "image" | "video" | "file"
    val localUri: String?,
    val progress: Int,
    val error: String? = null
)

data class TypingPeer(
    val userId: String,
    val name: String
)

data class PresenceDisplay(
    val online: Boolean,
    val label: String
) {
    companion object {
        fun from(entity: PresenceEntity?, formatLastSeen: (Long?) -> String): PresenceDisplay {
            if (entity == null) return PresenceDisplay(false, "Offline")
            return if (entity.status == "online") PresenceDisplay(true, "Online")
            else PresenceDisplay(false, "Last seen ${formatLastSeen(entity.lastSeen)}")
        }
    }
}

enum class UsernameAvailabilityState { EMPTY, INVALID, UNAVAILABLE, AVAILABLE }

data class UsernameCheckResult(
    val state: UsernameAvailabilityState,
    val message: String
)
