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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.funbuddy.app.R
import kotlin.math.PI
import kotlin.math.sin

internal enum class Legs { None, Stand, Run, Jump }

/** What the arms do. The front arm is the left one on screen. [Hold] keeps it before the body, [Both] does so with the two. */
internal enum class Arms { Wave, Hold, Both, Pencil }

/** [height] is how much of the 256-unit-wide drawing the pose needs. With a [sign] he hugs a round sign of that color. */
enum class Pose(
    internal val height: Float, internal val legs: Legs = Legs.None, internal val arms: Arms = Arms.Wave,
    internal val sign: Color? = null, internal val laughs: Boolean = false,
) {
    Bust(232f), Jump(286f, Legs.Jump), Pencil(286f, Legs.Stand, Arms.Pencil), Scissors(232f), Hug(286f, Legs.Stand), Broom(232f),
    StickerSign(286f, Legs.Stand, Arms.Hold, FunColors.Purple),
    MemeSign(286f, Legs.Stand, Arms.Both, FunColors.Crimson, laughs = true),
    GifSign(286f, Legs.Run, Arms.Hold, FunColors.Blue),
    Cut(286f, Legs.Stand), FilmRun(286f, Legs.Run, Arms.Hold), Laugh(286f, Legs.Stand, Arms.Both, laughs = true), Run(286f, Legs.Run),
    Camera(232f, arms = Arms.Hold), Letter(232f, arms = Arms.Hold), Picture(232f, arms = Arms.Hold), Film(232f, arms = Arms.Hold),
}

