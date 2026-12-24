package com.mosman.wird.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/*
 * The tour's hand-drawn arrow.
 */

/**
 * Draws an organic, hand-drawn style curly arrow with a loop pointing directly at [target].
 */
internal fun DrawScope.drawCurlyArrow(
    start: Offset,
    target: Offset,
    pointingUp: Boolean,
    color: Color,
    strokeWidth: Float,
    pulseAlpha: Float,
) {
    val sx = start.x
    val sy = start.y
    val tx = target.x
    val ty = target.y
    val dx = tx - sx
    val dy = ty - sy
    val dist = hypot(dx, dy).coerceAtLeast(1f)

    // Unit normal vector (perpendicular to direction)
    val nx = -dy / dist
    val ny = dx / dist

    // Loop center at ~45% distance along the curve
    val loopCx = sx + dx * 0.45f + nx * 8.dp.toPx()
    val loopCy = sy + dy * 0.45f + ny * 8.dp.toPx()
    val loopR = 11.dp.toPx()

    // 1. Entry curve from start to loop entry
    val entryX = loopCx + nx * 4.dp.toPx()
    val entryY = loopCy + ny * 4.dp.toPx()
    val c1X = sx + dx * 0.15f + nx * 16.dp.toPx()
    val c1Y = sy + dy * 0.15f + ny * 16.dp.toPx()

    val path = Path().apply {
        moveTo(sx, sy)
        quadraticTo(c1X, c1Y, entryX, entryY)

        // 2. Loop curl (full 360 deg sweep)
        val baseAngle = atan2(entryY - loopCy, entryX - loopCx)
        val steps = 24
        for (i in 1..steps) {
            val t = i.toFloat() / steps
            val angle = if (pointingUp) {
                baseAngle + (Math.PI.toFloat() * 2.15f) * t
            } else {
                baseAngle - (Math.PI.toFloat() * 2.15f) * t
            }
            val px = loopCx + loopR * cos(angle)
            val py = loopCy + loopR * sin(angle)
            lineTo(px, py)
        }

        // 3. Exit curve from loop to target
        val c2X = tx + nx * 10.dp.toPx()
        val c2Y = ty - (dy * 0.20f)
        quadraticTo(c2X, c2Y, tx, ty)
    }

    // Glowing under-stroke
    drawPath(
        path = path,
        color = color.copy(alpha = 0.25f * pulseAlpha),
        style = Stroke(width = strokeWidth * 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    // Core stroke
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )

    // Arrowhead at target
    val c2X = tx + nx * 10.dp.toPx()
    val c2Y = ty - (dy * 0.20f)
    val tipDx = tx - c2X
    val tipDy = ty - c2Y
    val tipAngle = atan2(tipDy, tipDx)
    val wingLen = 11.dp.toPx()
    val wingAngle = 0.55f // ~31 degrees

    val w1X = tx - wingLen * cos(tipAngle - wingAngle)
    val w1Y = ty - wingLen * sin(tipAngle - wingAngle)
    val w2X = tx - wingLen * cos(tipAngle + wingAngle)
    val w2Y = ty - wingLen * sin(tipAngle + wingAngle)

    drawLine(
        color = color,
        start = target,
        end = Offset(w1X, w1Y),
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = color,
        start = target,
        end = Offset(w2X, w2Y),
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round,
    )

    // Focal beacon circle right at target point
    drawCircle(
        color = color.copy(alpha = 0.25f * pulseAlpha),
        radius = 8.dp.toPx(),
        center = target,
    )
    drawCircle(
        color = color,
        radius = 3.dp.toPx(),
        center = target,
    )
}
