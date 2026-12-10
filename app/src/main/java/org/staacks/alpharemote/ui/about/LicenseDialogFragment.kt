package org.staacks.alpharemote.ui.about

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import org.staacks.alpharemote.R
import org.staacks.alpharemote.ui.components.SelfieTextDialog
import org.staacks.alpharemote.ui.components.ThemedTextDialogFragment

/** Bundled license remains selectable and readable without a network connection. */
class LicenseDialogFragment : ThemedTextDialogFragment() {
    @Composable
    override fun DialogBody() {
        val context = LocalContext.current
        val license = remember(context) { context.assets.open("GPL-3.0.txt").bufferedReader().use { it.readText() } }
        SelfieTextDialog(stringResource(R.string.selfie_about_license_button), license, ::dismiss, monospace = true)
    }
}
