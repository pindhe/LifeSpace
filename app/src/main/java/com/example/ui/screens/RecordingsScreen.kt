package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.RecordingEntity
import com.example.localization.LocalStrings
import com.example.media.RecorderState
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LifeSpaceCard
import com.example.ui.theme.LocalLifeSpaceColors
import com.example.viewmodel.LifeSpaceViewModel
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordingsScreen(
    viewModel: LifeSpaceViewModel,
    onBack: () -> Unit
) {
    val strings = LocalStrings.current
    val ext = LocalLifeSpaceColors.current
    val context = LocalContext.current

    val recordings by viewModel.recordings.collectAsStateWithLifecycle()
    val recorderState by viewModel.recorderState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> hasMicPermission = granted }
    )

    var elapsedMs by remember { mutableStateOf(0L) }
    var amplitudeLevel by remember { mutableStateOf(0f) }
    var renameTarget by remember { mutableStateOf<RecordingEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<RecordingEntity?>(null) }

    LaunchedEffect(recorderState) {
        while (recorderState != RecorderState.IDLE) {
            elapsedMs = viewModel.getRecordingElapsedMs()
            amplitudeLevel = (viewModel.getRecordingAmplitude() / 32767f).coerceIn(0.08f, 1f)
            delay(150)
        }
        elapsedMs = 0L
        amplitudeLevel = 0f
    }

    LaunchedEffect(playbackState.isPlaying) {
        while (playbackState.isPlaying) {
            viewModel.refreshPlaybackProgress()
            delay(250)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.recordingsTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("recordings_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Recorder Control Studio Card
            LifeSpaceCard {
                if (!hasMicPermission) {
                    Text(
                        text = strings.micPermissionNeeded,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.secondaryText
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                        modifier = Modifier.testTag("grant_mic_permission_button")
                    ) {
                        Icon(Icons.Default.Mic, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.grantPermission)
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = formatDurationMs(elapsedMs),
                            style = MaterialTheme.typography.displaySmall,
                            color = if (recorderState == RecorderState.RECORDING) ext.urgent else MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { if (recorderState == RecorderState.RECORDING) amplitudeLevel else 0f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = ext.urgent,
                            trackColor = ext.secondarySurface
                        )
                        Spacer(Modifier.height(16.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            when (recorderState) {
                                RecorderState.IDLE -> {
                                    Button(
                                        onClick = { viewModel.startAudioRecording() },
                                        colors = ButtonDefaults.buttonColors(containerColor = ext.urgent),
                                        modifier = Modifier.testTag("start_recording_button")
                                    ) {
                                        Icon(Icons.Default.FiberManualRecord, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text(strings.startRecording)
                                    }
                                }
                                RecorderState.RECORDING -> {
                                    OutlinedButton(
                                        onClick = { viewModel.pauseAudioRecording() },
                                        modifier = Modifier.testTag("pause_recording_button")
                                    ) {
                                        Icon(Icons.Default.Pause, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text(strings.pauseRecording)
                                    }
                                    Button(
                                        onClick = { viewModel.stopAndSaveRecording(strings.voiceMemo) },
                                        modifier = Modifier.testTag("stop_recording_button")
                                    ) {
                                        Icon(Icons.Default.Stop, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text(strings.stopRecording)
                                    }
                                }
                                RecorderState.PAUSED -> {
                                    OutlinedButton(
                                        onClick = { viewModel.resumeAudioRecording() },
                                        modifier = Modifier.testTag("resume_recording_button")
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text(strings.resumeRecording)
                                    }
                                    Button(
                                        onClick = { viewModel.stopAndSaveRecording(strings.voiceMemo) },
                                        modifier = Modifier.testTag("stop_recording_button")
                                    ) {
                                        Icon(Icons.Default.Stop, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text(strings.stopRecording)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (recordings.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyStateView(
                        icon = Icons.Outlined.MicNone,
                        title = strings.emptyRecordingsTitle,
                        body = strings.emptyRecordingsBody,
                        testTag = "empty_recordings_state"
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(recordings, key = { it.id }) { rec ->
                        val isActive = playbackState.playingId == rec.id
                        val isPlaying = isActive && playbackState.isPlaying
                        LifeSpaceCard(modifier = Modifier.testTag("recording_card_${rec.id}")) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { viewModel.toggleAudioPlayback(rec) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = rec.title,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rec.title, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = formatDurationMs(rec.durationMs),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ext.secondaryText
                                    )
                                    if (isActive && playbackState.durationMs > 0) {
                                        Spacer(Modifier.height(6.dp))
                                        LinearProgressIndicator(
                                            progress = {
                                                (playbackState.positionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                                IconButton(onClick = { renameTarget = rec }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = strings.rename, tint = ext.secondaryText)
                                }
                                IconButton(onClick = { deleteTarget = rec }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = strings.delete, tint = ext.secondaryText)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    renameTarget?.let { rec ->
        var newName by remember { mutableStateOf(rec.title) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text(strings.renameRecording) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.renameRecording(rec, newName)
                    renameTarget = null
                }) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text(strings.cancel) }
            }
        )
    }

    deleteTarget?.let { rec ->
        ConfirmDeleteDialog(
            title = strings.confirmDelete,
            message = strings.confirmDeleteMsg,
            confirmLabel = strings.delete,
            cancelLabel = strings.cancel,
            onConfirm = {
                viewModel.deleteRecording(rec)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }
}

private fun formatDurationMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%02d:%02d".format(min, sec)
}
