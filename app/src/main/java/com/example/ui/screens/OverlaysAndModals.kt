package com.example.ui.screens

import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.GroupModel
import com.example.ui.components.DearAvatar
import com.example.ui.theme.LocalDearColors
import com.example.ui.theme.STATUS_GRADIENTS
import com.example.ui.viewmodel.DearUiState
import com.example.ui.viewmodel.DearViewModel
import com.example.ui.viewmodel.LightboxImageState
import com.example.util.formatBytes
import com.example.util.formatExpiryRemaining
import com.example.util.formatListTime
import com.example.util.MediaStorageHelper
import kotlinx.coroutines.launch

@Composable
fun AllModalsAndOverlays(
    uiState: DearUiState,
    viewModel: DearViewModel
) {
    if (uiState.showNewChatModal) {
        NewChatDialog(uiState, viewModel)
    }
    if (uiState.showAddContactModal) {
        AddContactDialog(uiState, viewModel)
    }
    if (uiState.showMyStatusModal) {
        MyStatusDialog(uiState, viewModel)
    }
    if (uiState.showCreateGroupModal) {
        CreateGroupDialog(uiState, viewModel)
    }
    val editGroup = uiState.editGroupTarget
    if (editGroup != null) {
        EditGroupDialog(
            group = editGroup,
            onDismiss = { viewModel.setEditGroupTarget(null) },
            onSave = { name, desc -> viewModel.updateGroupInfo(editGroup.id, name, desc) }
        )
    }
    val addMemberGroup = uiState.addMemberGroupTarget
    if (addMemberGroup != null) {
        AddGroupMemberDialog(addMemberGroup, uiState, viewModel)
    }
    if (uiState.showResetDbConfirm) {
        ResetDbConfirmDialog(
            onDismiss = { viewModel.setShowResetDbConfirm(false) },
            onConfirm = { viewModel.resetDatabase() }
        )
    }
    val lightbox = uiState.lightboxImage
    if (lightbox != null) {
        ImageLightboxDialog(lightbox = lightbox, onDismiss = { viewModel.openLightbox(null) })
    }
    val videoUri = uiState.videoPlayerUri
    if (videoUri != null) {
        VideoPlayerDialog(videoUri = videoUri, onDismiss = { viewModel.openVideoPlayer(null) })
    }
    val statusUserId = uiState.statusViewerUserId
    if (statusUserId != null) {
        StatusViewerDialog(userId = statusUserId, uiState = uiState, viewModel = viewModel)
    }
}

