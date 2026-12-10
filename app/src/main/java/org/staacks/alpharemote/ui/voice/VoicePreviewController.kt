package org.staacks.alpharemote.ui.voice

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.staacks.alpharemote.selfie.SelfieCue
import org.staacks.alpharemote.selfie.SelfieState
import org.staacks.alpharemote.selfie.SelfieVoice

data class VoicePreviewState(
    val actor: VoiceActor = VoiceLibrary.actors.first(),
    val playingClip: String? = null,
    val shooting: Boolean = false,
)

/** Screen-owned preview audio. It never starts a service or sends a camera command. */
class VoicePreviewController(
    context: Context,
    private val scope: CoroutineScope,
    private val capture: StateFlow<SelfieState>,
    private val actors: List<VoiceActor> = VoiceLibrary.actors,
    initialActorId: String? = null,
) {
    private val context = context.applicationContext
    private val _state = MutableStateFlow(VoicePreviewState(
        actor = actors.firstOrNull { it.id == initialActorId } ?: actors.first(), shooting = capture.value.running))
    val state: StateFlow<VoicePreviewState> = _state.asStateFlow()
    private var player: SelfieVoice? = null
    private var playerJob: Job? = null
    private var active = false
    private var closed = false
    private val captureJob = scope.launch {
        capture.collect { session ->
            if (session.running) stop()
            _state.value = _state.value.copy(shooting = session.running)
        }
    }

    fun setActive(value: Boolean) {
        active = value && !closed
        if (!active) stop()
    }

    fun selectActor(id: String) {
        val actor = actors.firstOrNull { it.id == id } ?: return
        stop()
        _state.value = _state.value.copy(actor = actor)
    }

    fun play(cue: SelfieCue) {
        if (closed || !active || capture.value.running) return
        val voice = player ?: SelfieVoice(context, _state.value.actor::resourceName).also { next ->
            player = next
            playerJob = scope.launch {
                next.currentClip.collect { clip -> _state.value = _state.value.copy(playingClip = clip) }
            }
        }
        // Manual taps replace the previous clip, including queued or still-preparing audio.
        voice.stop()
        voice.play(cue)
    }

    fun stop() {
        playerJob?.cancel()
        playerJob = null
        player?.release()
        player = null
        _state.value = _state.value.copy(playingClip = null)
    }

    fun close() {
        closed = true
        active = false
        captureJob.cancel()
        stop()
    }
}
