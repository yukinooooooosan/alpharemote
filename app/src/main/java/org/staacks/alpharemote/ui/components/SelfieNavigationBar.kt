package org.staacks.alpharemote.ui.components

import androidx.compose.material3.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import org.staacks.alpharemote.R
import org.staacks.alpharemote.ui.appearance.AppSkin
import org.staacks.alpharemote.ui.selfie.LocalSelfieSkin
import org.staacks.alpharemote.ui.selfie.Kawaii
import androidx.compose.ui.graphics.Color

@Composable
fun SelfieNavigationBar(selected: Int, onSelect: (Int) -> Unit) {
    val tabs = listOf(
            Triple(R.id.navigation_selfie, R.drawable.ic_camera_black_24dp, R.string.selfie_title),
            Triple(R.id.navigation_voice, R.drawable.ic_voice, R.string.voice_title),
            Triple(R.id.navigation_settings, R.drawable.ic_settings_black_24dp, R.string.selfie_connection_title),
            Triple(R.id.navigation_manual, R.drawable.baseline_text_snippet_24, R.string.manual_title),
            Triple(R.id.navigation_about, R.drawable.ic_about_black_24dp, R.string.ui_settings_tab),
        )
    if (LocalSelfieSkin.current == AppSkin.KAWAII) {
        Column(Modifier.background(Color.White)) {
            HorizontalDivider(thickness = 4.dp, color = Kawaii.Plum)
            Row(Modifier.fillMaxWidth().windowInsetsPadding(NavigationBarDefaults.windowInsets)
                .padding(horizontal = 4.dp, vertical = 6.dp).selectableGroup(),
                verticalAlignment = Alignment.CenterVertically) {
                tabs.forEach { (id, icon, label) ->
                    val active = selected == id
                    val scale by animateFloatAsState(if (active) 1.06f else 1f, label = "tab_scale")
                    Column(Modifier.weight(1f).heightIn(min = 66.dp).clip(RoundedCornerShape(16.dp))
                        .selectable(active, role = Role.Tab, onClick = { onSelect(id) }).testTag("nav_$id")
                        .padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        KawaiiBadge(if (active) Kawaii.Pink else Kawaii.Background,
                            Modifier.graphicsLayer { scaleX = scale; scaleY = scale }.size(40.dp), borderWidth = 3.dp) {
                            Icon(painterResource(icon), null, Modifier.size(22.dp),
                                tint = if (active) Color.White else Kawaii.Plum)
                        }
                        Text(stringResource(label), fontFamily = Kawaii.Pop, fontSize = 10.sp,
                            textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 2.dp),
                            color = Kawaii.Plum)
                    }
                }
            }
        }
        return
    }
    NavigationBar(containerColor = MaterialTheme.colorScheme.background, tonalElevation = 0.dp) {
        tabs.forEach { (id, icon, label) ->
            NavigationBarItem(selected == id, { onSelect(id) },
                icon = { Icon(painterResource(icon), contentDescription = null) },
                label = { Text(stringResource(label)) }, modifier = Modifier.testTag("nav_$id"),
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant))
        }
    }
}
