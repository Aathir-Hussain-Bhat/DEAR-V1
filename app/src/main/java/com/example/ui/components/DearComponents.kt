package com.example.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.PresenceEntity
import com.example.data.local.UserEntity
import com.example.data.model.ContactItem
import com.example.data.model.GroupModel
import com.example.data.model.StatusItem
import com.example.ui.theme.LocalDearColors
import com.example.ui.viewmodel.MainTab

@Composable
fun DearAvatar(
    user: UserEntity?,
    size: Dp = 46.dp,
    hasStatus: Boolean = false,
    presence: PresenceEntity? = null,
    showPresenceDot: Boolean = false,
    isGroup: Boolean = false,
    ringBorderColor: Color? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalDearColors.current
    val outerModifier = modifier
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)

    Box(modifier = outerModifier, contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .then(
                    if (hasStatus) {
                        Modifier
                            .background(palette.statusRingBrush, CircleShape)
                            .padding(2.5.dp)
                            .background(ringBorderColor ?: palette.bgList, CircleShape)
                            .padding(2.dp)
                    } else Modifier
                )
                .size(size)
                .clip(CircleShape)
                .background(Color(0x1FFFFFFF)),
            contentAlignment = Alignment.Center
        ) {
            when {
                isGroup -> {
                    Image(
                        painter = painterResource(id = R.drawable.img_default_group),
                        contentDescription = "Group avatar",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
                !user?.avatarUri.isNullOrBlank() -> {
                    AsyncImage(
                        model = user?.avatarUri,
                        contentDescription = user?.displayName ?: "Avatar",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
                else -> {
                    Image(
                        painter = painterResource(id = R.drawable.img_default_avatar),
                        contentDescription = user?.displayName ?: "Default avatar",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
            }
        }

        if (showPresenceDot && presence != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(ringBorderColor ?: palette.bgList)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(if (presence.status == "online") palette.online else palette.offline)
            )
        }
    }
}

@Composable
fun NetworkAndOutboxBanners(
    isOnline: Boolean,
    outboxCount: Int,
    onSyncNow: () -> Unit
) {
    val palette = LocalDearColors.current
    AnimatedVisibility(visible = !isOnline || outboxCount > 0) {
        Column {
            if (!isOnline) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0x24FBBF24))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WifiOff,
                            contentDescription = "Offline",
                            tint = if (palette.isDark) Color(0xFFFDE68A) else Color(0xFF92400E),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Offline · Messages queue locally",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (palette.isDark) Color(0xFFFDE68A) else Color(0xFF92400E)
                        )
                    }
                    if (outboxCount > 0) {
                        Surface(
                            shape = CircleShape,
                            color = palette.badgeBg
                        ) {
                            Text(
                                text = "$outboxCount queued",
                                color = palette.badgeFg,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            } else if (outboxCount > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.glassBg)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "$outboxCount pending message${if (outboxCount > 1) "s" else ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textPrimary
                    )
                    TextButton(
                        onClick = onSyncNow,
                        modifier = Modifier.testTag("sync_now_button")
                    ) {
                        Text("Sync now", color = palette.textPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun HomeHeroHeader(
    currentUser: UserEntity,
    contacts: List<ContactItem>,
    presenceMap: Map<String, PresenceEntity>,
    statuses: List<StatusItem>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    collapsed: Boolean,
    onToggleCollapse: () -> Unit,
    onMyStatusClick: () -> Unit,
    onCirclePersonClick: (String, Boolean) -> Unit,
    isFavouritesTab: Boolean,
    onBackHome: () -> Unit
) {
    val palette = LocalDearColors.current
    val myStatuses = statuses.filter { it.userId == currentUser.id }
    val chevronRotation by animateFloatAsState(
        targetValue = if (collapsed) 180f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "chevron"
    )
    val cornerRadius by animateDpAsState(
        targetValue = if (collapsed || isFavouritesTab) 20.dp else 28.dp,
        label = "heroRadius"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = cornerRadius, bottomEnd = cornerRadius))
            .background(palette.heroBrush)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = if (collapsed || isFavouritesTab) 10.dp else 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isFavouritesTab) {
                IconButton(
                    onClick = onBackHome,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0x2BFFFFFF))
                        .testTag("favourites_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Home",
                        tint = Color.White
                    )
                }
                Text(
                    text = "Favourites",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
            } else {
                // Search pill
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(CircleShape)
                        .background(Color(0x2EFFFFFF))
                        .border(1.dp, Color(0x3DFFFFFF), CircleShape)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = "Search chats",
                        tint = Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.size(18.dp)
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search chats...",
                                color = Color.White.copy(alpha = 0.84f),
                                fontSize = 14.sp
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            singleLine = true,
                            textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                            cursorBrush = SolidColor(Color.White),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_search_input")
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchChange("") },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear search",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onToggleCollapse,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0x24FFFFFF))
                        .testTag("hero_collapse_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = if (collapsed) "Expand circle" else "Collapse circle",
                        tint = Color.White,
                        modifier = Modifier.rotate(chevronRotation)
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = !isFavouritesTab && !collapsed,
            enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
            exit = shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut()
        ) {
            Column(modifier = Modifier.padding(top = 14.dp)) {
                Text(
                    text = "Let’s Stay\nConnected",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(13.dp)
                ) {
                    // Add Status / My Status bubble
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(60.dp)
                            .clickable(onClick = onMyStatusClick)
                            .testTag("circle_my_status_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(Color(0x29FFFFFF))
                                .border(
                                    width = if (myStatuses.isNotEmpty()) 2.dp else 1.5.dp,
                                    color = if (myStatuses.isNotEmpty()) palette.statusGreen else Color.White.copy(alpha = 0.72f),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (myStatuses.isNotEmpty()) {
                                DearAvatar(user = currentUser, size = 46.dp)
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Add Status",
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = if (myStatuses.isNotEmpty()) "My Status" else "Add Status",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.95f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Contact status / presence circles
                    contacts.forEach { contact ->
                        val hasStatus = statuses.any { it.userId == contact.user.id }
                        val pres = presenceMap[contact.user.id]
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(60.dp)
                                .clickable { onCirclePersonClick(contact.user.id, hasStatus) }
                                .testTag("circle_person_${contact.user.username}")
                        ) {
                            DearAvatar(
                                user = contact.user,
                                size = 48.dp,
                                hasStatus = hasStatus,
                                presence = pres,
                                showPresenceDot = true,
                                ringBorderColor = Color(0xFF99A5B7)
                            )
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(
                                text = contact.user.displayName.substringBefore(' '),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.95f),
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
fun LiquidGlassBottomDock(
    activeTab: MainTab,
    actionSheetOpen: Boolean,
    shortcutsMenuOpen: Boolean,
    totalUnread: Int,
    incomingReqCount: Int,
    onHomeClick: () -> Unit,
    onNewChatToggle: () -> Unit,
    onContactsClick: () -> Unit,
    onShortcutsToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDearColors.current
    val isHomeActive = activeTab == MainTab.CHATS && !actionSheetOpen && !shortcutsMenuOpen
    val isContactsActive = activeTab == MainTab.CONTACTS && !actionSheetOpen && !shortcutsMenuOpen
    val isMenuActive = shortcutsMenuOpen || activeTab in listOf(
        MainTab.FAVOURITES, MainTab.GROUPS, MainTab.PROFILE, MainTab.SETTINGS
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.bgList)
            .border(width = 0.5.dp, color = palette.border)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 390.dp)
                .fillMaxWidth()
                .height(60.dp)
                .clip(CircleShape)
                .background(palette.glassDockBg)
                .border(1.dp, palette.glassBorder, CircleShape)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Slot 0: Home
            DockIconSlot(
                icon = if (isHomeActive) Icons.Filled.Home else Icons.Outlined.Home,
                contentDescription = "Chats",
                active = isHomeActive,
                badgeCount = totalUnread,
                onClick = onHomeClick,
                modifier = Modifier.testTag("dock_home_button")
            )

            // Slot 1: Center New Chat / Cancel
            Surface(
                onClick = onNewChatToggle,
                shape = CircleShape,
                color = if (actionSheetOpen) palette.glassBg else Color(0xFF14171D),
                contentColor = if (actionSheetOpen) palette.textPrimary else Color.White,
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .testTag("dock_new_chat_button")
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (!actionSheetOpen) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = if (actionSheetOpen) "Cancel" else "New Chat",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Slot 2: Contacts
            DockIconSlot(
                icon = if (isContactsActive) Icons.Filled.Group else Icons.Outlined.Group,
                contentDescription = "Contacts",
                active = isContactsActive,
                badgeCount = incomingReqCount,
                onClick = onContactsClick,
                modifier = Modifier.testTag("dock_contacts_button")
            )

            // Slot 3: Shortcuts Grid
            DockIconSlot(
                icon = if (isMenuActive) Icons.Filled.GridView else Icons.Outlined.GridView,
                contentDescription = "Shortcuts & Settings",
                active = isMenuActive,
                badgeCount = 0,
                onClick = onShortcutsToggle,
                modifier = Modifier.testTag("dock_shortcuts_button")
            )
        }
    }
}

@Composable
private fun DockIconSlot(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    badgeCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDearColors.current
    val bgColor = if (active) {
        if (palette.isDark) Color(0x2EFFFFFF) else Color(0xEBFFFFFF)
    } else Color.Transparent

    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(bgColor)
            .then(
                if (active) Modifier.border(1.dp, palette.glassBorder, CircleShape)
                else Modifier
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) palette.textPrimary else palette.textSecondary,
            modifier = Modifier.size(21.dp)
        )
        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp, end = 6.dp)
                    .defaultMinSize(minWidth = 16.dp, minHeight = 16.dp)
                    .clip(CircleShape)
                    .background(palette.badgeBg)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                    color = palette.badgeFg,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun DockActionSheetsOverlay(
    actionSheetOpen: Boolean,
    shortcutsMenuOpen: Boolean,
    username: String,
    favouritesCount: Int,
    groupsCount: Int,
    incomingReqCount: Int,
    onDismiss: () -> Unit,
    onNewChat: () -> Unit,
    onAddContact: () -> Unit,
    onNewGroup: () -> Unit,
    onPostStatus: () -> Unit,
    onOpenFavourites: () -> Unit,
    onOpenGroups: () -> Unit,
    onOpenMyStatus: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val palette = LocalDearColors.current
    AnimatedVisibility(
        visible = actionSheetOpen || shortcutsMenuOpen,
        enter = fadeIn() + slideInVertically(initialOffsetY = { it / 4 }),
        exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 4 })
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (palette.isDark) Color(0x8F080A0E) else Color(0xADF4F5F8))
                .clickable(onClick = onDismiss)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = if (palette.isDark) Color(0xEB161920) else Color(0xF5FFFFFF),
                border = androidx.compose.foundation.BorderStroke(1.dp, palette.glassBorder),
                shadowElevation = 18.dp,
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .fillMaxWidth()
                    .clickable(enabled = false) {}
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (actionSheetOpen) {
                        SheetOptionRow(
                            icon = Icons.Outlined.ChatBubbleOutline,
                            title = "New Chat",
                            subtitle = "Search contacts or message yourself",
                            onClick = onNewChat,
                            tag = "sheet_new_chat"
                        )
                        SheetOptionRow(
                            icon = Icons.Outlined.PersonAdd,
                            title = "Add New Contact",
                            subtitle = "Find people by unique @username",
                            onClick = onAddContact,
                            tag = "sheet_new_contact"
                        )
                        SheetOptionRow(
                            icon = Icons.Outlined.Groups,
                            title = "New Group",
                            subtitle = "Create a private circle around you",
                            onClick = onNewGroup,
                            tag = "sheet_new_group"
                        )
                        SheetOptionRow(
                            icon = Icons.Outlined.PhotoCamera,
                            title = "Post Status",
                            subtitle = "Share a 24h text, photo, or video update",
                            onClick = onPostStatus,
                            tag = "sheet_post_status"
                        )
                    } else if (shortcutsMenuOpen) {
                        Text(
                            text = "SHORTCUTS & OPTIONS",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = palette.textMuted,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                        SheetOptionRow(
                            icon = Icons.Filled.Star,
                            title = "Favourites",
                            subtitle = "$favouritesCount starred contacts",
                            onClick = onOpenFavourites,
                            tag = "shortcut_favourites"
                        )
                        SheetOptionRow(
                            icon = Icons.Outlined.Groups,
                            title = "Groups",
                            subtitle = "$groupsCount active groups",
                            onClick = onOpenGroups,
                            tag = "shortcut_groups"
                        )
                        SheetOptionRow(
                            icon = Icons.Outlined.PhotoCamera,
                            title = "My Status",
                            subtitle = "Publish photo, video, or text updates",
                            onClick = onOpenMyStatus,
                            tag = "shortcut_status"
                        )
                        SheetOptionRow(
                            icon = Icons.Outlined.Person,
                            title = "Edit Profile",
                            subtitle = "@$username · Photo & bio",
                            onClick = onOpenProfile,
                            tag = "shortcut_profile"
                        )
                        SheetOptionRow(
                            icon = Icons.Outlined.Settings,
                            title = "Settings",
                            subtitle = "Theme, privacy, password & data" +
                                if (incomingReqCount > 0) " · $incomingReqCount reqs" else "",
                            onClick = onOpenSettings,
                            tag = "shortcut_settings"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetOptionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    tag: String
) {
    val palette = LocalDearColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(if (palette.isDark) Color(0x24FFFFFF) else Color(0x1414181F))
                .border(1.dp, palette.glassBorder, RoundedCornerShape(13.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = palette.textPrimary,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = palette.textSecondary
            )
        }
    }
}
