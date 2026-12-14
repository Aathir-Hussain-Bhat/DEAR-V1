package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ConversationModel
import com.example.ui.components.*
import com.example.ui.theme.LocalDearColors
import com.example.ui.viewmodel.*
import com.example.util.formatListTime

@Composable
fun SidebarPane(
    uiState: DearUiState,
    viewModel: DearViewModel,
    modifier: Modifier = Modifier
) {
    val palette = LocalDearColors.current
    val currentUser = uiState.currentUser ?: return

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bgList)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            NetworkAndOutboxBanners(
                isOnline = uiState.isOnline,
                outboxCount = uiState.outboxCount,
                onSyncNow = { viewModel.syncOutboxNow() }
            )

            Box(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.fillMaxSize()) {
                    when (uiState.activeTab) {
                        MainTab.CHATS, MainTab.FAVOURITES -> {
                            ChatsOrFavouritesContent(uiState, viewModel)
                        }
                        MainTab.CONTACTS -> {
                            ContactsListContent(uiState, viewModel)
                        }
                        MainTab.GROUPS -> {
                            GroupsListContent(uiState, viewModel)
                        }
                        MainTab.PROFILE, MainTab.SETTINGS -> {
                            SettingsSidebarSummary(uiState, viewModel)
                        }
                    }
                }

                // Floating action / shortcuts sheets right above the bottom dock
                DockActionSheetsOverlay(
                    actionSheetOpen = uiState.actionSheetOpen,
                    shortcutsMenuOpen = uiState.shortcutsMenuOpen,
                    username = currentUser.username,
                    favouritesCount = uiState.prefs.favouriteIds.size,
                    groupsCount = uiState.groups.size,
                    incomingReqCount = uiState.incomingRequests.size,
                    onDismiss = { viewModel.dismissOverlays() },
                    onNewChat = {
                        viewModel.dismissOverlays()
                        viewModel.setShowNewChatModal(true)
                    },
                    onAddContact = {
                        viewModel.dismissOverlays()
                        viewModel.setShowAddContactModal(true)
                    },
                    onNewGroup = {
                        viewModel.dismissOverlays()
                        viewModel.setShowCreateGroupModal(true)
                    },
                    onPostStatus = {
                        viewModel.dismissOverlays()
                        viewModel.setShowMyStatusModal(true)
                    },
                    onOpenFavourites = { viewModel.selectTab(MainTab.FAVOURITES, MobileView.LIST) },
                    onOpenGroups = { viewModel.selectTab(MainTab.GROUPS, MobileView.LIST) },
                    onOpenMyStatus = {
                        viewModel.dismissOverlays()
                        viewModel.setShowMyStatusModal(true)
                    },
                    onOpenProfile = { viewModel.selectTab(MainTab.PROFILE, MobileView.DETAIL) },
                    onOpenSettings = { viewModel.selectTab(MainTab.SETTINGS, MobileView.DETAIL) }
                )
            }

            val totalUnread = uiState.conversations.sumOf { it.unreadCount }
            LiquidGlassBottomDock(
                activeTab = uiState.activeTab,
                actionSheetOpen = uiState.actionSheetOpen,
                shortcutsMenuOpen = uiState.shortcutsMenuOpen,
                totalUnread = totalUnread,
                incomingReqCount = uiState.incomingRequests.size,
                onHomeClick = { viewModel.selectTab(MainTab.CHATS, MobileView.LIST) },
                onNewChatToggle = { viewModel.toggleActionSheet() },
                onContactsClick = { viewModel.selectTab(MainTab.CONTACTS, MobileView.LIST) },
                onShortcutsToggle = { viewModel.toggleShortcutsMenu() }
            )
        }
    }
}

