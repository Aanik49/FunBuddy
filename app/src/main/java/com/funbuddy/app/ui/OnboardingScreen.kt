package com.funbuddy.app.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.funbuddy.app.R
import kotlinx.coroutines.launch

private class Page(
    @StringRes val title: Int,
    @StringRes val body: Int,
    val art: @Composable (size: Dp, active: Boolean) -> Unit,
)

private val Pages = listOf(
    Page(R.string.onboard_title, R.string.onboard_body) { size, active -> WelcomeArt(size, active) },
    Page(R.string.onboard_title_2, R.string.onboard_body_2) { size, active -> StickerMemeArt(size, active) },
    Page(R.string.onboard_title_3, R.string.onboard_body_3) { size, active -> GifArt(size, active) },
)

@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    val pager = rememberPagerState { Pages.size }
    val scope = rememberCoroutineScope()
    val last = pager.currentPage == Pages.lastIndex
    BackHandler(pager.currentPage > 0) { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } }

    BoxWithConstraints(Modifier.fillMaxSize().background(FunColors.Cream)) {
        val short = maxHeight < 480.dp
        Hills()
        Column(Modifier.fillMaxSize().safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.CenterEnd) {
                // Qualified: inside a Column the plain name would pick the ColumnScope version.
                androidx.compose.animation.AnimatedVisibility(pager.currentPage == 1, enter = fadeIn(), exit = fadeOut()) {
                    Text(
                        stringResource(R.string.skip),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.bouncyClick(onDone).padding(horizontal = 24.dp, vertical = 12.dp),
                    )
                }
            }
            HorizontalPager(pager, Modifier.weight(1f)) { index ->
                PageContent(Pages[index], active = pager.currentPage == index)
            }
            Dots(pager.currentPage, if (short) 8.dp else 18.dp)
            Row(
                Modifier
                    .padding(horizontal = 28.dp)
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .bouncyClick {
                        if (last) onDone() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                    }
                    .background(FunColors.Red, RoundedCornerShape(50))
                    .padding(vertical = if (short) 12.dp else 18.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnimatedContent(last, label = "button") {
                    Text(
                        stringResource(if (it) R.string.get_started else R.string.next),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Image(painterResource(R.drawable.ic_arrow), null, Modifier.size(22.dp))
            }
            Spacer(Modifier.height(if (short) 12.dp else 72.dp))
        }
    }
}

@Composable
private fun PageContent(page: Page, active: Boolean) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val scroll = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).heightIn(min = maxHeight).padding(horizontal = 20.dp)
    val wide = maxWidth > maxHeight * 1.4f
    val art = if (wide) minOf(maxHeight * 0.88f, maxWidth * 0.45f).coerceAtLeast(150.dp)
    else minOf(maxWidth * 0.9f, maxHeight * 0.62f).coerceAtLeast(200.dp)
    if (wide) {
        // Phone on its side: no room to stack, so the words go next to the picture.
        Row(
            scroll,
            horizontalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            page.art(art, active)
            Column(horizontalAlignment = Alignment.CenterHorizontally) { Words(page) }
        }
    } else {
        Column(scroll, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceEvenly) {
            page.art(art, active)
            Words(page)
        }
    }
}

@Composable
private fun Words(page: Page) {
    Text(
        stringResource(page.title),
        style = MaterialTheme.typography.headlineLarge.copy(lineBreak = LineBreak.Heading),
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(vertical = 8.dp).widthIn(max = 300.dp),
    )
    Text(
        stringResource(page.body),
        style = MaterialTheme.typography.bodyLarge.copy(lineBreak = LineBreak.Heading),
        textAlign = TextAlign.Center,
        modifier = Modifier.widthIn(max = 270.dp),
    )
}

@Composable
private fun Dots(current: Int, gap: Dp) {
    val place = stringResource(R.string.page_of, current + 1, Pages.size)
    Row(
        Modifier.padding(vertical = gap).semantics { contentDescription = place },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Pages.indices.forEach { i ->
            val width by animateDpAsState(if (i == current) 22.dp else 9.dp, label = "dot")
            val color by animateColorAsState(if (i == current) FunColors.Red else Color(0xFFDCC8A8), label = "dotColor")
            Box(Modifier.size(width, 9.dp).background(color, CircleShape))
        }
    }
}

@Composable
private fun Hills() = Canvas(Modifier.fillMaxSize()) {
    fun hill(color: Brush, from: Float, bend: Float, to: Float) = drawPath(
        Path().apply {
            moveTo(0f, size.height * from)
            quadraticTo(size.width * 0.45f, size.height * bend, size.width, size.height * to)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        },
        color,
    )
    hill(Brush.horizontalGradient(listOf(FunColors.Sun, FunColors.SunLight)), 0.9f, 0.96f, 0.9f)
    hill(Brush.horizontalGradient(listOf(FunColors.SunDeep, FunColors.Sun)), 0.93f, 0.95f, 1f)
}
