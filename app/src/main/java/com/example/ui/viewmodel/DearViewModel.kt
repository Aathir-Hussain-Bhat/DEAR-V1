package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.DearApplication
import com.example.data.local.*
import com.example.data.model.*
import com.example.util.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class AuthScreen { LOGIN, REGISTER, PROFILE_SETUP, FORGOT }
enum class MainTab { CHATS, CONTACTS, FAVOURITES, GROUPS, PROFILE, SETTINGS }
enum class ContactsSubTab { LIST, REQUESTS, DISCOVER }
enum class MobileView { LIST, DETAIL }

data class LightboxImageState(
    val uri: String?,
    val title: String,
    val subtitle: String = "",
    val isGroup: Boolean = false
)

data class DearUiState(
    val isBootstrapped: Boolean = false,
    val currentUser: UserEntity? = null,
    val authScreen: AuthScreen = AuthScreen.LOGIN,
    val pendingRegEmail: String = "",
    val pendingRegPassword: String = "",
    val authError: String = "",
    val authNotice: String = "",

    val isOnline: Boolean = true,
    val outboxCount: Int = 0,
    val prefs: UserPrefs = UserPrefs(),

    val activeTab: MainTab = MainTab.CHATS,
    val mobileView: MobileView = MobileView.LIST,
    val contactsTab: ContactsSubTab = ContactsSubTab.LIST,
    val homeHeroCollapsed: Boolean = false,

    val conversations: List<ConversationModel> = emptyList(),
    val activeConversationId: String? = null,
    val activeMessages: List<MessageModel> = emptyList(),
    val contacts: List<ContactItem> = emptyList(),
    val incomingRequests: List<IncomingRequestItem> = emptyList(),
    val outgoingRequests: List<OutgoingRequestItem> = emptyList(),
    val groups: List<GroupModel> = emptyList(),
    val allUsers: List<UserEntity> = emptyList(),
    val presenceMap: Map<String, PresenceEntity> = emptyMap(),
    val statuses: List<StatusItem> = emptyList(),
    val draftsMap: Map<String, String> = emptyMap(),
    val typingByConversation: Map<String, TypingPeer> = emptyMap(),

    val detailsOpen: Boolean = false,
    val actionSheetOpen: Boolean = false,
    val shortcutsMenuOpen: Boolean = false,
    val selectedContactProfileId: String? = null,
    val profileReturnToChat: Boolean = false,

    val conversationSearch: String = "",
    val contactSearch: String = "",
    val inChatSearchOpen: Boolean = false,
    val inChatSearchQuery: String = "",
    val highlightedMessageId: String? = null,

    val pendingAttachments: List<PendingAttachment> = emptyList(),
    val replyToMessage: MessageModel? = null,
    val editingMessage: MessageModel? = null,

    // Modals & Overlays
    val showNewChatModal: Boolean = false,
    val showAddContactModal: Boolean = false,
    val showMyStatusModal: Boolean = false,
    val showCreateGroupModal: Boolean = false,
    val editGroupTarget: GroupModel? = null,
    val addMemberGroupTarget: GroupModel? = null,
    val showResetDbConfirm: Boolean = false,
    val lightboxImage: LightboxImageState? = null,
    val videoPlayerUri: String? = null,
    val statusViewerUserId: String? = null,

    val usernameCheck: UsernameCheckResult = UsernameCheckResult(UsernameAvailabilityState.EMPTY, "")
)

class DearViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as DearApplication
    private val repo = app.repository
    private val networkMonitor = app.networkMonitor

    private val _ui = MutableStateFlow(DearUiState())
    val uiState: StateFlow<DearUiState> = _ui.asStateFlow()

    private val _toasts = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toasts: SharedFlow<String> = _toasts.asSharedFlow()

    private val simulationJobs = mutableListOf<Job>()
    private var draftSaveJob: Job? = null
    private var usernameCheckJob: Job? = null
    private var userDataCollectionJob: Job? = null
    private var lastNetworkToastAt = 0L

    init {
        viewModelScope.launch {
            repo.ensureSeedData()
            repo.pruneExpiredStatuses()
            val existingUser = repo.getCurrentUser()
            if (existingUser != null) {
                val prefs = repo.prefs.userPrefsFlow.first()
                repo.setPresence(existingUser.id, prefs.shareOnlineStatus)
            }
            _ui.update { it.copy(isBootstrapped = true, currentUser = existingUser) }

            launch {
                repo.prefs.userPrefsFlow.collect { prefs ->
                    _ui.update { it.copy(prefs = prefs) }
                }
            }

            launch {
                networkMonitor.isOnline.collect { online ->
                    val prev = _ui.value.isOnline
                    _ui.update { it.copy(isOnline = online) }
                    if (prev != online && _ui.value.isBootstrapped) {
                        val now = System.currentTimeMillis()
                        if (now - lastNetworkToastAt > 4000L) {
                            lastNetworkToastAt = now
                            if (!online) {
                                toast("Offline mode — messages will queue locally")
                            } else {
                                val pending = _ui.value.outboxCount
                                toast(if (pending > 0) "Back online — syncing queued messages" else "Back online")
                            }
                        }
                    }
                    if (online) {
                        val user = _ui.value.currentUser
                        if (user != null) {
                            flushOutboxAndSimulate(user.id)
                        }
                    }
                }
            }

            launch {
                repo.usersFlow.collect { users ->
                    val curId = _ui.value.currentUser?.id
                    val updatedSelf = curId?.let { id -> users.firstOrNull { it.id == id } }
                    _ui.update { state ->
                        state.copy(
                            allUsers = users,
                            currentUser = updatedSelf ?: state.currentUser
                        )
                    }
                }
            }

            launch {
                repo.presenceMapFlow.collect { pMap ->
                    _ui.update { it.copy(presenceMap = pMap) }
                }
            }

            launch {
                repo.observeActiveStatuses().collect { statuses ->
                    _ui.update { it.copy(statuses = statuses) }
                }
            }

            launch {
                repo.draftsMapFlow.collect { drafts ->
                    _ui.update { it.copy(draftsMap = drafts) }
                }
            }

            launch {
                repo.outboxFlow.collect { items ->
                    val uid = _ui.value.currentUser?.id
                    val count = if (uid == null) 0 else items.count { it.userId == uid }
                    _ui.update { it.copy(outboxCount = count) }
                }
            }

            launch {
                repo.prefs.sessionUserIdFlow.collect { uid ->
                    userDataCollectionJob?.cancel()
                    if (uid == null) {
                        _ui.update {
                            it.copy(
                                currentUser = null,
                                conversations = emptyList(),
                                activeConversationId = null,
                                activeMessages = emptyList(),
                                contacts = emptyList(),
                                incomingRequests = emptyList(),
                                outgoingRequests = emptyList(),
                                groups = emptyList()
                            )
                        }
                    } else {
                        val u = repo.usersFlow.first().firstOrNull { it.id == uid } ?: repo.getCurrentUser()
                        _ui.update { it.copy(currentUser = u) }
                        userDataCollectionJob = launch {
                            launch {
                                repo.observeConversationsForUser(uid).collect { convs ->
                                    _ui.update { it.copy(conversations = convs) }
                                }
                            }
                            launch {
                                repo.observeContactsForUser(uid).collect { contacts ->
                                    _ui.update { it.copy(contacts = contacts) }
                                }
                            }
                            launch {
                                repo.observeRequestsForUser(uid).collect { (inc, out) ->
                                    _ui.update { it.copy(incomingRequests = inc, outgoingRequests = out) }
                                }
                            }
                            launch {
                                repo.groupsFlow.collect { groups ->
                                    _ui.update {
                                        it.copy(groups = groups.filter { g -> g.memberIds.contains(uid) }
                                            .sortedByDescending { g -> g.createdAt })
                                    }
                                }
                            }
                            launch {
                                _ui.map { it.activeConversationId }
                                    .distinctUntilChanged()
                                    .flatMapLatest { convId ->
                                        if (convId == null) flowOf(emptyList())
                                        else repo.observeMessages(convId)
                                    }
                                    .collect { msgs ->
                                        _ui.update { it.copy(activeMessages = msgs) }
                                    }
                            }
                        }
                        if (_ui.value.isOnline) {
                            flushOutboxAndSimulate(uid)
                        }
                    }
                }
            }
        }
    }

    private fun toast(message: String) {
        _toasts.tryEmit(message)
    }

    private fun clearSimulationJobs() {
        simulationJobs.forEach { it.cancel() }
        simulationJobs.clear()
        _ui.update { it.copy(typingByConversation = emptyMap()) }
    }

    // -------------------------------------------------------------------------
    // AUTH ACTIONS
    // -------------------------------------------------------------------------
    fun switchAuthScreen(screen: AuthScreen) {
        _ui.update {
            it.copy(
                authScreen = screen,
                authError = "",
                authNotice = "",
                usernameCheck = UsernameCheckResult(UsernameAvailabilityState.EMPTY, "")
            )
        }
    }

    fun login(identifier: String, password: String) {
        if (identifier.isBlank() || password.isEmpty()) {
            _ui.update { it.copy(authError = "Please enter both email/username and password.") }
            return
        }
        viewModelScope.launch {
            runCatching { repo.login(identifier, password) }
                .onSuccess { user ->
                    _ui.update {
                        it.copy(
                            currentUser = user,
                            authError = "",
                            authNotice = "",
                            activeTab = MainTab.CHATS,
                            mobileView = MobileView.LIST
                        )
                    }
                }
                .onFailure { err ->
                    _ui.update { it.copy(authError = err.message ?: "Sign in failed.") }
                }
        }
    }

    fun loginAsDemo() {
        login("elena@dear.local", "DearDemo123!")
    }

    fun submitRegisterStep1(email: String, password: String, confirm: String) {
        val cleanEmail = email.trim()
        if (!Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$").matches(cleanEmail)) {
            _ui.update { it.copy(authError = "Please enter a valid email address.") }
            return
        }
        if (password.length < 6) {
            _ui.update { it.copy(authError = "Password must be at least 6 characters.") }
            return
        }
        if (password != confirm) {
            _ui.update { it.copy(authError = "Passwords do not match.") }
            return
        }
        viewModelScope.launch {
            runCatching { repo.checkAvailability(cleanEmail, null) }
                .onSuccess {
                    _ui.update {
                        it.copy(
                            pendingRegEmail = cleanEmail,
                            pendingRegPassword = password,
                            authError = "",
                            authScreen = AuthScreen.PROFILE_SETUP,
                            usernameCheck = UsernameCheckResult(UsernameAvailabilityState.EMPTY, "")
                        )
                    }
                }
                .onFailure { err ->
                    _ui.update { it.copy(authError = err.message ?: "Email unavailable.") }
                }
        }
    }

    fun checkUsernameLive(username: String, excludeUserId: String? = null) {
        usernameCheckJob?.cancel()
        usernameCheckJob = viewModelScope.launch {
            delay(180)
            val res = repo.checkUsernameAvailability(username, excludeUserId)
            _ui.update { it.copy(usernameCheck = res) }
        }
    }

    fun submitProfileSetup(displayName: String, username: String, bio: String, avatarUri: String?) {
        val cleanName = displayName.trim()
        if (cleanName.length < 2) {
            _ui.update { it.copy(authError = "Display name must be at least 2 characters.") }
            return
        }
        viewModelScope.launch {
            val check = repo.checkUsernameAvailability(username)
            if (check.state != UsernameAvailabilityState.AVAILABLE) {
                _ui.update { it.copy(authError = check.message.ifEmpty { "Please enter a valid available username." }) }
                return@launch
            }
            runCatching {
                repo.register(
                    email = _ui.value.pendingRegEmail,
                    password = _ui.value.pendingRegPassword,
                    displayName = cleanName,
                    username = username,
                    bio = bio,
                    avatarColor = DearConstants.AVATAR_COLORS.first(),
                    avatarUri = avatarUri
                )
            }.onSuccess { user ->
                _ui.update {
                    it.copy(
                        currentUser = user,
                        pendingRegEmail = "",
                        pendingRegPassword = "",
                        authError = "",
                        activeTab = MainTab.CHATS,
                        mobileView = MobileView.LIST
                    )
                }
                toast("Welcome to DEAR!")
            }.onFailure { err ->
                _ui.update { it.copy(authError = err.message ?: "Registration failed.") }
            }
        }
    }

    fun resetPasswordLocal(email: String, newPassword: String) {
        if (newPassword.length < 6) {
            _ui.update { it.copy(authError = "New password must be at least 6 characters.") }
            return
        }
        viewModelScope.launch {
            runCatching { repo.resetPasswordLocal(email, newPassword) }
                .onSuccess {
                    _ui.update {
                        it.copy(
                            authError = "",
                            authNotice = "Local password updated. You can sign in now.",
                            authScreen = AuthScreen.LOGIN
                        )
                    }
                }
                .onFailure { err ->
                    _ui.update { it.copy(authError = err.message ?: "Reset failed.") }
                }
        }
    }

    fun logout() {
        clearSimulationJobs()
        val uid = _ui.value.currentUser?.id
        viewModelScope.launch {
            repo.logout(uid)
            _ui.update {
                it.copy(
                    currentUser = null,
                    activeConversationId = null,
                    detailsOpen = false,
                    actionSheetOpen = false,
                    shortcutsMenuOpen = false,
                    pendingAttachments = emptyList(),
                    replyToMessage = null,
                    editingMessage = null,
                    authScreen = AuthScreen.LOGIN,
                    activeTab = MainTab.CHATS,
                    mobileView = MobileView.LIST
                )
            }
            toast("Signed out")
        }
    }

    // -------------------------------------------------------------------------
    // NAVIGATION & UI CONTROLS
    // -------------------------------------------------------------------------
    fun selectTab(tab: MainTab, mobileView: MobileView = MobileView.LIST) {
        _ui.update {
            it.copy(
                activeTab = tab,
                mobileView = mobileView,
                actionSheetOpen = false,
                shortcutsMenuOpen = false,
                detailsOpen = false,
                profileReturnToChat = false
            )
        }
    }

    fun toggleActionSheet() {
        _ui.update {
            it.copy(
                shortcutsMenuOpen = false,
                actionSheetOpen = !it.actionSheetOpen
            )
        }
    }

    fun toggleShortcutsMenu() {
        _ui.update {
            it.copy(
                actionSheetOpen = false,
                shortcutsMenuOpen = !it.shortcutsMenuOpen
            )
        }
    }

    fun dismissOverlays() {
        _ui.update {
            it.copy(
                actionSheetOpen = false,
                shortcutsMenuOpen = false
            )
        }
    }

    fun setHomeHeroCollapsed(collapsed: Boolean) {
        _ui.update { it.copy(homeHeroCollapsed = collapsed) }
    }

    fun setConversationSearch(q: String) {
        _ui.update { it.copy(conversationSearch = q) }
    }

    fun setContactsSubTab(tab: ContactsSubTab) {
        _ui.update { it.copy(contactsTab = tab) }
    }

    fun setContactSearch(q: String) {
        _ui.update { it.copy(contactSearch = q) }
    }

    fun openConversation(convId: String) {
        val uid = _ui.value.currentUser?.id ?: return
        _ui.update {
            it.copy(
                activeTab = MainTab.CHATS,
                mobileView = MobileView.DETAIL,
                activeConversationId = convId,
                actionSheetOpen = false,
                shortcutsMenuOpen = false,
                profileReturnToChat = false,
                replyToMessage = null,
                editingMessage = null,
                inChatSearchOpen = false,
                inChatSearchQuery = "",
                highlightedMessageId = null
            )
        }
        viewModelScope.launch {
            repo.markConversationRead(convId, uid)
        }
    }

    fun openDirectChatWith(peerId: String) {
        val uid = _ui.value.currentUser?.id ?: return
        viewModelScope.launch {
            val conv = repo.getOrCreateDirectConversation(uid, peerId)
            openConversation(conv.id)
        }
    }

    fun openSelfChat() {
        val uid = _ui.value.currentUser?.id ?: return
        viewModelScope.launch {
            val conv = repo.getOrCreateSelfConversation(uid)
            openConversation(conv.id)
        }
    }

    fun openGroupChat(groupId: String) {
        viewModelScope.launch {
            val conv = repo.getGroupConversation(groupId)
            if (conv != null) openConversation(conv.id)
        }
    }

    fun openContactProfile(userId: String, fromChat: Boolean) {
        _ui.update {
            it.copy(
                activeTab = MainTab.CONTACTS,
                mobileView = MobileView.DETAIL,
                selectedContactProfileId = userId,
                profileReturnToChat = fromChat,
                detailsOpen = false
            )
        }
    }

    fun backFromContactProfile() {
        val state = _ui.value
        if (state.profileReturnToChat && state.activeConversationId != null) {
            _ui.update {
                it.copy(
                    activeTab = MainTab.CHATS,
                    mobileView = MobileView.DETAIL,
                    profileReturnToChat = false
                )
            }
        } else {
            _ui.update { it.copy(mobileView = MobileView.LIST) }
        }
    }

    fun backFromChatDetail() {
        _ui.update {
            it.copy(
                mobileView = MobileView.LIST,
                detailsOpen = false
            )
        }
    }

    fun toggleDetailsPane(open: Boolean? = null) {
        _ui.update { it.copy(detailsOpen = open ?: !it.detailsOpen) }
    }

    fun toggleInChatSearch() {
        _ui.update {
            val next = !it.inChatSearchOpen
            it.copy(
                inChatSearchOpen = next,
                inChatSearchQuery = if (!next) "" else it.inChatSearchQuery
            )
        }
    }

    fun setInChatSearchQuery(q: String) {
        _ui.update { it.copy(inChatSearchQuery = q) }
    }

    fun highlightMessageTemporarily(msgId: String) {
        _ui.update { it.copy(highlightedMessageId = msgId) }
        viewModelScope.launch {
            delay(1600)
            if (_ui.value.highlightedMessageId == msgId) {
                _ui.update { it.copy(highlightedMessageId = null) }
            }
        }
    }

    // -------------------------------------------------------------------------
    // COMPOSER, DRAFTS, ATTACHMENTS & MESSAGING
    // -------------------------------------------------------------------------
    fun updateDraft(conversationId: String, text: String) {
        _ui.update { state ->
            state.copy(draftsMap = state.draftsMap + (conversationId to text))
        }
        draftSaveJob?.cancel()
        draftSaveJob = viewModelScope.launch {
            delay(180)
            repo.saveDraft(conversationId, text)
        }
    }

    fun startReply(message: MessageModel) {
        _ui.update { it.copy(editingMessage = null, replyToMessage = message) }
    }

    fun startEdit(message: MessageModel) {
        val convId = _ui.value.activeConversationId ?: return
        _ui.update {
            it.copy(
                replyToMessage = null,
                editingMessage = message,
                draftsMap = it.draftsMap + (convId to message.text)
            )
        }
        viewModelScope.launch { repo.saveDraft(convId, message.text) }
    }

    fun cancelComposerMode() {
        val convId = _ui.value.activeConversationId
        _ui.update {
            it.copy(
                replyToMessage = null,
                editingMessage = null,
                draftsMap = if (convId != null) it.draftsMap - convId else it.draftsMap
            )
        }
        if (convId != null) {
            viewModelScope.launch { repo.saveDraft(convId, "") }
        }
    }

    fun addAttachmentsFromUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        uris.forEach { uri ->
            val attId = generateUid("att")
            val placeholder = PendingAttachment(
                id = attId,
                name = "Preparing file...",
                mimeType = "application/octet-stream",
                size = 0L,
                kind = "file",
                localUri = null,
                progress = 12
            )
            _ui.update { it.copy(pendingAttachments = it.pendingAttachments + placeholder) }
            viewModelScope.launch {
                runCatching {
                    MediaStorageHelper.copyAttachmentToLocal(app, uri) { pct ->
                        _ui.update { state ->
                            state.copy(
                                pendingAttachments = state.pendingAttachments.map { item ->
                                    if (item.id == attId) item.copy(progress = pct) else item
                                }
                            )
                        }
                    }
                }.onSuccess { meta ->
                    _ui.update { state ->
                        state.copy(
                            pendingAttachments = state.pendingAttachments.map { item ->
                                if (item.id == attId) {
                                    item.copy(
                                        name = meta.name,
                                        mimeType = meta.mimeType,
                                        size = meta.size,
                                        kind = meta.kind,
                                        localUri = meta.localUri,
                                        progress = 100
                                    )
                                } else item
                            }
                        )
                    }
                }.onFailure { err ->
                    _ui.update { state ->
                        state.copy(
                            pendingAttachments = state.pendingAttachments.map { item ->
                                if (item.id == attId) {
                                    item.copy(progress = 0, error = err.message ?: "Upload failed")
                                } else item
                            }
                        )
                    }
                }
            }
        }
    }

    fun removePendingAttachment(attId: String) {
        _ui.update { state ->
            state.copy(pendingAttachments = state.pendingAttachments.filterNot { it.id == attId })
        }
    }

    fun sendCurrentMessage(rawText: String) {
        val state = _ui.value
        val user = state.currentUser ?: return
        val convId = state.activeConversationId ?: return
        val conv = state.conversations.firstOrNull { it.id == convId } ?: return
        val text = rawText.trim()

        if (state.editingMessage != null) {
            if (text.isEmpty()) return
            val editId = state.editingMessage.id
            _ui.update {
                it.copy(
                    editingMessage = null,
                    draftsMap = it.draftsMap - convId
                )
            }
            viewModelScope.launch {
                repo.saveDraft(convId, "")
                repo.editMessage(editId, user.id, text)
                toast("Message updated")
            }
            return
        }

        val readyAttachments = state.pendingAttachments
            .filter { it.localUri != null && it.error == null }
            .map {
                AttachmentData(
                    id = it.id,
                    name = it.name,
                    mimeType = it.mimeType,
                    size = it.size,
                    kind = it.kind,
                    localUri = it.localUri!!
                )
            }

        if (text.isEmpty() && readyAttachments.isEmpty()) return

        val replyId = state.replyToMessage?.id
        _ui.update {
            it.copy(
                replyToMessage = null,
                pendingAttachments = emptyList(),
                draftsMap = it.draftsMap - convId
            )
        }

        viewModelScope.launch {
            repo.saveDraft(convId, "")
            val msgId = generateUid("msg")
            val isOnline = _ui.value.isOnline
            val initialStatus = when {
                !isOnline -> "pending"
                conv.isSelf -> "read"
                else -> "sent"
            }
            val msg = repo.sendMessage(
                id = msgId,
                conversationId = convId,
                senderId = user.id,
                text = text,
                attachments = readyAttachments,
                replyToId = replyId,
                initialStatus = initialStatus
            )
            if (!isOnline) {
                repo.enqueueOutbox(msgId, user.id, convId)
            } else if (!conv.isSelf) {
                triggerMessageSimulation(conv, msg.id, msg.text, readyAttachments.isNotEmpty())
            }
        }
    }

    fun retryFailedMessage(messageId: String) {
        val uid = _ui.value.currentUser?.id ?: return
        viewModelScope.launch {
            repo.retryFailedMessage(messageId)
            if (_ui.value.isOnline) {
                flushOutboxAndSimulate(uid)
            } else {
                toast("Queued — will send when back online")
            }
        }
    }

    fun syncOutboxNow() {
        val uid = _ui.value.currentUser?.id ?: return
        viewModelScope.launch {
            flushOutboxAndSimulate(uid)
        }
    }

    private suspend fun flushOutboxAndSimulate(userId: String) {
        val synced = repo.flushOutbox(userId, _ui.value.isOnline)
        if (synced.isNotEmpty()) {
            toast("Synced ${synced.size} queued item${if (synced.size > 1) "s" else ""}")
            for ((convId, msgId) in synced) {
                val conv = _ui.value.conversations.firstOrNull { it.id == convId }
                val msg = repo.observeMessages(convId).first().firstOrNull { it.id == msgId }
                if (conv != null && !conv.isSelf && msg != null) {
                    triggerMessageSimulation(conv, msg.id, msg.text, msg.attachments.isNotEmpty())
                }
            }
        }
    }

    private fun triggerMessageSimulation(
        conv: ConversationModel,
        sentMessageId: String,
        sentText: String,
        hasAttachments: Boolean
    ) {
        val currentUser = _ui.value.currentUser ?: return
        if (conv.isSelf || !_ui.value.isOnline) return
        val others = conv.participantIds.filter { it != currentUser.id }
        if (others.isEmpty()) return
        val responderId = others.random()
        val responder = _ui.value.allUsers.firstOrNull { it.id == responderId } ?: return

        val job = viewModelScope.launch {
            delay(450)
            if (!_ui.value.isOnline || _ui.value.currentUser == null) return@launch
            repo.updateMessageStatus(sentMessageId, "delivered")

            delay(500)
            if (!_ui.value.isOnline || _ui.value.currentUser == null) return@launch
            repo.setPresence(responder.id, true)
            if (_ui.value.prefs.sendReadReceipts) {
                repo.updateMessageStatus(sentMessageId, "read")
            }
            _ui.update { state ->
                state.copy(
                    typingByConversation = state.typingByConversation +
                        (conv.id to TypingPeer(responder.id, responder.displayName))
                )
            }

            delay(1250)
            _ui.update { state ->
                state.copy(typingByConversation = state.typingByConversation - conv.id)
            }
            if (!_ui.value.isOnline || _ui.value.currentUser == null) return@launch
            val reply = buildSimulatedReply(currentUser.username, sentText, hasAttachments)
            repo.sendMessage(
                conversationId = conv.id,
                senderId = responder.id,
                text = reply,
                initialStatus = "read"
            )
            val viewingThisChat = _ui.value.activeTab == MainTab.CHATS &&
                _ui.value.activeConversationId == conv.id
            if (viewingThisChat) {
                repo.markConversationRead(conv.id, currentUser.id)
            }
            if (_ui.value.prefs.soundEnabled) {
                playGentleChime()
            }
        }
        simulationJobs.add(job)
    }

    fun toggleReaction(messageId: String, emoji: String) {
        val uid = _ui.value.currentUser?.id ?: return
        viewModelScope.launch {
            repo.toggleReaction(messageId, uid, emoji)
        }
    }

    fun deleteMessage(messageId: String) {
        val uid = _ui.value.currentUser?.id ?: return
        viewModelScope.launch {
            repo.deleteMessage(messageId, uid)
            toast("Message deleted")
        }
    }

    fun clearConversationHistory(conversationId: String) {
        viewModelScope.launch {
            repo.clearConversationMessages(conversationId)
            toast("Conversation history cleared")
        }
    }

    // -------------------------------------------------------------------------
    // CONTACTS, FAVOURITES & GROUPS
    // -------------------------------------------------------------------------
    fun toggleFavourite(userId: String) {
        viewModelScope.launch {
            val added = repo.prefs.toggleFavourite(userId)
            toast(if (added) "Added to Favourites" else "Removed from Favourites")
        }
    }

    fun sendContactRequest(toUserId: String) {
        val uid = _ui.value.currentUser?.id ?: return
        viewModelScope.launch {
            runCatching { repo.sendContactRequest(uid, toUserId) }
                .onSuccess { toast("Contact request sent") }
                .onFailure { toast(it.message ?: "Failed to send request") }
        }
    }

    fun acceptRequest(requestId: String) {
        viewModelScope.launch {
            runCatching { repo.acceptContactRequest(requestId) }
                .onSuccess { toast("Contact request accepted") }
                .onFailure { toast(it.message ?: "Error accepting request") }
        }
    }

    fun declineRequest(requestId: String) {
        viewModelScope.launch {
            repo.declineContactRequest(requestId)
            toast("Request declined")
        }
    }

    fun createGroup(name: String, description: String, memberIds: List<String>) {
        val uid = _ui.value.currentUser?.id ?: return
        viewModelScope.launch {
            val (_, conv) = repo.createGroup(
                name = name,
                description = description,
                avatarColor = DearConstants.AVATAR_COLORS.first(),
                createdBy = uid,
                memberIds = memberIds
            )
            _ui.update { it.copy(showCreateGroupModal = false) }
            openConversation(conv.id)
            toast("Group \"$name\" created")
        }
    }

    fun updateGroupInfo(groupId: String, name: String, description: String) {
        viewModelScope.launch {
            repo.updateGroupInfo(groupId, name, description)
            _ui.update { it.copy(editGroupTarget = null) }
            toast("Group updated")
        }
    }

    fun addMemberToGroup(groupId: String, userId: String) {
        viewModelScope.launch {
            repo.addGroupMember(groupId, userId)
            _ui.update { it.copy(addMemberGroupTarget = null) }
            toast("Member added")
        }
    }

    fun removeMemberFromGroup(groupId: String, userId: String) {
        viewModelScope.launch {
            repo.removeGroupMember(groupId, userId)
            toast("Member removed")
        }
    }

    fun leaveGroup(group: GroupModel) {
        val uid = _ui.value.currentUser?.id ?: return
        viewModelScope.launch {
            repo.removeGroupMember(group.id, uid)
            _ui.update {
                it.copy(
                    activeConversationId = null,
                    detailsOpen = false,
                    mobileView = MobileView.LIST,
                    activeTab = MainTab.CHATS
                )
            }
            toast("Left \"${group.name}\"")
        }
    }

    // -------------------------------------------------------------------------
    // STATUSES
    // -------------------------------------------------------------------------
    fun publishStatus(type: String, text: String, mediaUri: String?, bgGradientIndex: Int) {
        val uid = _ui.value.currentUser?.id ?: return
        viewModelScope.launch {
            repo.createStatus(uid, type, text, mediaUri, bgGradientIndex)
            _ui.update { it.copy(showMyStatusModal = false) }
            toast("Status published (24h)")
        }
    }

    fun toggleStatusLike(statusId: String) {
        val uid = _ui.value.currentUser?.id ?: return
        viewModelScope.launch { repo.toggleStatusLike(statusId, uid) }
    }

    fun deleteStatus(statusId: String) {
        val uid = _ui.value.currentUser?.id ?: return
        viewModelScope.launch {
            repo.deleteStatus(statusId, uid)
            toast("Status deleted")
        }
    }

    // -------------------------------------------------------------------------
    // PROFILE & SETTINGS
    // -------------------------------------------------------------------------
    fun updateProfilePhoto(uri: Uri) {
        val user = _ui.value.currentUser ?: return
        viewModelScope.launch {
            runCatching {
                val savedUri = MediaStorageHelper.saveResizedAvatar(app, uri)
                repo.updateProfile(
                    userId = user.id,
                    displayName = user.displayName,
                    username = user.username,
                    bio = user.bio,
                    avatarUri = savedUri,
                    updateAvatar = true
                )
            }.onSuccess {
                toast("Profile picture updated")
            }.onFailure {
                toast(it.message ?: "Failed to update photo")
            }
        }
    }

    fun removeProfilePhoto() {
        val user = _ui.value.currentUser ?: return
        viewModelScope.launch {
            repo.updateProfile(
                userId = user.id,
                displayName = user.displayName,
                username = user.username,
                bio = user.bio,
                avatarUri = null,
                updateAvatar = true
            )
            toast("Profile picture removed")
        }
    }

    fun saveProfile(displayName: String, username: String, bio: String, onResult: (String?) -> Unit) {
        val user = _ui.value.currentUser ?: return
        viewModelScope.launch {
            runCatching {
                repo.updateProfile(
                    userId = user.id,
                    displayName = displayName,
                    username = username,
                    bio = bio
                )
            }.onSuccess {
                onResult(null)
                toast("Profile saved")
            }.onFailure { err ->
                onResult(err.message ?: "Failed to save profile")
            }
        }
    }

    fun setDarkTheme(dark: Boolean) {
        viewModelScope.launch { repo.prefs.setTheme(if (dark) "dark" else "light") }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.prefs.setSoundEnabled(enabled)
            toast("Preference saved")
        }
    }

    fun setPreviewEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.prefs.setPreviewEnabled(enabled)
            toast("Preference saved")
        }
    }

    fun setShareOnlineStatus(enabled: Boolean) {
        val uid = _ui.value.currentUser?.id
        viewModelScope.launch {
            repo.prefs.setShareOnlineStatus(enabled)
            if (uid != null) repo.setPresence(uid, enabled)
            toast("Preference saved")
        }
    }

    fun setSendReadReceipts(enabled: Boolean) {
        viewModelScope.launch {
            repo.prefs.setSendReadReceipts(enabled)
            toast("Preference saved")
        }
    }

    fun setRequestPolicy(policy: String) {
        viewModelScope.launch {
            repo.prefs.setRequestPolicy(policy)
            toast("Privacy setting updated")
        }
    }

    fun updatePassword(currentPw: String, newPw: String, onResult: (String?) -> Unit) {
        val uid = _ui.value.currentUser?.id ?: return
        if (newPw.length < 6) {
            onResult("New password must be at least 6 characters.")
            return
        }
        viewModelScope.launch {
            runCatching { repo.updatePassword(uid, currentPw, newPw) }
                .onSuccess {
                    onResult(null)
                    toast("Password updated")
                }
                .onFailure { err ->
                    onResult(err.message ?: "Update failed")
                }
        }
    }

    fun resetDatabase() {
        clearSimulationJobs()
        viewModelScope.launch {
            repo.resetAllData()
            _ui.update {
                it.copy(
                    currentUser = null,
                    activeConversationId = null,
                    showResetDbConfirm = false,
                    pendingAttachments = emptyList(),
                    replyToMessage = null,
                    editingMessage = null,
                    authScreen = AuthScreen.LOGIN,
                    activeTab = MainTab.CHATS,
                    mobileView = MobileView.LIST
                )
            }
            toast("Database reset")
        }
    }

    // -------------------------------------------------------------------------
    // MODAL & VIEWER SETTERS
    // -------------------------------------------------------------------------
    fun setShowNewChatModal(show: Boolean) = _ui.update { it.copy(showNewChatModal = show) }
    fun setShowAddContactModal(show: Boolean) = _ui.update { it.copy(showAddContactModal = show) }
    fun setShowMyStatusModal(show: Boolean) = _ui.update { it.copy(showMyStatusModal = show) }
    fun setShowCreateGroupModal(show: Boolean) = _ui.update { it.copy(showCreateGroupModal = show) }
    fun setEditGroupTarget(group: GroupModel?) = _ui.update { it.copy(editGroupTarget = group) }
    fun setAddMemberGroupTarget(group: GroupModel?) = _ui.update { it.copy(addMemberGroupTarget = group) }
    fun setShowResetDbConfirm(show: Boolean) = _ui.update { it.copy(showResetDbConfirm = show) }
    fun openLightbox(state: LightboxImageState?) = _ui.update { it.copy(lightboxImage = state) }
    fun openVideoPlayer(uri: String?) = _ui.update { it.copy(videoPlayerUri = uri) }
    fun openStatusViewer(userId: String?) = _ui.update { it.copy(statusViewerUserId = userId) }
}
