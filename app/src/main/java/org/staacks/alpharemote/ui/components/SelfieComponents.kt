package org.staacks.alpharemote.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.clearAndSetSemantics
import org.staacks.alpharemote.ui.appearance.AppSkin
import org.staacks.alpharemote.ui.selfie.FinderFonts
import org.staacks.alpharemote.ui.selfie.LocalSelfieSkin
import org.staacks.alpharemote.ui.selfie.StickerText
import org.staacks.alpharemote.ui.selfie.Kawaii
import org.staacks.alpharemote.ui.selfie.KawaiiPill
import androidx.compose.ui.graphics.Color

/** Shared visual components. All actions belong to their runtime adapters. */
@Composable
fun SelfiePage(tag: String, content: @Composable ColumnScope.() -> Unit) {
    SelfieBackdrop(Modifier.fillMaxSize().testTag(tag)) {
        Column(Modifier.fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp), content = content)
    }
}

@Composable
fun SelfiePageTitle(title: String, subtitle: String? = null, eyebrow: String? = null) {
    if (LocalSelfieSkin.current == AppSkin.KAWAII) {
        Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            StickerText(title, 40.sp, Kawaii.Pink, stroke = 12.dp,
                modifier = Modifier.semantics { heading() })
            subtitle?.let { KawaiiPill(it) }
        }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Simple skin: a camera-style readout above the title, as on the viewfinder.
        if (eyebrow != null && LocalSelfieSkin.current == AppSkin.SIMPLE) {
            Text(eyebrow, color = MaterialTheme.colorScheme.primary, fontFamily = FinderFonts.Mono,
                fontWeight = FontWeight.SemiBold, fontSize = 12.sp, letterSpacing = 3.sp)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.headlineLarge,
                modifier = Modifier.weight(1f).semantics { heading() })
        }
        subtitle?.let { SelfieNote(it) }
    }
}

@Composable
fun SelfieSection(title: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        title?.let { SelfieSectionTitle(it) }
        SelfiePanel {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp), content = content)
        }
    }
}

@Composable
fun SelfieSectionTitle(title: String, modifier: Modifier = Modifier) {
    val kawaii = LocalSelfieSkin.current == AppSkin.KAWAII
    if (kawaii) {
        KawaiiLabel(title, Kawaii.Yellow, Kawaii.Plum, tilt = -2f, modifier = modifier.semantics { heading() })
        return
    }
    Text(title, modifier.semantics { heading() },
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
fun SelfieNote(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
fun SelfiePrimaryButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier,
                        enabled: Boolean = true, stopping: Boolean = false) {
    val kawaii = LocalSelfieSkin.current == AppSkin.KAWAII
    if (kawaii) {
        val shape = RoundedCornerShape(48.dp)
        Box(Modifier.fillMaxWidth().background(if (stopping) Kawaii.Plum else Kawaii.DeepPlum, shape).padding(bottom = 8.dp)) {
            Button(onClick, modifier.fillMaxWidth().heightIn(min = 80.dp), enabled = enabled, shape = shape,
                border = BorderStroke(if (stopping) 5.dp else 6.dp, if (stopping) Kawaii.Plum else Color.White),
                colors = ButtonDefaults.buttonColors(containerColor = if (stopping) Color.White else Kawaii.Pink,
                    contentColor = if (stopping) Kawaii.Plum else Color.White)) {
                Text(label, fontFamily = Kawaii.Pop, fontSize = 24.sp, textAlign = TextAlign.Center)
            }
        }
        return
    }
    Button(onClick, modifier.fillMaxWidth().heightIn(min = 80.dp), enabled = enabled,
        shape = RoundedCornerShape(28.dp),
        // STOP is the only control while shooting: high-contrast inverse colors in every skin and theme.
        colors = if (stopping) ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.onBackground,
            contentColor = MaterialTheme.colorScheme.background) else ButtonDefaults.buttonColors()) {
        Text(label, style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold)
    }
}

/** One selection group, with full-sized targets and selected semantics for TalkBack. */
@Composable
fun SelfieSegmentedControl(label: String, choices: List<Pair<Int, String>>, selected: Int,
                           enabled: Boolean, tag: String, onSelected: (Int) -> Unit) {
    val kawaii = LocalSelfieSkin.current == AppSkin.KAWAII
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(if (kawaii) 20.dp else 16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest).padding(4.dp).selectableGroup()) {
            choices.forEach { (value, text) ->
                val checked = value == selected
                Surface(Modifier.weight(1f).heightIn(min = 48.dp)
                    .selectable(selected = checked, enabled = enabled, role = Role.RadioButton, onClick = { onSelected(value) })
                    .testTag("${tag}_$value"),
                    shape = RoundedCornerShape(if (kawaii) 16.dp else 12.dp),
                    // Selected choice is a filled pill so it reads at a glance, not only by bold text.
                    border = if (checked && kawaii) BorderStroke(2.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = .6f)) else null,
                    color = when {
                        checked && enabled -> MaterialTheme.colorScheme.primary
                        checked -> MaterialTheme.colorScheme.onSurface.copy(alpha = .12f)
                        else -> MaterialTheme.colorScheme.surfaceContainerHighest
                    }) {
                    Box(Modifier.padding(horizontal = 2.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
                        Text(text, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (checked) FontWeight.Bold else FontWeight.Normal,
                            color = if (!enabled) MaterialTheme.colorScheme.onSurface.copy(alpha = .38f)
                                else if (checked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

/** Decorative marks are excluded from accessibility labels and button text. */
@Composable
fun KawaiiAccent(modifier: Modifier = Modifier) {
    Text("♡ ✦", modifier.clearAndSetSemantics {}, color = MaterialTheme.colorScheme.primary,
        fontSize = 24.sp, fontWeight = FontWeight.Bold)
}
