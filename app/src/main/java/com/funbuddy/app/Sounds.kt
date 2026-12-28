package com.funbuddy.app

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import androidx.annotation.RawRes
import com.funbuddy.app.data.Badge
import com.funbuddy.app.data.Store
import java.io.File

/** The app's short sounds, made with ElevenLabs and prepared by art/sounds/prepare_sounds.py. One with more than one [takes] plays them in turn. */
enum class Sound(@param:RawRes vararg val takes: Int) {
    Splash(R.raw.sound_splash),
    Save(R.raw.sound_save),
    Badge(R.raw.sound_badge),
    Cut(R.raw.sound_cut),
    Drop(R.raw.sound_drop),
    Delete(R.raw.sound_delete),
    Buddy(R.raw.sound_buddy_a, R.raw.sound_buddy_b, R.raw.sound_buddy_c),
}

/** Plays a [Sound] over the user's own music, unless sounds are off or the phone is on silent or vibrate. */
class Sounds(context: Context, private val store: Store) {
    private val audio = context.getSystemService(AudioManager::class.java)

    // As a game, so the volume keys set how loud it is. That ignores silent mode, so [play] looks at it.
    private val pool = SoundPool.Builder().setMaxStreams(2).setAudioAttributes(
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
    ).build()
    private val loaded = Sound.entries.associateWith { sound -> sound.takes.map { pool.load(context, it, 1) } }
    private var turn = 0

    fun play(sound: Sound) {
        if (!store.sounds || audio.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        val takes = loaded.getValue(sound)
        pool.play(takes[if (takes.size > 1) turn++ % takes.size else 0], 1f, 1f, 0, 0, 1f)
    }
}

/** What the user has reached: the [files] they finished and the [badges] they won. */
data class Progress(val files: Set<File>, val badges: Set<Badge>)

/** The sound for a step from [before] to [now]. A new badge comes with something saved, and then only the badge is heard. */
fun soundFor(before: Progress, now: Progress): Sound? = when {
    (now.badges - before.badges).isNotEmpty() -> Sound.Badge
    (now.files - before.files).isNotEmpty() -> Sound.Save
    else -> null
}
