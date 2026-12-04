package com.gyan.max.ui.screens

import android.content.Intent
import android.widget.Toast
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gyan.max.data.VoiceSpeaker
import com.gyan.max.ui.MaxUiState
import com.gyan.max.ui.MaxViewModel
import com.gyan.max.ui.components.SectionHeader
import com.gyan.max.ui.components.SegmentedControl
import com.gyan.max.ui.components.SettingRow
import com.gyan.max.ui.theme.maxPalette
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    state: MaxUiState,
    viewModel: MaxViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = maxPalette(state.themeMode)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scroll = rememberScrollState()

    var showEditName by remember { mutableStateOf(false) }
    var showVoicePicker by remember { mutableStateOf(false) }
    var showClearAll by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(false) }
    var showTerms by remember { mutableStateOf(false) }

    // TTS engine, only to list the voices installed on this phone.
    val speaker = remember { VoiceSpeaker(context) }
    DisposableEffect(speaker) {
        onDispose { speaker.shutdown() }
    }
    val voiceNames by speaker.voiceNames.collectAsState()
    var rateDraft by remember { mutableFloatStateOf(state.speechRate) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        // ---- Header ----
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = palette.text
                )
            }
            Text(
                text = "Settings",
                color = palette.text,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // ---- Account ----
            SectionHeader(text = "Account", palette = palette)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.line, RoundedCornerShape(18.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(palette.accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = (state.userName.firstOrNull() ?: "G").toString().uppercase(),
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.userName.ifBlank { "Gyan" },
                            color = palette.text,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Free plan",
                            color = palette.muted,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
                SettingRow(
                    icon = Icons.Filled.Edit,
                    title = "Edit profile",
                    subtitle = "Apna naam badlo",
                    palette = palette,
                    onClick = { showEditName = true },
                    trailing = {
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = palette.muted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                )
                SettingRow(
                    icon = Icons.Filled.Person,
                    title = "Account ki zaroorat nahi",
                    subtitle = "Chats sirf is phone mein save hoti hain, koi login nahi",
                    palette = palette
                )
            }

            Spacer(Modifier.height(26.dp))

            // ---- Appearance ----
            SectionHeader(text = "Appearance", palette = palette)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.line, RoundedCornerShape(18.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Theme",
                            color = palette.text,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Black minimal default hai",
                            color = palette.muted,
                            fontSize = 12.5.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    SegmentedControl(
                        options = listOf("Black", "Dark", "Light"),
                        selected = when (state.themeMode) {
                            "dark" -> "Dark"
                            "light" -> "Light"
                            else -> "Black"
                        },
                        onSelect = { label ->
                            viewModel.setThemeMode(
                                when (label) {
                                    "Dark" -> "dark"
                                    "Light" -> "light"
                                    else -> "black"
                                }
                            )
                        },
                        palette = palette
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.TextFields,
                        contentDescription = null,
                        tint = palette.muted,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Font size",
                            color = palette.text,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Chat ke messages ka size",
                            color = palette.muted,
                            fontSize = 12.5.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    SegmentedControl(
                        options = listOf("Small", "Normal", "Large"),
                        selected = when (state.fontSize) {
                            "small" -> "Small"
                            "large" -> "Large"
                            else -> "Normal"
                        },
                        onSelect = { label ->
                            viewModel.setFontSize(
                                when (label) {
                                    "Small" -> "small"
                                    "Large" -> "large"
                                    else -> "normal"
                                }
                            )
                        },
                        palette = palette
                    )
                }
            }

            Spacer(Modifier.height(26.dp))

            // ---- Voice ----
            SectionHeader(text = "Voice", palette = palette)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.line, RoundedCornerShape(18.dp))
            ) {
                SettingRow(
                    icon = Icons.Filled.RecordVoiceOver,
                    title = "Voice replies",
                    subtitle = "Live mode mein Max bolkar jawab de",
                    palette = palette,
                    trailing = {
                        Switch(
                            checked = state.voiceReplies,
                            onCheckedChange = { viewModel.setVoiceReplies(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = palette.accent
                            )
                        )
                    }
                )
                SettingRow(
                    icon = Icons.Filled.Person,
                    title = "Voice choice",
                    subtitle = state.voiceName ?: "System default",
                    palette = palette,
                    onClick = { showVoicePicker = true },
                    trailing = {
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = palette.muted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Speed,
                        contentDescription = null,
                        tint = palette.muted,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Bolne ki speed",
                            color = palette.text,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Slider(
                            value = rateDraft,
                            onValueChange = { rateDraft = it },
                            onValueChangeFinished = { viewModel.setSpeechRate(rateDraft) },
                            valueRange = 0.5f..1.5f,
                            steps = 9
                        )
                    }
                    Text(
                        text = String.format("%.1fx", rateDraft),
                        color = palette.muted,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(Modifier.height(26.dp))

            // ---- Notifications ----
            SectionHeader(text = "Notifications", palette = palette)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.line, RoundedCornerShape(18.dp))
            ) {
                SettingRow(
                    icon = Icons.Filled.Notifications,
                    title = "Reply ready alerts",
                    subtitle = "Lamba jawab ban jaye to batao",
                    palette = palette,
                    trailing = {
                        Switch(
                            checked = state.replyAlerts,
                            onCheckedChange = { viewModel.setReplyAlerts(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = palette.accent
                            )
                        )
                    }
                )
                SettingRow(
                    icon = Icons.Filled.Lightbulb,
                    title = "Daily tips",
                    subtitle = "Home screen par roz ek naya Max trick",
                    palette = palette,
                    trailing = {
                        Switch(
                            checked = state.dailyTips,
                            onCheckedChange = { viewModel.setDailyTips(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = palette.accent
                            )
                        )
                    }
                )
            }

            Spacer(Modifier.height(26.dp))

            // ---- Data & privacy ----
            SectionHeader(text = "Data and privacy", palette = palette)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.line, RoundedCornerShape(18.dp))
            ) {
                SettingRow(
                    icon = Icons.Filled.History,
                    title = "Pehli wali baatein bhi bhejo",
                    subtitle = "On hai to Max purani baatein yaad rakh kar jawab deta hai. Off hai to sirf naya message jata hai.",
                    palette = palette,
                    trailing = {
                        Switch(
                            checked = state.sendHistory,
                            onCheckedChange = { viewModel.setSendHistory(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = palette.accent
                            )
                        )
                    }
                )
                SettingRow(
                    icon = Icons.Filled.Share,
                    title = "Export my data",
                    subtitle = "Saari chats share karo",
                    palette = palette,
                    onClick = {
                        scope.launch {
                            val json = viewModel.exportChatsJson()
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Max chats export")
                                putExtra(Intent.EXTRA_TEXT, json)
                            }
                            context.startActivity(
                                Intent.createChooser(send, "Export chats")
                            )
                        }
                    },
                    trailing = {
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = palette.muted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                )
                SettingRow(
                    icon = Icons.Filled.Delete,
                    title = "Delete all chats",
                    subtitle = "Ye wapas nahi aayega",
                    palette = palette,
                    onClick = { showClearAll = true }
                )
            }

            Spacer(Modifier.height(26.dp))

            // ---- History ----
            SectionHeader(text = "History", palette = palette)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.line, RoundedCornerShape(18.dp))
            ) {
                if (state.chats.isEmpty()) {
                    Text(
                        text = "Abhi koi chat nahi hai",
                        color = palette.muted,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)
                    )
                } else {
                    state.chats.forEach { chat ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = null,
                                tint = palette.muted,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = chat.title,
                                color = palette.text,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { viewModel.deleteChat(chat.id) }) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "Delete chat",
                                    tint = palette.danger,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(26.dp))

            // ---- About ----
            SectionHeader(text = "About", palette = palette)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.line, RoundedCornerShape(18.dp))
            ) {
                SettingRow(
                    icon = Icons.Filled.Info,
                    title = "Max — AI Assistant",
                    subtitle = "Version 1.0.0",
                    palette = palette
                )
                SettingRow(
                    icon = Icons.Filled.HelpOutline,
                    title = "Help and support",
                    subtitle = "Max kaise use karein",
                    palette = palette,
                    onClick = { showHelp = true },
                    trailing = {
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = palette.muted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                )
                SettingRow(
                    icon = Icons.Filled.Description,
                    title = "Terms and privacy",
                    subtitle = "Aapka data kahan jata hai",
                    palette = palette,
                    onClick = { showTerms = true },
                    trailing = {
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = palette.muted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                )
            }
            Spacer(Modifier.height(32.dp))
        }
    }

    // ---- Dialogs ----

    if (showEditName) {
        var nameDraft by remember { mutableStateOf(state.userName) }
        AlertDialog(
            onDismissRequest = { showEditName = false },
            title = { Text("Edit profile", color = palette.text) },
            text = {
                TextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    label = { Text("Aapka naam") },
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedTextColor = palette.text,
                        unfocusedTextColor = palette.text,
                        focusedContainerColor = palette.surface2,
                        unfocusedContainerColor = palette.surface2,
                        cursorColor = palette.accent
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setUserName(nameDraft)
                    showEditName = false
                }) { Text("Save", color = palette.accent) }
            },
            dismissButton = {
                TextButton(onClick = { showEditName = false }) {
                    Text("Cancel", color = palette.muted)
                }
            },
            containerColor = palette.surface
        )
    }

    if (showVoicePicker) {
        AlertDialog(
            onDismissRequest = { showVoicePicker = false },
            title = { Text("Voice chuno", color = palette.text) },
            text = {
                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.setVoiceName(null)
                                    showVoicePicker = false
                                }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = state.voiceName == null,
                                onClick = {
                                    viewModel.setVoiceName(null)
                                    showVoicePicker = false
                                }
                            )
                            Text(
                                text = "System default",
                                color = palette.text,
                                fontSize = 14.sp
                            )
                        }
                    }
                    if (voiceNames.isEmpty()) {
                        item {
                            Text(
                                text = "Phone ki awaazein load ho rahi hain...",
                                color = palette.muted,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(vertical = 10.dp)
                            )
                        }
                    }
                    items(voiceNames) { name ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.setVoiceName(name)
                                    showVoicePicker = false
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = state.voiceName == name,
                                onClick = {
                                    viewModel.setVoiceName(name)
                                    showVoicePicker = false
                                }
                            )
                            Text(
                                text = name,
                                color = palette.text,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showVoicePicker = false }) {
                    Text("Close", color = palette.accent)
                }
            },
            containerColor = palette.surface
        )
    }

    if (showClearAll) {
        AlertDialog(
            onDismissRequest = { showClearAll = false },
            title = { Text("Delete all chats?", color = palette.text) },
            text = {
                Text(
                    text = "Saari chats delete ho jayengi. Ye wapas nahi aayega.",
                    color = palette.muted
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearAllChats()
                    showClearAll = false
                    Toast.makeText(context, "Saari chats delete ho gayin", Toast.LENGTH_SHORT).show()
                }) { Text("Delete", color = palette.danger) }
            },
            dismissButton = {
                TextButton(onClick = { showClearAll = false }) {
                    Text("Cancel", color = palette.muted)
                }
            },
            containerColor = palette.surface
        )
    }

    if (showHelp) {
        AlertDialog(
            onDismissRequest = { showHelp = false },
            title = { Text("Help", color = palette.text) },
            text = {
                Text(
                    text = "Max se chat karne ke liye neeche likho aur Send dabao. Model badalne ke liye upar Max Neo dabao. Bolkar baat karne ke liye mic wala button dabao. Purani chats drawer se kholo. Sab kuch sirf is phone mein save hota hai.",
                    color = palette.muted
                )
            },
            confirmButton = {
                TextButton(onClick = { showHelp = false }) {
                    Text("OK", color = palette.accent)
                }
            },
            containerColor = palette.surface
        )
    }

    if (showTerms) {
        AlertDialog(
            onDismissRequest = { showTerms = false },
            title = { Text("Terms and privacy", color = palette.text) },
            text = {
                Text(
                    text = "Max aapki chats sirf is phone mein save karta hai. Jab aap message bhejte ho, to sirf wahi message (aur, agar setting on hai, to purani baatein) Pollinations ke free text API ko bheja jata hai, jawab lane ke liye. Koi account nahi, koi tracking nahi. Max ke jawab kabhi galat bhi ho sakte hain — important baatein check kar lein.",
                    color = palette.muted
                )
            },
            confirmButton = {
                TextButton(onClick = { showTerms = false }) {
                    Text("OK", color = palette.accent)
                }
            },
            containerColor = palette.surface
        )
    }
}
