package com.gyan.max

import android.app.Application
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gyan.max.data.MaxMode
import com.gyan.max.ui.MaxViewModel
import com.gyan.max.ui.screens.ChatScreen
import com.gyan.max.ui.screens.SettingsScreen
import com.gyan.max.ui.screens.VoiceScreen
import com.gyan.max.ui.theme.MaxTheme
import com.gyan.max.ui.theme.maxPalette
import kotlinx.coroutines.launch

/** App destinations. */
sealed interface MaxRoute {
    data object Chat : MaxRoute
    data object Voice : MaxRoute
    data object Settings : MaxRoute
}

class MaxViewModelFactory(private val app: Application) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MaxViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MaxViewModel(app) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val app = applicationContext as Application
            val viewModel: MaxViewModel = viewModel(factory = MaxViewModelFactory(app))
            val state by viewModel.state.collectAsState()
            MaxTheme(themeMode = state.themeMode) {
                MaxRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun MaxRoot(viewModel: MaxViewModel) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsState()
    val palette = maxPalette(state.themeMode)

    var route by remember { mutableStateOf<MaxRoute>(MaxRoute.Chat) }
    var mode by remember { mutableStateOf(MaxMode.CHAT) }
    var activeSessionId by remember { mutableStateOf<String?>(null) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val activeSession = state.chats.firstOrNull { it.id == activeSessionId }

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }
    BackHandler(enabled = route != MaxRoute.Chat && !drawerState.isOpen) {
        route = MaxRoute.Chat
    }

    // Reply-ready alert: when a long reply finishes while the user is on
    // another screen, say so (only when the setting is on).
    var wasGenerating by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(state.generatingSessionId) {
        val previous = wasGenerating
        val now = state.generatingSessionId
        if (previous != null && now == null && route != MaxRoute.Chat && state.replyAlerts) {
            Toast.makeText(context, "Max ka jawab ready hai", Toast.LENGTH_SHORT).show()
        }
        wasGenerating = now
    }

    /** Returns the active chat id, creating a chat first when there is none. */
    fun ensureSessionId(): String {
        val existing = activeSessionId
        if (existing != null) return existing
        val id = viewModel.newChat()
        activeSessionId = id
        return id
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = palette.surface,
                drawerContentColor = palette.text
            ) {
                MaxDrawer(
                    state = state,
                    activeSessionId = activeSessionId,
                    onNewChat = {
                        activeSessionId = viewModel.newChat()
                        route = MaxRoute.Chat
                        scope.launch { drawerState.close() }
                    },
                    onOpenChat = { id ->
                        activeSessionId = id
                        route = MaxRoute.Chat
                        scope.launch { drawerState.close() }
                    },
                    onDeleteChat = { id ->
                        viewModel.deleteChat(id)
                        if (activeSessionId == id) activeSessionId = null
                    },
                    onOpenVoice = {
                        route = MaxRoute.Voice
                        scope.launch { drawerState.close() }
                    },
                    onOpenSettings = {
                        route = MaxRoute.Settings
                        scope.launch { drawerState.close() }
                    },
                    onCloseDrawer = { scope.launch { drawerState.close() } }
                )
            }
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.background)
        ) {
            when (route) {
                MaxRoute.Chat -> ChatScreen(
                    session = activeSession,
                    state = state,
                    mode = mode,
                    onModeChange = { mode = it },
                    onOpenDrawer = { scope.launch { drawerState.open() } },
                    onOpenVoice = { route = MaxRoute.Voice },
                    onSend = { text ->
                        viewModel.sendMessage(
                            ensureSessionId(),
                            text,
                            workMode = mode == MaxMode.WORK
                        )
                    },
                    onRegenerate = {
                        activeSessionId?.let {
                            viewModel.regenerate(it, workMode = mode == MaxMode.WORK)
                        }
                    },
                    onModelChange = { modelId ->
                        val id = activeSessionId
                        if (id != null) {
                            viewModel.setChatModel(id, modelId)
                        } else {
                            viewModel.setDefaultModel(modelId)
                        }
                    }
                )

                MaxRoute.Voice -> VoiceScreen(
                    session = activeSession,
                    state = state,
                    onHeard = { text ->
                        viewModel.sendMessage(
                            ensureSessionId(),
                            text,
                            workMode = mode == MaxMode.WORK
                        )
                    },
                    onSendText = { text ->
                        viewModel.sendMessage(
                            ensureSessionId(),
                            text,
                            workMode = mode == MaxMode.WORK
                        )
                    },
                    onClose = { route = MaxRoute.Chat }
                )

                MaxRoute.Settings -> SettingsScreen(
                    state = state,
                    viewModel = viewModel,
                    onBack = { route = MaxRoute.Chat }
                )
            }
        }
    }
}