@Composable
private fun NewChatDialog(
    uiState: DearUiState,
    viewModel: DearViewModel
) {
    val palette = LocalDearColors.current
    val currentUser = uiState.currentUser ?: return
    var query by remember { mutableStateOf("") }
    val q = query.trim().lowercase().removePrefix("@")
    val filtered = remember(uiState.contacts, q) {
        uiState.contacts.filter {
            q.isEmpty() || it.user.displayName.lowercase().contains(q) || it.user.username.lowercase().contains(q)
        }
    }

    Dialog(onDismissRequest = { viewModel.setShowNewChatModal(false) }) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.bgSurface,
            border = androidx.compose.foundation.BorderStroke(1.dp, palette.glassBorder),
            modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("New Chat", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                    IconButton(onClick = { viewModel.setShowNewChatModal(false) }) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = palette.textPrimary)
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text("Search contacts...") },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).testTag("new_chat_search_input")
                )

                LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                    if (q.isEmpty() || "${currentUser.displayName} you saved notes".lowercase().contains(q)) {
                        item(key = "self_chat") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        viewModel.setShowNewChatModal(false)
                                        viewModel.openSelfChat()
                                    }
                                    .padding(horizontal = 8.dp, vertical = 10.dp)
                                    .testTag("new_chat_self_item"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                DearAvatar(user = currentUser, size = 40.dp)
                                Column {
                                    Text("${currentUser.displayName} (You)", fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                                    Text("Saved notes & personal media", fontSize = 12.sp, color = palette.textSecondary)
                                }
                            }
                        }
                    }

                    items(filtered, key = { it.id }) { contact ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    viewModel.setShowNewChatModal(false)
                                    viewModel.openDirectChatWith(contact.user.id)
                                }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DearAvatar(user = contact.user, size = 40.dp)
                            Column {
                                Text(contact.user.displayName, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                                Text("@${contact.user.username}", fontSize = 12.sp, color = palette.textSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddContactDialog(
    uiState: DearUiState,
    viewModel: DearViewModel
) {
    val palette = LocalDearColors.current
    val currentUser = uiState.currentUser ?: return
    var query by remember { mutableStateOf("") }
    val q = query.trim().lowercase().removePrefix("@")

    val contactIds = uiState.contacts.map { it.user.id }.toSet()
    val outgoingIds = uiState.outgoingRequests.map { it.toUser.id }.toSet()
    val incomingByUser = uiState.incomingRequests.associateBy { it.fromUser.id }

    val users = remember(uiState.allUsers, currentUser.id, q) {
        uiState.allUsers.filter { u ->
            u.id != currentUser.id &&
                (q.isEmpty() || u.username.lowercase().contains(q) || u.displayName.lowercase().contains(q))
        }
    }

    Dialog(onDismissRequest = { viewModel.setShowAddContactModal(false) }) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.bgSurface,
            border = androidx.compose.foundation.BorderStroke(1.dp, palette.glassBorder),
            modifier = Modifier.fillMaxWidth().widthIn(max = 440.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Add Contact", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                    IconButton(onClick = { viewModel.setShowAddContactModal(false) }) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = palette.textPrimary)
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text("Search by @username or name...") },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).testTag("add_contact_search_input")
                )

                LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                    items(users, key = { it.id }) { u ->
                        val isContact = contactIds.contains(u.id)
                        val isOut = outgoingIds.contains(u.id)
                        val incoming = incomingByUser[u.id]
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DearAvatar(user = u, size = 40.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(u.displayName, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                                Text("@${u.username}", fontSize = 12.sp, color = palette.textSecondary)
                            }
                            when {
                                isContact -> OutlinedButton(
                                    onClick = {
                                        viewModel.setShowAddContactModal(false)
                                        viewModel.openDirectChatWith(u.id)
                                    },
                                    shape = CircleShape
                                ) { Text("Message", fontSize = 12.sp) }

                                isOut -> Surface(shape = CircleShape, color = palette.glassBg) {
                                    Text(
                                        "Requested",
                                        fontSize = 11.5.sp,
                                        color = palette.textSecondary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }

                                incoming != null -> Button(
                                    onClick = { viewModel.acceptRequest(incoming.id) },
                                    shape = CircleShape
                                ) { Text("Accept", fontSize = 12.sp) }

                                else -> Button(
                                    onClick = { viewModel.sendContactRequest(u.id) },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.glassBtnBg,
                                        contentColor = Color.White
                                    )
                                ) { Text("Add", fontSize = 12.sp) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MyStatusDialog(
    uiState: DearUiState,
    viewModel: DearViewModel
) {
    val palette = LocalDearColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentUser = uiState.currentUser ?: return
    val myStatuses = uiState.statuses.filter { it.userId == currentUser.id }

    var statusType by remember { mutableStateOf("text") }
    var text by remember { mutableStateOf("") }
    var gradientIdx by remember { mutableStateOf(0) }
    var selectedMediaUri by remember { mutableStateOf<String?>(null) }
    var selectedMediaLabel by remember { mutableStateOf("") }
    var copyProgress by remember { mutableStateOf<Int?>(null) }
    var errorMsg by remember { mutableStateOf("") }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            errorMsg = ""
            scope.launch {
                runCatching {
                    MediaStorageHelper.copyAttachmentToLocal(context, uri) { pct ->
                        copyProgress = pct
                    }
                }.onSuccess { meta ->
                    copyProgress = null
                    selectedMediaUri = meta.localUri
                    selectedMediaLabel = "${meta.name} (${formatBytes(meta.size)})"
                }.onFailure { err ->
                    copyProgress = null
                    errorMsg = err.message ?: "Failed to load photo."
                }
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            errorMsg = ""
            scope.launch {
                runCatching {
                    MediaStorageHelper.copyAttachmentToLocal(context, uri) { pct ->
                        copyProgress = pct
                    }
                }.onSuccess { meta ->
                    copyProgress = null
                    selectedMediaUri = meta.localUri
                    selectedMediaLabel = "${meta.name} (${formatBytes(meta.size)})"
                }.onFailure { err ->
                    copyProgress = null
                    errorMsg = err.message ?: "Failed to load video."
                }
            }
        }
    }

    Dialog(onDismissRequest = { viewModel.setShowMyStatusModal(false) }) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.bgSurface,
            border = androidx.compose.foundation.BorderStroke(1.dp, palette.glassBorder),
            modifier = Modifier.fillMaxWidth().widthIn(max = 440.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("My Status", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                    IconButton(onClick = { viewModel.setShowMyStatusModal(false) }) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = palette.textPrimary)
                    }
                }

                if (myStatuses.isNotEmpty()) {
                    Text(
                        "ACTIVE STATUSES (${myStatuses.size})",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textMuted
                    )
                    myStatuses.forEach { st ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.bgPanel,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = st.text.ifEmpty {
                                            if (st.type == "video") "Video status" else "Photo status"
                                        },
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${formatListTime(st.createdAt)} · ${st.likes.size} likes",
                                        fontSize = 11.5.sp,
                                        color = palette.textSecondary
                                    )
                                }
                                TextButton(onClick = {
                                    viewModel.setShowMyStatusModal(false)
                                    viewModel.openStatusViewer(currentUser.id)
                                }) { Text("View", fontSize = 12.5.sp) }
                                IconButton(
                                    onClick = { viewModel.deleteStatus(st.id) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = palette.danger, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    Divider(color = palette.border)
                }

                Text(
                    "PUBLISH NEW STATUS (24H)",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textMuted
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("text" to "Text", "photo" to "Photo", "video" to "Video").forEach { (id, label) ->
                        val selected = statusType == id
                        FilterChip(
                            selected = selected,
                            onClick = {
                                statusType = id
                                selectedMediaUri = null
                                selectedMediaLabel = ""
                                errorMsg = ""
                            },
                            label = { Text(label, fontSize = 12.5.sp) }
                        )
                    }
                }

                if (statusType == "text") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Backdrop:", fontSize = 12.5.sp, color = palette.textSecondary)
                        STATUS_GRADIENTS.forEachIndexed { idx, colors ->
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(colors))
                                    .border(
                                        width = if (gradientIdx == idx) 2.5.dp else 1.dp,
                                        color = if (gradientIdx == idx) Color.White else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable { gradientIdx = idx }
                            )
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            if (statusType == "photo") {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            } else {
                                videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth().testTag("status_pick_media_button")
                    ) {
                        Icon(
                            if (statusType == "photo") Icons.Outlined.Image else Icons.Outlined.Videocam,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (statusType == "photo") "Choose photo from gallery" else "Choose video (max 20 MB)")
                    }
                    if (copyProgress != null) {
                        LinearProgressIndicator(
                            progress = { (copyProgress ?: 0) / 100f },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (selectedMediaUri != null) {
                        if (statusType == "photo") {
                            AsyncImage(
                                model = selectedMediaUri,
                                contentDescription = "Selected status photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                        }
                        Text(selectedMediaLabel, fontSize = 12.sp, color = palette.statusGreen)
                    }
                }

                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    minLines = 2,
                    maxLines = 4,
                    placeholder = {
                        Text(if (statusType == "text") "Share what's on your mind..." else "Optional caption...")
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("status_text_input")
                )

                if (errorMsg.isNotEmpty()) {
                    Text(errorMsg, color = palette.danger, fontSize = 12.5.sp)
                }

                Button(
                    onClick = {
                        if (statusType == "text" && text.trim().isEmpty()) {
                            errorMsg = "Please write something for your text status."
                        } else if (statusType != "text" && selectedMediaUri == null) {
                            errorMsg = "Please choose a ${statusType} first."
                        } else {
                            viewModel.publishStatus(statusType, text.trim(), selectedMediaUri, gradientIdx)
                        }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.glassBtnBg, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("publish_status_button")
                ) {
                    Text("Publish Status", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun CreateGroupDialog(
    uiState: DearUiState,
    viewModel: DearViewModel
) {
    val palette = LocalDearColors.current
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    val selectedIds = remember { mutableStateListOf<String>() }
    var errorMsg by remember { mutableStateOf("") }

    Dialog(onDismissRequest = { viewModel.setShowCreateGroupModal(false) }) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.bgSurface,
            border = androidx.compose.foundation.BorderStroke(1.dp, palette.glassBorder),
            modifier = Modifier.fillMaxWidth().widthIn(max = 440.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Create Group", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                    IconButton(onClick = { viewModel.setShowCreateGroupModal(false) }) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = palette.textPrimary)
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = "" },
                    singleLine = true,
                    label = { Text("Group name") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("create_group_name_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    minLines = 2,
                    label = { Text("Description (optional)") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Select Members", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.textMuted)
                LazyColumn(modifier = Modifier.heightIn(max = 200.dp)) {
                    items(uiState.contacts, key = { it.id }) { contact ->
                        val checked = selectedIds.contains(contact.user.id)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    if (checked) selectedIds.remove(contact.user.id)
                                    else selectedIds.add(contact.user.id)
                                }
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    if (isChecked) {
                                        if (!selectedIds.contains(contact.user.id)) selectedIds.add(contact.user.id)
                                    } else {
                                        selectedIds.remove(contact.user.id)
                                    }
                                }
                            )
                            DearAvatar(user = contact.user, size = 34.dp)
                            Column {
                                Text(contact.user.displayName, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = palette.textPrimary)
                                Text("@${contact.user.username}", fontSize = 11.5.sp, color = palette.textSecondary)
                            }
                        }
                    }
                }
                if (errorMsg.isNotEmpty()) {
                    Text(errorMsg, color = palette.danger, fontSize = 12.5.sp)
                }
                Button(
                    onClick = {
                        if (name.trim().length < 2) {
                            errorMsg = "Group name must be at least 2 characters."
                        } else {
                            viewModel.createGroup(name.trim(), description.trim(), selectedIds.toList())
                        }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.glassBtnBg, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("create_group_submit_button")
                ) {
                    Text("Create Group", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun EditGroupDialog(
    group: GroupModel,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    val palette = LocalDearColors.current
    var name by remember(group.id) { mutableStateOf(group.name) }
    var description by remember(group.id) { mutableStateOf(group.description) }
    var errorMsg by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.bgSurface,
            border = androidx.compose.foundation.BorderStroke(1.dp, palette.glassBorder),
            modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Edit Group", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = "" },
                    singleLine = true,
                    label = { Text("Group name") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    minLines = 2,
                    label = { Text("Description") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg.isNotEmpty()) {
                    Text(errorMsg, color = palette.danger, fontSize = 12.5.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onDismiss, shape = CircleShape, modifier = Modifier.weight(1f)) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            if (name.trim().length < 2) errorMsg = "Group name must be at least 2 characters."
                            else onSave(name.trim(), description.trim())
                        },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }
}

@Composable
private fun AddGroupMemberDialog(
    group: GroupModel,
    uiState: DearUiState,
    viewModel: DearViewModel
) {
    val palette = LocalDearColors.current
    val candidates = uiState.contacts.filter { !group.memberIds.contains(it.user.id) }

    Dialog(onDismissRequest = { viewModel.setAddMemberGroupTarget(null) }) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.bgSurface,
            border = androidx.compose.foundation.BorderStroke(1.dp, palette.glassBorder),
            modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Add Member", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                    IconButton(onClick = { viewModel.setAddMemberGroupTarget(null) }) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = palette.textPrimary)
                    }
                }
                if (candidates.isEmpty()) {
                    Text("All of your contacts are already in ${group.name}.", color = palette.textSecondary, fontSize = 13.5.sp)
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                        items(candidates, key = { it.id }) { contact ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { viewModel.addMemberToGroup(group.id, contact.user.id) }
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                DearAvatar(user = contact.user, size = 38.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(contact.user.displayName, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                                    Text("@${contact.user.username}", fontSize = 12.sp, color = palette.textSecondary)
                                }
                                Text("Add", color = palette.statusGreen, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResetDbConfirmDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val palette = LocalDearColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.bgSurface,
        title = { Text("Reset Local Database?", color = palette.textPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Text(
                "This erases all custom messages, statuses, media attachments, and contacts, restoring the starter demo environment.",
                color = palette.textSecondary
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = palette.danger, contentColor = Color.White),
                modifier = Modifier.testTag("confirm_reset_db_button")
            ) {
                Text("Reset Data")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel", color = palette.textPrimary)
            }
        }
    )
}

@Composable
private fun ImageLightboxDialog(
    lightbox: LightboxImageState,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler { onDismiss() }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xEB05070A))
                .clickable(onClick = onDismiss)
                .systemBarsPadding()
                .padding(20.dp)
        ) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(0x2EFFFFFF))
            ) {
                Icon(Icons.Default.Close, contentDescription = "Close lightbox", tint = Color.White)
            }

            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clickable(enabled = false) {},
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when {
                    !lightbox.uri.isNullOrBlank() -> {
                        AsyncImage(
                            model = lightbox.uri,
                            contentDescription = lightbox.title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 520.dp)
                                .clip(RoundedCornerShape(20.dp))
                        )
                    }
                    lightbox.isGroup -> {
                        Image(
                            painter = painterResource(id = R.drawable.img_default_group),
                            contentDescription = lightbox.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(220.dp).clip(CircleShape)
                        )
                    }
                    else -> {
                        Image(
                            painter = painterResource(id = R.drawable.img_default_avatar),
                            contentDescription = lightbox.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(220.dp).clip(CircleShape)
                        )
                    }
                }
                Text(lightbox.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                if (lightbox.subtitle.isNotEmpty()) {
                    Text(lightbox.subtitle, color = Color.White.copy(alpha = 0.72f), fontSize = 13.5.sp)
                }
            }
        }
    }
}

@Composable
private fun VideoPlayerDialog(
    videoUri: String,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler { onDismiss() }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xF205070A))
                .systemBarsPadding()
                .padding(16.dp)
        ) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(0x2EFFFFFF))
            ) {
                Icon(Icons.Default.Close, contentDescription = "Close video", tint = Color.White)
            }

            AndroidView(
                factory = { ctx ->
                    VideoView(ctx).apply {
                        val controller = MediaController(ctx)
                        controller.setAnchorView(this)
                        setMediaController(controller)
                        setVideoURI(Uri.parse(videoUri))
                        setOnPreparedListener { mp ->
                            mp.isLooping = false
                            start()
                        }
                    }
                },
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .clip(RoundedCornerShape(18.dp))
            )
        }
    }
}

@Composable
private fun StatusViewerDialog(
    userId: String,
    uiState: DearUiState,
    viewModel: DearViewModel
) {
    val palette = LocalDearColors.current
    val currentUser = uiState.currentUser ?: return
    val author = uiState.allUsers.firstOrNull { it.id == userId } ?: return
    val userStatuses = uiState.statuses.filter { it.userId == userId }
    val userMap = remember(uiState.allUsers) { uiState.allUsers.associateBy { it.id } }

    LaunchedEffect(userStatuses.size) {
        if (userStatuses.isEmpty()) {
            viewModel.openStatusViewer(null)
        }
    }
    if (userStatuses.isEmpty()) return

    var currentIndex by remember(userId) { mutableIntStateOf(0) }
    var showLikers by remember(userId) { mutableStateOf(false) }

    val safeIndex = currentIndex.coerceIn(0, userStatuses.lastIndex)
    val status = userStatuses[safeIndex]
    val likedByMe = status.likes.contains(currentUser.id)
    val isOwn = userId == currentUser.id

    Dialog(
        onDismissRequest = { viewModel.openStatusViewer(null) },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler {
            if (showLikers) showLikers = false else viewModel.openStatusViewer(null)
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xF507090D))
                .systemBarsPadding()
                .padding(16.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Segmented progress bars
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    userStatuses.forEachIndexed { idx, _ ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(
                                    if (idx <= safeIndex) Color.White
                                    else Color.White.copy(alpha = 0.28f)
                                )
                                .clickable { currentIndex = idx }
                        )
                    }
                }

                // Header
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        DearAvatar(user = author, size = 40.dp)
                        Column {
                            Text(author.displayName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(
                                "${formatListTime(status.createdAt)} · ${formatExpiryRemaining(status.expiresAt)}",
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 11.5.sp
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (isOwn) {
                            IconButton(onClick = { viewModel.deleteStatus(status.id) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete status", tint = palette.danger)
                            }
                        }
                        IconButton(onClick = { viewModel.openStatusViewer(null) }) {
                            Icon(Icons.Default.Close, contentDescription = "Close status", tint = Color.White)
                        }
                    }
                }

                // Content area
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                ) {
                    when (status.type) {
                        "photo" -> {
                            AsyncImage(
                                model = status.mediaUri,
                                contentDescription = status.text.ifEmpty { "Photo status" },
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize().background(Color.Black)
                            )
                            if (status.text.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .background(Color(0x99000000))
                                        .padding(16.dp)
                                ) {
                                    Text(status.text, color = Color.White, fontSize = 15.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                                }
                            }
                        }
                        "video" -> {
                            AndroidView(
                                factory = { ctx ->
                                    VideoView(ctx).apply {
                                        val controller = MediaController(ctx)
                                        controller.setAnchorView(this)
                                        setMediaController(controller)
                                        status.mediaUri?.let { setVideoURI(Uri.parse(it)) }
                                        setOnPreparedListener { it.start() }
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                            if (status.text.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .background(Color(0x99000000))
                                        .padding(16.dp)
                                ) {
                                    Text(status.text, color = Color.White, fontSize = 15.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                                }
                            }
                        }
                        else -> {
                            val colors = STATUS_GRADIENTS[status.bgGradientIndex.coerceIn(0, STATUS_GRADIENTS.lastIndex)]
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Brush.linearGradient(colors))
                                    .padding(28.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = status.text,
                                    color = Color.White,
                                    fontSize = 24.sp,
                                    lineHeight = 32.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    if (userStatuses.size > 1) {
                        IconButton(
                            onClick = { if (safeIndex > 0) currentIndex = safeIndex - 1 },
                            enabled = safeIndex > 0,
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(8.dp)
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(0x4D000000))
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous", tint = Color.White)
                        }
                        IconButton(
                            onClick = { if (safeIndex < userStatuses.lastIndex) currentIndex = safeIndex + 1 },
                            enabled = safeIndex < userStatuses.lastIndex,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(8.dp)
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(0x4D000000))
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next", tint = Color.White)
                        }
                    }
                }

                // Bottom actions
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { viewModel.toggleStatusLike(status.id) },
                            shape = CircleShape,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = if (likedByMe) Color(0xFFFF6B81) else Color.White
                            ),
                            modifier = Modifier.testTag("status_like_button")
                        ) {
                            Icon(
                                imageVector = if (likedByMe) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "Like status",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("${status.likes.size}")
                        }

                        if (status.likes.isNotEmpty()) {
                            TextButton(onClick = { showLikers = !showLikers }) {
                                Text("Who liked", color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
                            }
                        }
                    }

                    if (!isOwn) {
                        Button(
                            onClick = {
                                viewModel.openStatusViewer(null)
                                viewModel.openDirectChatWith(userId)
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0x2EFFFFFF),
                                contentColor = Color.White
                            )
                        ) {
                            Text("Reply in chat", fontSize = 13.sp)
                        }
                    }
                }
            }

            if (showLikers) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x99000000))
                        .clickable { showLikers = false },
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = palette.bgSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = false) {}
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Liked by (${status.likes.size})", fontWeight = FontWeight.Bold, color = palette.textPrimary)
                                IconButton(onClick = { showLikers = false }) {
                                    Icon(Icons.Default.Close, contentDescription = "Close", tint = palette.textPrimary)
                                }
                            }
                            status.likes.forEach { uid ->
                                val liker = userMap[uid]
                                if (liker != null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        DearAvatar(user = liker, size = 36.dp)
                                        Column {
                                            Text(liker.displayName, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                                            Text("@${liker.username}", fontSize = 12.sp, color = palette.textSecondary)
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
}
