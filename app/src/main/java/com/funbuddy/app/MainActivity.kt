package com.funbuddy.app

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.funbuddy.app.data.Badge
import com.funbuddy.app.data.Made
import com.funbuddy.app.data.StorageModel
import com.funbuddy.app.data.Store
import com.funbuddy.app.maker.GifModel
import com.funbuddy.app.maker.MakerModel
import com.funbuddy.app.maker.MemeModel
import com.funbuddy.app.ui.BottomBar
import com.funbuddy.app.ui.FunBuddyTheme
import com.funbuddy.app.ui.FunColors
import com.funbuddy.app.ui.GifsPage
import com.funbuddy.app.ui.HomeScreen
import com.funbuddy.app.ui.MemesPage
import com.funbuddy.app.ui.OnboardingScreen
import com.funbuddy.app.ui.ProfilePage
import com.funbuddy.app.ui.SettingsScreen
import com.funbuddy.app.ui.SplashScreen
import com.funbuddy.app.ui.StickersPage
import com.funbuddy.app.ui.StorageScreen
import com.funbuddy.app.ui.Tab
import com.funbuddy.app.ui.Tool
import com.funbuddy.app.ui.keyboard.KeyboardSetupScreen
import com.funbuddy.app.ui.maker.GifScreen
import com.funbuddy.app.ui.maker.MakerScreen
import com.funbuddy.app.ui.maker.MemeScreen
import com.funbuddy.app.ui.maker.ProblemToast

private enum class Stage { Splash, Onboarding, Main }

class MainActivity : ComponentActivity() {
    private val maker: MakerModel by viewModels()
    private val memes: MemeModel by viewModels()
    private val gifs: GifModel by viewModels()
    private val storage: StorageModel by viewModels()

    /** The keyboard's "Make" key asked for the Sticker Maker; false once it is open. */
    private var makerAsked by mutableStateOf(false)

    override fun attachBaseContext(base: Context) = super.attachBaseContext(base.speaking(base.funBuddy.store.language))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The theme is always light, so system bar icons stay dark even in system dark mode.
        val bars = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(bars, bars)
        // The phone's top bar stays away; a swipe down from the top shows it for a moment.
        WindowCompat.getInsetsController(window, window.decorView).run {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.statusBars())
        }
        val store = funBuddy.store
        if (savedInstanceState == null) makerAsked = intent.getBooleanExtra(OPEN_MAKER, false)
        setContent {
            FunBuddyTheme {
                var stage by rememberSaveable { mutableStateOf(Stage.Splash) }
                AnimatedContent(
                    stage,
                    transitionSpec = {
                        fadeIn(tween(450)) + scaleIn(tween(450), 1.08f) togetherWith
                            fadeOut(tween(350)) + scaleOut(tween(450), 0.94f)
                    },
                    modifier = Modifier.background(FunColors.Sun),
                    label = "stage",
                ) { current ->
                    when (current) {
                        Stage.Splash -> SplashScreen {
                            stage = if (store.onboarded) Stage.Main else Stage.Onboarding
                        }
                        Stage.Onboarding -> {
                            // Seen before means it was opened from Settings, so Back returns to the app.
                            BackHandler(store.onboarded) { stage = Stage.Main }
                            OnboardingScreen {
                                store.finishOnboarding()
                                stage = Stage.Main
                            }
                        }
                        Stage.Main -> MainScreen(store, maker, memes, gifs, storage, makerAsked, { makerAsked = false }) { stage = Stage.Onboarding }
                    }
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        maker.flush()
        memes.flush()
        gifs.flush()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(OPEN_MAKER, false)) makerAsked = true
    }

    companion object {
        private const val OPEN_MAKER = "open_maker"

        /** Opens the Sticker Maker from outside the app's own screens, in the running app if there is one. */
        fun openMaker(context: Context) = Intent(context, MainActivity::class.java).putExtra(OPEN_MAKER, true)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }
}

/** Plays a sound when something is saved or a badge is won, whatever page did it. */
@Composable
private fun WinSounds(store: Store, maker: MakerModel, memes: MemeModel, gifs: GifModel) {
    val sounds = LocalContext.current.funBuddy.sounds
    val stickers = maker.works.stickers
    val made = memes.shelf.finished + gifs.shelf.finished
    val total = Made(stickers.size, memes.shelf.finished.size, gifs.shelf.finished.size)
    val now = Progress(
        (stickers.map { it.file } + made.map { it.file }).toSet(), Badge.entries.filter { it.earned(total, store.favorites.size) }.toSet(),
    )
    var before by remember { mutableStateOf(now) }
    LaunchedEffect(now) {
        soundFor(before, now)?.let(sounds::play)
        before = now
    }
}

