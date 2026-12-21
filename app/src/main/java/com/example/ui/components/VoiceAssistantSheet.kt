package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.ai.VoiceSessionStatus
import com.example.ai.VoiceUiState
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.HairlineOutline
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.OnCrimsonContainer
import com.example.ui.theme.OnEmeraldContainer
import com.example.ui.theme.PureWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceAssistantSheet(
    voiceState: VoiceUiState,
    onStartVoice: () -> Unit,
    onStopVoice: () -> Unit,
    onQuickPrompt: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) {
            onStartVoice()
        }
    }

    val quickPrompts = listOf(
        "Give me today's store summary",
        "Which items are low on stock?",
        "Any stock count variances?",
        "Who owes us money?"
    )

    ModalBottomSheet(
        onDismissRequest = {
            onStopVoice()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = PureWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = if (voiceState.status == VoiceSessionStatus.LIVE) EmeraldContainer else CobaltContainer,
                        shape = CircleShape,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (voiceState.status == VoiceSessionStatus.LIVE) Icons.Filled.GraphicEq else Icons.Filled.Mic,
                                contentDescription = null,
                                tint = if (voiceState.status == VoiceSessionStatus.LIVE) OnEmeraldContainer else CobaltPrimary
                            )
                        }
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.voice_assistant_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = InkPrimary
                        )
                        Text(
                            text = voiceState.statusNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = {
                        onStopVoice()
                        onDismiss()
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Voice Assistant")
                }
            }

            if (voiceState.errorMessage != null) {
                Surface(
                    color = CrimsonContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = voiceState.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = OnCrimsonContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // Transcript area
            Surface(
                color = MaterialTheme.colorScheme.background,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, HairlineOutline),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
            ) {
                if (voiceState.lines.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Ask about stock levels, shortages, supplier price changes, customer balances, or say \"Record 5 bags Dangote cement cash sale\".",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(voiceState.lines, key = { it.id }) { line ->
                            val isUser = line.speaker == "You"
                            val isAction = line.speaker == "Action"
                            Surface(
                                color = when {
                                    isUser -> CobaltPrimary
                                    isAction -> EmeraldContainer
                                    else -> PureWhite
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = if (!isUser && !isAction) BorderStroke(1.dp, HairlineOutline) else null,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = line.speaker,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            isUser -> CobaltContainer
                                            isAction -> OnEmeraldContainer
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                    Text(
                                        text = line.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = when {
                                            isUser -> PureWhite
                                            isAction -> OnEmeraldContainer
                                            else -> InkPrimary
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Quick tappable voice prompts when live
            if (voiceState.status == VoiceSessionStatus.LIVE) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickPrompts.forEach { prompt ->
                        Surface(
                            onClick = { onQuickPrompt(prompt) },
                            color = PureWhite,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, HairlineOutline),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = prompt,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = InkPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Primary Mic Start / Stop button
            val isLive = voiceState.status == VoiceSessionStatus.LIVE
            val isConnecting = voiceState.status == VoiceSessionStatus.CONNECTING

            Button(
                onClick = {
                    if (isLive || isConnecting) {
                        onStopVoice()
                    } else if (hasMicPermission) {
                        onStartVoice()
                    } else {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isLive) CrimsonAlert else CobaltPrimary,
                    contentColor = PureWhite
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("voice_session_toggle_button")
            ) {
                if (isConnecting) {
                    CircularProgressIndicator(
                        color = PureWhite,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("Connecting Voice…", style = MaterialTheme.typography.labelLarge)
                } else if (isLive) {
                    Icon(Icons.Filled.Stop, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("End Conversation", style = MaterialTheme.typography.labelLarge)
                } else {
                    Icon(Icons.Filled.Mic, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (hasMicPermission) "Start Voice Conversation" else "Allow Mic & Start Talking",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
