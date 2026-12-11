package com.example.media

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.UUID

enum class RecorderState { IDLE, RECORDING, PAUSED }

data class PlaybackState(
    val playingId: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Int = 0,
    val durationMs: Int = 0
)

class VoiceAudioController(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null
    private var currentOutputFile: File? = null
    private var recordingStartWallMs: Long = 0L
    private var accumulatedDurationMs: Long = 0L

    private val _recorderState = MutableStateFlow(RecorderState.IDLE)
    val recorderState: StateFlow<RecorderState> = _recorderState.asStateFlow()

    private val _playbackState = MutableStateFlow(PlaybackState())
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private val recordingsDir: File by lazy {
        File(context.filesDir, "recordings").apply { if (!exists()) mkdirs() }
    }

    fun startRecording(): Result<String> {
        return runCatching {
            stopPlayback()
            releaseRecorder()
            val file = File(recordingsDir, "rec_${UUID.randomUUID()}.m4a")
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioEncodingBitRate(128000)
            mr.setAudioSamplingRate(44100)
            mr.setOutputFile(file.absolutePath)
            mr.prepare()
            mr.start()

            recorder = mr
            currentOutputFile = file
            accumulatedDurationMs = 0L
            recordingStartWallMs = System.currentTimeMillis()
            _recorderState.value = RecorderState.RECORDING
            file.absolutePath
        }
    }

    fun pauseRecording() {
        if (_recorderState.value == RecorderState.RECORDING) {
            runCatching {
                recorder?.pause()
                accumulatedDurationMs += (System.currentTimeMillis() - recordingStartWallMs)
                _recorderState.value = RecorderState.PAUSED
            }
        }
    }

    fun resumeRecording() {
        if (_recorderState.value == RecorderState.PAUSED) {
            runCatching {
                recorder?.resume()
                recordingStartWallMs = System.currentTimeMillis()
                _recorderState.value = RecorderState.RECORDING
            }
        }
    }

    fun stopRecording(): Pair<String, Long>? {
        val file = currentOutputFile ?: return null
        if (_recorderState.value == RecorderState.RECORDING) {
            accumulatedDurationMs += (System.currentTimeMillis() - recordingStartWallMs)
        }
        runCatching {
            recorder?.stop()
        }
        releaseRecorder()
        _recorderState.value = RecorderState.IDLE
        val duration = accumulatedDurationMs.coerceAtLeast(1000L)
        currentOutputFile = null
        return if (file.exists() && file.length() > 0L) {
            file.absolutePath to duration
        } else {
            null
        }
    }

    fun getCurrentElapsedMs(): Long {
        return when (_recorderState.value) {
            RecorderState.IDLE -> 0L
            RecorderState.PAUSED -> accumulatedDurationMs
            RecorderState.RECORDING -> accumulatedDurationMs + (System.currentTimeMillis() - recordingStartWallMs)
        }
    }

    fun getMaxAmplitude(): Int {
        return if (_recorderState.value == RecorderState.RECORDING) {
            runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)
        } else 0
    }

    fun togglePlayback(recordingId: String, filePath: String) {
        val current = _playbackState.value
        if (current.playingId == recordingId && player != null) {
            if (current.isPlaying) {
                player?.pause()
                _playbackState.value = current.copy(isPlaying = false, positionMs = player?.currentPosition ?: 0)
            } else {
                player?.start()
                _playbackState.value = current.copy(isPlaying = true)
            }
            return
        }

        stopPlayback()
        val file = File(filePath)
        if (!file.exists()) return
        runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                prepare()
                setOnCompletionListener {
                    _playbackState.value = PlaybackState()
                    stopPlayback()
                }
                start()
            }
            player = mp
            _playbackState.value = PlaybackState(
                playingId = recordingId,
                isPlaying = true,
                positionMs = 0,
                durationMs = mp.duration
            )
        }
    }

    fun refreshPlaybackPosition() {
        val mp = player ?: return
        if (_playbackState.value.isPlaying) {
            _playbackState.value = _playbackState.value.copy(
                positionMs = runCatching { mp.currentPosition }.getOrDefault(0),
                durationMs = runCatching { mp.duration }.getOrDefault(0)
            )
        }
    }

    fun stopPlayback() {
        runCatching {
            player?.stop()
            player?.release()
        }
        player = null
        _playbackState.value = PlaybackState()
    }

    private fun releaseRecorder() {
        runCatching { recorder?.release() }
        recorder = null
    }

    fun deleteFile(path: String) {
        if (_playbackState.value.playingId != null) {
            stopPlayback()
        }
        runCatching { File(path).delete() }
    }
}
