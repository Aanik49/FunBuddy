package com.funbuddy.app

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/** What the app can speak. Each [title] is in its own language, so everybody can find theirs. */
enum class Language(val code: String, val title: String) { English("en", "English"), Bangla("bn", "বাংলা") }

/** This context with its texts in [language]; null leaves the phone's own. Android has a setting for this only from 13 on. */
fun Context.speaking(language: Language?): Context =
    if (language == null) this else createConfigurationContext(Configuration().apply { setLocale(Locale.forLanguageTag(language.code)) })
