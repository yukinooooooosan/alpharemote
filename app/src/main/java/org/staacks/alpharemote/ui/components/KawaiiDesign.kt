package org.staacks.alpharemote.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.staacks.alpharemote.ui.selfie.Kawaii

/** The original SELFIE StickerCard / manual Step frame, shared without changing its design. */
internal fun Modifier.kawaiiCardFrame(shape: Shape = RoundedCornerShape(28.dp), fill: Color = Color.White): Modifier =
    background(Kawaii.Plum, shape).padding(bottom = 6.dp)
        .background(fill, shape).border(BorderStroke(5.dp, Kawaii.Plum), shape)

/** The manual's numbered step sticker; also used for play and navigation icons. */
@Composable
internal fun KawaiiBadge(color: Color, modifier: Modifier = Modifier, borderWidth: Dp = 5.dp,
                         content: @Composable BoxScope.() -> Unit) {
    Box(modifier.background(Kawaii.Plum, CircleShape).padding(bottom = 4.dp)
        .background(color, CircleShape).border(BorderStroke(borderWidth, Color.White), CircleShape),
        contentAlignment = Alignment.Center, content = content)
}

/** The manual's tilted flow chip, including its white border and plum shadow. */
@Composable
internal fun KawaiiLabel(text: String, fill: Color, ink: Color, tilt: Float = 0f, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(14.dp)
    Text(text, modifier.graphicsLayer { rotationZ = tilt }
        .background(Kawaii.Plum, shape).padding(bottom = 3.dp)
        .background(fill, shape).border(BorderStroke(3.dp, Color.White), shape)
        .padding(horizontal = 11.dp, vertical = 5.dp),
        color = ink, fontFamily = Kawaii.Pop, fontSize = 15.sp)
}

/** Camera extracted verbatim from the manual's placement illustration (250×120 design units). */
internal fun DrawScope.drawKawaiiCamera() {
    val line = Stroke(4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawRoundRect(Kawaii.Pink, Offset(26f, 20f), Size(18f, 12f), CornerRadius(4f))
    drawRoundRect(Kawaii.Plum, Offset(26f, 20f), Size(18f, 12f), CornerRadius(4f), style = line)
    drawRoundRect(Kawaii.Pink, Offset(14f, 28f), Size(60f, 40f), CornerRadius(10f))
    drawRoundRect(Kawaii.Plum, Offset(14f, 28f), Size(60f, 40f), CornerRadius(10f), style = line)
    drawCircle(Color.White, 12f, Offset(44f, 48f))
    drawCircle(Kawaii.Plum, 12f, Offset(44f, 48f), style = line)
}
