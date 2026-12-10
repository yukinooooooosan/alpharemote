package org.staacks.alpharemote.ui.components

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.ViewModelProvider
import org.staacks.alpharemote.R
import org.staacks.alpharemote.ui.appearance.AppearanceViewModel
import org.staacks.alpharemote.ui.appearance.RuntimeSelfieTheme

/** Dialogs observe the same saved appearance as every tab. Content survives fragment recreation. */
abstract class ThemedTextDialogFragment : DialogFragment() {
    @Composable protected abstract fun DialogBody()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        ComposeView(requireContext()).apply {
            id = R.id.themed_dialog_compose_view
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            val appearance = ViewModelProvider(requireActivity())[AppearanceViewModel::class.java]
            setContent { RuntimeSelfieTheme(appearance) { DialogBody() } }
        }

    override fun onStart() {
        super.onStart()
        dialog?.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
    }
}

@Composable
fun SelfieTextDialog(title: String, text: String, onClose: () -> Unit,
                     monospace: Boolean = false, extra: @Composable ColumnScope.() -> Unit = {}) {
    Box(Modifier.fillMaxWidth().padding(16.dp)) {
        SelfiePanel(Modifier.fillMaxWidth()) {
            Column(Modifier.heightIn(max = 560.dp).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                SelfiePageTitle(title)
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())
                    .testTag("themed_dialog_body"), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    SelectionContainer {
                        Text(text, style = if (monospace) MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                            else MaterialTheme.typography.bodyMedium)
                    }
                    extra()
                }
                SelfieOutlinedButton(onClose, Modifier.fillMaxWidth().testTag("themed_dialog_close")) {
                    Text(stringResource(android.R.string.ok))
                }
            }
        }
    }
}
