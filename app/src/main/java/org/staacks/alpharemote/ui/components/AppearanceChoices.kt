package org.staacks.alpharemote.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.staacks.alpharemote.R
import org.staacks.alpharemote.ui.appearance.AppSkin
import org.staacks.alpharemote.ui.selfie.SelfieTheme
import org.staacks.alpharemote.ui.selfie.Kawaii
import org.staacks.alpharemote.ui.selfie.LocalSelfieSkin

@Composable
fun AppearanceChoices(selected: AppSkin, enabled: Boolean, onSelected: (AppSkin) -> Unit) {
    val kawaii = LocalSelfieSkin.current == AppSkin.KAWAII
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.ui_skin), style = MaterialTheme.typography.labelLarge)
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AppSkin.entries.forEach { skin ->
                val checked = selected == skin
                val shape = RoundedCornerShape(18.dp)
                Surface(Modifier.weight(1f).clip(shape)
                    .selectable(checked, enabled = enabled, role = Role.RadioButton, onClick = { onSelected(skin) })
                    .testTag("skin_${skin.ordinal}"), shape = shape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(if (kawaii && checked) 5.dp else if (checked || kawaii) 3.dp else 1.dp,
                        if (kawaii && checked) Kawaii.Pink else if (checked) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant)) {
                    Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // These are illustrations only, with no nested controls or stored settings.
                        SelfieTheme(skin = skin, darkTheme = false) {
                            Box(Modifier.fillMaxWidth().height(80.dp).clip(RoundedCornerShape(12.dp)).clearAndSetSemantics {}) {
                                if (skin == AppSkin.KAWAII) {
                                    SelfieBackdrop(Modifier.fillMaxSize()) {
                                        KawaiiCamera(Modifier.align(Alignment.Center).size(64.dp, 54.dp))
                                    }
                                } else {
                                    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
                                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                        Text("[ 5 ]", color = MaterialTheme.colorScheme.onBackground, fontSize = 28.sp,
                                            fontWeight = FontWeight.Bold)
                                        Box(Modifier.size(9.dp).background(Color(0xFFFFB020), CircleShape))
                                    }
                                }
                            }
                        }
                        Text(stringResource(if (skin == AppSkin.KAWAII) R.string.ui_skin_kawaii else R.string.ui_skin_simple),
                            style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center,
                            color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
    }
}