/** Middle and radius of the sign a pose holds, in units of the drawing. */
internal val SignCenter = Offset(130f, 194f)
internal const val SIGN_RADIUS = 50f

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
    val waves = pose.arms == Arms.Wave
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
            fun legs(brush: Brush, extra: Float) = when (pose.legs) {
                Legs.None -> Unit
                Legs.Run -> {
                    limb(brush, 38f + extra, Offset(156f, 198f), Offset(184f, 212f), Offset(200f, 240f))
                    limb(brush, 38f + extra, Offset(100f, 198f), Offset(70f, 212f), Offset(56f, 238f))
                }
                Legs.Jump -> limb(brush, 37f + extra, Offset(164f, 198f), Offset(160f, 232f), Offset(143f, 262f))
                Legs.Stand -> {
                    limb(brush, 38f + extra, Offset(154f, 204f), Offset(158f, 230f), Offset(160f, 262f))
                    limb(brush, 38f + extra, Offset(100f, 202f), Offset(80f, 222f), Offset(88f, 256f))
                }
            }
            fun torso(brush: Brush, extra: Float) {
                legs(brush, extra)
                if (waves) frontArm(brush, extra)
                drawPath(body, brush)
                if (extra > 0f) drawPath(body, brush, style = Stroke(extra, join = StrokeJoin.Round))
            }

            if (glow) { // for the splash, where he jumps in front of the sun
                backArm(Glow, GLOW)
                torso(Glow, GLOW)
            }
            if (pose == Pose.StickerSign) withTransform({
                rotate(-swing, Offset(196f, 130f))
                translate(130f, -18f)
                scale(0.52f, 0.52f, Offset.Zero)
            }) { pencil() }
            if (pose.legs == Legs.Run) motionLines()
            if (waves || pose.arms == Arms.Hold) {
                backArm(Outline, LINE)
                backArm(Skin, 0f)
                withTransform({ rotate(-swing, Offset(196f, 130f)) }) { thumb(Offset(219f, 74f), 1f) }
            }
            torso(Outline, LINE)
            torso(Skin, 0f)
            if (waves && pose != Pose.Hug) {
                withTransform({ rotate(swing, Offset(76f, 142f)) }) {
                    if (pose == Pose.Scissors || pose == Pose.Cut) scissors(Offset(30f, 62f), 20f + swing)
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
            if (pose.laughs) {
                laughingEye(Offset(109f, 88f), 22f)
                laughingEye(Offset(158f, 82f), 20f)
            } else {
                eye(Offset(109f, 84f), 30f, 32f, eyeOpen, look)
                eye(Offset(158f, 77f), 27f, 29f, eyeOpen, look)
            }
            drawPath(mouth, Color(0xFF43080A))
            drawPath(tongue, Color(0xFFFF2A22))
            drawPath(mouth, Color(0xFF7A1E08), style = Stroke(2f, join = StrokeJoin.Round))

            if (pose.sign != null) sign(pose.sign)
            if (pose.sign != null || pose.arms == Arms.Both) {
                limb(Outline, 36f + LINE, Offset(76f, 156f), Offset(46f, 190f), Offset(76f, 208f))
                limb(Skin, 36f, Offset(78f, 148f), Offset(46f, 190f), Offset(76f, 208f))
                if (pose.arms == Arms.Both) {
                    limb(Outline, 36f + LINE, Offset(190f, 154f), Offset(216f, 188f), Offset(184f, 208f))
                    limb(Skin, 36f, Offset(188f, 146f), Offset(216f, 188f), Offset(184f, 208f))
                }
            }

            when (pose) {
                Pose.Camera -> held(swing, Offset(50f, 198f)) { camera() }
                Pose.Letter -> held(swing, Offset(50f, 192f)) { letter() }
                Pose.Picture -> held(swing, Offset(46f, 206f)) { picture() }
                Pose.Film, Pose.FilmRun -> held(swing, Offset(26f, 200f)) { film() }
                else -> Unit
            }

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

private fun DrawScope.sign(color: Color) {
    drawCircle(lerp(color, FunColors.Navy, 0.35f), SIGN_RADIUS + LINE / 2, SignCenter)
    drawCircle(Brush.verticalGradient(listOf(lerp(color, Color.White, 0.22f), color), SignCenter.y - SIGN_RADIUS, SignCenter.y + SIGN_RADIUS), SIGN_RADIUS, SignCenter)
}

/** The front arm carries a [thing], which rocks a little. The arm goes behind it and the fist closes over it at [grip]. */
private fun DrawScope.held(swing: Float, grip: Offset, thing: DrawScope.() -> Unit) = withTransform({ rotate(swing * 0.4f, Offset(84f, 150f)) }) {
    limb(Outline, 38f + LINE, Offset(76f, 156f), Offset(44f, 176f), grip)
    limb(Skin, 38f, Offset(80f, 148f), Offset(44f, 176f), grip)
    thing()
    fist(grip)
}

/** A box with rounded corners around the origin, with an edge. */
private fun DrawScope.block(color: Color, edge: Color, wide: Float, high: Float, round: Float, middle: Offset = Offset.Zero) {
    val at = middle - Offset(wide / 2, high / 2)
    drawRoundRect(color, at, Size(wide, high), CornerRadius(round))
    drawRoundRect(edge, at, Size(wide, high), CornerRadius(round), style = Stroke(LINE * 0.8f))
}

private val Steel = Color(0xFF5B6478)

private fun DrawScope.camera() = withTransform({ translate(44f, 154f); rotate(-8f, Offset.Zero) }) {
    block(Color(0xFFD5DBE6), Steel, 34f, 20f, 6f, Offset(-6f, -40f))
    block(FunColors.Red, Steel, 16f, 10f, 4f, Offset(-38f, -37f))
    block(Color(0xFFF4F6FB), Steel, 116f, 74f, 14f)
    drawRect(Color(0xFFAEB7C9), Offset(-56f, 14f), Size(112f, 10f))
    drawCircle(Color(0xFF3A4256), 28f, Offset.Zero)
    drawCircle(Color(0xFF7D8AA5), 22f, Offset.Zero)
    drawCircle(Brush.radialGradient(listOf(Color(0xFF8FB4FF), Color(0xFF2A3F8F)), Offset(-6f, -6f), 20f), 16f, Offset.Zero)
    drawCircle(Color.White, 4.5f, Offset(-6f, -7f))
    drawCircle(FunColors.SunLight, 6f, Offset(43f, -22f))
}

private fun DrawScope.letter() = withTransform({ translate(44f, 146f); rotate(-12f, Offset.Zero) }) {
    fun shape(x: Float, y: Float) = Path().apply {
        for ((i, p) in listOf(-48 to -58, 48 to -58, 48 to -28, 16 to -28, 16 to 58, -16 to 58, -16 to -28, -48 to -28).withIndex()) {
            if (i == 0) moveTo(p.first + x, p.second + y) else lineTo(p.first + x, p.second + y)
        }
        close()
    }
    val shade = Color(0xFF9C2A63)
    drawPath(shape(7f, 6f), shade, style = Stroke(LINE * 2, join = StrokeJoin.Round))
    drawPath(shape(7f, 6f), shade)
    drawPath(shape(0f, 0f), Color.White, style = Stroke(LINE * 1.6f, join = StrokeJoin.Round))
    drawPath(shape(0f, 0f), Color.White)
}

private fun DrawScope.picture() = withTransform({ translate(42f, 158f); rotate(-9f, Offset.Zero) }) {
    block(Color.White, Steel, 112f, 100f, 8f)
    clipRect(-46f, -40f, 46f, 30f) {
        drawRect(Color(0xFFAEE3FF), Offset(-46f, -40f), Size(92f, 70f))
        drawCircle(FunColors.Sun, 11f, Offset(26f, -20f))
        drawPath(path("M-46,30 L-46,6 L-20,-18 L12,30 Z"), Color(0xFF2FB463))
        drawPath(path("M-14,30 L18,-4 L46,22 L46,30 Z"), Color(0xFF66D17F))
    }
}

/** A strip of film right across his belly: one curve, stroked again and again. */
private fun DrawScope.film() {
    fun strip(color: Color, width: Float, side: Float, vararg dash: Float) = drawPath(
        Path().apply {
            // Shifted square to the curve, so the holes stay on the strip up to its ends.
            moveTo(-34f - side * 0.44f, 166f + side * 0.9f)
            quadraticTo(80f, 226f + side, 220f + side * 0.37f, 170f + side * 0.93f)
        },
        color, style = Stroke(width, pathEffect = if (dash.isEmpty()) null else PathEffect.dashPathEffect(dash)),
    )
    strip(Color(0xFF8E9BB5), 70f, 0f)
    strip(Color(0xFF262D42), 65f, 0f)
    strip(Color(0xFFBFE6FF), 32f, 0f, 38f, 7f)
    for (side in listOf(-1f, 1f)) strip(Color.White, 7f, side * 26f, 8f, 9f)
}

/** Short lines beside him that say "this one moves". */
private fun DrawScope.motionLines() {
    for ((from, to) in listOf(
        Offset(20f, 118f) to Offset(28f, 88f), Offset(38f, 96f) to Offset(46f, 72f),
        Offset(236f, 176f) to Offset(230f, 206f), Offset(20f, 262f) to Offset(38f, 272f), Offset(216f, 272f) to Offset(234f, 262f),
    )) drawLine(FunColors.SunDeep, from, to, 6f, StrokeCap.Round)
}

/** Shut tight and curved up, as in a big laugh. */
private fun DrawScope.laughingEye(center: Offset, r: Float) = drawPath(
    Path().apply {
        moveTo(center.x - r, center.y + r * 0.45f)
        quadraticTo(center.x, center.y - r * 1.1f, center.x + r, center.y + r * 0.45f)
    },
    Color(0xFF17100E), style = Stroke(8f, cap = StrokeCap.Round),
)

private fun DrawScope.eye(center: Offset, rx: Float, ry: Float, open: Float, look: Float) =
    withTransform({ scale(1f, open, center) }) {
        drawOval(EyeWhite, center - Offset(rx, ry), Size(rx * 2, ry * 2))
        val pupil = center + Offset(3f + look * 3f, 3f)
        val r = rx * 0.58f
        drawCircle(Color(0xFF17100E), r, pupil)
        drawCircle(Color.White, r * 0.3f, pupil + Offset(r * 0.32f, -r * 0.46f))
        drawCircle(Color(0x88FFFFFF), r * 0.13f, pupil + Offset(-r * 0.4f, r * 0.45f))
    }
