package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CosmicNavy
import com.example.ui.theme.SkyHorizon
import com.example.ui.theme.SunnyGold
import kotlin.math.hypot

@Composable
fun VirtualJoystick(
    modifier: Modifier = Modifier,
    size: Dp = 144.dp,
    onMove: (x: Float, y: Float) -> Unit
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }

    Canvas(
        modifier = modifier
            .size(size)
            .testTag("virtual_joystick")
            .semantics { contentDescription = "Hareket kontrol çubuğu" }
            .pointerInput(Unit) {
                val maxRadius = this.size.width * 0.34f
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val center = Offset(this.size.width / 2f, this.size.height / 2f)

                    fun updateFromPos(pos: Offset) {
                        val dx = pos.x - center.x
                        val dy = pos.y - center.y
                        val dist = hypot(dx, dy)
                        val clamped = if (dist > maxRadius && dist > 0f) {
                            Offset(dx / dist * maxRadius, dy / dist * maxRadius)
                        } else {
                            Offset(dx, dy)
                        }
                        knobOffset = clamped
                        // +Y up for forward movement
                        onMove(clamped.x / maxRadius, -clamped.y / maxRadius)
                    }

                    updateFromPos(down.position)
                    down.consume()

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) {
                            knobOffset = Offset.Zero
                            onMove(0f, 0f)
                            break
                        }
                        updateFromPos(change.position)
                        change.consume()
                    }
                }
            }
    ) {
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val outerR = this.size.minDimension * 0.46f
        val knobR = this.size.minDimension * 0.21f

        // Soft translucent cosmic pad
        drawCircle(
            color = CosmicNavy.copy(alpha = 0.32f),
            radius = outerR,
            center = center
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.65f),
            radius = outerR,
            center = center,
            style = Stroke(width = 4.dp.toPx())
        )

        // Cardinal guide dots
        val dotDist = outerR * 0.68f
        val dotColor = Color.White.copy(alpha = 0.45f)
        drawCircle(dotColor, 3.5.dp.toPx(), Offset(center.x, center.y - dotDist))
        drawCircle(dotColor, 3.5.dp.toPx(), Offset(center.x, center.y + dotDist))
        drawCircle(dotColor, 3.5.dp.toPx(), Offset(center.x - dotDist, center.y))
        drawCircle(dotColor, 3.5.dp.toPx(), Offset(center.x + dotDist, center.y))

        // Thumb knob
        val knobCenter = center + knobOffset
        drawCircle(
            color = SkyHorizon.copy(alpha = 0.95f),
            radius = knobR,
            center = knobCenter
        )
        drawCircle(
            color = SunnyGold,
            radius = knobR * 0.72f,
            center = knobCenter
        )
        drawCircle(
            color = Color.White,
            radius = knobR,
            center = knobCenter,
            style = Stroke(width = 3.dp.toPx())
        )
    }
}
