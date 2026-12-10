package org.staacks.alpharemote.ui.voice

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.graphics.Color
import org.staacks.alpharemote.R
import org.staacks.alpharemote.selfie.SelfieCue
import org.staacks.alpharemote.ui.appearance.AppSkin
import org.staacks.alpharemote.ui.components.*
import org.staacks.alpharemote.ui.selfie.LocalSelfieSkin
import org.staacks.alpharemote.ui.selfie.SelfieTheme
import org.staacks.alpharemote.ui.selfie.Kawaii

@Composable
fun VoiceScreen(state: VoicePreviewState, groups: List<VoiceGroup>, actors: List<VoiceActor>,
                onActor: (String) -> Unit, onPlay: (SelfieCue) -> Unit, onStop: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val kawaii = LocalSelfieSkin.current == AppSkin.KAWAII
    val playingText = groups.flatMap { it.lines }.firstOrNull { it.cue.clip == state.playingClip }?.text
    SelfieBackdrop(Modifier.fillMaxSize().testTag("voice_screen")) {
        BoxWithConstraints(Modifier.fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))) {
            // Preserve list space at large font scales and on short displays.
            val compact = maxHeight < 540.dp || LocalDensity.current.fontScale > 1.3f
            Column(Modifier.fillMaxSize()) {
                if (!compact) Box(Modifier.padding(horizontal = 20.dp).padding(top = 16.dp, bottom = 4.dp)) {
                    SelfiePageTitle(stringResource(R.string.voice_title))
                }
                // Actor selection and STOP stay visible while the script list scrolls.
                SelfiePanel(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.fillMaxWidth()) {
                            SelfieOutlinedButton({ expanded = true }, Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                .testTag("voice_actor_selector"), enabled = !state.shooting) {
                                Icon(painterResource(R.drawable.ic_voice), contentDescription = null, modifier = Modifier.size(24.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    if (!compact) Text(stringResource(R.string.voice_actor), style = MaterialTheme.typography.labelSmall)
                                    Text(state.actor.name, style = MaterialTheme.typography.titleMedium)
                                }
                                Text("▾")
                            }
                            DropdownMenu(expanded && !state.shooting, { expanded = false }) {
                                actors.forEach { actor ->
                                    DropdownMenuItem(text = { Text(actor.name) },
                                        modifier = Modifier.testTag("voice_actor_${actor.id}"),
                                        onClick = { expanded = false; onActor(actor.id) })
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (kawaii && state.playingClip != null && !compact) PlayingNote()
                            Text(if (state.shooting) stringResource(R.string.voice_shooting)
                                else playingText?.let { stringResource(R.string.voice_now_playing, it) }
                                    ?: stringResource(R.string.voice_tap_to_play),
                                modifier = Modifier.weight(1f).testTag("voice_status"),
                                maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                            SelfieOutlinedButton(onStop, Modifier.testTag("voice_stop"), enabled = state.playingClip != null) {
                                Text(stringResource(R.string.voice_stop))
                            }
                        }
                        if (!compact) SelfieNote(stringResource(R.string.voice_volume_hint))
                    }
                }
                LazyColumn(Modifier.weight(1f).fillMaxWidth().testTag("voice_list"),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(if (kawaii) 12.dp else 8.dp)) {
                    groups.forEach { group ->
                        item(key = "category_${group.category.key}") {
                            SelfieSectionTitle(stringResource(group.category.title), Modifier.padding(top = 8.dp, bottom = 4.dp))
                        }
                        items(group.lines, key = { it.cue.clip }) { line ->
                            val playing = state.playingClip == line.cue.clip
                            val button: @Composable () -> Unit = {
                                OutlinedButton({ onPlay(line.cue) }, Modifier.fillMaxWidth().heightIn(min = 56.dp)
                                    .testTag("voice_clip_${line.cue.clip}"), enabled = !state.shooting,
                                    shape = if (kawaii) RoundedCornerShape(23.dp) else ButtonDefaults.outlinedShape,
                                    border = if (kawaii) null else BorderStroke(if (playing) 2.dp else 1.dp,
                                        if (playing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                                    colors = ButtonDefaults.outlinedButtonColors(containerColor = if (playing && kawaii)
                                        Kawaii.Yellow else if (playing) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)) {
                                    if (kawaii) KawaiiBadge(Kawaii.Pink, Modifier.size(36.dp), borderWidth = 3.dp) {
                                        Icon(painterResource(R.drawable.ic_voice_play), null, Modifier.size(16.dp), tint = Color.White)
                                    } else Icon(painterResource(R.drawable.ic_voice_play), contentDescription = null)
                                    Spacer(Modifier.width(12.dp))
                                    Text(line.text, Modifier.weight(1f), maxLines = 3, overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.bodyLarge)
                                    if (playing) Text(stringResource(R.string.voice_playing), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            if (kawaii) SelfiePanel(Modifier.fillMaxWidth(), content = button) else button()
                        }
                    }
                }
            }
        }
    }
}

/** This is a playback indicator, not a microphone level or recording control. */
@Composable
private fun PlayingNote() {
    val transition = rememberInfiniteTransition(label = "playing_note")
    val lift by transition.animateFloat(0f, -3f,
        infiniteRepeatable(tween(450), RepeatMode.Reverse), label = "note_lift")
    Text("♪", Modifier.offset { IntOffset(0, lift.dp.roundToPx()) }.clearAndSetSemantics {},
        color = Kawaii.Pink, style = MaterialTheme.typography.titleLarge)
}

@Preview(showBackground = true, locale = "ja", widthDp = 393, heightDp = 800)
@Composable
fun VoicePreview() {
    val groups = VoiceLibrary.groups(LocalContext.current)
    SelfieTheme(skin = AppSkin.KAWAII) { VoiceScreen(VoicePreviewState(), groups, VoiceLibrary.actors, {}, {}, {}) }
}
