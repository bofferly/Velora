package com.example.core.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import io.livekit.android.LiveKit
import io.livekit.android.events.RoomEvent
import io.livekit.android.events.collect
import io.livekit.android.room.Room
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.sqrt

enum class VoiceTransportState {
    IDLE,
    CONNECTING,
    CONNECTED,
    RECONNECTING,
    DISCONNECTED,
    MIC_MONITOR_LOCAL,
    TOKEN_REQUIRED,
    ERROR
}

enum class AudioOutputRoute(val label: String) {
    SPEAKER("Speaker"),
    EARPIECE("Earpiece")
}

/**
 * Real-time voice engine wrapping the official LiveKit Android SDK (`io.livekit:livekit-android`)
 * alongside Android AudioManager routing and local hardware AudioRecord RMS amplitude metering.
 *
 * Multi-device audio streaming connects only when a trusted backend returns a signed LiveKit
 * serverUrl + short-lived access token via `VeloraBackendApi.fetchLiveKitToken()`.
 * No synthetic/fake audio or client-side LiveKit secrets are ever used.
 */
class LiveAudioEngine(private val context: Context) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var liveKitRoom: Room? = null
    private var eventJob: Job? = null
    private var lastServerUrl: String? = null
    private var lastToken: String? = null
    private var lastMicDesired: Boolean = false

    private val _transportState = MutableStateFlow(VoiceTransportState.IDLE)
    val transportState: StateFlow<VoiceTransportState> = _transportState.asStateFlow()

    private val _transportMessage = MutableStateFlow<String?>(null)
    val transportMessage: StateFlow<String?> = _transportMessage.asStateFlow()

    private val _micLevel = MutableStateFlow(0f)
    val micLevel: StateFlow<Float> = _micLevel.asStateFlow()

    private val _speakerEnabled = MutableStateFlow(true)
    val speakerEnabled: StateFlow<Boolean> = _speakerEnabled.asStateFlow()

    private val _outputRoute = MutableStateFlow(AudioOutputRoute.SPEAKER)
    val outputRoute: StateFlow<AudioOutputRoute> = _outputRoute.asStateFlow()

    private val _activeSpeakerIds = MutableStateFlow<Set<String>>(emptySet())
    val activeSpeakerIds: StateFlow<Set<String>> = _activeSpeakerIds.asStateFlow()

    private val _remoteParticipantCount = MutableStateFlow(0)
    val remoteParticipantCount: StateFlow<Int> = _remoteParticipantCount.asStateFlow()

    private val _isLiveKitConnected = MutableStateFlow(false)
    val isLiveKitConnected: StateFlow<Boolean> = _isLiveKitConnected.asStateFlow()

    fun setAudioOutputRoute(route: AudioOutputRoute) {
        _outputRoute.value = route
        val speakerOn = route == AudioOutputRoute.SPEAKER
        _speakerEnabled.value = speakerOn
        audioManager?.let { manager ->
            manager.mode = AudioManager.MODE_IN_COMMUNICATION
            @Suppress("DEPRECATION")
            manager.isSpeakerphoneOn = speakerOn
        }
    }

    fun setSpeakerphone(enabled: Boolean) {
        setAudioOutputRoute(if (enabled) AudioOutputRoute.SPEAKER else AudioOutputRoute.EARPIECE)
    }

    fun markLiveKitTokenRequired(reason: String = "Configure LiveKit token backend for multi-device WebRTC voice.") {
        _isLiveKitConnected.value = false
        _transportState.value = VoiceTransportState.TOKEN_REQUIRED
        _transportMessage.value = reason
    }

    /**
     * Connects to a real LiveKit WebRTC voice room using a server-issued access token.
     */
    fun connectToLiveKit(
        serverUrl: String,
        token: String,
        enableMicOnJoin: Boolean
    ) {
        if (serverUrl.isBlank() || token.isBlank()) {
            markLiveKitTokenRequired()
            return
        }
        lastServerUrl = serverUrl
        lastToken = token
        lastMicDesired = enableMicOnJoin

        engineScope.launch {
            _transportState.value = VoiceTransportState.CONNECTING
            _transportMessage.value = "Connecting to live audio stage…"
            try {
                disconnectRoomOnly()
                val room = LiveKit.create(appContext = context.applicationContext)
                liveKitRoom = room

                eventJob?.cancel()
                eventJob = engineScope.launch {
                    room.events.collect { event ->
                        when (event) {
                            is RoomEvent.Connected -> {
                                _isLiveKitConnected.value = true
                                _transportState.value = VoiceTransportState.CONNECTED
                                _transportMessage.value = "LiveKit WebRTC audio connected"
                                _remoteParticipantCount.value = room.remoteParticipants.size
                            }
                            is RoomEvent.Reconnecting -> {
                                _transportState.value = VoiceTransportState.RECONNECTING
                                _transportMessage.value = "Reconnecting audio…"
                            }
                            is RoomEvent.Reconnected -> {
                                _isLiveKitConnected.value = true
                                _transportState.value = VoiceTransportState.CONNECTED
                                _transportMessage.value = "Audio reconnected"
                                _remoteParticipantCount.value = room.remoteParticipants.size
                            }
                            is RoomEvent.Disconnected -> {
                                _isLiveKitConnected.value = false
                                _activeSpeakerIds.value = emptySet()
                                _remoteParticipantCount.value = 0
                                _transportState.value = VoiceTransportState.DISCONNECTED
                                _transportMessage.value = event.reason.name
                            }
                            is RoomEvent.FailedToConnect -> {
                                _isLiveKitConnected.value = false
                                _transportState.value = VoiceTransportState.ERROR
                                _transportMessage.value = event.error.localizedMessage ?: "Connection failed"
                            }
                            is RoomEvent.ParticipantConnected -> {
                                _remoteParticipantCount.value = room.remoteParticipants.size
                            }
                            is RoomEvent.ParticipantDisconnected -> {
                                _remoteParticipantCount.value = room.remoteParticipants.size
                            }
                            is RoomEvent.ActiveSpeakersChanged -> {
                                _activeSpeakerIds.value = event.speakers
                                    .mapNotNull { it.identity?.value }
                                    .toSet()
                            }
                            else -> Unit
                        }
                    }
                }

                setAudioOutputRoute(_outputRoute.value)
                room.connect(url = serverUrl, token = token)
                _isLiveKitConnected.value = true
                _transportState.value = VoiceTransportState.CONNECTED
                _transportMessage.value = "LiveKit WebRTC audio connected"
                _remoteParticipantCount.value = room.remoteParticipants.size

                if (enableMicOnJoin) {
                    room.localParticipant.setMicrophoneEnabled(true)
                }
            } catch (e: Exception) {
                _isLiveKitConnected.value = false
                _transportState.value = VoiceTransportState.ERROR
                _transportMessage.value = e.localizedMessage ?: "Unable to connect to LiveKit."
            }
        }
    }

    /**
     * Enables or disables local microphone publishing on the active LiveKit room.
     */
    fun setLiveKitMicrophoneEnabled(enabled: Boolean) {
        lastMicDesired = enabled
        val room = liveKitRoom ?: return
        if (!_isLiveKitConnected.value) return
        engineScope.launch {
            try {
                room.localParticipant.setMicrophoneEnabled(enabled)
            } catch (e: Exception) {
                _transportMessage.value = e.localizedMessage ?: "Unable to toggle microphone track."
            }
        }
    }

    fun reconnect() {
        val url = lastServerUrl
        val token = lastToken
        if (url.isNullOrBlank() || token.isNullOrBlank()) {
            markLiveKitTokenRequired()
            return
        }
        connectToLiveKit(url, token, lastMicDesired)
    }

    /**
     * Reads real hardware microphone amplitude while RECORD_AUDIO is granted and unmuted.
     * No synthetic/fake audio levels are generated.
     */
    @SuppressLint("MissingPermission")
    suspend fun monitorLocalMicrophone(enabled: Boolean) = withContext(Dispatchers.IO) {
        if (!enabled) {
            _micLevel.value = 0f
            return@withContext
        }
        val sampleRate = 16000
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuf <= 0) {
            if (!_isLiveKitConnected.value) {
                _transportState.value = VoiceTransportState.ERROR
            }
            return@withContext
        }
        val recorder = try {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf * 2
            )
        } catch (_: Exception) {
            if (!_isLiveKitConnected.value) {
                _transportState.value = VoiceTransportState.ERROR
            }
            return@withContext
        }

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            if (!_isLiveKitConnected.value) {
                _transportState.value = VoiceTransportState.ERROR
            }
            return@withContext
        }

        val buffer = ShortArray(minBuf)
        try {
            recorder.startRecording()
            if (!_isLiveKitConnected.value && _transportState.value != VoiceTransportState.TOKEN_REQUIRED) {
                _transportState.value = VoiceTransportState.MIC_MONITOR_LOCAL
            }
            while (isActive) {
                val read = recorder.read(buffer, 0, buffer.size)
                if (read > 0) {
                    var sum = 0.0
                    for (i in 0 until read) {
                        val s = buffer[i].toDouble()
                        sum += s * s
                    }
                    val rms = sqrt(sum / read)
                    val normalized = (rms / 6000.0).toFloat().coerceIn(0f, 1f)
                    _micLevel.value = normalized
                }
                delay(60)
            }
        } catch (_: Exception) {
            _micLevel.value = 0f
        } finally {
            try {
                if (recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    recorder.stop()
                }
            } catch (_: Exception) {
            }
            recorder.release()
            _micLevel.value = 0f
        }
    }

    private fun disconnectRoomOnly() {
        eventJob?.cancel()
        eventJob = null
        liveKitRoom?.let { room ->
            try {
                room.disconnect()
                room.release()
            } catch (_: Exception) {
            }
        }
        liveKitRoom = null
        _isLiveKitConnected.value = false
        _activeSpeakerIds.value = emptySet()
        _remoteParticipantCount.value = 0
    }

    fun release() {
        disconnectRoomOnly()
        _micLevel.value = 0f
        _transportState.value = VoiceTransportState.IDLE
        _transportMessage.value = null
        audioManager?.mode = AudioManager.MODE_NORMAL
        engineScope.cancel()
    }
}
