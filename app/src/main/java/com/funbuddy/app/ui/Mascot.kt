package com.funbuddy.app.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.funbuddy.app.R
import kotlin.math.PI
import kotlin.math.sin

/** [height] is how much of the 256-unit-wide drawing the pose needs. */
enum class Pose(internal val height: Float) { Bust(232f), Jump(286f), Pencil(286f), Scissors(232f), Hug(286f), Broom(232f) }

private const val W = 256f
private const val LINE = 5.5f
private const val GLOW = 15f

private val Outline = SolidColor(Color(0xFFC63D06))
private val Glow = SolidColor(FunColors.SunLight)
private val Skin = Brush.radialGradient(
    listOf(Color(0xFFFF9422), Color(0xFFFF7F0F), Color(0xFFF56505)), Offset(125f, 80f), 210f,
)
private val EyeWhite = Brush.verticalGradient(listOf(Color.White, Color(0xFFFFF3E2)), 50f, 120f)

private fun path(data: String) = PathParser().parsePathString(data).toPath()

/**
 * Buddy, traced from the approved pictures and drawn in code so each limb can move. Joined parts
 * are all stroked before any is filled: the fills hide the inner strokes and leave one outline.
 */
@Composable
fun Mascot(modifier: Modifier = Modifier, pose: Pose = Pose.Bust, glow: Boolean = pose == Pose.Jump) {
    val description = stringResource(R.string.mascot)
    val time = rememberInfiniteTransition(label = "mascot")
    val wave by time.animateFloat(
        0f, 1f, infiniteRepeatable(tween(1500, easing = LinearEasing)), label = "wave",
    )
    val eyeOpen by time.animateFloat(
        1f, 1f,
        infiniteRepeatable(
            keyframes {
                durationMillis = 3400
                1f at 3000
                0.08f at 3110
                1f at 3230
            },
        ),
        label = "blink",
    )
    val look by time.animateFloat(
        -1f, 1f, infiniteRepeatable(tween(2300), RepeatMode.Reverse), label = "look",
    )
    val freeArms = pose != Pose.Pencil
    val body = remember {
        path(
            "M83,36 C95,22 116,14 137,15 C133,18 129,21 128,25 C176,26 211,60 211,104 " +
                "C211,136 201,156 196,182 C191,210 166,224 134,224 C102,224 77,212 72,184 " +
                "C67,158 50,138 50,104 C50,74 64,48 83,36 Z",
        )
    }
    val mouth = remember { path("M124,111 C122,107 126,105 130,107 C140,110 150,108 158,102 C163,99 166,102 166,107 C166,126 158,140 146,140 C133,140 125,126 124,111 Z") }
    val tongue = remember { path("M130,130 C135,122 152,120 159,127 C156,135 151,140 146,140 C139,140 133,136 130,130 Z") }

    Canvas(modifier.aspectRatio(W / pose.height).semantics { contentDescription = description }) {
        val swing = sin(wave * 2 * PI).toFloat() * 8f
        scale(size.width / W, size.width / W, Offset.Zero) {
            fun backArm(brush: Brush, extra: Float) = withTransform({ rotate(-swing, Offset(196f, 130f)) }) {
                limb(brush, 41f + extra, Offset(188f, 138f), Offset(216f, 116f), Offset(220f, 72f))
            }
            fun frontArm(brush: Brush, extra: Float) = withTransform({ rotate(swing, Offset(76f, 142f)) }) {
                if (pose == Pose.Hug) limb(brush, 40f + extra, Offset(84f, 158f), Offset(52f, 172f), Offset(20f, 152f))
                else limb(brush, 42f + extra, Offset(84f, 150f), Offset(48f, 134f), Offset(35f, 99f))
            }
            fun legs(brush: Brush, extra: Float) = when (pose) {
                Pose.Bust, Pose.Scissors, Pose.Broom -> Unit
                Pose.Jump -> limb(brush, 37f + extra, Offset(164f, 198f), Offset(160f, 232f), Offset(143f, 262f))
                Pose.Pencil, Pose.Hug -> {
                    limb(brush, 38f + extra, Offset(154f, 204f), Offset(158f, 230f), Offset(160f, 262f))
                    limb(brush, 38f + extra, Offset(100f, 202f), Offset(80f, 222f), Offset(88f, 256f))
                }
            }
            fun torso(brush: Brush, extra: Float) {
                legs(brush, extra)
                if (freeArms) frontArm(brush, extra)
                drawPath(body, brush)
                if (extra > 0f) drawPath(body, brush, style = Stroke(extra, join = StrokeJoin.Round))
            }

            if (glow) { // for the splash, where he jumps in front of the sun
                backArm(Glow, GLOW)
                torso(Glow, GLOW)
            }
            if (freeArms) {
                backArm(Outline, LINE)
                backArm(Skin, 0f)
                withTransform({ rotate(-swing, Offset(196f, 130f)) }) { thumb(Offset(219f, 74f), 1f) }
            }
            torso(Outline, LINE)
            torso(Skin, 0f)
            if (freeArms && pose != Pose.Hug) {
                withTransform({ rotate(swing, Offset(76f, 142f)) }) {
                    if (pose == Pose.Scissors) scissors(Offset(30f, 62f), 20f + swing)
                    if (pose == Pose.Broom) broom()
                    thumb(Offset(36f, 100f), -1f)
                }
                val armpit = Path().apply {
                    moveTo(51f, 108f)
                    quadraticTo(56f, 126f, 74f, 136f)
                }
                drawPath(armpit, Outline, style = Stroke(LINE / 2, cap = StrokeCap.Round))
            }
            if (pose == Pose.Jump) {
                // The raised knee sits in front of the body, so it keeps its own outline.
                val from = Offset(108f, 200f)
                val to = Offset(98f, 214f)
                limb(Outline, 40f + LINE, from, from, to)
                limb(Skin, 40f, from, from, to)
            }

            drawOval(Color(0x40FF5A2A), Offset(70f, 112f), Size(22f, 11f))
            drawOval(Color(0x40FF5A2A), Offset(180f, 100f), Size(20f, 11f))
            eye(Offset(109f, 84f), 30f, 32f, eyeOpen, look)
            eye(Offset(158f, 77f), 27f, 29f, eyeOpen, look)
            drawPath(mouth, Color(0xFF43080A))
            drawPath(tongue, Color(0xFFFF2A22))
            drawPath(mouth, Color(0xFF7A1E08), style = Stroke(2f, join = StrokeJoin.Round))

            if (pose == Pose.Pencil) withTransform({ rotate(swing * 0.35f, Offset(150f, 178f)) }) {
                limb(Outline, 36f + LINE, Offset(204f, 160f), Offset(236f, 158f), Offset(238f, 128f))
                limb(Skin, 36f, Offset(204f, 160f), Offset(236f, 158f), Offset(238f, 128f))
                pencil()
                fist(Offset(238f, 126f))
                limb(Outline, 40f + LINE, Offset(88f, 158f), Offset(112f, 184f), Offset(154f, 178f))
                limb(Skin, 40f, Offset(80f, 152f), Offset(112f, 184f), Offset(154f, 178f))
                thumb(Offset(158f, 176f), -1f)
            }
        }
    }
}

