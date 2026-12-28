package com.funbuddy.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.funbuddy.app.R
import com.funbuddy.app.Sound
import kotlinx.coroutines.launch

private const val BOUNCES = 3

@Composable
fun SplashScreen(onDone: () -> Unit) {
    val done by rememberUpdatedState(onDone)
    val logo = remember { Animatable(0f) }
    val props = remember { Animatable(0f) }
    val height = remember { Animatable(2.2f) } // 0 = feet on the trampoline, 1 = top of a bounce
    val squash = remember { Animatable(0f) }

    val landed = sounding(Sound.Splash)

    LaunchedEffect(Unit) {
        launch { logo.animateTo(1f, spring(0.45f, Spring.StiffnessLow)) }
        repeat(BOUNCES) { i ->
            height.animateTo(0f, tween(if (i == 0) 480 else 330, easing = FastOutLinearInEasing))
            if (i == 0) landed()
            if (i == 0) launch { props.animateTo(1f, spring(0.5f, Spring.StiffnessLow)) }
            squash.animateTo(1f, tween(80))
            launch { squash.animateTo(0f, spring(0.35f, Spring.StiffnessMedium)) }
            height.animateTo(1f, tween(380, easing = LinearOutSlowInEasing))
        }
        done()
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val unit = minOf(maxWidth, maxHeight * 0.5f)
        val high = maxHeight
        SunRays(Modifier.fillMaxSize())
        Trampoline(
            dip = { squash.value },
            modifier = Modifier.align(Alignment.TopCenter).offset(y = high * 0.72f).size(unit * 0.8f, unit * 0.28f),
        )
        Mascot(
            pose = Pose.Jump,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = high * 0.76f - unit * 0.72f)
                .width(unit * 0.62f)
                .graphicsLayer {
                    translationY = -height.value * 46.dp.toPx() + squash.value * 10.dp.toPx()
                    scaleX = 1f + squash.value * 0.14f
                    scaleY = 1f - squash.value * 0.16f
                    rotationZ = 4f
                    transformOrigin = TransformOrigin(0.5f, 1f)
                },
        )
        // Each prop pops out from the mascot to its own spot, given as a fraction of the screen.
        @Composable
        fun Prop(x: Float, y: Float, phase: Float, content: @Composable () -> Unit) = Box(
            Modifier
                .align(Alignment.Center)
                .graphicsLayer {
                    translationX = x * unit.toPx() * props.value
                    translationY = y * high.toPx() * props.value
                    scaleX = props.value
                    scaleY = props.value
                }
                .floating(phase),
        ) { content() }
        Prop(-0.36f, -0.11f, 0f) { StickerStar(FunColors.Pink, unit * 0.17f, depth = 0.7f) }
        Prop(-0.38f, 0.12f, 0.3f) { StickerStar(FunColors.Pink, unit * 0.17f, points = 6, depth = 0.7f) }
        Prop(-0.34f, 0.23f, 0.6f) { StickerStar(FunColors.Green, unit * 0.14f, depth = 0.7f) }
        Prop(0.36f, 0.22f, 0.2f) { StickerStar(FunColors.Sun, unit * 0.16f) }
        Prop(0.37f, -0.13f, 0.5f) {
            Image(painterResource(R.drawable.ic_photo), null, Modifier.size(unit * 0.17f))
        }
        Prop(0.38f, 0.1f, 0.8f) { GifCard() }
        Image(
            painterResource(R.drawable.logo),
            contentDescription = stringResource(R.string.app_name),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .safeDrawingPadding()
                .padding(top = high * 0.05f)
                .width(unit * 0.72f)
                .graphicsLayer {
                    scaleX = logo.value
                    scaleY = logo.value
                    rotationZ = (1f - logo.value) * -20f
                },
        )
        Text(
            stringResource(R.string.tagline),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding()
                .padding(bottom = high * 0.03f)
                .graphicsLayer { alpha = props.value.coerceIn(0f, 1f) },
        )
    }
}

@Composable
private fun GifCard() = Text(
    stringResource(R.string.gif),
    color = Color.White,
    style = MaterialTheme.typography.titleMedium,
    modifier = Modifier
        .graphicsLayer { rotationZ = 10f }
        .border(4.dp, Color.White, RoundedCornerShape(12.dp))
        .padding(3.dp)
        .background(FunColors.Purple, RoundedCornerShape(10.dp))
        .padding(horizontal = 10.dp, vertical = 14.dp),
)

@Composable
private fun Trampoline(dip: () -> Float, modifier: Modifier) = Canvas(modifier) {
    val w = size.width
    val ring = Size(w, size.height * 0.55f)
    val thick = size.height * 0.28f
    val beam = Path().apply {
        moveTo(w * 0.22f, ring.height * 0.5f)
        lineTo(w * 0.02f, -size.height * 1.6f)
        lineTo(w * 0.98f, -size.height * 1.6f)
        lineTo(w * 0.78f, ring.height * 0.5f)
        close()
    }
    drawPath(beam, Brush.verticalGradient(listOf(Color.Transparent, Color(0x88FFFFFF)), -size.height * 1.6f, ring.height * 0.5f))
    drawOval(Color(0x33A04A00), Offset(-w * 0.04f, thick * 1.25f), Size(w * 1.08f, ring.height))
    drawOval(Color(0xFFF58A00), Offset(0f, thick), ring)
    drawRect(Brush.horizontalGradient(listOf(Color(0xFFFFB400), Color(0xFFF58A00), Color(0xFFFFB400))), Offset(0f, ring.height / 2), Size(w, thick))
    drawOval(Color(0xFFFFC928), Offset.Zero, ring)
    val lower = dip() * ring.height * 0.1f
    drawOval(Color(0xFFFFE873), Offset(w * 0.1f, ring.height * 0.12f), Size(w * 0.8f, ring.height * 0.76f))
    drawOval(
        Brush.radialGradient(listOf(Color.White, Color(0x00FFFFFF)), Offset(w / 2, ring.height / 2 + lower), w * 0.3f),
        Offset(w * 0.16f, ring.height * 0.2f + lower), Size(w * 0.68f, ring.height * 0.6f),
    )
}
