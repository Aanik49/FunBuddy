package com.funbuddy.app.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.funbuddy.app.Language

/** The only owner of small saved facts. Screens read the fields and call the functions. */
class Store(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("app", Context.MODE_PRIVATE)

    val onboarded get() = prefs.getBoolean("onboarded", false)

    var favorites by mutableStateOf(prefs.getStringSet("favorites", null).orEmpty().toSet())
        private set

    /** Null until the user picks a name. */
    var name by mutableStateOf(prefs.getString("name", null))
        private set

    /** The picture on the profile. */
    var buddy by mutableStateOf(prefs.getString("buddy", null).let { saved -> BuddyLook.entries.find { it.name == saved } } ?: BuddyLook.Waves)
        private set

    /** Ids of stickers sent from the keyboard, newest first. */
    var recent by mutableStateOf(prefs.getString("recent", null).orEmpty().split(',').filter { it.isNotEmpty() })
        private set

    /** Whether taps give a small buzz, in the app and on the keyboard. */
    var buzz by mutableStateOf(prefs.getBoolean("buzz", true))
        private set

    fun setBuzzing(on: Boolean) {
        buzz = on
        prefs.edit().putBoolean("buzz", on).apply()
    }

    /** Whether the app plays its short sounds. The keyboard never does. */
    var sounds by mutableStateOf(prefs.getBoolean("sounds", true))
        private set

    fun setSounding(on: Boolean) {
        sounds = on
        prefs.edit().putBoolean("sounds", on).apply()
    }

    /** Null until the user picks one: then the app follows the phone. */
    var language = prefs.getString("language", null).let { saved -> Language.entries.find { it.code == saved } }
        private set

    fun speak(choice: Language) {
        language = choice
        prefs.edit().putString("language", choice.code).apply()
    }

    fun finishOnboarding() = prefs.edit().putBoolean("onboarded", true).apply()

    fun toggleFavorite(id: String) {
        favorites = if (id in favorites) favorites - id else favorites + id
        prefs.edit().putStringSet("favorites", favorites).apply()
    }

    fun used(id: String) {
        recent = withNewest(recent, id)
        prefs.edit().putString("recent", recent.joinToString(",")).apply()
    }

    /** Drops the hearts of deleted things, so they no longer count. */
    fun forget(ids: Collection<String>) {
        favorites = favorites - ids.toSet()
        prefs.edit().putStringSet("favorites", favorites).apply()
    }

    fun pick(choice: BuddyLook) {
        buddy = choice
        prefs.edit().putString("buddy", choice.name).apply()
    }

    fun rename(input: String) {
        name = cleanName(input) ?: return
        prefs.edit().putString("name", name).apply()
    }
}
