package org.staacks.alpharemote.ui.help

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import org.staacks.alpharemote.R
import org.staacks.alpharemote.ui.components.SelfieNote
import org.staacks.alpharemote.ui.components.SelfieTextDialog
import org.staacks.alpharemote.ui.components.ThemedTextDialogFragment

class HelpDialogFragment : ThemedTextDialogFragment() {
    fun setContent(titleId: Int, textId: Int) = also {
        arguments = Bundle().apply { putInt("title", titleId); putInt("text", textId) }
    }

    @Composable
    override fun DialogBody() {
        SelfieTextDialog(
            stringResource(requireArguments().getInt("title")),
            stringResource(requireArguments().getInt("text")), ::dismiss
        ) {
            SelfieNote(stringResource(R.string.faq_more))
            val url = stringResource(R.string.faq_url)
            TextButton({ openURL(url) }, Modifier.fillMaxWidth().testTag("help_faq")) {
                Text(stringResource(R.string.faq))
            }
        }
    }

    fun openURL(target: String) { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target))) }
}
