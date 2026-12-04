package com.gyan.max.ui.screens

import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gyan.max.data.ChatMessage
import com.gyan.max.data.ChatSession
import com.gyan.max.data.MaxMode
import com.gyan.max.data.dailyTip
import com.gyan.max.data.maxModelById
import com.gyan.max.ui.MaxUiState
import com.gyan.max.ui.components.ModelPickerSheet
import com.gyan.max.ui.components.TypingDots
import com.gyan.max.ui.theme.fontScale
import com.gyan.max.ui.theme.maxPalette
import java.util.Calendar

private data class ShortcutChip(
    val label: String,
    val tag: String,
    val icon: ImageVector,
    val prompt: String
)

private val SHORTCUTS = listOf(
    ShortcutChip(
        label = "Caption + hashtags likho",
        tag = "Reel",
        icon = Icons.Filled.Movie,
        prompt = "Ek funny Instagram reel ke liye caption aur hashtags likho — cartoon snake video ke liye"
    ),
    ShortcutChip(
        label = "Python ka 30-day roadmap",
        tag = "Learn",
        icon = Icons.Filled.School,
        prompt = "Mujhe Python seekhne ka 30 din ka simple roadmap banao"
    ),
    ShortcutChip(
        label = "Viral Shorts story idea",
        tag = "Idea",
        icon = Icons.Filled.Lightbulb,
        prompt = "Ek 60-second ki 'What if' story ka idea do jo Shorts pe viral ho sake"
    ),
    ShortcutChip(
        label = "Veg gym diet plan",
        tag = "Health",
        icon = Icons.Filled.FitnessCenter,
        prompt = "Veg gym diet plan banao — budget friendly, Indian khana"
    )
)

@Composable
fun ChatScreen(
    session: ChatSession?,
    state: MaxUiState,
    mode: MaxMode,
    onModeChange: (MaxMode) -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenVoice: () -> Unit,
    onSend: (String) -> Unit,
    onRegenerate: () -> Unit,
    onModelChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = maxPalette(state.themeMode)
    val scale = fontScale(state.fontSize)
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var input by remember { mutableStateOf("") }
    var showModelPicker by remember { mutableStateOf(false) }
    var copiedId by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()

    val messages = session?.messages ?: emptyList()
    val isGenerating = session != null && state.generatingSessionId == session.id
    val model = maxModelById(session?.modelId ?: state.defaultModelId)

    // File picker: the picked file's name is inserted into the composer so
    // the user can ask Max about it. Max cannot read file contents.
    val pickFile = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val name = context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) cursor.getString(index) else null
            } else {
                null
            }
        } ?: "file"
        input = if (input.isBlank()) "File: $name" else "$input File: $name"
        Toast.makeText(
            context,
            "File ka naam likh diya — Max file ke andar nahi dekh sakta",
            Toast.LENGTH_SHORT
        ).show()
    }

    // Auto-scroll to the newest message.
    LaunchedEffect(messages.size, isGenerating) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }
    // Clear the "Copied" label after a moment.
    LaunchedEffect(copiedId) {
        if (copiedId != null) {
            kotlinx.coroutines.delay(1500)
            copiedId = null
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .imePadding()
    ) {
        // ---- Top bar: menu + Chat/Work switch + model picker ----
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onOpenDrawer) {
                Icon(
                    imageVector = Icons.Filled.Menu,
                    contentDescription = "Open menu",
                    tint = palette.text
                )
            }
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.surface2)
                    .padding(3.dp)
            ) {
                listOf(MaxMode.CHAT to "Chat", MaxMode.WORK to "Work").forEach { (m, label) ->
                    val selected = mode == m
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (selected) palette.text else Color.Transparent)
                            .clickable { onModeChange(m) }
                            .padding(horizontal = 18.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (selected) palette.background else palette.muted,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .border(1.dp, palette.line, RoundedCornerShape(999.dp))
                    .clickable { showModelPicker = true }
                    .padding(horizontal = 13.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(palette.accent)
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = model.name,
                    color = palette.text,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = palette.muted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // ---- Thread ----
        if (messages.isEmpty() && !isGenerating) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = if (state.userName.isNotBlank()) {
                        "Namaste, ${state.userName}"
                    } else {
                        "Namaste"
                    },
                    color = palette.accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.4.sp
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Aaj Max se kya\nkarwana hai?",
                    color = palette.text,
                    fontSize = 32.sp,
                    lineHeight = 36.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Sawaal poochho, idea brainstorm karo, ya kaam ka draft banwao. Neeche ke shortcuts se ek tap mein shuru karo — ya seedha likh do.",
                    color = palette.muted,
                    fontSize = 15.sp,
                    lineHeight = 22.sp
                )
                if (state.dailyTips) {
                    Spacer(Modifier.height(16.dp))
                    val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.surface)
                            .border(1.dp, palette.line, RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = dailyTip(dayOfYear),
                            color = palette.text,
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp
                        )
                    }
                }
                Spacer(Modifier.height(22.dp))
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    SHORTCUTS.forEach { chip ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(999.dp))
                                .border(1.dp, palette.line, RoundedCornerShape(999.dp))
                                .background(palette.surface2)
                                .clickable { onSend(chip.prompt) }
                                .padding(horizontal = 15.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = chip.icon,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = chip.label,
                                color = palette.text,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = chip.tag,
                                color = palette.accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(messages, key = { it.id }) { message ->
                    val isLastAssistant = message.role == "assistant" &&
                        message.id == messages.lastOrNull { it.role == "assistant" }?.id
                    MessageBubble(
                        message = message,
                        palette = palette,
                        fontScale = scale,
                        showActions = isLastAssistant && !message.isError && !isGenerating,
                        copied = copiedId == message.id,
                        onCopy = {
                            clipboard.setText(AnnotatedString(message.text))
                            copiedId = message.id
                        },
                        onRegenerate = onRegenerate
                    )
                }
                if (isGenerating) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TypingDots(palette)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Max soch raha hai...",
                                color = palette.muted,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }

        // ---- Composer ----
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { pickFile.launch("*/*") }) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Attach file",
                    tint = palette.muted
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(palette.surface2)
                    .border(1.dp, palette.line, RoundedCornerShape(24.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                BasicTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = TextStyle(
                        color = palette.text,
                        fontSize = 15.5.sp
                    ),
                    cursorBrush = Brush.verticalGradient(
                        listOf(palette.accent, palette.accent)
                    ),
                    decorationBox = { innerTextField ->
                        if (input.isEmpty()) {
                            Text(
                                text = if (mode == MaxMode.WORK) {
                                    "Kaam batao — draft, plan, summary..."
                                } else {
                                    "Max se kuch bhi poochho..."
                                },
                                color = palette.muted,
                                fontSize = 15.5.sp
                            )
                        }
                        innerTextField()
                    }
                )
            }
            Spacer(Modifier.width(6.dp))
            IconButton(onClick = onOpenVoice) {
                Icon(
                    imageVector = Icons.Filled.Mic,
                    contentDescription = "Live voice",
                    tint = palette.accent
                )
            }
            val canSend = input.isNotBlank() && !isGenerating
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(if (canSend) palette.accent else palette.surface2)
                    .clickable(enabled = canSend) {
                        onSend(input)
                        input = ""
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.ArrowUpward,
                    contentDescription = "Send",
                    tint = if (canSend) Color.White else palette.muted,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Text(
            text = "Max galti kar sakta hai, important baatein check kar lein.",
            color = palette.muted,
            fontSize = 11.sp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }

    // Model picker bottom sheet.
    if (showModelPicker) {
        ModelPickerSheet(
            currentModelId = model.id,
            palette = palette,
            onPick = {
                onModelChange(it)
                showModelPicker = false
            },
            onDismiss = { showModelPicker = false }
        )
    }
}

