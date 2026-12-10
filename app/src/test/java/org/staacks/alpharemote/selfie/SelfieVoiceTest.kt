package org.staacks.alpharemote.selfie

import android.media.MediaPlayer
import android.os.Looper
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowMediaPlayer
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [31, 36])
class SelfieVoiceTest {
    private val players = mutableListOf<MediaPlayer>()
    private lateinit var voice: SelfieVoice
    private val main get() = shadowOf(Looper.getMainLooper())

    @Before fun setup() {
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(300, 50) }
        ShadowMediaPlayer.setCreateListener { player, _ -> players += player }
        voice = SelfieVoice(RuntimeEnvironment.getApplication())
    }

    @After fun cleanup() {
        voice.release()
        main.idle()
        ShadowMediaPlayer.resetStaticState()
    }

    @Test fun everyScriptCueHasAnUncompressedOggResource() {
        val context = RuntimeEnvironment.getApplication()
        assertEquals(69, SelfieVoice.REQUIRED_CLIPS.size)
        assertTrue(voice.available)
        SelfieVoice.REQUIRED_CLIPS.forEach { cue ->
            val id = context.resources.getIdentifier(cue.clip, "raw", context.packageName)
            assertTrue("Missing ${cue.clip}", id != 0)
            context.resources.openRawResourceFd(id).use { fd -> assertTrue(fd.length > 0) }
            context.resources.openRawResource(id).use {
                assertEquals("OggS", String(it.readBytes().take(4).toByteArray(), Charsets.US_ASCII))
            }
        }
    }

    @Test fun countdownInterruptsPreparationAndDiscardsQueuedPraise() {
        voice.play(SelfieCue.Intro)
        main.idle()
        assertEquals(1, players.size)
        val intro = players.single()
        assertFalse(intro.isPlaying)
        voice.play(SelfieCue.Praise(1))
        main.idle()
        assertEquals(1, players.size)
        voice.play(SelfieCue.Count(3))
        main.idle()
        assertEquals(ShadowMediaPlayer.State.END, shadowOf(intro).state)
        assertEquals(2, players.size)
        main.idleFor(Duration.ofMillis(60))
        assertTrue(players.last().isPlaying)
        main.idleFor(Duration.ofMillis(400))
        assertEquals("Queued praise must not return after an interrupt", 2, players.size)
    }

    @Test fun finalResultPlaysAfterDoneWithoutOverlap() {
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(1000, 50) }
        voice.play(SelfieCue.Done)
        voice.play(SelfieCue.Shots(5))
        main.idleFor(Duration.ofMillis(60))
        assertEquals(1, players.size)
        val done = players.single()
        main.idleFor(Duration.ofMillis(1050))
        assertEquals(2, players.size)
        assertEquals(ShadowMediaPlayer.State.END, shadowOf(done).state)
        assertTrue(players.last().isPlaying)
    }

    @Test fun delayedPoseIsDroppedInsteadOfPlayingAfterItsSlot() {
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(1000, 50) }
        voice.play(SelfieCue.Intro)
        voice.play(SelfieCue.Pose(1))
        main.idleFor(Duration.ofMillis(1200))
        assertEquals(1, players.size)
    }

    @Test fun stopClearsSpeechAndQueueButAllowsANewSession() {
        voice.play(SelfieCue.Intro)
        voice.play(SelfieCue.Pose(1))
        main.idle()
        voice.stop()
        main.idleFor(Duration.ofMillis(500))
        assertEquals(1, players.size)
        assertEquals(ShadowMediaPlayer.State.END, shadowOf(players.single()).state)
        voice.play(SelfieCue.Intro)
        main.idleFor(Duration.ofMillis(60))
        assertEquals(2, players.size)
        assertTrue(players.last().isPlaying)
    }

    @Test fun releaseSuppressesAlreadyPostedAndFuturePlayback() {
        voice.play(SelfieCue.Intro)
        voice.release()
        voice.play(SelfieCue.Count(1))
        main.idleFor(Duration.ofMillis(1000))
        assertTrue(players.isEmpty())
    }
}
