package org.staacks.alpharemote.ui.voice

import android.media.MediaPlayer
import android.os.Looper
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.navigation.findNavController
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowMediaPlayer
import org.staacks.alpharemote.MainActivity
import org.staacks.alpharemote.R

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [31, 36], qualifiers = "ja-w393dp-h800dp")
class VoiceTabTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private val players = mutableListOf<MediaPlayer>()

    @Before fun setup() {
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(10000, 0) }
        ShadowMediaPlayer.setCreateListener { player, _ -> players += player }
    }

    @After fun cleanup() {
        compose.activity.navigateTo(R.id.navigation_selfie)
        shadowOf(Looper.getMainLooper()).idle()
        ShadowMediaPlayer.resetStaticState()
    }

    @Test fun previewWorksOfflineAndStopsWhenAnotherTabIsSelected() {
        compose.onNodeWithTag("nav_${R.id.navigation_voice}").performClick().assertIsSelected()
        compose.onNodeWithTag("voice_screen").assertExists()
        compose.onNodeWithTag("voice_actor_selector").assertTextContains("Zephyr")
        compose.onNodeWithTag("voice_clip_kw_pose_01").performClick()
        compose.runOnIdle {
            assertEquals(1, players.size)
            assertTrue(players.single().isPlaying)
            assertNull(shadowOf(RuntimeEnvironment.getApplication()).nextStartedService)
        }
        compose.onNodeWithTag("voice_stop").assertIsEnabled()
        compose.onNodeWithTag("nav_${R.id.navigation_manual}").performClick()
        compose.runOnIdle { assertEquals(ShadowMediaPlayer.State.END, shadowOf(players.single()).state) }
        compose.onNodeWithTag("nav_${R.id.navigation_voice}").performClick()
        compose.onNodeWithTag("voice_stop").assertIsNotEnabled()
        compose.runOnIdle { assertEquals(1, players.size) }
        compose.onNodeWithTag("voice_clip_kw_pose_01").performClick()
        compose.onNodeWithTag("voice_stop").assertIsEnabled()
        compose.activityRule.scenario.recreate()
        compose.onNodeWithTag("nav_${R.id.navigation_voice}").assertIsSelected()
        compose.onNodeWithTag("voice_actor_selector").assertTextContains("Zephyr")
        compose.onNodeWithTag("voice_stop").assertIsNotEnabled()
        compose.runOnIdle {
            assertEquals(2, players.size)
            assertTrue(players.all { shadowOf(it).state == ShadowMediaPlayer.State.END })
        }
    }

    @Test fun actorSelectionRemainsVisibleAfterScrollingAndReselectingStopsAudio() {
        compose.onNodeWithTag("nav_${R.id.navigation_voice}").performClick()
        compose.onNodeWithTag("voice_list").performScrollToNode(hasTestTag("voice_clip_kw_praise_01"))
        compose.onNodeWithTag("voice_clip_kw_praise_01").performClick()
        compose.onNodeWithTag("voice_actor_selector").assertIsDisplayed().performClick()
        compose.onNodeWithTag("voice_actor_zephyr").performClick()
        compose.onNodeWithTag("voice_stop").assertIsNotEnabled()
        compose.runOnIdle { assertTrue(players.all { shadowOf(it).state == ShadowMediaPlayer.State.END }) }
        compose.onNodeWithTag("voice_list").performScrollToNode(hasTestTag("voice_clip_kw_shutter"))
        compose.onNodeWithTag("voice_clip_kw_shutter").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "ja-w320dp-h480dp")
    fun actorStopAndFinalLineFitOnSmallScreensWithLargeText() {
        compose.runOnIdle { RuntimeEnvironment.setFontScale(1.5f) }
        compose.onNodeWithTag("nav_${R.id.navigation_about}").performClick()
        compose.onNodeWithTag("skin_1").performScrollTo().performClick()
        compose.onNodeWithTag("nav_${R.id.navigation_voice}").performClick()
        compose.onNodeWithTag("voice_actor_selector").assertIsDisplayed()
        compose.onNodeWithTag("voice_stop").assertIsDisplayed()
        compose.onNodeWithTag("voice_list").performScrollToNode(hasTestTag("voice_clip_kw_shutter"))
        compose.onNodeWithTag("voice_clip_kw_shutter").assertIsDisplayed()
        compose.onNodeWithTag("voice_actor_selector").assertIsDisplayed()
    }
}