@Composable
private fun ChatsOrFavouritesContent(
    uiState: DearUiState,
    viewModel: DearViewModel
) {
    val palette = LocalDearColors.current
    val currentUser = uiState.currentUser ?: return
    val isFavTab = uiState.activeTab == MainTab.FAVOURITES
    val favSet = uiState.prefs.favouriteIds
    val q = uiState.conversationSearch.trim().lowercase()

    val filtered = remember(uiState.conversations, isFavTab, favSet, q, currentUser.displayName) {
        uiState.conversations.filter { c ->
            if (isFavTab && (c.peer == null || !favSet.contains(c.peer.id))) return@filter false
            val title = when {
                c.isSelf -> "${currentUser.displayName} (You)"
                c.type == "group" -> c.group?.name ?: "Group"
                else -> c.peer?.displayName ?: "User"
            }
            val preview = c.lastMessage?.let { if (it.deleted) "Message deleted" else it.text } ?: ""
            q.isEmpty() || title.lowercase().contains(q) || preview.lowercase().contains(q)
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset, isFavTab) {
        if (!isFavTab) {
            if (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 40) {
                if (!uiState.homeHeroCollapsed) viewModel.setHomeHeroCollapsed(true)
            } else if (listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 6) {
                if (uiState.homeHeroCollapsed) viewModel.setHomeHeroCollapsed(false)
            }
        }
    }

    HomeHeroHeader(
        currentUser = currentUser,
        contacts = uiState.contacts,
        presenceMap = uiState.presenceMap,
        statuses = uiState.statuses,
        searchQuery = uiState.conversationSearch,
        onSearchChange = { viewModel.setConversationSearch(it) },
        collapsed = uiState.homeHeroCollapsed,
        onToggleCollapse = { viewModel.setHomeHeroCollapsed(!uiState.homeHeroCollapsed) },
        onMyStatusClick = { viewModel.setShowMyStatusModal(true) },
        onCirclePersonClick = { uid, hasStatus ->
            if (hasStatus) viewModel.openStatusViewer(uid)
            else viewModel.openDirectChatWith(uid)
        },
        isFavouritesTab = isFavTab,
        onBackHome = { viewModel.selectTab(MainTab.CHATS, MobileView.LIST) }
    )

    if (filtered.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize().padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isFavTab) "No favourite contacts starred yet." else "No matching conversations found.",
                color = palette.textSecondary,
                fontSize = 14.sp
            )
        }
    } else {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(filtered, key = { it.id }) { conv ->
                ConversationListRow(
                    conv = conv,
                    currentUserId = currentUser.id,
                    currentUserName = currentUser.displayName,
                    isActive = conv.id == uiState.activeConversationId,
                    isFav = !conv.isSelf && conv.peer != null && favSet.contains(conv.peer.id),
                    hasStatus = conv.type != "group" && conv.peer != null &&
                        uiState.statuses.any { it.userId == conv.peer.id },
                    presence = if (conv.type != "group" && !conv.isSelf && conv.peer != null) {
                        uiState.presenceMap[conv.peer.id]
                    } else null,
                    typingName = uiState.typingByConversation[conv.id]?.name,
                    previewEnabled = uiState.prefs.previewEnabled,
                    onClick = { viewModel.openConversation(conv.id) }
                )
            }
        }
    }
}