private fun DrawScope.limb(brush: Brush, width: Float, from: Offset, bend: Offset, to: Offset) {
    val curve = Path().apply {
        moveTo(from.x, from.y)
        quadraticTo(bend.x, bend.y, to.x, to.y)
    }
    drawPath(curve, brush, style = Stroke(width, cap = StrokeCap.Round))
}

private fun DrawScope.fist(center: Offset) {
    drawCircle(Outline, 18f + LINE / 2, center)
    drawCircle(Skin, 18f, center)
    thumb(center, 1f)
}

/** The small curl that turns a round hand into a closed fist. [side] is 1 for the right hand. */
private fun DrawScope.thumb(center: Offset, side: Float) {
    val curl = Path().apply {
        moveTo(center.x - 6f * side, center.y - 5f)
        quadraticTo(center.x - 4f * side, center.y + 6f, center.x + 6f * side, center.y + 3f)
    }
    drawPath(curl, Outline, style = Stroke(LINE / 2, cap = StrokeCap.Round))
}

/** [open] is how far each blade swings out, in degrees. */
private fun DrawScope.scissors(pivot: Offset, open: Float) {
    for (side in listOf(-1f, 1f)) withTransform({ rotate(side * open, pivot) }) {
        val blade = Path().apply {
            moveTo(pivot.x - 5f, pivot.y + 6f)
            lineTo(pivot.x - 5f * side, pivot.y - 58f)
            lineTo(pivot.x + 5f, pivot.y + 6f)
            close()
        }
        drawPath(blade, Color(0xFF5B6478), style = Stroke(LINE, join = StrokeJoin.Round))
        drawPath(blade, Color(0xFFD5DBE6))
        val ring = pivot + Offset(-side * 5f, 22f)
        drawCircle(Color(0xFF4A1C9E), 12f, ring, style = Stroke(9f))
        drawCircle(FunColors.Purple, 12f, ring, style = Stroke(5.5f))
    }
    drawCircle(Color(0xFF5B6478), 4f, pivot)
}

