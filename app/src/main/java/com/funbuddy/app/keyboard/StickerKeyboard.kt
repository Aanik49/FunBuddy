package com.funbuddy.app.keyboard

import android.content.ClipDescription
import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.net.Uri
import android.os.Build
import android.util.Log
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputContentInfo
import android.view.inputmethod.InputMethodManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.funbuddy.app.Language
import com.funbuddy.app.MainActivity
import com.funbuddy.app.data.STICKER_TYPE
import com.funbuddy.app.data.Sticker
import com.funbuddy.app.data.sharePicture
import com.funbuddy.app.data.stickerUri
import com.funbuddy.app.data.takesStickers
import com.funbuddy.app.funBuddy
import com.funbuddy.app.speaking
import com.funbuddy.app.ui.FunBuddyTheme
import com.funbuddy.app.ui.keyboard.KeyboardPanel
import kotlinx.coroutines.launch
import java.io.IOException

/** Why a tapped sticker did not reach the app. */
enum class Refusal { NoStickers, Failed }

/** The sticker keyboard. It only ever writes to the text field, and never reads from it. */
class StickerKeyboard : InputMethodService(), LifecycleOwner, SavedStateRegistryOwner {
    // Compose expects these from an Activity; a keyboard has to bring its own.
    private val registry = LifecycleRegistry(this)
    private val saved = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = registry
    override val savedStateRegistry get() = saved.savedStateRegistry

    /** The sticker the app would not take, and why. Shown as a card until answered. */
    private var refused by mutableStateOf<Pair<Sticker, Refusal>?>(null)

    /** The language the panel was made in. */
    private var language: Language? = null

    override fun onCreate() {
        super.onCreate()
        saved.performRestore(null)
        registry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
    }

    override fun onCreateInputView(): View {
        window.window?.decorView?.let {
            it.setViewTreeLifecycleOwner(this)
            it.setViewTreeSavedStateRegistryOwner(this)
        }
        // Dark system buttons under the keys: the panel is always light.
        window.window?.let { WindowCompat.getInsetsController(it, it.decorView).isAppearanceLightNavigationBars = true }
        language = funBuddy.store.language
        return ComposeView(speaking(language)).apply {
            setContent {
                FunBuddyTheme {
                    KeyboardPanel(
                        store = funBuddy.store,
                        works = funBuddy.works,
                        refused = refused,
                        onSticker = ::send,
                        onShare = ::share,
                        onDismiss = { refused = null },
                        onSwitch = ::switchBack,
                        onMake = ::openMaker,
                        onSpace = { currentInputConnection?.commitText(" ", 1) },
                        onDelete = { sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL) },
                    )
                }
            }
        }
    }

    override fun onStartInputView(editorInfo: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(editorInfo, restarting)
        if (language != funBuddy.store.language) setInputView(onCreateInputView())
    }

    // The full screen text box Android offers in landscape cannot take stickers.
    override fun onEvaluateFullscreenMode() = false

    // The card is about the field just left, so it must not follow the user to the next one.
    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        refused = null
    }

    override fun onWindowShown() {
        super.onWindowShown()
        registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    override fun onWindowHidden() {
        super.onWindowHidden()
        registry.handleLifecycleEvent(Lifecycle.Event.ON_STOP) // stops every animation
    }

    override fun onDestroy() {
        registry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        super.onDestroy()
    }

    private fun send(sticker: Sticker) {
        val editor = currentInputEditorInfo
        val connection = currentInputConnection
        if (editor == null || connection == null || !takesStickers(editor.contentMimeTypes)) {
            refused = sticker to Refusal.NoStickers
            return
        }
        withUri(sticker) { uri ->
            // The user may have moved to another chat while the file was made.
            if (currentInputEditorInfo !== editor) return@withUri
            val content = InputContentInfo(uri, ClipDescription("sticker", arrayOf(STICKER_TYPE)))
            if (connection.commitContent(content, InputConnection.INPUT_CONTENT_GRANT_READ_URI_PERMISSION, null)) {
                funBuddy.store.used(sticker.id)
            } else {
                refused = sticker to Refusal.NoStickers
            }
        }
    }

    private fun share(sticker: Sticker) = withUri(sticker) { uri ->
        refused = null
        startActivity(sharePicture(uri, STICKER_TYPE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        funBuddy.store.used(sticker.id)
    }

    private fun withUri(sticker: Sticker, use: (Uri) -> Unit) {
        lifecycleScope.launch {
            val uri = try {
                stickerUri(sticker)
            } catch (e: IOException) {
                Log.w("Keyboard", "Sticker file not ready", e)
                refused = sticker to Refusal.Failed
                return@launch
            }
            use(uri)
        }
    }

    private fun switchBack() {
        if (Build.VERSION.SDK_INT >= 28 && switchToPreviousInputMethod()) return
        getSystemService(InputMethodManager::class.java).showInputMethodPicker()
    }

    private fun openMaker() {
        requestHideSelf(0)
        startActivity(MainActivity.openMaker(this))
    }
}
