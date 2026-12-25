package com.smartlab.deshbujhi.core.data

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/**
 * The language the app is shown in. Bangla unless the player picked English,
 * whatever language the phone itself is set to.
 */
object AppLanguage {
    private const val PREFS = "settings"
    private const val KEY = "language"
    const val BANGLA = "bn"
    const val ENGLISH = "en"

    fun current(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, BANGLA) ?: BANGLA

    fun set(context: Context, language: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, language).apply()
    }

    /** A context whose resources are in the app's language. */
    fun wrap(base: Context): Context {
        val config = Configuration(base.resources.configuration)
        config.setLocale(Locale.forLanguageTag(current(base)))
        return base.createConfigurationContext(config)
    }
}