/** Held upside down in the front hand, like a flag. */
private fun DrawScope.broom() {
    val edge = Color(0xFF8A3B08)
    val top = Offset(24f, 54f)
    val end = Offset(44f, 150f)
    drawLine(edge, top, end, 11f, StrokeCap.Round)
    drawLine(Color(0xFFC9803A), top, end, 11f - LINE, StrokeCap.Round)
    val bristles = path("M10,54 L38,48 C46,32 44,16 40,2 L-12,12 C-6,26 0,42 10,54 Z")
    drawPath(bristles, edge, style = Stroke(LINE, join = StrokeJoin.Round))
    drawPath(bristles, FunColors.SunLight)
    for (x in listOf(-1f, 12f, 25f)) drawLine(FunColors.SunDeep, Offset(x + 4f, 14f - x * 0.2f), Offset(17f + x * 0.4f, 44f), 3f, StrokeCap.Round)
    drawLine(FunColors.Red, Offset(9f, 53f), Offset(39f, 47f), 8f, StrokeCap.Round)
    // The fist closes over the handle.
    drawCircle(Skin, 17f, Offset(35f, 101f))
}

private fun DrawScope.pencil() = withTransform({
    translate(204f, 118f)
    rotate(27f, Offset.Zero)
}) {
    val edge = Color(0xFF8A3B08)
    fun part(color: Color, top: Float, height: Float, radius: Float = 0f) {
        drawRoundRect(color, Offset(-18f, top), Size(36f, height), CornerRadius(radius))
        drawRoundRect(edge, Offset(-18f, top), Size(36f, height), CornerRadius(radius), style = Stroke(LINE / 2))
    }
    part(Color(0xFFFF7D93), -112f, 34f, 11f)
    part(Color(0xFFFFB23E), -72f, 152f)
    drawRect(Color(0xFFFFCB6B), Offset(-16f, -70f), Size(9f, 148f))
    drawRect(Color(0xFFF08E1E), Offset(8f, -70f), Size(9f, 148f))
    part(Color(0xFFC9D0DC), -86f, 18f)
    drawLine(Color(0xFF8D97A8), Offset(-16f, -77f), Offset(16f, -77f), 2f)
    fun tip(color: Color, half: Float, top: Float) = drawPath(
        Path().apply {
            moveTo(-half, top)
            lineTo(half, top)
            lineTo(0f, 116f)
            close()
        },
        color,
    )
    tip(edge, 19.5f, 79f)
    tip(Color(0xFFFFE2B4), 16.5f, 81f)
    tip(FunColors.Navy, 6f, 102f)
}

private fun DrawScope.eye(center: Offset, rx: Float, ry: Float, open: Float, look: Float) =
    withTransform({ scale(1f, open, center) }) {
        drawOval(EyeWhite, center - Offset(rx, ry), Size(rx * 2, ry * 2))
        val pupil = center + Offset(3f + look * 3f, 3f)
        val r = rx * 0.58f
        drawCircle(Color(0xFF17100E), r, pupil)
        drawCircle(Color.White, r * 0.3f, pupil + Offset(r * 0.32f, -r * 0.46f))
        drawCircle(Color(0x88FFFFFF), r * 0.13f, pupil + Offset(-r * 0.4f, r * 0.45f))
    }
