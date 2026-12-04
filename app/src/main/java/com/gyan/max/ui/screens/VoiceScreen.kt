package com.gyan.max.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.gyan.max.data.ChatSession
import com.gyan.max.data.VoiceSpeaker
import com.gyan.max.ui.MaxUiState
import com.gyan.max.ui.theme.maxPalette

private enum class VoiceState { IDLE, LISTENING, SPEAKING }

@Composable
fun VoiceScreen(
    session: ChatSession?,
    state: MaxUiState,
    onHeard: (String) -> Unit,
    onSendText: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = maxPalette(state.themeMode)
    val context = LocalContext.current

    var voiceState by remember { mutableStateOf(VoiceState.IDLE) }
    var statusText by remember { mutableStateOf("Live voice") }
    var heardText by remember { mutableStateOf("") }
    var replyText by remember { mutableStateOf("Namaste! Main Max hoon. Kuch bolo, main sun raha hoon.") }
    var typedInput by remember { mutableStateOf("") }
    // Start with the current last reply already "spoken", so opening voice
    // mode on an old chat does not read out a stale reply.
    var lastSpokenId by remember {
        mutableStateOf(session?.messages?.lastOrNull { it.role == "assistant" }?.id)
    }

    val recognitionAvailable = SpeechRecognizer.isRecognitionAvailable(context)

    // Text-to-speech: the phone's own voices.
    val speaker = remember { VoiceSpeaker(context) }
    DisposableEffect(speaker) {
        onDispose { speaker.shutdown() }
    }
    LaunchedEffect(state.voiceName, state.speechRate) {
        speaker.configure(state.voiceName, state.speechRate)
    }

    // Speak every new assistant reply out loud (only when Voice replies is on).
    val lastAssistant = session?.messages?.lastOrNull { it.role == "assistant" }
    LaunchedEffect(lastAssistant?.id) {
        val reply = lastAssistant
        if (reply != null && reply.id != lastSpokenId && !reply.isError) {
            lastSpokenId = reply.id
            replyText = reply.text
            voiceState = VoiceState.SPEAKING
            statusText = "Max bol raha hai"
            if (state.voiceReplies) {
                speaker.speak(reply.text)
            }
            // Back to idle shortly after the reply is shown.
            kotlinx.coroutines.delay(600)
            if (voiceState == VoiceState.SPEAKING) {
                voiceState = VoiceState.IDLE
                statusText = "Live voice"
            }
        }
    }

    // Speech recognition: mic input via Android SpeechRecognizer.
    val recognizer = remember {
        if (recognitionAvailable) SpeechRecognizer.createSpeechRecognizer(context) else null
    }
    DisposableEffect(recognizer) {
        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                voiceState = VoiceState.LISTENING
                statusText = "Sun raha hoon..."
            }

            override fun onBeginningOfSpeech() {
                voiceState = VoiceState.LISTENING
                statusText = "Sun raha hoon..."
            }

            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() {
                voiceState = VoiceState.IDLE
                statusText = "Samajh raha hoon..."
            }

            override fun onError(error: Int) {
                voiceState = VoiceState.IDLE
                statusText = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Kuch suna nahi diya — dobara bolo"
                    SpeechRecognizer.ERROR_AUDIO -> "Mic se awaaz nahi aayi"
                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_SERVER -> "Speech service se connect nahi ho paya — internet check karo"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                        "Mic permission nahi mili — Settings se allow karo"
                    else -> "Mic mein dikkat aayi — dobara try karo"
                }
            }

            override fun onResults(results: Bundle?) {
                val heard = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                voiceState = VoiceState.IDLE
                if (!heard.isNullOrEmpty()) {
                    heardText = heard
                    statusText = "Samajh raha hoon..."
                    onHeard(heard)
                } else {
                    statusText = "Kuch suna nahi diya — dobara bolo"
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                if (!partial.isNullOrEmpty()) heardText = partial
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })
        onDispose { recognizer?.destroy() }
    }

    fun startListening() {
        if (!recognitionAvailable) {
            Toast.makeText(
                context,
                "Is phone mein speech recognition nahi hai",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            Toast.makeText(
                context,
                "Pehle mic permission allow karo",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        recognizer?.startListening(intent)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startListening()
        } else {
            statusText = "Mic permission nahi mili — Settings se allow karo"
        }
    }

    // Animated orb: slow idle breathing, fast pulse while listening,
    // wider pulse while Max is speaking.
    val orbTransition = rememberInfiniteTransition(label = "orb")
    val orbScale by orbTransition.animateFloat(
        initialValue = 1f,
        targetValue = when (voiceState) {
            VoiceState.LISTENING -> 1.09f
            VoiceState.SPEAKING -> 1.1f
            VoiceState.IDLE -> 1.035f
        },
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (voiceState) {
                    VoiceState.LISTENING -> 575
                    VoiceState.SPEAKING -> 550
                    VoiceState.IDLE -> 1700
                }
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb-scale"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .imePadding()
            .padding(horizontal = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(18.dp))
        Text(
            text = statusText,
            color = palette.accent,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.6.sp
        )

        Spacer(Modifier.weight(1f))

        // Orb.
        Box(
            modifier = Modifier
                .size(170.dp)
                .scale(orbScale)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF9BB6FF),
                            palette.accent,
                            Color(0xFFDCE8FF)
                        )
                    )
                )
        )
        Spacer(Modifier.height(28.dp))

        Text(
            text = replyText,
            color = palette.text,
            fontSize = 19.sp,
            lineHeight = 26.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        if (heardText.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Tumne kaha: $heardText",
                color = palette.muted,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(Modifier.weight(1f))

        // Controls: mic, stop speaking, close.
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(CircleShape)
                    .background(palette.accent)
                    .clickable {
                        if (voiceState == VoiceState.LISTENING) {
                            recognizer?.stopListening()
                            voiceState = VoiceState.IDLE
                            statusText = "Live voice"
                        } else if (ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                        ) {
                            startListening()
                        } else {
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (voiceState == VoiceState.LISTENING) {
                        Icons.Filled.MicOff
                    } else {
                        Icons.Filled.Mic
                    },
                    contentDescription = "Speak",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(palette.surface2)
                    .border(1.dp, palette.line, CircleShape)
                    .clickable {
                        speaker.stop()
                        voiceState = VoiceState.IDLE
                        statusText = "Live voice"
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Stop,
                    contentDescription = "Stop speaking",
                    tint = palette.text,
                    modifier = Modifier.size(22.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(palette.danger.copy(alpha = 0.18f))
                    .clickable {
                        speaker.stop()
                        recognizer?.cancel()
                        onClose()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Close voice mode",
                    tint = palette.danger,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Spacer(Modifier.height(18.dp))

        // Type here too, for when speaking is not possible.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.surface2)
                    .border(1.dp, palette.line, RoundedCornerShape(999.dp))
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                BasicTextField(
                    value = typedInput,
                    onValueChange = { typedInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = TextStyle(color = palette.text, fontSize = 15.sp),
                    decorationBox = { innerTextField ->
                        if (typedInput.isEmpty()) {
                            Text(
                                text = "Yahan likh kar bhi poochh sakte ho",
                                color = palette.muted,
                                fontSize = 15.sp
                            )
                        }
                        innerTextField()
                    }
                )
            }
            Spacer(Modifier.width(8.dp))
            val canSend = typedInput.isNotBlank()
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (canSend) palette.accent else palette.surface2)
                    .clickable(enabled = canSend) {
                        onSendText(typedInput)
                        typedInput = ""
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
        Spacer(Modifier.height(8.dp))
    }
}
