package com.funbuddy.app

import android.app.Application
import android.content.Context
import com.funbuddy.app.data.Store
import com.funbuddy.app.data.Works
import com.funbuddy.app.data.gifShelf
import com.funbuddy.app.data.memeShelf

/** Holds what the app and the keyboard share. They run in one process, so a change in one shows in the other. */
class FunBuddyApp : Application() {
    val store by lazy { Store(this) }
    val sounds by lazy { Sounds(this, store) }
    val works by lazy { Works(this) }
    val memes by lazy { memeShelf(this) }
    val gifs by lazy { gifShelf(this) }
}

val Context.funBuddy get() = applicationContext as FunBuddyApp
