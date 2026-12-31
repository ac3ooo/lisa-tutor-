package com.example.core

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

private const val TAG = "VoiceShadowManager"

data class ShadowRecordingState(
    val recordingMessageId: Long? = null,
    val playingMessageId: Long? = null,
    val savedMessageIds: Set<Long> = emptySet(),
    val errorMessage: String? = null
)

class VoiceShadowManager(context: Context) {
    private val appContext = context.applicationContext
    private val recordingsDir = File(appContext.cacheDir, "shadowing").apply { mkdirs() }

    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null

    private val _state = MutableStateFlow(
        ShadowRecordingState(savedMessageIds = scanExistingRecordings())
    )
    val state: StateFlow<ShadowRecordingState> = _state.asStateFlow()

    private fun fileFor(messageId: Long): File = File(recordingsDir, "shadow_$messageId.m4a")

    private fun scanExistingRecordings(): Set<Long> {
        return recordingsDir.listFiles()
            ?.mapNotNull { file ->
                val match = Regex("^shadow_(\\d+)\\.m4a$").find(file.name)
                match?.groupValues?.getOrNull(1)?.toLongOrNull()
            }
            ?.toSet()
            ?: emptySet()
    }

    fun startRecording(messageId: Long): Boolean {
        stopPlayback()
        if (_state.value.recordingMessageId != null) {
            stopRecording()
        }

        val outFile = fileFor(messageId)
        return try {
            val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(appContext)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            mediaRecorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(22050)
                setAudioEncodingBitRate(64000)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            recorder = mediaRecorder
            _state.value = _state.value.copy(
                recordingMessageId = messageId,
                errorMessage = null
            )
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start recording", e)
            runCatching { recorder?.release() }
            recorder = null
            _state.value = _state.value.copy(
                recordingMessageId = null,
                errorMessage = "Could not access microphone: ${e.localizedMessage ?: "try again"}"
            )
            false
        }
    }

    fun stopRecording() {
        val activeId = _state.value.recordingMessageId ?: return
        val currentRecorder = recorder
        recorder = null
        try {
            currentRecorder?.stop()
            currentRecorder?.release()
            val file = fileFor(activeId)
            val saved = if (file.exists() && file.length() > 0L) {
                _state.value.savedMessageIds + activeId
            } else {
                _state.value.savedMessageIds - activeId
            }
            _state.value = _state.value.copy(
                recordingMessageId = null,
                savedMessageIds = saved,
                errorMessage = null
            )
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping recorder cleanly", e)
            runCatching { currentRecorder?.release() }
            runCatching { fileFor(activeId).delete() }
            _state.value = _state.value.copy(
                recordingMessageId = null,
                errorMessage = "Recording was too short. Hold and speak a bit longer."
            )
        }
    }

    fun playRecording(messageId: Long) {
        if (_state.value.recordingMessageId != null) {
            stopRecording()
        }
        if (_state.value.playingMessageId == messageId) {
            stopPlayback()
            return
        }
        stopPlayback()

        val file = fileFor(messageId)
        if (!file.exists()) {
            _state.value = _state.value.copy(
                savedMessageIds = _state.value.savedMessageIds - messageId
            )
            return
        }

        try {
            val mediaPlayer = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    stopPlayback()
                }
                setOnErrorListener { _, _, _ ->
                    stopPlayback()
                    true
                }
                prepare()
                start()
            }
            player = mediaPlayer
            _state.value = _state.value.copy(
                playingMessageId = messageId,
                errorMessage = null
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to play shadow recording", e)
            stopPlayback()
            _state.value = _state.value.copy(
                errorMessage = "Could not play back recording."
            )
        }
    }

    fun stopPlayback() {
        val p = player
        player = null
        runCatching {
            if (p?.isPlaying == true) p.stop()
            p?.release()
        }
        if (_state.value.playingMessageId != null) {
            _state.value = _state.value.copy(playingMessageId = null)
        }
    }

    fun deleteRecording(messageId: Long) {
        if (_state.value.playingMessageId == messageId) stopPlayback()
        if (_state.value.recordingMessageId == messageId) stopRecording()
        runCatching { fileFor(messageId).delete() }
        _state.value = _state.value.copy(
            savedMessageIds = _state.value.savedMessageIds - messageId,
            errorMessage = null
        )
    }

    fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }

    fun reportPermissionDenied() {
        _state.value = _state.value.copy(
            errorMessage = "Microphone permission is needed to record your shadowing practice."
        )
    }

    fun release() {
        stopPlayback()
        if (_state.value.recordingMessageId != null) {
            stopRecording()
        }
        runCatching { recorder?.release() }
        recorder = null
    }
}