@Composable
private fun MainScreen(
    store: Store, maker: MakerModel, memes: MemeModel, gifs: GifModel, storage: StorageModel,
    makerAsked: Boolean, onMakerOpen: () -> Unit, onWelcome: () -> Unit,
) {
    var tab by rememberSaveable { mutableStateOf(Tab.Home) }
    // Titles of the opened tool or settings pages, the one on show last; empty while a tab is showing.
    var opened by rememberSaveable { mutableStateOf(emptyList<Int>()) }
    val open = { page: Int -> opened = opened + page }
    val close = { opened = opened.dropLast(1) }
    // Id of the pack My Stickers shows alone; null shows every sticker.
    var pack by rememberSaveable { mutableStateOf<String?>(null) }
    // Keeps each tab's scroll place and filter while another tab shows.
    val tabs = rememberSaveableStateHolder()
    BackHandler(tab != Tab.Home) { tab = Tab.Home }
    BackHandler(opened.isNotEmpty(), close)
    ProblemToast(maker)
    ProblemToast(memes)
    ProblemToast(gifs)
    WinSounds(store, maker, memes, gifs)
    LaunchedEffect(makerAsked) {
        if (makerAsked) {
            opened = listOf(Tool.StickerMaker.label)
            onMakerOpen()
        }
    }

    AnimatedContent(
        opened.lastOrNull(),
        transitionSpec = { fadeIn() + scaleIn(initialScale = 0.92f) togetherWith fadeOut() },
        label = "page",
    ) { page ->
        if (page == Tool.StickerMaker.label) {
            MakerScreen(maker, pack, close) { savedIn ->
                pack = savedIn
                tab = Tab.Stickers
                opened = emptyList()
            }
        } else if (page == Tool.MemeCreator.label) {
            MemeScreen(memes, maker.works.stickers, close) {
                tab = Tab.Memes
                opened = emptyList()
            }
        } else if (page == Tool.GifMaker.label) {
            GifScreen(gifs, maker.works.stickers, close) {
                tab = Tab.Gifs
                opened = emptyList()
            }
        } else if (page == Tool.StickerKeyboard.label) {
            KeyboardSetupScreen(close)
        } else if (page == R.string.settings) {
            SettingsScreen(store, storage, close, { open(Tool.StickerKeyboard.label) }, { open(R.string.storage) }, onWelcome)
        } else if (page == R.string.storage) {
            StorageScreen(storage, listOf(maker, memes, gifs), close)
        } else {
            Box(Modifier.fillMaxSize().background(FunColors.Cream)) {
                AnimatedContent(
                    tab,
                    transitionSpec = {
                        val side = if (targetState > initialState) 1 else -1
                        slideInHorizontally(tween(380)) { it * side / 3 } + fadeIn(tween(380)) togetherWith
                            slideOutHorizontally(tween(380)) { -it * side / 3 } + fadeOut(tween(220))
                    },
                    label = "tab",
                ) { current ->
                    val settings = { open(R.string.settings) }
                    tabs.SaveableStateProvider(current) {
                        when (current) {
                            Tab.Home -> HomeScreen(
                                maker.works.stickers, memes.shelf.finished + gifs.shelf.finished,
                                onTool = { open(it.label) },
                                onSettings = settings,
                                onTab = { tab = it },
                            )
                            Tab.Stickers -> StickersPage(store, maker, pack, { pack = it }, settings) { open(Tool.StickerMaker.label) }
                            Tab.Memes -> MemesPage(store, memes, settings) { open(Tool.MemeCreator.label) }
                            Tab.Gifs -> GifsPage(store, gifs, settings) { open(Tool.GifMaker.label) }
                            Tab.Profile -> ProfilePage(
                                store, maker.works.stickers, memes.shelf.finished, gifs.shelf.finished, { tab = it }, settings,
                            ) { open(it.label) }
                        }
                    }
                }
                BottomBar(tab, { tab = it }, Modifier.align(Alignment.BottomCenter))
            }
        }
    }
}
