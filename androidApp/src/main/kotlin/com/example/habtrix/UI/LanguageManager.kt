package com.example.habtrix.UI

import android.app.Activity
import android.content.Context
import java.util.Locale

object LanguageManager {
    val supportedLanguages = listOf(
        LanguageOption("sk", "Slovenčina", "🇸🇰"),
        LanguageOption("cs", "Čeština", "🇨🇿"),
        LanguageOption("en", "English", "🇬🇧"),
        LanguageOption("de", "Deutsch", "🇩🇪")
    )

    data class LanguageOption(
        val code: String,
        val displayName: String,
        val flag: String
    )

    fun getSavedLanguageCode(context: Context): String {
        val prefs = context.getSharedPreferences("habtrix_settings_prefs", Context.MODE_PRIVATE)
        return prefs.getString("app_language", Locale.getDefault().language) ?: "sk"
    }

    fun setAppLocale(context: Context, languageCode: String) {
        val prefs = context.getSharedPreferences("habtrix_settings_prefs", Context.MODE_PRIVATE)
        prefs.edit().putString("app_language", languageCode).apply()

        val locale = Locale(languageCode)
        Locale.setDefault(locale)
        val resources = context.resources
        val config = resources.configuration
        config.setLocale(locale)
        resources.updateConfiguration(config, resources.displayMetrics)

        if (context is Activity) {
            context.recreate()
        }
    }

    fun applySavedLocale(context: Context) {
        val prefs = context.getSharedPreferences("habtrix_settings_prefs", Context.MODE_PRIVATE)
        val languageCode = prefs.getString("app_language", null) ?: return
        val locale = Locale(languageCode)
        Locale.setDefault(locale)
        val resources = context.resources
        val config = resources.configuration
        if (config.locales[0].language != languageCode) {
            config.setLocale(locale)
            resources.updateConfiguration(config, resources.displayMetrics)
        }
    }
}
