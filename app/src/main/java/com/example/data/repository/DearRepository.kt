package com.example.data.repository

import android.content.Context
import com.example.data.local.*
import com.example.data.model.*
import com.example.util.DearConstants
import com.example.util.MediaStorageHelper
import com.example.util.generateUid
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class DearRepository(
    private val context: Context,
    private val dao: DearDao,
    val prefs: PrefsStore
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val directConvMutex = Mutex()
    private val syncMutex = Mutex()

    val usersFlow: Flow<List<UserEntity>> = dao.observeUsers()
    val presenceMapFlow: Flow<Map<String, PresenceEntity>> =
        dao.observePresence().map { list -> list.associateBy { it.userId } }
    val groupsFlow: Flow<List<GroupModel>> = dao.observeGroups().map { list ->
        list.map { it.toModel() }
    }
    val draftsMapFlow: Flow<Map<String, String>> = dao.observeDrafts().map { list ->
        list.associate { it.conversationId to it.text }
    }
    val outboxFlow: Flow<List<OutboxEntity>> = dao.observeOutbox()

    fun observeActiveStatuses(): Flow<List<StatusItem>> {
        return dao.observeStatuses().map { list ->
            val now = System.currentTimeMillis()
            list.filter { it.expiresAt > now }
                .map { it.toModel() }
                .sortedBy { it.createdAt }
        }
    }

    fun observeConversationsForUser(userId: String): Flow<List<ConversationModel>> {
        return combine(
            dao.observeConversations(),
            dao.observeAllMessages(),
            dao.observeUsers(),
            dao.observeGroups()
        ) { convs, messages, users, groups ->
            val userMap = users.associateBy { it.id }
            val groupMap = groups.associateBy { it.id }
            val msgsByConv = messages.groupBy { it.conversationId }

            convs.mapNotNull { c ->
                val participants = decodeStringList(c.participantIdsJson)
                if (!participants.contains(userId)) return@mapNotNull null
                val convMsgs = (msgsByConv[c.id] ?: emptyList()).sortedBy { it.createdAt }
                val isSelf = c.type == "self" || (participants.size == 1 && participants.first() == userId)
                val peerId = if (isSelf) userId else if (c.type == "direct") participants.firstOrNull { it != userId } else null
                val unreadMap = decodeIntMap(c.unreadCountByUserJson)

                ConversationModel(
                    id = c.id,
                    type = c.type,
                    participantIds = participants,
                    groupId = c.groupId,
                    updatedAt = c.updatedAt,
                    unreadCount = unreadMap[userId] ?: 0,
                    isSelf = isSelf,
                    peer = peerId?.let { userMap[it] },
                    group = c.groupId?.let { groupMap[it]?.toModel() },
                    lastMessage = convMsgs.lastOrNull()?.toModel()
                )
            }.sortedByDescending { it.updatedAt }
        }
    }

    fun observeMessages(conversationId: String): Flow<List<MessageModel>> {
        return dao.observeMessagesForConversation(conversationId).map { list ->
            list.map { it.toModel() }.sortedBy { it.createdAt }
        }
    }

    fun observeContactsForUser(userId: String): Flow<List<ContactItem>> {
        return combine(dao.observeContacts(), dao.observeUsers()) { contacts, users ->
            val userMap = users.associateBy { it.id }
            val seen = mutableSetOf<String>()
            contacts.filter { c ->
                c.ownerId == userId && userMap.containsKey(c.contactUserId) && seen.add(c.contactUserId)
            }.mapNotNull { c ->
                userMap[c.contactUserId]?.let { user ->
                    ContactItem(id = c.id, user = user, createdAt = c.createdAt)
                }
            }.sortedBy { it.user.displayName.lowercase() }
        }
    }

    fun observeRequestsForUser(userId: String): Flow<Pair<List<IncomingRequestItem>, List<OutgoingRequestItem>>> {
        return combine(dao.observeContactRequests(), dao.observeUsers()) { reqs, users ->
            val userMap = users.associateBy { it.id }
            val incoming = reqs
                .filter { it.toUserId == userId && it.status == "pending" && userMap.containsKey(it.fromUserId) }
                .mapNotNull { r ->
                    userMap[r.fromUserId]?.let { u ->
                        IncomingRequestItem(r.id, u, r.message, r.createdAt)
                    }
                }
                .sortedByDescending { it.createdAt }

            val outgoing = reqs
                .filter { it.fromUserId == userId && it.status == "pending" && userMap.containsKey(it.toUserId) }
                .mapNotNull { r ->
                    userMap[r.toUserId]?.let { u ->
                        OutgoingRequestItem(r.id, u, r.message, r.createdAt)
                    }
                }
                .sortedByDescending { it.createdAt }

            incoming to outgoing
        }
    }

    // -------------------------------------------------------------------------
    // SEED DATA
    // -------------------------------------------------------------------------
    suspend fun ensureSeedData() {
        if (dao.getAllUsers().isNotEmpty()) return
        val now = System.currentTimeMillis()
        fun mins(m: Long) = now - m * 60_000L

        val demoUsers = listOf(
            UserEntity("u_elena", "elena@dear.local", "DearDemo123!", "Elena Brooks", "elena", "Sunday baker, film camera enthusiast, and always down for tea.", "#2E7D5B", null, mins(4320)),
            UserEntity("u_maya", "maya@dear.local", "password123", "Maya Lin", "maya.lin", "Sister, architect, and chronic plant collector.", "#3A5A78", null, mins(4200)),
            UserEntity("u_leo", "leo@dear.local", "password123", "Leo Vance", "leovance", "Cooking pasta slowly and cycling around town.", "#7A4E2D", null, mins(4100)),
            UserEntity("u_clara", "clara@dear.local", "password123", "Clara Patel", "clarap", "Book club organizer & late-night tea drinker.", "#6B4C7A", null, mins(4000)),
            UserEntity("u_noah", "noah@dear.local", "password123", "Noah Kim", "noahkim", "Cousin from Portland. Sending postcards soon!", "#3B6E6C", null, mins(3900)),
            UserEntity("u_sam", "sam@dear.local", "password123", "Sam Rivera", "samrivera", "Always planning the next mountain cabin weekend.", "#8C4356", null, mins(3800))
        )
        demoUsers.forEach { dao.upsertUser(it) }

        val presences = listOf(
            PresenceEntity("u_elena", "online", now),
            PresenceEntity("u_maya", "online", now),
            PresenceEntity("u_leo", "offline", mins(18)),
            PresenceEntity("u_clara", "online", now),
            PresenceEntity("u_noah", "offline", mins(95)),
            PresenceEntity("u_sam", "online", now)
        )
        presences.forEach { dao.upsertPresence(it) }

        val contacts = listOf(
            ContactEntity("c_1", "u_elena", "u_maya", mins(3000)),
            ContactEntity("c_2", "u_maya", "u_elena", mins(3000)),
            ContactEntity("c_3", "u_elena", "u_leo", mins(2800)),
            ContactEntity("c_4", "u_leo", "u_elena", mins(2800)),
            ContactEntity("c_5", "u_elena", "u_clara", mins(2500)),
            ContactEntity("c_6", "u_clara", "u_elena", mins(2500))
        )
        contacts.forEach { dao.upsertContact(it) }

        dao.upsertContactRequest(
            ContactRequestEntity(
                id = "req_1",
                fromUserId = "u_noah",
                toUserId = "u_elena",
                status = "pending",
                message = "Hey Elena! Got your new DEAR handle from Maya.",
                createdAt = mins(45)
            )
        )

        dao.upsertGroup(
            GroupEntity(
                id = "grp_sunday",
                name = "Sunday Supper Club",
                description = "Weekly family & close friends dinner plans, recipes, and notes.",
                avatarColor = "#2E7D5B",
                createdBy = "u_elena",
                memberIdsJson = encodeStringList(listOf("u_elena", "u_maya", "u_leo", "u_clara")),
                createdAt = mins(2400)
            )
        )

        dao.upsertConversation(
            ConversationEntity(
                id = "conv_elena_maya",
                type = "direct",
                participantIdsJson = encodeStringList(listOf("u_elena", "u_maya")),
                groupId = null,
                updatedAt = mins(1),
                unreadCountByUserJson = encodeIntMap(mapOf("u_elena" to 1, "u_maya" to 0))
            )
        )
        dao.upsertConversation(
            ConversationEntity(
                id = "conv_elena_leo",
                type = "direct",
                participantIdsJson = encodeStringList(listOf("u_elena", "u_leo")),
                groupId = null,
                updatedAt = mins(42),
                unreadCountByUserJson = encodeIntMap(mapOf("u_elena" to 0, "u_leo" to 0))
            )
        )
        dao.upsertConversation(
            ConversationEntity(
                id = "conv_elena_clara",
                type = "direct",
                participantIdsJson = encodeStringList(listOf("u_elena", "u_clara")),
                groupId = null,
                updatedAt = mins(180),
                unreadCountByUserJson = encodeIntMap(mapOf("u_elena" to 0, "u_clara" to 0))
            )
        )
        dao.upsertConversation(
            ConversationEntity(
                id = "conv_grp_sunday",
                type = "group",
                participantIdsJson = encodeStringList(listOf("u_elena", "u_maya", "u_leo", "u_clara")),
                groupId = "grp_sunday",
                updatedAt = mins(26),
                unreadCountByUserJson = encodeIntMap(mapOf("u_elena" to 0, "u_maya" to 0, "u_leo" to 0, "u_clara" to 0))
            )
        )

        val messages = listOf(
            MessageEntity("m_1", "conv_elena_maya", "u_elena", "Did Dad’s rosemary focaccia turn out crispy this time?", "[]", "{}", null, "read", null, false, mins(14)),
            MessageEntity("m_2", "conv_elena_maya", "u_maya", "Yes!! Best crust yet. Want to grab coffee this weekend?", "[]", encodeReactions(mapOf("❤️" to listOf("u_elena"))), "m_1", "read", null, false, mins(1)),
            MessageEntity("m_3", "conv_elena_leo", "u_leo", "Hey @elena, are we still bringing sparkling cider for Sunday?", "[]", "{}", null, "read", null, false, mins(50)),
            MessageEntity("m_4", "conv_elena_leo", "u_elena", "Definitely! Picked up two bottles from the orchard market.", "[]", "{}", null, "read", null, false, mins(42)),
            MessageEntity("m_5", "conv_elena_clara", "u_clara", "Let me know if you need anything for book club!", "[]", "{}", null, "read", null, false, mins(180)),
            MessageEntity("m_6", "conv_grp_sunday", "u_clara", "I am bringing warm roasted carrots and a lemon tart!", "[]", encodeReactions(mapOf("👍" to listOf("u_maya"))), null, "read", null, false, mins(32)),
            MessageEntity("m_7", "conv_grp_sunday", "u_maya", "Count me in for 6:30 PM. Can’t wait to catch up with everyone.", "[]", "{}", null, "read", null, false, mins(26))
        )
        messages.forEach { dao.upsertMessage(it) }

        dao.upsertStatus(
            StatusEntity(
                id = "st_maya_1",
                userId = "u_maya",
                type = "text",
                text = "Fresh espresso & sketching new studio layouts today ☕️",
                mediaUri = null,
                bgGradientIndex = 0,
                likesJson = encodeStringList(listOf("u_clara")),
                createdAt = mins(35),
                expiresAt = now + 23L * 3_600_000L
            )
        )
    }

    private suspend fun seedStarterDataForNewUser(newUserId: String) {
        val now = System.currentTimeMillis()
        dao.upsertContact(ContactEntity(generateUid("c"), newUserId, "u_maya", now))
        dao.upsertContact(ContactEntity(generateUid("c"), "u_maya", newUserId, now))
        dao.upsertContact(ContactEntity(generateUid("c"), newUserId, "u_clara", now))
        dao.upsertContact(ContactEntity(generateUid("c"), "u_clara", newUserId, now))
        dao.upsertContactRequest(
            ContactRequestEntity(
                id = generateUid("req"),
                fromUserId = "u_leo",
                toUserId = newUserId,
                status = "pending",
                message = "Welcome to DEAR! Add me so we can coordinate dinner plans.",
                createdAt = now
            )
        )
        val convId = generateUid("conv")
        dao.upsertConversation(
            ConversationEntity(
                id = convId,
                type = "direct",
                participantIdsJson = encodeStringList(listOf(newUserId, "u_maya")),
                groupId = null,
                updatedAt = now,
                unreadCountByUserJson = encodeIntMap(mapOf(newUserId to 1, "u_maya" to 0))
            )
        )
        dao.upsertMessage(
            MessageEntity(
                id = generateUid("msg"),
                conversationId = convId,
                senderId = "u_maya",
                text = "Welcome to DEAR! Send a message, photo, video, or document anytime.",
                attachmentsJson = "[]",
                reactionsJson = "{}",
                replyToId = null,
                status = "read",
                editedAt = null,
                deleted = false,
                createdAt = now
            )
        )
    }

    // -------------------------------------------------------------------------
    // AUTH & PROFILE
    // -------------------------------------------------------------------------
    suspend fun getCurrentUser(): UserEntity? {
        val id = prefs.getSessionUserId() ?: return null
        return dao.getUserById(id)
    }

    suspend fun login(identifier: String, password: String): UserEntity {
        val clean = identifier.trim().lowercase().removePrefix("@")
        val users = dao.getAllUsers()
        val user = users.firstOrNull {
            it.email.lowercase() == clean || it.username.lowercase() == clean
        } ?: throw IllegalArgumentException("Invalid email/username or password.")
        if (user.password != password) {
            throw IllegalArgumentException("Invalid email/username or password.")
        }
        prefs.setSessionUserId(user.id)
        dao.upsertPresence(PresenceEntity(user.id, "online", System.currentTimeMillis()))
        return user
    }

    suspend fun checkAvailability(email: String?, username: String?, excludeUserId: String? = null) {
        val users = dao.getAllUsers()
        if (!email.isNullOrBlank()) {
            val cleanEmail = email.trim().lowercase()
            if (users.any { it.id != excludeUserId && it.email.lowercase() == cleanEmail }) {
                throw IllegalArgumentException("An account with this email already exists locally.")
            }
        }
        if (!username.isNullOrBlank()) {
            val clean = username.trim().lowercase().removePrefix("@")
            if (!DearConstants.USERNAME_REGEX.matches(clean)) {
                throw IllegalArgumentException("Username must be 3-24 chars (a-z, 0-9, dots, underscores).")
            }
            if (users.any { it.id != excludeUserId && it.username.lowercase() == clean }) {
                throw IllegalArgumentException("@$clean is already taken.")
            }
        }
    }

    suspend fun register(
        email: String,
        password: String,
        displayName: String,
        username: String,
        bio: String,
        avatarColor: String,
        avatarUri: String?
    ): UserEntity {
        val cleanEmail = email.trim().lowercase()
        val cleanUsername = username.trim().lowercase().removePrefix("@")
        checkAvailability(cleanEmail, cleanUsername)
        val newUser = UserEntity(
            id = generateUid("u"),
            email = cleanEmail,
            password = password,
            displayName = displayName.trim(),
            username = cleanUsername,
            bio = bio.trim(),
            avatarColor = avatarColor,
            avatarUri = avatarUri,
            createdAt = System.currentTimeMillis()
        )
        dao.upsertUser(newUser)
        dao.upsertPresence(PresenceEntity(newUser.id, "online", System.currentTimeMillis()))
        seedStarterDataForNewUser(newUser.id)
        prefs.setSessionUserId(newUser.id)
        return newUser
    }

    suspend fun resetPasswordLocal(email: String, newPassword: String) {
        val user = dao.getUserByEmail(email.trim().lowercase())
            ?: throw IllegalArgumentException("No local account found with that email address.")
        dao.upsertUser(user.copy(password = newPassword))
    }

    suspend fun updatePassword(userId: String, currentPassword: String, newPassword: String) {
        val user = dao.getUserById(userId) ?: throw IllegalArgumentException("User not found.")
        if (user.password != currentPassword) {
            throw IllegalArgumentException("Current password is incorrect.")
        }
        dao.upsertUser(user.copy(password = newPassword))
    }

    suspend fun logout(userId: String?) {
        if (userId != null) {
            dao.upsertPresence(PresenceEntity(userId, "offline", System.currentTimeMillis()))
        }
        prefs.setSessionUserId(null)
    }

    suspend fun checkUsernameAvailability(username: String, excludeUserId: String? = null): UsernameCheckResult {
        val clean = username.trim().lowercase().removePrefix("@")
        if (clean.isEmpty()) return UsernameCheckResult(UsernameAvailabilityState.EMPTY, "")
        if (!DearConstants.USERNAME_REGEX.matches(clean)) {
            return UsernameCheckResult(
                UsernameAvailabilityState.INVALID,
                "Use 3–24 letters, numbers, dots, or underscores."
            )
        }
        val existing = dao.getUserByUsername(clean)
        if (existing != null && existing.id != excludeUserId) {
            return UsernameCheckResult(UsernameAvailabilityState.UNAVAILABLE, "@$clean is already taken.")
        }
        return UsernameCheckResult(UsernameAvailabilityState.AVAILABLE, "@$clean is available")
    }

    suspend fun updateProfile(
        userId: String,
        displayName: String,
        username: String,
        bio: String,
        avatarUri: String? = null,
        updateAvatar: Boolean = false
    ): UserEntity {
        val user = dao.getUserById(userId) ?: throw IllegalArgumentException("Profile not found.")
        val cleanUsername = username.trim().lowercase().removePrefix("@")
        val check = checkUsernameAvailability(cleanUsername, userId)
        if (check.state != UsernameAvailabilityState.AVAILABLE) {
            throw IllegalArgumentException(check.message.ifEmpty { "Invalid username." })
        }
        if (displayName.trim().length < 2) {
            throw IllegalArgumentException("Display name must be at least 2 characters.")
        }
        val updated = user.copy(
            displayName = displayName.trim(),
            username = cleanUsername,
            bio = bio.trim(),
            avatarUri = if (updateAvatar) avatarUri else user.avatarUri
        )
        dao.upsertUser(updated)
        return updated
    }

    // -------------------------------------------------------------------------
    // CONTACTS & REQUESTS
    // -------------------------------------------------------------------------
    suspend fun sendContactRequest(fromUserId: String, toUserId: String, message: String = "") {
        if (fromUserId == toUserId) throw IllegalArgumentException("You cannot add yourself.")
        val contacts = dao.getAllContacts()
        if (contacts.any { it.ownerId == fromUserId && it.contactUserId == toUserId }) {
            throw IllegalArgumentException("This user is already in your contacts.")
        }
        val reqs = dao.getAllContactRequests()
        if (reqs.any {
                it.status == "pending" &&
                    ((it.fromUserId == fromUserId && it.toUserId == toUserId) ||
                        (it.fromUserId == toUserId && it.toUserId == fromUserId))
            }
        ) {
            throw IllegalArgumentException("A pending request already exists with this user.")
        }
        dao.upsertContactRequest(
            ContactRequestEntity(
                id = generateUid("req"),
                fromUserId = fromUserId,
                toUserId = toUserId,
                status = "pending",
                message = message.trim().ifEmpty { "Hi! Let’s connect on DEAR." },
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun acceptContactRequest(requestId: String) {
        val req = dao.getContactRequestById(requestId)
        if (req == null || req.status != "pending") {
            throw IllegalArgumentException("Request is no longer pending.")
        }
        dao.upsertContactRequest(req.copy(status = "accepted"))
        val existing = dao.getAllContacts()
        val now = System.currentTimeMillis()
        if (existing.none { it.ownerId == req.fromUserId && it.contactUserId == req.toUserId }) {
            dao.upsertContact(ContactEntity(generateUid("c"), req.fromUserId, req.toUserId, now))
        }
        if (existing.none { it.ownerId == req.toUserId && it.contactUserId == req.fromUserId }) {
            dao.upsertContact(ContactEntity(generateUid("c"), req.toUserId, req.fromUserId, now))
        }
    }

    suspend fun declineContactRequest(requestId: String) {
        val req = dao.getContactRequestById(requestId) ?: return
        dao.upsertContactRequest(req.copy(status = "declined"))
    }

    // -------------------------------------------------------------------------
    // CONVERSATIONS & MESSAGES
    // -------------------------------------------------------------------------
    suspend fun getOrCreateSelfConversation(userId: String): ConversationEntity {
        return directConvMutex.withLock {
            val convs = dao.getAllConversations()
            convs.firstOrNull {
                it.type == "self" && decodeStringList(it.participantIdsJson).contains(userId)
            } ?: ConversationEntity(
                id = generateUid("conv"),
                type = "self",
                participantIdsJson = encodeStringList(listOf(userId)),
                groupId = null,
                updatedAt = System.currentTimeMillis(),
                unreadCountByUserJson = encodeIntMap(mapOf(userId to 0))
            ).also { dao.upsertConversation(it) }
        }
    }

    suspend fun getOrCreateDirectConversation(userId: String, peerId: String): ConversationEntity {
        if (userId == peerId) return getOrCreateSelfConversation(userId)
        return directConvMutex.withLock {
            val convs = dao.getAllConversations()
            convs.firstOrNull {
                val p = decodeStringList(it.participantIdsJson)
                it.type == "direct" && p.size == 2 && p.contains(userId) && p.contains(peerId)
            } ?: ConversationEntity(
                id = generateUid("conv"),
                type = "direct",
                participantIdsJson = encodeStringList(listOf(userId, peerId)),
                groupId = null,
                updatedAt = System.currentTimeMillis(),
                unreadCountByUserJson = encodeIntMap(mapOf(userId to 0, peerId to 0))
            ).also { dao.upsertConversation(it) }
        }
    }

    suspend fun sendMessage(
        id: String? = null,
        conversationId: String,
        senderId: String,
        text: String = "",
        attachments: List<AttachmentData> = emptyList(),
        replyToId: String? = null,
        initialStatus: String = "sent"
    ): MessageEntity {
        val msgId = id ?: generateUid("msg")
        dao.getMessageById(msgId)?.let { return it }

        val now = System.currentTimeMillis()
        val msg = MessageEntity(
            id = msgId,
            conversationId = conversationId,
            senderId = senderId,
            text = text.trim(),
            attachmentsJson = encodeAttachments(attachments),
            reactionsJson = "{}",
            replyToId = replyToId,
            status = initialStatus,
            editedAt = null,
            deleted = false,
            createdAt = now
        )
        dao.upsertMessage(msg)

        dao.getConversationById(conversationId)?.let { conv ->
            val participants = decodeStringList(conv.participantIdsJson)
            val unread = decodeIntMap(conv.unreadCountByUserJson).toMutableMap()
            for (pid in participants) {
                if (pid != senderId) {
                    unread[pid] = (unread[pid] ?: 0) + 1
                }
            }
            dao.upsertConversation(
                conv.copy(
                    updatedAt = now,
                    unreadCountByUserJson = encodeIntMap(unread)
                )
            )
        }
        return msg
    }

    suspend fun toggleReaction(messageId: String, userId: String, emoji: String) {
        val msg = dao.getMessageById(messageId) ?: return
        if (msg.deleted) return
        val map = decodeReactions(msg.reactionsJson).toMutableMap()
        val users = (map[emoji] ?: emptyList()).toMutableSet()
        if (users.contains(userId)) users.remove(userId) else users.add(userId)
        if (users.isEmpty()) map.remove(emoji) else map[emoji] = users.toList()
        dao.upsertMessage(msg.copy(reactionsJson = encodeReactions(map)))
    }

    suspend fun updateMessageStatus(messageId: String, status: String) {
        val msg = dao.getMessageById(messageId) ?: return
        dao.upsertMessage(msg.copy(status = status))
    }

    suspend fun editMessage(messageId: String, userId: String, newText: String) {
        val msg = dao.getMessageById(messageId) ?: return
        if (msg.senderId != userId || msg.deleted) return
        dao.upsertMessage(
            msg.copy(
                text = newText.trim(),
                editedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteMessage(messageId: String, userId: String) {
        val msg = dao.getMessageById(messageId) ?: return
        if (msg.senderId != userId) return
        dao.upsertMessage(
            msg.copy(
                deleted = true,
                text = "",
                attachmentsJson = "[]",
                reactionsJson = "{}"
            )
        )
    }

    suspend fun markConversationRead(conversationId: String, userId: String) {
        val conv = dao.getConversationById(conversationId) ?: return
        val unread = decodeIntMap(conv.unreadCountByUserJson).toMutableMap()
        if ((unread[userId] ?: 0) != 0) {
            unread[userId] = 0
            dao.upsertConversation(conv.copy(unreadCountByUserJson = encodeIntMap(unread)))
        }
    }

    suspend fun clearConversationMessages(conversationId: String) {
        dao.deleteMessagesForConversation(conversationId)
    }

    suspend fun saveDraft(conversationId: String, text: String) {
        if (text.isEmpty()) dao.deleteDraft(conversationId)
        else dao.upsertDraft(DraftEntity(conversationId, text, System.currentTimeMillis()))
    }

    // -------------------------------------------------------------------------
    // OUTBOX QUEUE (OFFLINE SYNC)
    // -------------------------------------------------------------------------
    suspend fun enqueueOutbox(messageId: String, userId: String, conversationId: String) {
        if (dao.getOutboxById(messageId) != null) return
        dao.upsertOutbox(
            OutboxEntity(
                id = messageId,
                type = "send_message",
                userId = userId,
                messageId = messageId,
                conversationId = conversationId,
                attempts = 0,
                status = "pending",
                error = null,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun retryFailedMessage(messageId: String) {
        val msg = dao.getMessageById(messageId) ?: return
        updateMessageStatus(messageId, "pending")
        enqueueOutbox(messageId, msg.senderId, msg.conversationId)
    }

    suspend fun flushOutbox(userId: String, isOnline: Boolean): List<Pair<String, String>> {
        if (!isOnline) return emptyList()
        return syncMutex.withLock {
            val items = dao.getOutboxForUser(userId)
            val syncedPairs = mutableListOf<Pair<String, String>>()
            for (item in items) {
                val msg = dao.getMessageById(item.messageId)
                if (msg == null || msg.deleted || msg.status in listOf("sent", "delivered", "read")) {
                    dao.deleteOutboxById(item.id)
                    continue
                }
                val conv = dao.getConversationById(msg.conversationId)
                val nextStatus = if (conv?.type == "self") "read" else "sent"
                updateMessageStatus(msg.id, nextStatus)
                dao.deleteOutboxById(item.id)
                syncedPairs.add(msg.conversationId to msg.id)
            }
            syncedPairs
        }
    }

    // -------------------------------------------------------------------------
    // GROUPS
    // -------------------------------------------------------------------------
    suspend fun createGroup(
        name: String,
        description: String,
        avatarColor: String,
        createdBy: String,
        memberIds: List<String>
    ): Pair<GroupEntity, ConversationEntity> {
        val uniqueMembers = (listOf(createdBy) + memberIds).distinct()
        val now = System.currentTimeMillis()
        val group = GroupEntity(
            id = generateUid("grp"),
            name = name.trim(),
            description = description.trim(),
            avatarColor = avatarColor.ifBlank { DearConstants.AVATAR_COLORS.first() },
            createdBy = createdBy,
            memberIdsJson = encodeStringList(uniqueMembers),
            createdAt = now
        )
        dao.upsertGroup(group)
        val unread = uniqueMembers.associateWith { 0 }
        val conv = ConversationEntity(
            id = generateUid("conv"),
            type = "group",
            participantIdsJson = encodeStringList(uniqueMembers),
            groupId = group.id,
            updatedAt = now,
            unreadCountByUserJson = encodeIntMap(unread)
        )
        dao.upsertConversation(conv)
        dao.upsertMessage(
            MessageEntity(
                id = generateUid("msg"),
                conversationId = conv.id,
                senderId = createdBy,
                text = "Created group \"${group.name}\". Say hello!",
                attachmentsJson = "[]",
                reactionsJson = "{}",
                replyToId = null,
                status = "read",
                editedAt = null,
                deleted = false,
                createdAt = now
            )
        )
        return group to conv
    }

    suspend fun updateGroupInfo(groupId: String, name: String, description: String) {
        val group = dao.getGroupById(groupId) ?: return
        dao.upsertGroup(group.copy(name = name.trim(), description = description.trim()))
    }

    suspend fun addGroupMember(groupId: String, userId: String) {
        val group = dao.getGroupById(groupId) ?: return
        val members = decodeStringList(group.memberIdsJson).toMutableList()
        if (!members.contains(userId)) {
            members.add(userId)
            dao.upsertGroup(group.copy(memberIdsJson = encodeStringList(members)))
        }
        val conv = dao.getAllConversations().firstOrNull { it.groupId == groupId }
        if (conv != null) {
            val participants = decodeStringList(conv.participantIdsJson).toMutableList()
            if (!participants.contains(userId)) {
                participants.add(userId)
                val unread = decodeIntMap(conv.unreadCountByUserJson).toMutableMap()
                unread[userId] = 0
                dao.upsertConversation(
                    conv.copy(
                        participantIdsJson = encodeStringList(participants),
                        unreadCountByUserJson = encodeIntMap(unread)
                    )
                )
            }
        }
    }

    suspend fun removeGroupMember(groupId: String, userId: String) {
        val group = dao.getGroupById(groupId) ?: return
        val members = decodeStringList(group.memberIdsJson).filter { it != userId }
        dao.upsertGroup(group.copy(memberIdsJson = encodeStringList(members)))
        val conv = dao.getAllConversations().firstOrNull { it.groupId == groupId }
        if (conv != null) {
            val participants = decodeStringList(conv.participantIdsJson).filter { it != userId }
            dao.upsertConversation(conv.copy(participantIdsJson = encodeStringList(participants)))
        }
    }

    suspend fun getGroupConversation(groupId: String): ConversationEntity? {
        return dao.getAllConversations().firstOrNull { it.groupId == groupId }
    }

    // -------------------------------------------------------------------------
    // PRESENCE & STATUSES
    // -------------------------------------------------------------------------
    suspend fun setPresence(userId: String, online: Boolean) {
        dao.upsertPresence(
            PresenceEntity(
                userId = userId,
                status = if (online) "online" else "offline",
                lastSeen = System.currentTimeMillis()
            )
        )
    }

    suspend fun pruneExpiredStatuses() {
        dao.deleteExpiredStatuses(System.currentTimeMillis())
    }

    suspend fun createStatus(
        userId: String,
        type: String,
        text: String,
        mediaUri: String?,
        bgGradientIndex: Int
    ) {
        val now = System.currentTimeMillis()
        dao.upsertStatus(
            StatusEntity(
                id = generateUid("st"),
                userId = userId,
                type = type,
                text = text.trim(),
                mediaUri = mediaUri,
                bgGradientIndex = bgGradientIndex,
                likesJson = "[]",
                createdAt = now,
                expiresAt = now + 24L * 60L * 60L * 1000L
            )
        )
    }

    suspend fun toggleStatusLike(statusId: String, userId: String) {
        val st = dao.getStatusById(statusId) ?: return
        val likes = decodeStringList(st.likesJson).toMutableSet()
        if (likes.contains(userId)) likes.remove(userId) else likes.add(userId)
        dao.upsertStatus(st.copy(likesJson = encodeStringList(likes.toList())))
    }

    suspend fun deleteStatus(statusId: String, userId: String) {
        val st = dao.getStatusById(statusId) ?: return
        if (st.userId != userId) return
        dao.deleteStatusById(statusId)
    }

    // -------------------------------------------------------------------------
    // RESET LOCAL DATABASE
    // -------------------------------------------------------------------------
    suspend fun resetAllData() {
        dao.clearOutbox()
        dao.clearDrafts()
        dao.clearStatuses()
        dao.clearMessages()
        dao.clearConversations()
        dao.clearGroups()
        dao.clearContactRequests()
        dao.clearContacts()
        dao.clearPresence()
        dao.clearUsers()
        prefs.setSessionUserId(null)
        prefs.resetFavouritesToDefault()
        MediaStorageHelper.clearAllMedia(context)
        ensureSeedData()
    }

    // -------------------------------------------------------------------------
    // JSON HELPERS
    // -------------------------------------------------------------------------
    private fun encodeStringList(list: List<String>): String = json.encodeToString(list)
    private fun decodeStringList(raw: String): List<String> =
        runCatching { json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())

    private fun encodeIntMap(map: Map<String, Int>): String = json.encodeToString(map)
    private fun decodeIntMap(raw: String): Map<String, Int> =
        runCatching { json.decodeFromString<Map<String, Int>>(raw) }.getOrDefault(emptyMap())

    private fun encodeAttachments(list: List<AttachmentData>): String = json.encodeToString(list)
    private fun decodeAttachments(raw: String): List<AttachmentData> =
        runCatching { json.decodeFromString<List<AttachmentData>>(raw) }.getOrDefault(emptyList())

    private fun encodeReactions(map: Map<String, List<String>>): String = json.encodeToString(map)
    private fun decodeReactions(raw: String): Map<String, List<String>> =
        runCatching { json.decodeFromString<Map<String, List<String>>>(raw) }.getOrDefault(emptyMap())

    private fun GroupEntity.toModel() = GroupModel(
        id = id,
        name = name,
        description = description,
        avatarColor = avatarColor,
        createdBy = createdBy,
        memberIds = decodeStringList(memberIdsJson),
        createdAt = createdAt
    )

    private fun MessageEntity.toModel() = MessageModel(
        id = id,
        conversationId = conversationId,
        senderId = senderId,
        text = text,
        attachments = decodeAttachments(attachmentsJson),
        reactions = decodeReactions(reactionsJson),
        replyToId = replyToId,
        status = status,
        editedAt = editedAt,
        deleted = deleted,
        createdAt = createdAt
    )

    private fun StatusEntity.toModel() = StatusItem(
        id = id,
        userId = userId,
        type = type,
        text = text,
        mediaUri = mediaUri,
        bgGradientIndex = bgGradientIndex,
        likes = decodeStringList(likesJson),
        createdAt = createdAt,
        expiresAt = expiresAt
    )
}
