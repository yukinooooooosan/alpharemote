package org.staacks.alpharemote.ui.voice

import android.media.MediaPlayer
import android.os.Looper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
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
import org.staacks.alpharemote.selfie.SelfieCue
import org.staacks.alpharemote.selfie.SelfiePhase
import org.staacks.alpharemote.selfie.SelfieState
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [31, 36])
class VoicePreviewControllerTest {
    private val players = mutableListOf<MediaPlayer>()
    private val capture = MutableStateFlow(SelfieState())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val main get() = shadowOf(Looper.getMainLooper())
    private lateinit var controller: VoicePreviewController
    private val second = VoiceActor("second", "Second test actor", "kw_")

    @Before fun setup() {
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(1000, 50) }
        ShadowMediaPlayer.setCreateListener { player, _ -> players += player }
        controller = VoicePreviewController(RuntimeEnvironment.getApplication(), scope, capture,
            actors = VoiceLibrary.actors + second)
        controller.setActive(true)
    }

    @After fun cleanup() {
        controller.close()
        main.idle()
        scope.cancel()
        ShadowMediaPlayer.resetStaticState()
    }

    @Test fun newTapReplacesThePreviousClipAndCompletionClearsTheIndicator() {
        controller.play(SelfieCue.Pose(1))
        main.idleFor(Duration.ofMillis(60))
        assertEquals("kw_pose_01", controller.state.value.playingClip)
        val previous = players.single()
        controller.play(SelfieCue.Praise(1))
        main.idleFor(Duration.ofMillis(60))
        assertEquals(2, players.size)
        assertEquals(ShadowMediaPlayer.State.END, shadowOf(previous).state)
        assertEquals("kw_praise_01", controller.state.value.playingClip)
        main.idleFor(Duration.ofMillis(1100))
        assertNull(controller.state.value.playingClip)
    }

    @Test fun leavingTheTabStopsPreparationAndDoesNotResumeOnReturn() {
        controller.play(SelfieCue.Intro)
        main.idle()
        controller.setActive(false)
        controller.play(SelfieCue.Pose(1))
        main.idleFor(Duration.ofMillis(1200))
        assertEquals(1, players.size)
        assertEquals(ShadowMediaPlayer.State.END, shadowOf(players.single()).state)
        assertNull(controller.state.value.playingClip)
        controller.setActive(true)
        main.idleFor(Duration.ofMillis(1200))
        assertEquals(1, players.size)
    }

    @Test fun changingOrReselectingAnActorStopsThePreviousClip() {
        controller.play(SelfieCue.Pose(1))
        main.idleFor(Duration.ofMillis(60))
        controller.selectActor(second.id)
        main.idle()
        assertEquals(second, controller.state.value.actor)
        assertNull(controller.state.value.playingClip)
        assertEquals(ShadowMediaPlayer.State.END, shadowOf(players.single()).state)
        controller.play(SelfieCue.Praise(1))
        main.idleFor(Duration.ofMillis(60))
        controller.selectActor(second.id)
        main.idle()
        assertNull(controller.state.value.playingClip)
        assertTrue(players.all { shadowOf(it).state == ShadowMediaPlayer.State.END })
    }

    @Test fun shootingStopsPreviewAndBlocksNewTapsUntilShootingEnds() {
        controller.play(SelfieCue.Pose(1))
        main.idleFor(Duration.ofMillis(60))
        capture.value = SelfieState(phase = SelfiePhase.COUNTDOWN)
        main.idle()
        assertTrue(controller.state.value.shooting)
        assertNull(controller.state.value.playingClip)
        controller.play(SelfieCue.Praise(1))
        main.idle()
        assertEquals(1, players.size)
        assertEquals(ShadowMediaPlayer.State.END, shadowOf(players.single()).state)
        capture.value = SelfieState(phase = SelfiePhase.COMPLETED)
        main.idle()
        assertFalse(controller.state.value.shooting)
        controller.play(SelfieCue.Praise(1))
        main.idleFor(Duration.ofMillis(60))
        assertEquals(2, players.size)
        assertEquals("kw_praise_01", controller.state.value.playingClip)
    }

    @Test fun catalogueCoversEveryAudioFileWithTheActualSpokenReadings() {
        val groups = VoiceLibrary.groups(RuntimeEnvironment.getApplication())
        assertEquals(listOf(32, 20, 10, 6, 1), groups.map { it.lines.size })
        val lines = groups.flatMap { it.lines }
        assertEquals(69, lines.map { it.cue.clip }.distinct().size)
        assertEquals("かわいいっ！", lines.single { it.cue == SelfieCue.Praise(1) }.text)
        assertTrue(lines.all { it.text.isNotBlank() })
        assertEquals("other_pose_01", VoiceActor("other", "Other", "other_").resourceName(SelfieCue.Pose(1)))
    }
}
