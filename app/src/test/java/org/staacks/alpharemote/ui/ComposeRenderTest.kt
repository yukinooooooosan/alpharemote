package org.staacks.alpharemote.ui

import android.graphics.Bitmap
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.staacks.alpharemote.R
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.staacks.alpharemote.ui.about.AboutScreen
import org.staacks.alpharemote.ui.appearance.AppSkin
import org.staacks.alpharemote.ui.components.ConnectionPreviewSamples
import org.staacks.alpharemote.ui.components.SelfieNavigationBar
import org.staacks.alpharemote.ui.components.SelfieTextDialog
import org.staacks.alpharemote.ui.manual.KawaiiManualScreen
import org.staacks.alpharemote.ui.manual.ManualScreen
import org.staacks.alpharemote.ui.selfie.KawaiiPreviewSamples
import org.staacks.alpharemote.ui.selfie.KawaiiSelfieScreen
import org.staacks.alpharemote.ui.selfie.SelfiePreviewSamples
import org.staacks.alpharemote.ui.selfie.SelfieScreen
import org.staacks.alpharemote.ui.selfie.SelfieTheme
import org.staacks.alpharemote.ui.settings.ConnectionScreen
import org.staacks.alpharemote.ui.voice.VoiceLibrary
import org.staacks.alpharemote.ui.voice.VoicePreviewState
import org.staacks.alpharemote.ui.voice.VoiceScreen
import org.robolectric.RuntimeEnvironment
import java.io.File

/** Native Compose captures for visual inspection, without a camera or emulator.
 * Generated images stay under app/build; preview callbacks never invoke runtime adapters.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "ja-w393dp-h800dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ComposeRenderTest {
    @get:Rule val compose = createComposeRule()

    @Test fun captureFivePagesAndRunningStatesInBothThemes() {
        val page = mutableStateOf("selfie")
        val dark = mutableStateOf(false)
        val skin = mutableStateOf(AppSkin.SIMPLE)
        val sample = mutableStateOf(SelfiePreviewSamples.samples[1].state)
        val kawaii = mutableStateOf(KawaiiPreviewSamples.samples[1])
        compose.setContent {
            SelfieTheme(dark.value, skin.value) {
                Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f)) {
                // Each capture starts at the top, as in a fresh IDE preview.
                key(page.value, dark.value, skin.value) {
                    when (page.value) {
                        "manual" -> if (skin.value == AppSkin.KAWAII) KawaiiManualScreen() else ManualScreen()
                        "about" -> AboutScreen("0.1.11", 12, {}, {}, skin = skin.value)
                        "voice" -> VoiceScreen(VoicePreviewState(), VoiceLibrary.groups(RuntimeEnvironment.getApplication()),
                            VoiceLibrary.actors, {}, {}, {})
                        "voice-playing" -> VoiceScreen(VoicePreviewState(playingClip = "kw_pose_01"),
                            VoiceLibrary.groups(RuntimeEnvironment.getApplication()), VoiceLibrary.actors, {}, {}, {})
                        "help" -> SelfieTextDialog("接続できないとき", RuntimeEnvironment.getApplication().getString(
                            R.string.help_settings_connection_troubleshooting_text), {})
                        "connection" -> ConnectionScreen(ConnectionPreviewSamples.ready, {})
                        else -> if (skin.value == AppSkin.KAWAII) KawaiiSelfieScreen(kawaii.value.state, kawaii.value.show, {})
                            else SelfieScreen(sample.value, {})
                    }
                }
                }
                SelfieNavigationBar(when (page.value) {
                    "about" -> R.id.navigation_about
                    "voice", "voice-playing" -> R.id.navigation_voice
                    "connection", "help" -> R.id.navigation_settings
                    "manual" -> R.id.navigation_manual
                    else -> R.id.navigation_selfie
                }, {})
                }
            }
        }
        val directory = File("build/outputs/ui-previews").apply { mkdirs() }
        AppSkin.entries.forEach { style ->
            listOf(false, true).forEach { mode ->
                listOf("selfie", "voice", "voice-playing", "connection", "manual", "about", "help", "countdown", "focusing", "shooting", "fail", "done").forEach { name ->
                    compose.runOnIdle {
                        dark.value = mode
                        skin.value = style
                        page.value = name
                        sample.value = SelfiePreviewSamples.samples[when (name) {
                            "countdown" -> 2; "focusing" -> 3; "shooting" -> 4; "fail" -> 5; "done" -> 6; else -> 1
                        }].state
                        kawaii.value = KawaiiPreviewSamples.samples[when (name) {
                            "countdown" -> 3; "focusing" -> 4; "shooting" -> 5; "fail" -> 6; "done" -> 7; else -> 1
                        }]
                    }
                    val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
                    assertTrue(bitmap.width > 0 && bitmap.height > 0)
                    val colors = mutableSetOf<Int>()
                    for (y in 0 until bitmap.height step 8) for (x in 0 until bitmap.width step 8) colors.add(bitmap.getPixel(x, y))
                    assertTrue("$name capture must contain rendered content", colors.size > 10)
                    File(directory, "${style.storageId}-$name-${if (mode) "dark" else "light"}.png").outputStream().use {
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
                    }
                }
        }
        }
    }
}
