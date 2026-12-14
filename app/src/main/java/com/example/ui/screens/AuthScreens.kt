package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.UsernameAvailabilityState
import com.example.ui.theme.LocalDearColors
import com.example.ui.viewmodel.AuthScreen
import com.example.ui.viewmodel.DearUiState
import com.example.ui.viewmodel.DearViewModel
import com.example.util.MediaStorageHelper
import kotlinx.coroutines.launch

@Composable
fun AuthFlowScreen(
    uiState: DearUiState,
    viewModel: DearViewModel
) {
    val palette = LocalDearColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    if (uiState.authScreen != AuthScreen.LOGIN) {
        BackHandler {
            val prev = if (uiState.authScreen == AuthScreen.PROFILE_SETUP) AuthScreen.REGISTER else AuthScreen.LOGIN
            viewModel.switchAuthScreen(prev)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Atmospheric full-bleed background + dark obsidian scrim
        Image(
            painter = painterResource(id = R.drawable.img_auth_bg),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0x14000000),
                        0.44f to Color(0x5C000000),
                        0.70f to Color(0xE0000000),
                        1.0f to Color(0xFF000000)
                    )
                )
        )

        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (uiState.authScreen != AuthScreen.LOGIN) {
                IconButton(
                    onClick = {
                        val prev = if (uiState.authScreen == AuthScreen.PROFILE_SETUP) AuthScreen.REGISTER else AuthScreen.LOGIN
                        viewModel.switchAuthScreen(prev)
                    },
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color(0x2BFFFFFF))
                        .border(1.dp, Color(0x3DFFFFFF), CircleShape)
                        .testTag("auth_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0x70080C12))
                        .border(1.dp, Color(0x2EFFFFFF), CircleShape)
                        .padding(start = 8.dp, end = 13.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(Color(0xFFE85550), Color(0xFFF59E0B)))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("D", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Text(
                        text = "DEAR",
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
            }

            if (!uiState.isOnline) {
                Surface(
                    shape = CircleShape,
                    color = Color(0x70080C12),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x2EFFFFFF))
                ) {
                    Text(
                        text = "Offline",
                        color = Color(0xFFFDE68A),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Bottom-anchored Auth Form
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.Bottom,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(90.dp))

            Column(
                modifier = Modifier.widthIn(max = 410.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (uiState.authScreen) {
                    AuthScreen.LOGIN -> {
                        var identifier by remember { mutableStateOf("") }
                        var password by remember { mutableStateOf("") }
                        var showPw by remember { mutableStateOf(false) }

                        Text(
                            text = "Welcome back",
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "A little closer, wherever you are.",
                            fontSize = 13.5.sp,
                            color = Color.White.copy(alpha = 0.72f),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(22.dp))

                        AuthAlerts(uiState.authError, uiState.authNotice)

                        DarkGlassTextField(
                            value = identifier,
                            onValueChange = { identifier = it },
                            placeholder = "Email address or @username",
                            leadingIcon = Icons.Outlined.Email,
                            keyboardType = KeyboardType.Email,
                            modifier = Modifier.testTag("login_identifier_input")
                        )
                        Spacer(modifier = Modifier.height(13.dp))
                        DarkGlassTextField(
                            value = password,
                            onValueChange = { password = it },
                            placeholder = "Password",
                            leadingIcon = Icons.Outlined.Lock,
                            isPassword = true,
                            passwordVisible = showPw,
                            onTogglePassword = { showPw = !showPw },
                            modifier = Modifier.testTag("login_password_input")
                        )

                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                            TextButton(
                                onClick = { viewModel.switchAuthScreen(AuthScreen.FORGOT) },
                                modifier = Modifier.testTag("forgot_password_button")
                            ) {
                                Text(
                                    text = "Forgot password?",
                                    fontSize = 12.5.sp,
                                    color = Color.White.copy(alpha = 0.75f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        CoralGradientButton(
                            text = "Continue with Email",
                            onClick = { viewModel.login(identifier, password) },
                            modifier = Modifier.testTag("login_submit_button")
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        DarkGlassButton(
                            text = "Continue as Demo (Elena Brooks)",
                            onClick = { viewModel.loginAsDemo() },
                            modifier = Modifier.testTag("demo_signin_button")
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Don’t have an account?",
                                fontSize = 13.5.sp,
                                color = Color.White.copy(alpha = 0.68f)
                            )
                            TextButton(
                                onClick = { viewModel.switchAuthScreen(AuthScreen.REGISTER) },
                                modifier = Modifier.testTag("switch_register_button")
                            ) {
                                Text(
                                    text = "Sign Up",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.accentCoral
                                )
                            }
                        }
                    }

                    AuthScreen.REGISTER -> {
                        var email by remember { mutableStateOf(uiState.pendingRegEmail) }
                        var password by remember { mutableStateOf("") }
                        var confirm by remember { mutableStateOf("") }
                        var showPw by remember { mutableStateOf(false) }

                        Text(
                            text = "Create account",
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Step 1 of 2 — Local private credentials",
                            fontSize = 13.5.sp,
                            color = Color.White.copy(alpha = 0.72f),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(22.dp))

                        AuthAlerts(uiState.authError, "")

                        DarkGlassTextField(
                            value = email,
                            onValueChange = { email = it },
                            placeholder = "Email address",
                            leadingIcon = Icons.Outlined.Email,
                            keyboardType = KeyboardType.Email,
                            modifier = Modifier.testTag("register_email_input")
                        )
                        Spacer(modifier = Modifier.height(13.dp))
                        DarkGlassTextField(
                            value = password,
                            onValueChange = { password = it },
                            placeholder = "Password (min 6 characters)",
                            leadingIcon = Icons.Outlined.Lock,
                            isPassword = true,
                            passwordVisible = showPw,
                            onTogglePassword = { showPw = !showPw },
                            modifier = Modifier.testTag("register_password_input")
                        )
                        Spacer(modifier = Modifier.height(13.dp))
                        DarkGlassTextField(
                            value = confirm,
                            onValueChange = { confirm = it },
                            placeholder = "Confirm password",
                            leadingIcon = Icons.Outlined.Lock,
                            isPassword = true,
                            passwordVisible = showPw,
                            modifier = Modifier.testTag("register_confirm_input")
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        CoralGradientButton(
                            text = "Continue to Profile",
                            onClick = { viewModel.submitRegisterStep1(email, password, confirm) },
                            modifier = Modifier.testTag("register_continue_button")
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Already have an account?",
                                fontSize = 13.5.sp,
                                color = Color.White.copy(alpha = 0.68f)
                            )
                            TextButton(onClick = { viewModel.switchAuthScreen(AuthScreen.LOGIN) }) {
                                Text("Sign In", color = palette.accentCoral, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    AuthScreen.PROFILE_SETUP -> {
                        var displayName by remember { mutableStateOf("") }
                        var username by remember { mutableStateOf("") }
                        var bio by remember { mutableStateOf("") }
                        var uploadedAvatarUri by remember { mutableStateOf<String?>(null) }

                        val photoPicker = rememberLauncherForActivityResult(
                            contract = ActivityResultContracts.PickVisualMedia()
                        ) { uri: Uri? ->
                            if (uri != null) {
                                scope.launch {
                                    runCatching { MediaStorageHelper.saveResizedAvatar(context, uri) }
                                        .onSuccess { uploadedAvatarUri = it }
                                }
                            }
                        }

                        Text(
                            text = "Your profile",
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Step 2 of 2 — Pick your photo, name & unique username",
                            fontSize = 13.5.sp,
                            color = Color.White.copy(alpha = 0.72f),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(18.dp))

                        AuthAlerts(uiState.authError, "")

                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(Color(0x1FFFFFFF))
                                .clickable {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (uploadedAvatarUri != null) {
                                AsyncImage(
                                    model = uploadedAvatarUri,
                                    contentDescription = "Selected profile photo",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.img_default_avatar),
                                    contentDescription = "Default avatar",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = CircleShape,
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x2EFFFFFF)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color(0x14FFFFFF),
                                contentColor = Color.White
                            ),
                            modifier = Modifier.testTag("profile_setup_upload_button")
                        ) {
                            Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Upload photo", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        DarkGlassTextField(
                            value = displayName,
                            onValueChange = { displayName = it },
                            placeholder = "Display name (e.g. Hannah Reed)",
                            leadingIcon = Icons.Outlined.Person,
                            modifier = Modifier.testTag("profile_setup_name_input")
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        DarkGlassTextField(
                            value = username,
                            onValueChange = {
                                username = it
                                viewModel.checkUsernameLive(it)
                            },
                            placeholder = "@username",
                            leadingIcon = null,
                            modifier = Modifier.testTag("profile_setup_username_input")
                        )
                        if (uiState.usernameCheck.message.isNotEmpty()) {
                            val hintColor = when (uiState.usernameCheck.state) {
                                UsernameAvailabilityState.AVAILABLE -> Color(0xFF34D399)
                                UsernameAvailabilityState.INVALID -> Color(0xFFFBBF24)
                                UsernameAvailabilityState.UNAVAILABLE -> Color(0xFFFF8A8A)
                                UsernameAvailabilityState.EMPTY -> Color.Transparent
                            }
                            Text(
                                text = uiState.usernameCheck.message,
                                color = hintColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 6.dp, top = 5.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        DarkGlassTextField(
                            value = bio,
                            onValueChange = { bio = it },
                            placeholder = "Short bio (optional)",
                            leadingIcon = null,
                            modifier = Modifier.testTag("profile_setup_bio_input")
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        CoralGradientButton(
                            text = "Enter DEAR",
                            onClick = {
                                viewModel.submitProfileSetup(displayName, username, bio, uploadedAvatarUri)
                            },
                            modifier = Modifier.testTag("profile_setup_submit_button")
                        )
                    }

                    AuthScreen.FORGOT -> {
                        var email by remember { mutableStateOf("") }
                        var newPassword by remember { mutableStateOf("") }

                        Text(
                            text = "Reset password",
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Updates your local credentials on this device",
                            fontSize = 13.5.sp,
                            color = Color.White.copy(alpha = 0.72f),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(22.dp))

                        AuthAlerts(uiState.authError, uiState.authNotice)

                        DarkGlassTextField(
                            value = email,
                            onValueChange = { email = it },
                            placeholder = "Account email",
                            leadingIcon = Icons.Outlined.Email,
                            keyboardType = KeyboardType.Email,
                            modifier = Modifier.testTag("forgot_email_input")
                        )
                        Spacer(modifier = Modifier.height(13.dp))
                        DarkGlassTextField(
                            value = newPassword,
                            onValueChange = { newPassword = it },
                            placeholder = "New password (min 6 characters)",
                            leadingIcon = Icons.Outlined.Lock,
                            isPassword = true,
                            passwordVisible = false,
                            modifier = Modifier.testTag("forgot_password_input")
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        CoralGradientButton(
                            text = "Update Local Password",
                            onClick = { viewModel.resetPasswordLocal(email, newPassword) },
                            modifier = Modifier.testTag("forgot_submit_button")
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Remembered it?", fontSize = 13.5.sp, color = Color.White.copy(alpha = 0.68f))
                            TextButton(onClick = { viewModel.switchAuthScreen(AuthScreen.LOGIN) }) {
                                Text("Sign In", color = palette.accentCoral, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthAlerts(error: String, notice: String) {
    if (error.isNotEmpty()) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0x2EF06262),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x59F06262)),
            modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)
        ) {
            Text(
                text = error,
                color = Color(0xFFFF9494),
                fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }
    if (notice.isNotEmpty()) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0x1FFFFFFF),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x38FFFFFF)),
            modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)
        ) {
            Text(
                text = notice,
                color = Color(0xFFF4F6FA),
                fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun DarkGlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    leadingIcon: ImageVector?,
    keyboardType: KeyboardType = KeyboardType.Text,
    isPassword: Boolean = false,
    passwordVisible: Boolean = true,
    onTogglePassword: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        placeholder = { Text(placeholder, color = Color.White.copy(alpha = 0.48f)) },
        leadingIcon = leadingIcon?.let {
            { Icon(it, contentDescription = null, tint = Color.White.copy(alpha = 0.54f)) }
        },
        trailingIcon = if (isPassword && onTogglePassword != null) {
            {
                IconButton(onClick = onTogglePassword) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = "Toggle password visibility",
                        tint = Color.White.copy(alpha = 0.6f)
                    )
                }
            }
        } else null,
        visualTransformation = if (isPassword && !passwordVisible) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color(0xD6141820),
            unfocusedContainerColor = Color(0xAD0E1116),
            focusedBorderColor = Color.White.copy(alpha = 0.65f),
            unfocusedBorderColor = Color(0x29FFFFFF),
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            cursorColor = Color.White
        ),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
private fun CoralGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDearColors.current
    Button(
        onClick = onClick,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = Color.White
        ),
        contentPadding = PaddingValues(),
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(CircleShape)
            .background(palette.coralBrush)
    ) {
        Text(text = text, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun DarkGlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        shape = CircleShape,
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x2EFFFFFF)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Color(0x14FFFFFF),
            contentColor = Color(0xFFF4F6FA)
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
    ) {
        Text(text = text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}
