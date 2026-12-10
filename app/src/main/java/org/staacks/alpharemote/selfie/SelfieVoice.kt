package org.staacks.alpharemote.selfie

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Plays kawaii voice clips from res/raw on one channel (docs/KAWAII-VOICE-SCRIPT.md, 再生のルール).
 * Fire-and-forget: callers never wait, so camera timing is unaffected.
 * Without clips in the APK every call is a no-op and the regular tones keep playing.
 */
class SelfieVoice(private val context: Context, private val resourceName: (SelfieCue) -> String = { it.clip }) {
    private val handler = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null
    private var preparing = false
    @Volatile private var released = false
    private val _currentClip = MutableStateFlow<String?>(null)
    val currentClip: StateFlow<String?> = _currentClip.asStateFlow()
    /** Waiting cues with their deadlines; at most [MAX_QUEUE], oldest dropped first. */
    private val queued = ArrayDeque<Pair<SelfieCue, Long>>()

    /** A partial pack must not suppress all of the controller's fallback tones. */
    val available: Boolean by lazy { REQUIRED_CLIPS.all { rawId(resourceName(it)) != 0 } }

    fun play(cue: SelfieCue) {
        if (!available || released) return
        handler.post { if (!released) playNow(cue) }
    }

    /** Clear speech on disconnect or before a new session, keeping the player reusable. */
    fun stop() {
        handler.post {
            queued.clear()
            stopPlayer()
        }
    }

    fun release() {
        released = true
        stop()
    }

    @SuppressLint("DiscouragedApi") // Clip names come from the voice script ids, not from R constants.
    private fun rawId(name: String): Int = context.resources.getIdentifier(name, "raw", context.packageName)

    private fun playNow(cue: SelfieCue) {
        val id = rawId(resourceName(cue))
        if (id == 0) return
        val busy = preparing || runCatching { player?.isPlaying == true }.getOrDefault(false)
        if (busy && !cue.interrupt) {
            queued.addLast(cue to SystemClock.elapsedRealtime() + cue.maxWaitMillis)
            while (queued.size > MAX_QUEUE) queued.removeFirst()
            return
        }
        if (cue.interrupt) queued.clear()
        start(id, cue.clip)
    }

    private fun start(id: Int, clip: String) {
        stopPlayer()
        val next = MediaPlayer()
        player = next
        preparing = true
        _currentClip.value = clip
        try {
            next.setAudioAttributes(AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build())
            context.resources.openRawResourceFd(id).use { file ->
                next.setDataSource(file.fileDescriptor, file.startOffset, file.length)
            }
            next.setOnCompletionListener { finished(it) }
            next.setOnPreparedListener {
                if (player === it && !released) {
                    preparing = false
                    it.start()
                }
            }
            next.setOnErrorListener { failed, _, _ ->
                if (player === failed) {
                    stopPlayer()
                    playQueued()
                }
                true
            }
            // Local decoding/preparation must not block the main looper or camera timers.
            next.prepareAsync()
        } catch (e: Exception) {
            Log.w("SelfieVoice", "Voice clip failed", e)
            if (player === next) stopPlayer()
            playQueued()
        }
    }

    private fun finished(done: MediaPlayer) {
        if (player !== done) return
        stopPlayer()
        playQueued()
    }

    private fun playQueued() {
        val now = SystemClock.elapsedRealtime()
        while (queued.isNotEmpty()) {
            val (cue, until) = queued.removeFirst()
            if (now <= until) {
                playNow(cue)
                return
            }
        }
    }

    private fun stopPlayer() {
        _currentClip.value = null
        preparing = false
        player?.let {
            it.setOnCompletionListener(null)
            it.setOnPreparedListener(null)
            it.setOnErrorListener(null)
            runCatching { if (it.isPlaying) it.stop() }
            it.release()
        }
        player = null
    }

    companion object {
        internal val REQUIRED_CLIPS: List<SelfieCue> = listOf(
            SelfieCue.Intro, SelfieCue.PoseLeadFirst, SelfieCue.Count(3), SelfieCue.Count(2), SelfieCue.Count(1),
            SelfieCue.Cheese, SelfieCue.Shutter, SelfieCue.Last, SelfieCue.AfFail, SelfieCue.Done, SelfieCue.Stop,
        ) + (1..SelfieShow.POSE_COUNT).map { SelfieCue.Pose(it) } +
            (1..SelfieShow.PRAISE_COUNT).map { SelfieCue.Praise(it) } +
            (0..SelfieShow.MAX_SHOTS_CUE).map { SelfieCue.Shots(it) }
        private const val MAX_QUEUE = 2
    }
}