@Composable
private fun ConversationListRow(
    conv: ConversationModel,
    currentUserId: String,
    currentUserName: String,
    isActive: Boolean,
    isFav: Boolean,
    hasStatus: Boolean,
    presence: com.example.data.local.PresenceEntity?,
    typingName: String?,
    previewEnabled: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalDearColors.current
    val isGroup = conv.type == "group"
    val title = when {
        conv.isSelf -> "$currentUserName (You)"
        isGroup -> conv.group?.name ?: "Group"
        else -> conv.peer?.displayName ?: "Unknown"
    }
    val lastMsg = conv.lastMessage

    val previewText = when {
        typingName != null -> if (isGroup) "${typingName.substringBefore(' ')} is typing..." else "typing..."
        lastMsg == null -> if (conv.isSelf) "Saved notes & personal media" else "No messages yet"
        lastMsg.deleted -> "Message deleted"
        !previewEnabled -> "New message"
        lastMsg.text.isNotEmpty() -> lastMsg.text
        lastMsg.attachments.isNotEmpty() -> "Attachment: ${lastMsg.attachments.first().name}"
        else -> ""
    }

    val rowBg = if (isActive) {
        if (palette.isDark) Color(0x1FFFFFFF) else Color(0x1414181F)
    } else Color.Transparent

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(rowBg)
            .then(
                if (isActive && palette.isDark) Modifier.border(1.dp, Color(0x24FFFFFF), RoundedCornerShape(18.dp))
                else Modifier
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp)
            .testTag("conversation_item_${conv.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        DearAvatar(
            user = conv.peer,
            size = 46.dp,
            hasStatus = hasStatus,
            presence = presence,
            showPresenceDot = presence != null,
            isGroup = isGroup
        )

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isFav) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("★", color = palette.favStar, fontSize = 12.sp)
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = formatListTime(lastMsg?.createdAt ?: conv.updatedAt),
                    fontSize = 11.5.sp,
                    color = palette.textMuted
                )
            }

            Spacer(modifier = Modifier.height(3.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (typingName == null && lastMsg != null && lastMsg.senderId == currentUserId && !lastMsg.deleted) {
                        when (lastMsg.status) {
                            "pending" -> Icon(Icons.Outlined.Schedule, null, tint = palette.warning, modifier = Modifier.size(13.dp))
                            "failed" -> Icon(Icons.Outlined.ErrorOutline, null, tint = palette.danger, modifier = Modifier.size(13.dp))
                            "sent" -> Icon(Icons.Default.Check, null, tint = palette.textMuted, modifier = Modifier.size(13.dp))
                            "delivered" -> Icon(Icons.Default.DoneAll, null, tint = palette.textMuted, modifier = Modifier.size(14.dp))
                            else -> Icon(Icons.Default.DoneAll, null, tint = palette.statusGreen, modifier = Modifier.size(14.dp))
                        }
                    }
                    Text(
                        text = previewText,
                        fontSize = 13.sp,
                        fontWeight = if (typingName != null) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (typingName != null) Color(0xFF38D47A) else palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (conv.unreadCount > 0) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 20.dp, minHeight = 20.dp)
                            .clip(CircleShape)
                            .background(palette.badgeBg)
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = conv.unreadCount.toString(),
                            color = palette.badgeFg,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactsListContent(
    uiState: DearUiState,
    viewModel: DearViewModel
) {
    val palette = LocalDearColors.current
    val currentUser = uiState.currentUser ?: return
    val q = uiState.contactSearch.trim().lowercase().removePrefix("@")
    val reqCount = uiState.incomingRequests.size
    val favSet = uiState.prefs.favouriteIds

    Column(modifier = Modifier.fillMaxSize()) {
        // Collapsed hero header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp))
                .background(palette.heroBrush)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconButton(
                    onClick = { viewModel.selectTab(MainTab.CHATS, MobileView.LIST) },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0x2BFFFFFF))
                        .testTag("contacts_back_home")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Home", tint = Color.White)
                }
                Text(
                    text = "Contacts",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { viewModel.setShowAddContactModal(true) },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0x2BFFFFFF))
                        .testTag("contacts_add_button")
                ) {
                    Icon(Icons.Outlined.PersonAdd, contentDescription = "Add Contact", tint = Color.White)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ContactFilterPill(
                    label = "All",
                    selected = uiState.contactsTab == ContactsSubTab.LIST,
                    onClick = { viewModel.setContactsSubTab(ContactsSubTab.LIST) },
                    modifier = Modifier.weight(1f).testTag("contacts_tab_all")
                )
                ContactFilterPill(
                    label = if (reqCount > 0) "Requests ($reqCount)" else "Requests",
                    selected = uiState.contactsTab == ContactsSubTab.REQUESTS,
                    onClick = { viewModel.setContactsSubTab(ContactsSubTab.REQUESTS) },
                    modifier = Modifier.weight(1f).testTag("contacts_tab_requests")
                )
                ContactFilterPill(
                    label = "Find Users",
                    selected = uiState.contactsTab == ContactsSubTab.DISCOVER,
                    onClick = { viewModel.setContactsSubTab(ContactsSubTab.DISCOVER) },
                    modifier = Modifier.weight(1f).testTag("contacts_tab_discover")
                )
            }
        }

        if (uiState.contactsTab != ContactsSubTab.REQUESTS) {
            OutlinedTextField(
                value = uiState.contactSearch,
                onValueChange = { viewModel.setContactSearch(it) },
                singleLine = true,
                placeholder = { Text("Search name or @username...") },
                shape = CircleShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = palette.bgPanel,
                    unfocusedContainerColor = palette.bgPanel,
                    focusedBorderColor = palette.borderStrong,
                    unfocusedBorderColor = palette.border,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("contacts_search_input")
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            when (uiState.contactsTab) {
                ContactsSubTab.LIST -> {
                    val list = uiState.contacts.filter {
                        q.isEmpty() || it.user.displayName.lowercase().contains(q) || it.user.username.lowercase().contains(q)
                    }
                    if (list.isEmpty()) {
                        item {
                            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (q.isNotEmpty()) "No matching contacts." else "No contacts yet.",
                                    color = palette.textSecondary
                                )
                            }
                        }
                    } else {
                        items(list, key = { it.id }) { item ->
                            val isFav = favSet.contains(item.user.id)
                            val hasStatus = uiState.statuses.any { it.userId == item.user.id }
                            val pres = uiState.presenceMap[item.user.id]
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(
                                        if (uiState.selectedContactProfileId == item.user.id) palette.glassBg
                                        else Color.Transparent
                                    )
                                    .clickable { viewModel.openContactProfile(item.user.id, fromChat = false) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("contact_row_${item.user.username}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                DearAvatar(
                                    user = item.user,
                                    size = 46.dp,
                                    hasStatus = hasStatus,
                                    presence = pres,
                                    showPresenceDot = true
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.user.displayName,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "@${item.user.username}",
                                        fontSize = 13.sp,
                                        color = palette.textSecondary
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.toggleFavourite(item.user.id) },
                                    modifier = Modifier.testTag("fav_toggle_${item.user.username}")
                                ) {
                                    Icon(
                                        imageVector = if (isFav) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                        contentDescription = "Toggle favourite",
                                        tint = if (isFav) palette.favStar else palette.textMuted
                                    )
                                }
                            }
                        }
                    }
                }

                ContactsSubTab.REQUESTS -> {
                    item {
                        Text(
                            text = "INCOMING (${uiState.incomingRequests.size})",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.textMuted,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                        )
                    }
                    if (uiState.incomingRequests.isEmpty()) {
                        item {
                            Text(
                                text = "No incoming requests.",
                                fontSize = 13.sp,
                                color = palette.textSecondary,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                            )
                        }
                    } else {
                        items(uiState.incomingRequests, key = { it.id }) { req ->
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = palette.bgSurface,
                                border = androidx.compose.foundation.BorderStroke(1.dp, palette.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        DearAvatar(user = req.fromUser, size = 38.dp)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(req.fromUser.displayName, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = palette.textPrimary)
                                            Text("@${req.fromUser.username}", fontSize = 12.sp, color = palette.textSecondary)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "\"${req.message}\"",
                                        fontSize = 13.sp,
                                        color = palette.textSecondary
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { viewModel.acceptRequest(req.id) },
                                            shape = CircleShape,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = palette.glassBtnBg,
                                                contentColor = Color.White
                                            ),
                                            modifier = Modifier.weight(1f).testTag("accept_request_${req.id}")
                                        ) {
                                            Text("Accept", fontSize = 13.sp)
                                        }
                                        OutlinedButton(
                                            onClick = { viewModel.declineRequest(req.id) },
                                            shape = CircleShape,
                                            modifier = Modifier.weight(1f).testTag("decline_request_${req.id}")
                                        ) {
                                            Text("Decline", fontSize = 13.sp, color = palette.textPrimary)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = "SENT (${uiState.outgoingRequests.size})",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.textMuted,
                            modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 16.dp, bottom = 6.dp)
                        )
                    }
                    if (uiState.outgoingRequests.isEmpty()) {
                        item {
                            Text(
                                text = "No pending sent requests.",
                                fontSize = 13.sp,
                                color = palette.textSecondary,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                    } else {
                        items(uiState.outgoingRequests, key = { it.id }) { req ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                DearAvatar(user = req.toUser, size = 38.dp)
                                Column {
                                    Text(req.toUser.displayName, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                                    Text("Pending acceptance", fontSize = 12.5.sp, color = palette.textSecondary)
                                }
                            }
                        }
                    }
                }

                ContactsSubTab.DISCOVER -> {
                    val contactIds = uiState.contacts.map { it.user.id }.toSet()
                    val outgoingIds = uiState.outgoingRequests.map { it.toUser.id }.toSet()
                    val incomingIds = uiState.incomingRequests.map { it.fromUser.id }.toSet()
                    val discoverable = uiState.allUsers.filter { u ->
                        u.id != currentUser.id && !contactIds.contains(u.id) &&
                            (q.isEmpty() || u.username.lowercase().contains(q) || u.displayName.lowercase().contains(q))
                    }
                    item {
                        Text(
                            text = "SEARCH BY UNIQUE USERNAME",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.textMuted,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                        )
                    }
                    if (discoverable.isEmpty()) {
                        item {
                            Text(
                                text = "No matching users outside your contacts.",
                                fontSize = 13.sp,
                                color = palette.textSecondary,
                                modifier = Modifier.padding(4.dp)
                            )
                        }
                    } else {
                        items(discoverable, key = { it.id }) { u ->
                            val isOut = outgoingIds.contains(u.id)
                            val isIn = incomingIds.contains(u.id)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                DearAvatar(user = u, size = 40.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(u.displayName, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                                    Text("@${u.username}", fontSize = 12.5.sp, color = palette.textSecondary)
                                }
                                when {
                                    isOut -> Surface(shape = CircleShape, color = palette.glassBg) {
                                        Text("Requested", fontSize = 11.5.sp, color = palette.textSecondary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                    }
                                    isIn -> OutlinedButton(onClick = { viewModel.setContactsSubTab(ContactsSubTab.REQUESTS) }, shape = CircleShape) {
                                        Text("Review", fontSize = 12.5.sp)
                                    }
                                    else -> Button(
                                        onClick = { viewModel.sendContactRequest(u.id) },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(containerColor = palette.glassBtnBg, contentColor = Color.White),
                                        modifier = Modifier.testTag("add_user_${u.username}")
                                    ) {
                                        Text("Add", fontSize = 12.5.sp)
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

@Composable
private fun ContactFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) Color(0x47FFFFFF) else Color(0x1AFFFFFF),
        contentColor = Color.White,
        modifier = modifier.height(36.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
private fun GroupsListContent(
    uiState: DearUiState,
    viewModel: DearViewModel
) {
    val palette = LocalDearColors.current
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp))
                .background(palette.heroBrush)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconButton(
                    onClick = { viewModel.selectTab(MainTab.CHATS, MobileView.LIST) },
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0x2BFFFFFF))
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Home", tint = Color.White)
                }
                Text("Groups", style = MaterialTheme.typography.titleLarge, color = Color.White, modifier = Modifier.weight(1f))
                IconButton(
                    onClick = { viewModel.setShowCreateGroupModal(true) },
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0x2BFFFFFF))
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Create group", tint = Color.White)
                }
            }
        }

        Button(
            onClick = { viewModel.setShowCreateGroupModal(true) },
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = palette.glassBtnBg, contentColor = Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .testTag("groups_create_button")
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Create new group", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
        }

        if (uiState.groups.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Text("No groups yet. Tap Create new group above.", color = palette.textSecondary)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(uiState.groups, key = { it.id }) { grp ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { viewModel.openGroupChat(grp.id) }
                            .padding(horizontal = 12.dp, vertical = 11.dp)
                            .testTag("group_row_${grp.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DearAvatar(user = null, size = 46.dp, isGroup = true)
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(grp.name, fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp, color = palette.textPrimary)
                                Text("${grp.memberIds.size} members", fontSize = 11.5.sp, color = palette.textMuted)
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = grp.description.ifEmpty { "Group conversation" },
                                fontSize = 13.sp,
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSidebarSummary(
    uiState: DearUiState,
    viewModel: DearViewModel
) {
    val palette = LocalDearColors.current
    val user = uiState.currentUser ?: return
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp))
                .background(palette.heroBrush)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IconButton(
                    onClick = { viewModel.selectTab(MainTab.CHATS, MobileView.LIST) },
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0x2BFFFFFF))
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Home", tint = Color.White)
                }
                Text(
                    text = if (uiState.activeTab == MainTab.PROFILE) "Edit Profile" else "Settings",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
            }
        }
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = palette.bgSurface,
                border = androidx.compose.foundation.BorderStroke(1.dp, palette.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DearAvatar(
                        user = user,
                        size = 46.dp,
                        onClick = {
                            viewModel.openLightbox(
                                LightboxImageState(user.avatarUri, user.displayName, "@${user.username}")
                            )
                        }
                    )
                    Column {
                        Text(user.displayName, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                        Text("@${user.username}", fontSize = 12.5.sp, color = palette.textSecondary)
                    }
                }
            }
            Text(
                text = "Manage your profile picture, unique username, theme, privacy, or local data.",
                fontSize = 13.sp,
                color = palette.textSecondary
            )
        }
    }
}
