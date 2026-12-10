package org.staacks.alpharemote.ui

import android.os.Looper
import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.DialogInterface
import android.widget.TextView
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.navigation.findNavController
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlertDialog
import org.robolectric.shadows.ShadowDialog
import org.staacks.alpharemote.MainActivity
import org.staacks.alpharemote.R

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [31, 36], qualifiers = "ja-w393dp-h800dp")
class AppFlowTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun tabTapsRestoreManualExpansionAndSelectedTabAfterRecreation() {
        // Other flows exercise persisted kawaii; this FAQ belongs to Simple.
        compose.onNodeWithTag("nav_${R.id.navigation_about}").performClick()
        compose.onNodeWithTag("skin_0").performScrollTo().performClick()
        compose.onNodeWithTag("nav_${R.id.navigation_manual}").performClick().assertIsSelected()
        compose.onNodeWithTag("faq_single").performScrollTo().performClick()
        compose.onNodeWithTag("faq_single_body").assertExists()
        compose.onNodeWithTag("nav_${R.id.navigation_about}").performClick().assertIsSelected()
        compose.onNodeWithTag("nav_${R.id.navigation_manual}").performClick().assertIsSelected()
        compose.onNodeWithTag("faq_single_body").assertExists()
        compose.activityRule.scenario.recreate()
        compose.onNodeWithTag("nav_${R.id.navigation_manual}").assertIsSelected()
        compose.onNodeWithTag("faq_single_body").assertExists()
        compose.onNodeWithTag("nav_${R.id.navigation_selfie}").performClick().assertIsSelected()
        compose.onNodeWithTag("selfie_screen").assertExists()
        compose.runOnIdle {
            assertEquals(R.id.navigation_selfie,
                compose.activity.findNavController(R.id.nav_host_fragment_activity_main).currentDestination?.id)
        }
    }

    @Test fun aboutLicenseButtonOpensExactBundledGplOffline() {
        compose.onNodeWithTag("nav_${R.id.navigation_about}").performClick()
        compose.onNodeWithTag("license_button").performScrollTo().performClick()
        val expected = compose.activity.assets.open("GPL-3.0.txt").bufferedReader().use { it.readText() }
        compose.onNodeWithText(expected).assertExists()
        compose.onNodeWithTag("themed_dialog_close").performClick()
        compose.onNodeWithTag("themed_dialog_body").assertDoesNotExist()
    }

    @Test fun kawaiiHelpKeepsItsContentAfterActivityRecreation() {
        compose.onNodeWithTag("nav_${R.id.navigation_about}").performClick()
        compose.onNodeWithTag("skin_1").performScrollTo().performClick()
        compose.onNodeWithTag("nav_${R.id.navigation_settings}").performClick()
        compose.onNodeWithTag("connection_help").performScrollTo().performClick()
        val text = compose.activity.getString(R.string.help_settings_connection_troubleshooting_text)
        compose.onNodeWithText(text).assertExists()
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText(text).assertExists()
        compose.onNodeWithTag("help_faq").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("themed_dialog_close").performClick()
        compose.onNodeWithTag("connection_screen").assertExists()
    }

    @Test fun pairingButtonStillUsesExistingCameraPreparationAndCancel() {
        compose.runOnIdle {
            shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(Manifest.permission.BLUETOOTH_CONNECT)
            shadowOf(BluetoothAdapter.getDefaultAdapter()).setState(BluetoothAdapter.STATE_ON)
        }
        compose.onNodeWithTag("nav_${R.id.navigation_about}").performClick()
        compose.onNodeWithTag("skin_1").performScrollTo().performClick()
        compose.onNodeWithTag("nav_${R.id.navigation_settings}").performClick()
        compose.onNodeWithTag("pair_camera").performScrollTo().assertIsEnabled().performClick()
        compose.runOnIdle {
            val dialog = ShadowAlertDialog.getLatestAlertDialog()
            assertNotNull(dialog)
            val floating = android.util.TypedValue()
            assertTrue(dialog.context.theme.resolveAttribute(android.R.attr.windowIsFloating, floating, true))
            assertTrue(floating.data != 0)
            assertEquals(compose.activity.getString(R.string.settings_camera_add_info),
                dialog.findViewById<TextView>(android.R.id.message).text.toString())
            dialog.getButton(DialogInterface.BUTTON_NEGATIVE).performClick()
            shadowOf(Looper.getMainLooper()).idle()
            assertFalse(dialog.isShowing)
            assertNull(shadowOf(RuntimeEnvironment.getApplication()).nextStartedService)
        }
        compose.onNodeWithTag("connection_screen").assertExists()
    }
}
