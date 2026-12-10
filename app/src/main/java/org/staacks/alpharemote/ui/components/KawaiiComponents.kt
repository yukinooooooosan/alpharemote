package org.staacks.alpharemote.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import org.staacks.alpharemote.ui.appearance.AppSkin
import org.staacks.alpharemote.ui.selfie.Kawaii
import org.staacks.alpharemote.ui.selfie.LocalSelfieSkin
import org.staacks.alpharemote.ui.selfie.StitchedFrame
import org.staacks.alpharemote.ui.selfie.polkaDots

/** The same water-dot background and stitched frame as SELFIE and the manual. */
@Composable
fun SelfieBackdrop(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val kawaii = LocalSelfieSkin.current == AppSkin.KAWAII
    val background = MaterialTheme.colorScheme.background
    Box(modifier.then(if (kawaii) Modifier.drawBehind { polkaDots(Kawaii.Background) }
        else Modifier.background(background))) {
        if (kawaii) StitchedFrame()
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) { content() }
    }
}

/** Uses the original StickerCard / manual Step frame, rather than a second card style. */
@Composable
fun SelfiePanel(modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.surfaceContainerLow,
                content: @Composable () -> Unit) {
    if (LocalSelfieSkin.current == AppSkin.KAWAII) {
        val shape = RoundedCornerShape(28.dp)
        Box(modifier.kawaiiCardFrame(shape, color).padding(5.dp).clip(RoundedCornerShape(23.dp))) {
            CompositionLocalProvider(LocalContentColor provides Kawaii.Plum) { content() }
        }
    } else {
        Surface(modifier, shape = RoundedCornerShape(16.dp), color = color,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), content = content)
    }
}

/** Same camera drawing as the manual, positioned inside a standalone icon. */
@Composable
fun KawaiiCamera(modifier: Modifier = Modifier) {
    Canvas(modifier.size(76.dp, 64.dp).clearAndSetSemantics {}) {
        scale(size.width / 76f, pivot = Offset.Zero) {
            translate(-6f, -10f) { drawKawaiiCamera() }
        }
    }
}

/** Secondary actions use the manual's white / plum controls and camera-pill border. */
@Composable
fun SelfieOutlinedButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
                         content: @Composable RowScope.() -> Unit) {
    if (LocalSelfieSkin.current == AppSkin.KAWAII) {
        OutlinedButton(onClick, modifier.heightIn(min = 48.dp), enabled = enabled,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(3.dp, if (enabled) Kawaii.Plum else Kawaii.Missed),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = Color.White, contentColor = Kawaii.Plum,
                disabledContainerColor = Color.White, disabledContentColor = Kawaii.Missed),
            content = content)
    } else OutlinedButton(onClick, modifier, enabled = enabled, content = content)
}
