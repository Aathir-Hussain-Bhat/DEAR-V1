package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PresenceDisplay
import com.example.data.model.UsernameAvailabilityState
import com.example.ui.components.DearAvatar
import com.example.ui.theme.LocalDearColors
import com.example.ui.viewmodel.*
import com.example.util.formatExpiryRemaining
import com.example.util.formatLastSeen
import com.example.util.formatListTime

@Composable
fun ContactProfileScreen(
    uiState: DearUiState,
    viewModel: DearViewModel,
    modifier: Modifier = Modifier
) {
    val palette = LocalDearColors.current
    val contact = uiState.allUsers.firstOrNull { it.id == uiState.selectedContactProfileId }

    BackHandler { viewModel.backFromContactProfile() }

    if (contact == null) {
        Box(
            modifier = modifier.fillMaxSize().background(palette.bgList),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(32.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(palette.glassBg)
                        .border(1.dp, palette.glassBorder, RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Group, null, tint = palette.textPrimary, modifier = Modifier.size(28.dp))
                }
                Text("Your Contacts", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                Text(
                    "Select a contact to view their profile, star as a favourite, or start a chat.",
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    val presence = uiState.presenceMap[contact.id]
    val pd = PresenceDisplay.from(presence, ::formatLastSeen)
    val isFav = uiState.prefs.favouriteIds.contains(contact.id)
    val activeStatuses = uiState.statuses.filter { it.userId == contact.id }
    val latestStatus = activeStatuses.lastOrNull()

    Column(modifier = modifier.fillMaxSize().background(palette.bgList)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IconButton(
                    onClick = { viewModel.backFromContactProfile() },
                    modifier = Modifier.testTag("contact_profile_back")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                }
                Text(
                    text = if (uiState.profileReturnToChat) "Back to Conversation" else "Contact Profile",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = palette.textPrimary
                )
            }

            IconButton(
                onClick = { viewModel.toggleFavourite(contact.id) },
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(palette.glassBg)
                    .border(1.dp, palette.glassBorder, CircleShape)
                    .testTag("contact_profile_fav")
            ) {
                Icon(
                    imageVector = if (isFav) Icons.Filled.Star else Icons.Outlined.StarBorder,
                    contentDescription = "Toggle favourite",
                    tint = if (isFav) palette.favStar else palette.textSecondary
                )
            }
        }
        Divider(color = palette.border)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = palette.bgSurface,
                border = androidx.compose.foundation.BorderStroke(1.dp, palette.border),
                modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    DearAvatar(
                        user = contact,
                        size = 88.dp,
                        hasStatus = activeStatuses.isNotEmpty(),
                        onClick = {
                            viewModel.openLightbox(
                                LightboxImageState(contact.avatarUri, contact.displayName, "@${contact.username}")
                            )
                        }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(contact.displayName, fontSize = 21.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                    Text("@${contact.username}", fontSize = 14.sp, color = palette.textSecondary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(shape = CircleShape, color = palette.glassBg) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (pd.online) palette.online else palette.offline)
                            )
                            Text(pd.label, fontSize = 11.5.sp, color = palette.textSecondary)
                        }
                    }

                    if (latestStatus != null) {
                        Divider(color = palette.border, modifier = Modifier.padding(vertical = 16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "CURRENT STATUS (${activeStatuses.size})",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.textMuted
                            )
                            OutlinedButton(
                                onClick = { viewModel.openStatusViewer(contact.id) },
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text("View", fontSize = 12.sp)
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = latestStatus.text.ifEmpty {
                                if (latestStatus.type == "video") "Video status" else "Photo status"
                            },
                            fontSize = 13.5.sp,
                            color = palette.textPrimary,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "${formatListTime(latestStatus.createdAt)} · ${formatExpiryRemaining(latestStatus.expiresAt)}",
                            fontSize = 11.5.sp,
                            color = palette.textMuted,
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                        )
                    }

                    Divider(color = palette.border, modifier = Modifier.padding(vertical = 16.dp))
                    Text(
                        text = "ABOUT",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textMuted,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = contact.bio.ifEmpty { "No bio added yet." },
                        fontSize = 14.sp,
                        color = palette.textPrimary,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = { viewModel.openDirectChatWith(contact.id) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.glassBtnBg,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("message_contact_button")
                    ) {
                        Icon(Icons.Outlined.ChatBubbleOutline, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Message ${contact.displayName.substringBefore(' ')}", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    uiState: DearUiState,
    viewModel: DearViewModel,
    showBackButton: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalDearColors.current
    val user = uiState.currentUser ?: return
    val isProfileOnly = uiState.activeTab == MainTab.PROFILE

    var displayName by remember(user.id) { mutableStateOf(user.displayName) }
    var username by remember(user.id) { mutableStateOf(user.username) }
    var bio by remember(user.id) { mutableStateOf(user.bio) }
    var profileError by remember { mutableStateOf("") }

    var curPw by remember { mutableStateOf("") }
    var newPw by remember { mutableStateOf("") }
    var pwError by remember { mutableStateOf("") }

    var policyExpanded by remember { mutableStateOf(false) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) viewModel.updateProfilePhoto(uri)
    }

    if (showBackButton) {
        BackHandler { viewModel.selectTab(MainTab.CHATS, MobileView.LIST) }
    }

    Column(modifier = modifier.fillMaxSize().background(palette.bgList)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (showBackButton) {
                    IconButton(onClick = { viewModel.selectTab(MainTab.CHATS, MobileView.LIST) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Home", tint = palette.textPrimary)
                    }
                }
                Text(
                    text = if (isProfileOnly) "Edit Profile" else "Settings & Preferences",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = palette.textPrimary
                )
            }
            Surface(shape = CircleShape, color = palette.glassBg) {
                Text(
                    text = "@${user.username}",
                    fontSize = 12.sp,
                    color = palette.textSecondary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
        Divider(color = palette.border)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 20.dp)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Profile & Avatar Card
            SettingsCard(
                title = "Profile & Avatar",
                subtitle = "Tap your photo to enlarge it, upload a new one, or pick a unique @username."
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.padding(bottom = 14.dp)
                ) {
                    DearAvatar(
                        user = user,
                        size = 64.dp,
                        onClick = {
                            viewModel.openLightbox(
                                LightboxImageState(user.avatarUri, user.displayName, "@${user.username}")
                            )
                        }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                avatarPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = CircleShape,
                            modifier = Modifier.testTag("settings_change_photo_button")
                        ) {
                            Icon(Icons.Outlined.PhotoCamera, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Change photo", fontSize = 13.sp)
                        }
                        if (!user.avatarUri.isNullOrBlank()) {
                            OutlinedButton(
                                onClick = { viewModel.removeProfilePhoto() },
                                shape = CircleShape,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.danger)
                            ) {
                                Text("Remove", fontSize = 13.sp)
                            }
                        }
                    }
                }

                SettingsFieldLabel("Display name")
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("settings_display_name_input")
                )
                Spacer(modifier = Modifier.height(10.dp))

                SettingsFieldLabel("Unique username")
                OutlinedTextField(
                    value = username,
                    onValueChange = {
                        username = it
                        viewModel.checkUsernameLive(it, excludeUserId = user.id)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("settings_username_input")
                )
                val uHint = if (uiState.usernameCheck.message.isNotEmpty()) uiState.usernameCheck.message
                else "@${user.username} (current)"
                val uHintColor = when (uiState.usernameCheck.state) {
                    UsernameAvailabilityState.INVALID -> palette.warning
                    UsernameAvailabilityState.UNAVAILABLE -> palette.danger
                    else -> palette.statusGreen
                }
                Text(uHint, color = uHintColor, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                Spacer(modifier = Modifier.height(10.dp))

                SettingsFieldLabel("About / Bio")
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    minLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("settings_bio_input")
                )
                if (profileError.isNotEmpty()) {
                    Text(profileError, color = palette.danger, fontSize = 12.5.sp, modifier = Modifier.padding(top = 8.dp))
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        viewModel.saveProfile(displayName, username, bio) { err ->
                            profileError = err ?: ""
                        }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.glassBtnBg, contentColor = Color.White),
                    modifier = Modifier.testTag("settings_save_profile_button")
                ) {
                    Text("Save profile", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            if (!isProfileOnly) {
                // Network & Offline Queue
                SettingsCard(
                    title = "Offline & Queue Status",
                    subtitle = "Conversations, drafts, and queued messages persist locally on this device."
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Network status", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = palette.textPrimary)
                            Text(
                                text = if (uiState.isOnline) "Connected" else "Offline — outgoing messages queue locally",
                                fontSize = 12.5.sp,
                                color = palette.textSecondary
                            )
                        }
                        Surface(shape = CircleShape, color = palette.glassBg) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (uiState.isOnline) palette.online else palette.warning)
                                )
                                Text(if (uiState.isOnline) "Online" else "Offline", fontSize = 11.5.sp, color = palette.textSecondary)
                            }
                        }
                    }
                }

                // Appearance
                SettingsCard(title = "Appearance", subtitle = null) {
                    SettingsSwitchRow(
                        title = "Dark obsidian glass theme",
                        subtitle = "Switch between dark glass mode and clean light mode.",
                        checked = uiState.prefs.theme == "dark",
                        onCheckedChange = { viewModel.setDarkTheme(it) },
                        tag = "pref_dark_theme_switch"
                    )
                }

                // Notifications
                SettingsCard(title = "Notifications", subtitle = null) {
                    SettingsSwitchRow(
                        title = "Message chimes",
                        subtitle = "Play soft audio chime for incoming messages.",
                        checked = uiState.prefs.soundEnabled,
                        onCheckedChange = { viewModel.setSoundEnabled(it) },
                        tag = "pref_sound_switch"
                    )
                    Divider(color = palette.border, modifier = Modifier.padding(vertical = 8.dp))
                    SettingsSwitchRow(
                        title = "Message previews",
                        subtitle = "Show snippet text in conversation list.",
                        checked = uiState.prefs.previewEnabled,
                        onCheckedChange = { viewModel.setPreviewEnabled(it) },
                        tag = "pref_preview_switch"
                    )
                }

                // Privacy
                SettingsCard(title = "Privacy", subtitle = null) {
                    SettingsSwitchRow(
                        title = "Share online status",
                        subtitle = "Appear online during active session.",
                        checked = uiState.prefs.shareOnlineStatus,
                        onCheckedChange = { viewModel.setShareOnlineStatus(it) },
                        tag = "pref_online_switch"
                    )
                    Divider(color = palette.border, modifier = Modifier.padding(vertical = 8.dp))
                    SettingsSwitchRow(
                        title = "Read receipts",
                        subtitle = "Show double-check read indicators.",
                        checked = uiState.prefs.sendReadReceipts,
                        onCheckedChange = { viewModel.setSendReadReceipts(it) },
                        tag = "pref_receipts_switch"
                    )
                    Divider(color = palette.border, modifier = Modifier.padding(vertical = 8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Contact requests", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = palette.textPrimary)
                            Text("Who can send requests to you.", fontSize = 12.5.sp, color = palette.textSecondary)
                        }
                        Box {
                            OutlinedButton(
                                onClick = { policyExpanded = true },
                                shape = CircleShape
                            ) {
                                Text(
                                    text = when (uiState.prefs.requestPolicy) {
                                        "friends_of_friends" -> "Friends of friends"
                                        "nobody" -> "Nobody"
                                        else -> "Everyone"
                                    },
                                    fontSize = 12.5.sp
                                )
                            }
                            DropdownMenu(
                                expanded = policyExpanded,
                                onDismissRequest = { policyExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Everyone") },
                                    onClick = { policyExpanded = false; viewModel.setRequestPolicy("everyone") }
                                )
                                DropdownMenuItem(
                                    text = { Text("Friends of friends") },
                                    onClick = { policyExpanded = false; viewModel.setRequestPolicy("friends_of_friends") }
                                )
                                DropdownMenuItem(
                                    text = { Text("Nobody") },
                                    onClick = { policyExpanded = false; viewModel.setRequestPolicy("nobody") }
                                )
                            }
                        }
                    }
                }

                // Account & Local Data
                SettingsCard(
                    title = "Account & Local Data",
                    subtitle = "Signed in as ${user.email}"
                ) {
                    SettingsFieldLabel("Current password")
                    OutlinedTextField(
                        value = curPw,
                        onValueChange = { curPw = it },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    SettingsFieldLabel("New password")
                    OutlinedTextField(
                        value = newPw,
                        onValueChange = { newPw = it },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (pwError.isNotEmpty()) {
                        Text(pwError, color = palette.danger, fontSize = 12.5.sp, modifier = Modifier.padding(top = 6.dp))
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            viewModel.updatePassword(curPw, newPw) { err ->
                                if (err == null) {
                                    curPw = ""; newPw = ""; pwError = ""
                                } else {
                                    pwError = err
                                }
                            }
                        },
                        shape = CircleShape
                    ) {
                        Text("Update password", fontSize = 13.sp)
                    }

                    Divider(color = palette.border, modifier = Modifier.padding(vertical = 12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Sign out", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = palette.textPrimary)
                            Text("Keep local data and return to login.", fontSize = 12.5.sp, color = palette.textSecondary)
                        }
                        OutlinedButton(
                            onClick = { viewModel.logout() },
                            shape = CircleShape,
                            modifier = Modifier.testTag("settings_logout_button")
                        ) {
                            Text("Log out", fontSize = 13.sp)
                        }
                    }

                    Divider(color = palette.border, modifier = Modifier.padding(vertical = 12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Reset local database", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = palette.textPrimary)
                            Text("Erase custom data and restore starter state.", fontSize = 12.5.sp, color = palette.textSecondary)
                        }
                        Button(
                            onClick = { viewModel.setShowResetDbConfirm(true) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.dangerSoft,
                                contentColor = palette.danger
                            ),
                            modifier = Modifier.testTag("settings_reset_db_button")
                        ) {
                            Text("Reset data", fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DetailsPaneOverlay(
    uiState: DearUiState,
    viewModel: DearViewModel,
    modifier: Modifier = Modifier
) {
    val palette = LocalDearColors.current
    val currentUser = uiState.currentUser ?: return
    val conv = uiState.conversations.firstOrNull { it.id == uiState.activeConversationId } ?: return
    val userMap = remember(uiState.allUsers) { uiState.allUsers.associateBy { it.id } }

    BackHandler { viewModel.toggleDetailsPane(false) }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(palette.bgSurface)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = when {
                    conv.isSelf -> "Saved Notes (You)"
                    conv.type == "group" -> "Group Info"
                    else -> "Contact Info"
                },
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = palette.textPrimary
            )
            IconButton(onClick = { viewModel.toggleDetailsPane(false) }) {
                Icon(Icons.Default.Close, contentDescription = "Close details", tint = palette.textPrimary)
            }
        }
        Divider(color = palette.border)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when {
                conv.isSelf -> {
                    DearAvatar(
                        user = currentUser,
                        size = 64.dp,
                        onClick = {
                            viewModel.openLightbox(LightboxImageState(currentUser.avatarUri, currentUser.displayName, "@${currentUser.username}"))
                        }
                    )
                    Text(currentUser.displayName, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = palette.textPrimary)
                    Text("@${currentUser.username}", fontSize = 13.sp, color = palette.textSecondary)
                    Text(
                        "Your private space for personal notes, links, photos, videos, and files.",
                        fontSize = 13.5.sp,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center
                    )
                    Divider(color = palette.border)
                    Button(
                        onClick = { viewModel.clearConversationHistory(conv.id) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.dangerSoft, contentColor = palette.danger),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Clear saved notes")
                    }
                }

                conv.type == "direct" && conv.peer != null -> {
                    val peer = conv.peer
                    val pd = PresenceDisplay.from(uiState.presenceMap[peer.id], ::formatLastSeen)
                    val isFav = uiState.prefs.favouriteIds.contains(peer.id)
                    DearAvatar(
                        user = peer,
                        size = 64.dp,
                        onClick = {
                            viewModel.openLightbox(LightboxImageState(peer.avatarUri, peer.displayName, "@${peer.username}"))
                        }
                    )
                    Text(peer.displayName, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = palette.textPrimary)
                    Text("@${peer.username}", fontSize = 13.sp, color = palette.textSecondary)
                    Surface(shape = CircleShape, color = palette.glassBg) {
                        Text(pd.label, fontSize = 11.5.sp, color = palette.textSecondary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                    }
                    Button(
                        onClick = { viewModel.openContactProfile(peer.id, fromChat = true) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.glassBtnBg, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Open Full Profile")
                    }
                    OutlinedButton(
                        onClick = { viewModel.toggleFavourite(peer.id) },
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Star, null, tint = if (isFav) palette.favStar else palette.textSecondary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isFav) "Remove from Favourites" else "Add to Favourites")
                    }
                    Divider(color = palette.border)
                    Text("ABOUT", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = palette.textMuted, modifier = Modifier.fillMaxWidth())
                    Text(peer.bio.ifEmpty { "No bio available." }, fontSize = 13.5.sp, color = palette.textSecondary, modifier = Modifier.fillMaxWidth())
                    Divider(color = palette.border)
                    Button(
                        onClick = { viewModel.clearConversationHistory(conv.id) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.dangerSoft, contentColor = palette.danger),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Clear conversation history")
                    }
                }

                conv.type == "group" && conv.group != null -> {
                    val g = conv.group
                    val members = g.memberIds.mapNotNull { userMap[it] }
                    DearAvatar(user = null, size = 64.dp, isGroup = true)
                    Text(g.name, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = palette.textPrimary)
                    Text("${members.size} members", fontSize = 13.sp, color = palette.textSecondary)

                    Divider(color = palette.border)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("DESCRIPTION", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = palette.textMuted)
                        TextButton(onClick = { viewModel.setEditGroupTarget(g) }) { Text("Edit") }
                    }
                    Text(g.description.ifEmpty { "No description yet." }, fontSize = 13.5.sp, color = palette.textSecondary, modifier = Modifier.fillMaxWidth())

                    Divider(color = palette.border)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("MEMBERS (${members.size})", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = palette.textMuted)
                        TextButton(onClick = { viewModel.setAddMemberGroupTarget(g) }) { Text("+ Add") }
                    }
                    members.forEach { member ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(enabled = member.id != currentUser.id) {
                                        viewModel.openContactProfile(member.id, fromChat = true)
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                DearAvatar(user = member, size = 38.dp)
                                Column {
                                    Text(
                                        text = member.displayName + if (member.id == currentUser.id) " (You)" else "",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textPrimary
                                    )
                                    Text("@${member.username}", fontSize = 11.5.sp, color = palette.textSecondary)
                                }
                            }
                            if (member.id != currentUser.id) {
                                IconButton(
                                    onClick = { viewModel.removeMemberFromGroup(g.id, member.id) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Remove member", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    Divider(color = palette.border)
                    Button(
                        onClick = { viewModel.leaveGroup(g) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.dangerSoft, contentColor = palette.danger),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Leave group")
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    subtitle: String?,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalDearColors.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = palette.bgSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, palette.border),
        modifier = Modifier.widthIn(max = 580.dp).fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(subtitle, fontSize = 13.sp, color = palette.textSecondary)
            }
            Spacer(modifier = Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
private fun SettingsFieldLabel(text: String) {
    val palette = LocalDearColors.current
    Text(
        text = text,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = palette.textSecondary,
        modifier = Modifier.padding(bottom = 5.dp)
    )
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    val palette = LocalDearColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
            Text(subtitle, fontSize = 12.5.sp, color = palette.textSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag)
        )
    }
}
