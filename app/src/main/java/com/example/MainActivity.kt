package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.*
import com.example.ui.theme.DearTheme
import com.example.ui.theme.LocalDearColors
import com.example.ui.viewmodel.*
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: DearViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            var toastMessage by remember { mutableStateOf<String?>(null) }
            LaunchedEffect(Unit) {
                viewModel.toasts.collect { msg ->
                    toastMessage = msg
                }
            }
            LaunchedEffect(toastMessage) {
                if (toastMessage != null) {
                    delay(2800)
                    toastMessage = null
                }
            }

            DearTheme(darkTheme = uiState.prefs.theme == "dark") {
                Box(modifier = Modifier.fillMaxSize()) {
                    when {
                        !uiState.isBootstrapped -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color(0xFF060709)),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = Color.White)
                            }
                        }

                        uiState.currentUser == null -> {
                            AuthFlowScreen(uiState = uiState, viewModel = viewModel)
                        }

                        else -> {
                            DearWorkspace(
                                uiState = uiState,
                                viewModel = viewModel,
                                onToast = { toastMessage = it }
                            )
                            AllModalsAndOverlays(uiState = uiState, viewModel = viewModel)
                        }
                    }

                    // Floating pill toast overlay
                    AnimatedVisibility(
                        visible = toastMessage != null,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .padding(top = 12.dp, start = 20.dp, end = 20.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xEB181B23),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x38FFFFFF)),
                            shadowElevation = 10.dp
                        ) {
                            Text(
                                text = toastMessage ?: "",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DearWorkspace(
    uiState: DearUiState,
    viewModel: DearViewModel,
    onToast: (String) -> Unit
) {
    val palette = LocalDearColors.current

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bgApp)
    ) {
        val isWide = maxWidth >= 720.dp
        if (isWide) {
            Row(modifier = Modifier.fillMaxSize()) {
                SidebarPane(
                    uiState = uiState,
                    viewModel = viewModel,
                    modifier = Modifier.width(350.dp).fillMaxHeight()
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(palette.border)
                )
                MainDetailContent(
                    uiState = uiState,
                    viewModel = viewModel,
                    showBackButton = false,
                    onToast = onToast,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                if (uiState.detailsOpen &&
                    uiState.activeTab == MainTab.CHATS &&
                    uiState.activeConversationId != null
                ) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(palette.border)
                    )
                    DetailsPaneOverlay(
                        uiState = uiState,
                        viewModel = viewModel,
                        modifier = Modifier.width(310.dp).fillMaxHeight()
                    )
                }
            }
        } else {
            if (uiState.mobileView == MobileView.LIST) {
                SidebarPane(
                    uiState = uiState,
                    viewModel = viewModel,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                BackHandler(enabled = uiState.activeTab == MainTab.CHATS) {
                    viewModel.backFromChatDetail()
                }
                Box(modifier = Modifier.fillMaxSize()) {
                    MainDetailContent(
                        uiState = uiState,
                        viewModel = viewModel,
                        showBackButton = true,
                        onToast = onToast,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (uiState.detailsOpen &&
                        uiState.activeTab == MainTab.CHATS &&
                        uiState.activeConversationId != null
                    ) {
                        DetailsPaneOverlay(
                            uiState = uiState,
                            viewModel = viewModel,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MainDetailContent(
    uiState: DearUiState,
    viewModel: DearViewModel,
    showBackButton: Boolean,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    when (uiState.activeTab) {
        MainTab.CONTACTS -> {
            ContactProfileScreen(
                uiState = uiState,
                viewModel = viewModel,
                modifier = modifier
            )
        }
        MainTab.PROFILE, MainTab.SETTINGS -> {
            SettingsScreen(
                uiState = uiState,
                viewModel = viewModel,
                showBackButton = showBackButton,
                modifier = modifier
            )
        }
        else -> {
            ChatDetailScreen(
                uiState = uiState,
                viewModel = viewModel,
                showBackButton = showBackButton,
                onToast = onToast,
                modifier = modifier
            )
        }
    }
}