@Composable
private fun MaxDrawer(
    state: com.gyan.max.ui.MaxUiState,
    activeSessionId: String?,
    onNewChat: () -> Unit,
    onOpenChat: (String) -> Unit,
    onDeleteChat: (String) -> Unit,
    onOpenVoice: () -> Unit,
    onOpenSettings: () -> Unit,
    onCloseDrawer: () -> Unit
) {
    val palette = maxPalette(state.themeMode)
    var query by remember { mutableStateOf("") }
    val visibleChats = state.chats.filter {
        query.isBlank() || it.title.contains(query, ignoreCase = true)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.surface)
            .padding(horizontal = 12.dp, vertical = 16.dp)
    ) {
        // Brand row.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.accent),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "M",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Max",
                    color = palette.text,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "AI Assistant",
                    color = palette.muted,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            IconButton(onClick = onCloseDrawer) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Close menu",
                    tint = palette.muted
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // New chat.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(palette.accent)
                .clickable(onClick = onNewChat)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "New chat",
                color = Color.White,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(10.dp))

        // Search chats.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(palette.surface2)
                .border(1.dp, palette.line, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = palette.muted,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            BasicTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                textStyle = TextStyle(color = palette.text, fontSize = 14.sp),
                decorationBox = { innerTextField ->
                    if (query.isEmpty()) {
                        Text(
                            text = "Search chats",
                            color = palette.muted,
                            fontSize = 14.sp
                        )
                    }
                    innerTextField()
                }
            )
        }

        Spacer(Modifier.height(14.dp))
        Text(
            text = "Recent",
            color = palette.muted,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.2.sp,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
        )

        // Chat list.
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (visibleChats.isEmpty()) {
                item {
                    Text(
                        text = if (query.isBlank()) {
                            "Abhi koi chat nahi hai"
                        } else {
                            "Koi chat nahi mili"
                        },
                        color = palette.muted,
                        fontSize = 13.5.sp,
                        modifier = Modifier.padding(start = 4.dp, top = 6.dp)
                    )
                }
            }
            items(visibleChats, key = { it.id }) { chat ->
                val selected = chat.id == activeSessionId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) palette.surface2 else Color.Transparent)
                        .clickable { onOpenChat(chat.id) }
                        .padding(horizontal = 10.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.ChatBubbleOutline,
                        contentDescription = null,
                        tint = if (selected) palette.accent else palette.muted,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = chat.title,
                        color = palette.text,
                        fontSize = 14.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { onDeleteChat(chat.id) },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Delete chat",
                            tint = palette.muted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // Bottom: Live voice, Settings, profile.
        Spacer(Modifier.height(8.dp))
        DrawerAction(
            icon = Icons.Filled.GraphicEq,
            label = "Live voice",
            palette = palette,
            onClick = onOpenVoice
        )
        DrawerAction(
            icon = Icons.Filled.Settings,
            label = "Settings",
            palette = palette,
            onClick = onOpenSettings
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(palette.accent),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = (state.userName.firstOrNull() ?: "G").toString().uppercase(),
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = state.userName.ifBlank { "Gyan" },
                    color = palette.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Free plan",
                    color = palette.muted,
                    fontSize = 11.5.sp
                )
            }
        }
    }
}

@Composable
private fun DrawerAction(
    icon: ImageVector,
    label: String,
    palette: com.gyan.max.ui.theme.MaxPalette,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.muted,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            color = palette.text,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