@Composable
private fun MessageBubble(
    message: ChatMessage,
    palette: com.gyan.max.ui.theme.MaxPalette,
    fontScale: Float,
    showActions: Boolean,
    copied: Boolean,
    onCopy: () -> Unit,
    onRegenerate: () -> Unit
) {
    val isUser = message.role == "user"
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        if (!isUser) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.accent),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "M",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Spacer(Modifier.width(7.dp))
                Text(
                    text = "Max",
                    color = palette.muted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Spacer(Modifier.height(6.dp))
        }
        Box(
            modifier = Modifier
                .fillMaxWidth(if (isUser) 0.85f else 0.95f)
                .clip(
                    if (isUser) RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp)
                    else RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp)
                )
                .background(
                    if (isUser) palette.userBubble
                    else if (message.isError) palette.danger.copy(alpha = 0.14f)
                    else Color.Transparent
                )
                .then(
                    if (isUser || message.isError) {
                        Modifier.border(
                            1.dp,
                            if (message.isError) palette.danger.copy(alpha = 0.5f) else palette.line,
                            if (isUser) RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp)
                            else RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp)
                        )
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = 14.dp, vertical = 11.dp)
        ) {
            Text(
                text = message.text,
                color = if (message.isError) palette.danger else palette.text,
                fontSize = (15 * fontScale).sp,
                lineHeight = (21 * fontScale).sp
            )
        }
        // Copy + regenerate under the latest assistant reply.
        AnimatedVisibility(
            visible = showActions,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 }
        ) {
            Row(
                modifier = Modifier.padding(top = 6.dp, start = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(
                    modifier = Modifier.clickable(onClick = onCopy),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = null,
                        tint = palette.muted,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (copied) "Copied" else "Copy",
                        color = palette.muted,
                        fontSize = 12.sp
                    )
                }
                Row(
                    modifier = Modifier.clickable(onClick = onRegenerate),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        tint = palette.muted,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(text = "Regenerate", color = palette.muted, fontSize = 12.sp)
                }
            }
        }
    }
}
