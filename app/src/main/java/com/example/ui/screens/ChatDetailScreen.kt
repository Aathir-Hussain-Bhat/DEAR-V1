package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.AttachmentData
import com.example.data.local.UserEntity
import com.example.data.model.ConversationModel
import com.example.data.model.MessageModel
import com.example.data.model.PresenceDisplay
import com.example.ui.components.DearAvatar
import com.example.ui.theme.LocalDearColors
import com.example.ui.viewmodel.DearUiState
import com.example.ui.viewmodel.DearViewModel
import com.example.ui.viewmodel.LightboxImageState
import com.example.util.*
import kotlinx.coroutines.launch

@Composable
fun ChatDetailScreen(
    uiState: DearUiState,
    viewModel: DearViewModel,
    showBackButton: Boolean,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDearColors.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    val currentUser = uiState.currentUser ?: return
    val conv = uiState.conversations.firstOrNull { it.id == uiState.activeConversationId }

    if (conv == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(palette.bgList),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(32.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(palette.glassBg)
                        .border(1.dp, palette.glassBorder, RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = null,
                        tint = palette.textPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Text(
                    text = "Let’s Stay Connected",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary
                )
                Text(
                    text = "Select a conversation on the left or tap New Chat to message a friend or yourself.",
                    color = palette.textSecondary,
                    fontSize = 14.sp
                )
            }
        }
        return
    }

    val isGroup = conv.type == "group"
    val title = when {
        conv.isSelf -> "${currentUser.displayName} (You)"
        isGroup -> conv.group?.name ?: "Group"
        else -> conv.peer?.displayName ?: "Unknown"
    }
    val typing = uiState.typingByConversation[conv.id]
    val presence = if (!isGroup && !conv.isSelf && conv.peer != null) {
        uiState.presenceMap[conv.peer.id]
    } else null
    val peerHasStatus = !isGroup && !conv.isSelf && conv.peer != null &&
        uiState.statuses.any { it.userId == conv.peer.id }

    val statusText = when {
        !uiState.isOnline -> "Offline · Queued messages sync on reconnect"
        conv.isSelf -> "Message yourself · Saved notes & media"
        typing != null -> if (isGroup) "${typing.name} is typing..." else "typing..."
        isGroup -> "${conv.group?.memberIds?.size ?: conv.participantIds.size} members"
        else -> {
            val pd = PresenceDisplay.from(presence, ::formatLastSeen)
            if (pd.online) "Online · Tap for profile" else "${pd.label} · Tap for profile"
        }
    }

    val userMap = remember(uiState.allUsers) { uiState.allUsers.associateBy { it.id } }
    val msgMap = remember(uiState.activeMessages) { uiState.activeMessages.associateBy { it.id } }
    val searchQ = uiState.inChatSearchQuery.trim().lowercase()
    val visibleMessages = remember(uiState.activeMessages, searchQ) {
        if (searchQ.isEmpty()) uiState.activeMessages
        else uiState.activeMessages.filter { m ->
            !m.deleted && (m.text.lowercase().contains(searchQ) ||
                m.attachments.any { it.name.lowercase().contains(searchQ) })
        }
    }

    var actionOpenMessageId by remember { mutableStateOf<String?>(null) }
    var reactingMessageId by remember { mutableStateOf<String?>(null) }
    var attachPopoverOpen by remember { mutableStateOf(false) }

    val savedDraft = uiState.draftsMap[conv.id] ?: ""
    var composerText by remember(conv.id) { mutableStateOf(savedDraft) }
    LaunchedEffect(savedDraft, conv.id) {
        if (composerText != savedDraft && (uiState.editingMessage != null || savedDraft.isEmpty())) {
            composerText = savedDraft
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(visibleMessages.size, conv.id) {
        if (visibleMessages.isNotEmpty()) {
            listState.animateScrollToItem(visibleMessages.lastIndex)
        }
    }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 8)
    ) { uris ->
        attachPopoverOpen = false
        if (uris.isNotEmpty()) viewModel.addAttachmentsFromUris(uris)
    }

    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        attachPopoverOpen = false
        if (uris.isNotEmpty()) viewModel.addAttachmentsFromUris(uris)
    }

    // Obsidian outer frame holding rounded chat window + composer dock
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF060709))
            .imePadding()
    ) {
        // Rounded Chat Window Card
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                .background(palette.chatWindowBg)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.chatWindowHeader)
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (showBackButton) {
                    IconButton(
                        onClick = { viewModel.backFromChatDetail() },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(palette.chatWinBtnBg)
                            .testTag("chat_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = palette.chatWinBtnFg
                        )
                    }
                }

                DearAvatar(
                    user = if (conv.isSelf) currentUser else conv.peer,
                    size = 40.dp,
                    hasStatus = peerHasStatus,
                    presence = presence,
                    showPresenceDot = presence != null,
                    isGroup = isGroup,
                    ringBorderColor = palette.chatWindowHeader,
                    onClick = if (!isGroup) {
                        {
                            val target = if (conv.isSelf) currentUser else conv.peer
                            if (target != null) {
                                viewModel.openLightbox(
                                    LightboxImageState(target.avatarUri, target.displayName, "@${target.username}")
                                )
                            }
                        }
                    } else null
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            if (!isGroup && !conv.isSelf && conv.peer != null) {
                                viewModel.openContactProfile(conv.peer.id, fromChat = true)
                            } else {
                                viewModel.toggleDetailsPane(true)
                            }
                        }
                ) {
                    Text(
                        text = title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.chatWindowTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = statusText,
                        fontSize = 12.sp,
                        fontWeight = if (typing != null) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (typing != null) palette.statusGreen else palette.chatWindowSub,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = { viewModel.toggleInChatSearch() },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(palette.chatWinBtnBg)
                        .testTag("chat_search_toggle_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = "Search messages",
                        tint = palette.chatWinBtnFg,
                        modifier = Modifier.size(19.dp)
                    )
                }

                IconButton(
                    onClick = { viewModel.toggleDetailsPane() },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(palette.chatWinBtnBg)
                        .testTag("chat_info_toggle_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = "Conversation info",
                        tint = palette.chatWinBtnFg,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Divider(color = palette.chatWindowBorder, thickness = 1.dp)

            // In-Chat Search Bar
            AnimatedVisibility(visible = uiState.inChatSearchOpen) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.chatWindowHeader)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = uiState.inChatSearchQuery,
                        onValueChange = { viewModel.setInChatSearchQuery(it) },
                        singleLine = true,
                        placeholder = { Text("Search messages or files...", fontSize = 14.sp) },
                        leadingIcon = { Icon(Icons.Outlined.Search, null, modifier = Modifier.size(18.dp)) },
                        shape = CircleShape,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = palette.chatSearchBg,
                            unfocusedContainerColor = palette.chatSearchBg,
                            focusedBorderColor = palette.chatWindowBorder,
                            unfocusedBorderColor = palette.chatWindowBorder,
                            focusedTextColor = palette.chatWindowTitle,
                            unfocusedTextColor = palette.chatWindowTitle
                        ),
                        modifier = Modifier.weight(1f).testTag("in_chat_search_input")
                    )
                    Text(
                        text = "${visibleMessages.size}",
                        fontSize = 12.sp,
                        color = palette.chatWindowSub
                    )
                    IconButton(onClick = { viewModel.toggleInChatSearch() }) {
                        Icon(Icons.Default.Close, contentDescription = "Close search", tint = palette.chatWinBtnFg)
                    }
                }
            }

            // Messages Feed
            if (visibleMessages.isEmpty()) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (searchQ.isNotEmpty()) "No messages match your search."
                        else "No messages here yet. Send a message, @mention, photo, video, or document below!",
                        color = palette.chatWindowSub,
                        fontSize = 14.sp
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) {
                    itemsIndexed(visibleMessages, key = { _, m -> m.id }) { index, msg ->
                        val dateLabel = formatDateLabel(msg.createdAt)
                        val prevDateLabel = if (index > 0) formatDateLabel(visibleMessages[index - 1].createdAt) else ""
                        if (dateLabel != prevDateLabel) {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = palette.chatDividerBg
                                ) {
                                    Text(
                                        text = dateLabel,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.chatWindowSub,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        val isOut = msg.senderId == currentUser.id
                        val sender = userMap[msg.senderId]
                        val replyTarget = msg.replyToId?.let { msgMap[it] }

                        MessageRowItem(
                            msg = msg,
                            isOut = isOut,
                            isGroup = isGroup,
                            sender = sender,
                            replyTarget = replyTarget,
                            replyAuthor = replyTarget?.let {
                                if (it.senderId == currentUser.id) "You"
                                else userMap[it.senderId]?.displayName ?: "Contact"
                            } ?: "",
                            allUsers = uiState.allUsers,
                            currentUserId = currentUser.id,
                            highlighted = uiState.highlightedMessageId == msg.id,
                            actionsOpen = actionOpenMessageId == msg.id,
                            reactionPickerOpen = reactingMessageId == msg.id,
                            onBubbleClick = {
                                if (!msg.deleted) {
                                    reactingMessageId = null
                                    actionOpenMessageId = if (actionOpenMessageId == msg.id) null else msg.id
                                }
                            },
                            onJumpToMessage = { targetId ->
                                val targetIdx = visibleMessages.indexOfFirst { it.id == targetId }
                                if (targetIdx >= 0) {
                                    scope.launch { listState.animateScrollToItem(targetIdx) }
                                    viewModel.highlightMessageTemporarily(targetId)
                                }
                            },
                            onOpenProfile = { uid -> viewModel.openContactProfile(uid, fromChat = true) },
                            onZoomImage = { att ->
                                viewModel.openLightbox(LightboxImageState(att.localUri, att.name))
                            },
                            onPlayVideo = { att -> viewModel.openVideoPlayer(att.localUri) },
                            onOpenFile = { att ->
                                val ok = MediaStorageHelper.openLocalFileIntent(context, att.localUri, att.mimeType)
                                if (!ok) onToast("Saved locally as ${att.name}")
                            },
                            onToggleReaction = { emoji ->
                                reactingMessageId = null
                                actionOpenMessageId = null
                                viewModel.toggleReaction(msg.id, emoji)
                            },
                            onOpenReactionPicker = { reactingMessageId = msg.id },
                            onCloseReactionPicker = { reactingMessageId = null },
                            onReply = {
                                actionOpenMessageId = null
                                viewModel.startReply(msg)
                            },
                            onCopy = {
                                actionOpenMessageId = null
                                clipboard.setText(AnnotatedString(msg.text))
                                onToast("Message copied")
                            },
                            onEdit = {
                                actionOpenMessageId = null
                                viewModel.startEdit(msg)
                                composerText = msg.text
                            },
                            onDelete = {
                                actionOpenMessageId = null
                                viewModel.deleteMessage(msg.id)
                            },
                            onRetry = { viewModel.retryFailedMessage(msg.id) }
                        )
                    }

                    if (typing != null) {
                        item(key = "typing_indicator") {
                            Row(
                                modifier = Modifier.padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = palette.chatBubbleIn
                                ) {
                                    Text(
                                        text = "• • •",
                                        color = palette.chatWindowSub,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    )
                                }
                                Text(
                                    text = "${typing.name.substringBefore(' ')} is typing...",
                                    fontSize = 11.5.sp,
                                    color = palette.chatWindowSub
                                )
                            }
                        }
                    }
                }
            }
        }

        // Obsidian Composer Dock
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF060709))
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Jump to latest handle
            IconButton(
                onClick = {
                    if (visibleMessages.isNotEmpty()) {
                        scope.launch { listState.animateScrollToItem(visibleMessages.lastIndex) }
                    }
                },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowUp,
                    contentDescription = "Jump to latest",
                    tint = Color.White.copy(alpha = 0.5f),
                    modifier = Modifier.size(18.dp)
                )
            }

            // @mention autocomplete popover
            val mentionMatch = Regex("(?:^|\\s)@([a-z0-9._]*)$", RegexOption.IGNORE_CASE).find(composerText)
            if (mentionMatch != null) {
                val mq = mentionMatch.groupValues[1].lowercase()
                val candidates = uiState.allUsers.filter {
                    it.username.lowercase().contains(mq) || it.displayName.lowercase().contains(mq)
                }.take(5)
                if (candidates.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xF012161E),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x33FFFFFF)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    ) {
                        Column(modifier = Modifier.padding(6.dp)) {
                            candidates.forEach { cand ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            val prefix = composerText.dropLast(mentionMatch.groupValues[1].length + 1)
                                            val next = "$prefix@${cand.username} "
                                            composerText = next
                                            viewModel.updateDraft(conv.id, next)
                                        }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    DearAvatar(user = cand, size = 28.dp)
                                    Column {
                                        Text(cand.displayName, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        Text("@${cand.username}", color = Color.White.copy(alpha = 0.7f), fontSize = 11.5.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Attach & Emoji Popover
            AnimatedVisibility(visible = attachPopoverOpen) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xF212161E),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x33FFFFFF)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    mediaPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                    )
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("attach_media_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Outlined.Image, null, tint = Color(0xFF34D399))
                            Text("Photos & Videos", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { docPicker.launch(arrayOf("*/*")) }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("attach_doc_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Outlined.InsertDriveFile, null, tint = Color(0xFFF4F6FA))
                            Text("Documents, PDFs & Files", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                        }
                        Divider(color = Color(0x1FFFFFFF), modifier = Modifier.padding(vertical = 6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            DearConstants.QUICK_EMOJIS.forEach { emoji ->
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            val next = composerText + emoji
                                            composerText = next
                                            viewModel.updateDraft(conv.id, next)
                                            attachPopoverOpen = false
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(emoji, fontSize = 19.sp)
                                }
                            }
                        }
                    }
                }
            }

            // Pending Attachments Strip
            if (uiState.pendingAttachments.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    uiState.pendingAttachments.forEach { att ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0x1AFFFFFF),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x2EFFFFFF))
                        ) {
                            Row(
                                modifier = Modifier.padding(6.dp).widthIn(max = 210.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (att.kind == "image" && att.localUri != null) {
                                    AsyncImage(
                                        model = att.localUri,
                                        contentDescription = att.name,
                                        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0x1FFFFFFF)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = att.name.substringAfterLast('.', "FILE").uppercase().take(4),
                                            color = Color.White,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(att.name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = att.error ?: if (att.progress < 100) "Preparing ${att.progress}%" else formatBytes(att.size),
                                        color = if (att.error != null) Color(0xFFFF8A8A) else Color.White.copy(alpha = 0.65f),
                                        fontSize = 10.5.sp
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.removePendingAttachment(att.id) },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Remove", tint = Color.White, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Reply / Edit Banner
            if (uiState.editingMessage != null || uiState.replyToMessage != null) {
                val isEditing = uiState.editingMessage != null
                val bannerTitle = if (isEditing) "Editing message"
                else "Replying to ${
                    if (uiState.replyToMessage?.senderId == currentUser.id) "yourself"
                    else userMap[uiState.replyToMessage?.senderId]?.displayName ?: "Contact"
                }"
                val bannerSub = if (isEditing) uiState.editingMessage?.text ?: ""
                else uiState.replyToMessage?.text?.ifEmpty {
                    uiState.replyToMessage.attachments.firstOrNull()?.name ?: "Attachment"
                } ?: ""

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0x1AFFFFFF))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(bannerTitle, color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        Text(bannerSub, color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(
                        onClick = {
                            viewModel.cancelComposerMode()
                            composerText = ""
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Cancel", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Composer Row
            val hasValidPending = uiState.pendingAttachments.any { it.localUri != null && it.error == null }
            val canSend = composerText.isNotBlank() || hasValidPending

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconButton(
                    onClick = { attachPopoverOpen = !attachPopoverOpen },
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(Color(0x1AFFFFFF))
                        .border(1.dp, Color(0x29FFFFFF), CircleShape)
                        .testTag("composer_attach_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Attach file or emoji",
                        tint = Color.White.copy(alpha = 0.9f)
                    )
                }

                OutlinedTextField(
                    value = composerText,
                    onValueChange = {
                        composerText = it
                        viewModel.updateDraft(conv.id, it)
                    },
                    maxLines = 4,
                    placeholder = {
                        Text(
                            text = if (uiState.isOnline) "Message… (@ to mention)" else "Offline — queues locally…",
                            color = Color.White.copy(alpha = 0.45f),
                            fontSize = 14.5.sp
                        )
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        if (canSend) {
                            attachPopoverOpen = false
                            viewModel.sendCurrentMessage(composerText)
                            composerText = ""
                        }
                    }),
                    shape = RoundedCornerShape(22.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color(0x1FFFFFFF),
                        unfocusedContainerColor = Color(0x17FFFFFF),
                        focusedBorderColor = Color(0x73FFFFFF),
                        unfocusedBorderColor = Color(0x26FFFFFF),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = Color.White
                    ),
                    modifier = Modifier.weight(1f).testTag("composer_input")
                )

                IconButton(
                    onClick = {
                        if (canSend) {
                            attachPopoverOpen = false
                            viewModel.sendCurrentMessage(composerText)
                            composerText = ""
                        }
                    },
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(if (canSend) Color(0xEBFFFFFF) else Color(0x1AFFFFFF))
                        .border(1.dp, if (canSend) Color.White else Color(0x29FFFFFF), CircleShape)
                        .testTag("composer_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send message",
                        tint = if (canSend) Color(0xFF0B0D12) else Color.White.copy(alpha = 0.65f),
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MessageRowItem(
    msg: MessageModel,
    isOut: Boolean,
    isGroup: Boolean,
    sender: UserEntity?,
    replyTarget: MessageModel?,
    replyAuthor: String,
    allUsers: List<UserEntity>,
    currentUserId: String,
    highlighted: Boolean,
    actionsOpen: Boolean,
    reactionPickerOpen: Boolean,
    onBubbleClick: () -> Unit,
    onJumpToMessage: (String) -> Unit,
    onOpenProfile: (String) -> Unit,
    onZoomImage: (AttachmentData) -> Unit,
    onPlayVideo: (AttachmentData) -> Unit,
    onOpenFile: (AttachmentData) -> Unit,
    onToggleReaction: (String) -> Unit,
    onOpenReactionPicker: () -> Unit,
    onCloseReactionPicker: () -> Unit,
    onReply: () -> Unit,
    onCopy: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onRetry: () -> Unit
) {
    val palette = LocalDearColors.current
    val bubbleShape = RoundedCornerShape(
        topStart = 20.dp,
        topEnd = 20.dp,
        bottomStart = if (isOut) 20.dp else 6.dp,
        bottomEnd = if (isOut) 6.dp else 20.dp
    )
    val bubbleColor = if (isOut) palette.chatBubbleOut else palette.chatBubbleIn
    val textColor = if (isOut) palette.chatBubbleOutText else palette.chatBubbleInText
    val metaColor = if (isOut) palette.chatBubbleOutMeta else palette.chatBubbleInMeta

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isOut) Alignment.End else Alignment.Start
    ) {
        Row(
            modifier = Modifier.widthIn(max = 310.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!isOut && isGroup) {
                DearAvatar(
                    user = sender,
                    size = 28.dp,
                    onClick = { sender?.id?.let(onOpenProfile) }
                )
            }

            Column(horizontalAlignment = if (isOut) Alignment.End else Alignment.Start) {
                if (!isOut && isGroup && sender != null) {
                    Text(
                        text = sender.displayName,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.chatWindowTitle.copy(alpha = 0.78f),
                        modifier = Modifier
                            .padding(start = 6.dp, bottom = 2.dp)
                            .clickable { onOpenProfile(sender.id) }
                    )
                }

                Surface(
                    shape = bubbleShape,
                    color = bubbleColor,
                    border = if (highlighted) {
                        androidx.compose.foundation.BorderStroke(2.dp, Color.White)
                    } else if (isOut && palette.chatBubbleOutBorder != Color.Transparent) {
                        androidx.compose.foundation.BorderStroke(1.dp, palette.chatBubbleOutBorder)
                    } else if (!isOut) {
                        androidx.compose.foundation.BorderStroke(1.dp, palette.chatWindowBorder)
                    } else null,
                    modifier = Modifier
                        .clip(bubbleShape)
                        .clickable(onClick = onBubbleClick)
                        .testTag("message_bubble_${msg.id}")
                ) {
                    Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)) {
                        // Reply Quote
                        if (replyTarget != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0x24000000),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 6.dp)
                                    .clickable { onJumpToMessage(replyTarget.id) }
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)) {
                                    Text(replyAuthor, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = textColor)
                                    Text(
                                        text = if (replyTarget.deleted) "Deleted message"
                                        else replyTarget.text.ifEmpty {
                                            replyTarget.attachments.firstOrNull()?.name ?: "Attachment"
                                        },
                                        fontSize = 12.sp,
                                        color = textColor.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Attachments
                        if (!msg.deleted && msg.attachments.isNotEmpty()) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(bottom = if (msg.text.isNotEmpty()) 6.dp else 2.dp)
                            ) {
                                msg.attachments.forEach { att ->
                                    when (att.kind) {
                                        "image" -> {
                                            AsyncImage(
                                                model = att.localUri,
                                                contentDescription = att.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .widthIn(max = 240.dp)
                                                    .heightIn(max = 240.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .clickable { onZoomImage(att) }
                                            )
                                        }
                                        "video" -> {
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = Color(0xFF0A0C10),
                                                modifier = Modifier
                                                    .width(220.dp)
                                                    .height(120.dp)
                                                    .clickable { onPlayVideo(att) }
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Filled.PlayCircle,
                                                        contentDescription = "Play video",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(44.dp)
                                                    )
                                                    Text(
                                                        text = att.name,
                                                        color = Color.White.copy(alpha = 0.85f),
                                                        fontSize = 11.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier
                                                            .align(Alignment.BottomStart)
                                                            .padding(8.dp)
                                                    )
                                                }
                                            }
                                        }
                                        else -> {
                                            Surface(
                                                shape = RoundedCornerShape(13.dp),
                                                color = Color(0x1FFFFFFF),
                                                modifier = Modifier
                                                    .widthIn(min = 180.dp, max = 250.dp)
                                                    .clickable { onOpenFile(att) }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(9.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(34.dp)
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .background(Color(0x2EFFFFFF)),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = att.name.substringAfterLast('.', "FILE").uppercase().take(4),
                                                            color = textColor,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(att.name, color = textColor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        Text(formatBytes(att.size), color = metaColor, fontSize = 11.sp)
                                                    }
                                                    Icon(Icons.Outlined.Download, contentDescription = "Open file", tint = textColor, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (msg.deleted) {
                            Text(
                                text = if (isOut) "You deleted this message" else "This message was deleted",
                                fontStyle = FontStyle.Italic,
                                fontSize = 13.5.sp,
                                color = textColor.copy(alpha = 0.7f)
                            )
                        } else {
                            if (msg.text.isNotEmpty()) {
                                MentionClickableText(
                                    text = msg.text,
                                    textColor = textColor,
                                    allUsers = allUsers,
                                    onMentionClick = onOpenProfile
                                )
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                if (msg.editedAt != null) {
                                    Text("edited", fontSize = 10.5.sp, color = metaColor)
                                }
                                Text(formatTime(msg.createdAt), fontSize = 10.5.sp, color = metaColor)
                                if (isOut) {
                                    when (msg.status) {
                                        "pending" -> {
                                            Icon(Icons.Outlined.Schedule, null, tint = palette.warning, modifier = Modifier.size(12.dp))
                                            Text("Pending", fontSize = 10.5.sp, color = palette.warning)
                                        }
                                        "failed" -> {
                                            Icon(Icons.Outlined.ErrorOutline, null, tint = palette.danger, modifier = Modifier.size(12.dp))
                                            Text(
                                                text = "Failed · Retry",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFFF9494),
                                                textDecoration = TextDecoration.Underline,
                                                modifier = Modifier.clickable(onClick = onRetry)
                                            )
                                        }
                                        "sent" -> Icon(Icons.Default.Check, "Sent", tint = metaColor, modifier = Modifier.size(12.dp))
                                        "delivered" -> Icon(Icons.Default.DoneAll, "Delivered", tint = metaColor, modifier = Modifier.size(13.dp))
                                        else -> Icon(Icons.Default.DoneAll, "Read", tint = palette.statusGreen, modifier = Modifier.size(13.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // Reaction Pills
                if (!msg.deleted && msg.reactions.isNotEmpty()) {
                    Row(
                        modifier = Modifier.padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        msg.reactions.forEach { (emoji, users) ->
                            val isMine = users.contains(currentUserId)
                            Surface(
                                onClick = { onToggleReaction(emoji) },
                                shape = CircleShape,
                                color = if (isMine) {
                                    if (palette.isDark) Color(0x3DFFFFFF) else Color(0xFF14181F)
                                } else palette.chatWinBtnBg,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (isMine && palette.isDark) Color(0x6BFFFFFF) else palette.chatWindowBorder
                                )
                            ) {
                                Text(
                                    text = "$emoji ${users.size}",
                                    fontSize = 12.sp,
                                    color = if (isMine && !palette.isDark) Color.White else palette.chatWindowTitle,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }

                // Quick Actions Bar on Tap
                AnimatedVisibility(visible = (actionsOpen || reactionPickerOpen) && !msg.deleted) {
                    Surface(
                        shape = CircleShape,
                        color = palette.glassDockBg,
                        border = androidx.compose.foundation.BorderStroke(1.dp, palette.glassBorder),
                        modifier = Modifier.padding(top = 6.dp)
                    ) {
                        if (reactionPickerOpen) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                DearConstants.REACTION_EMOJIS.forEach { emoji ->
                                    Text(
                                        text = emoji,
                                        fontSize = 18.sp,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable { onToggleReaction(emoji) }
                                            .padding(4.dp)
                                    )
                                }
                                IconButton(onClick = onCloseReactionPicker, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Default.Close, null, tint = palette.textPrimary, modifier = Modifier.size(14.dp))
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = onOpenReactionPicker, modifier = Modifier.size(32.dp)) {
                                    Text("😊", fontSize = 15.sp)
                                }
                                IconButton(onClick = onReply, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.AutoMirrored.Filled.Reply, "Reply", tint = palette.textPrimary, modifier = Modifier.size(16.dp))
                                }
                                if (msg.text.isNotEmpty()) {
                                    IconButton(onClick = onCopy, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Outlined.ContentCopy, "Copy", tint = palette.textPrimary, modifier = Modifier.size(16.dp))
                                    }
                                }
                                if (isOut && msg.text.isNotEmpty()) {
                                    IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Outlined.Edit, "Edit", tint = palette.textPrimary, modifier = Modifier.size(16.dp))
                                    }
                                }
                                if (isOut) {
                                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Outlined.Delete, "Delete", tint = palette.danger, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Suppress("DEPRECATION")
@Composable
private fun MentionClickableText(
    text: String,
    textColor: Color,
    allUsers: List<UserEntity>,
    onMentionClick: (String) -> Unit
) {
    val mentionRegex = Regex("(?:^|\\s)(@[a-z0-9._]{3,24})", RegexOption.IGNORE_CASE)
    val userByUsername = remember(allUsers) { allUsers.associateBy { it.username.lowercase() } }

    val annotated = remember(text, userByUsername, textColor) {
        buildAnnotatedString {
            append(text)
            mentionRegex.findAll(text).forEach { match ->
                val group = match.groups[1] ?: return@forEach
                val clean = group.value.removePrefix("@").lowercase()
                val target = userByUsername[clean]
                if (target != null) {
                    addStyle(
                        style = SpanStyle(
                            fontWeight = FontWeight.Bold,
                            textDecoration = TextDecoration.Underline
                        ),
                        start = group.range.first,
                        end = group.range.last + 1
                    )
                    addStringAnnotation(
                        tag = "MENTION_UID",
                        annotation = target.id,
                        start = group.range.first,
                        end = group.range.last + 1
                    )
                }
            }
        }
    }

    ClickableText(
        text = annotated,
        style = TextStyle(color = textColor, fontSize = 14.5.sp, lineHeight = 20.sp),
        onClick = { offset ->
            annotated.getStringAnnotations("MENTION_UID", offset, offset).firstOrNull()?.let {
                onMentionClick(it.item)
            }
        }
    )
}
