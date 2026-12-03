package io.appfactory.kerfcraft.platform

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale

data class SupportedAppLocale(val languageTag: String, val nativeName: String, val englishName: String)

object AppLocaleManager {
    private const val PREFS_NAME = "app_locale_prefs"
    private const val KEY_LOCALE_TAG = "selected_locale_tag"
    const val SYSTEM_DEFAULT_TAG: String = ""

    val supportedLocales: List<SupportedAppLocale> =
        listOf(
            SupportedAppLocale("en", "English", "English"),
            SupportedAppLocale("es", "Español", "Spanish"),
            SupportedAppLocale("pt-BR", "Português (Brasil)", "Portuguese (Brazil)"),
            SupportedAppLocale("fr", "Français", "French"),
            SupportedAppLocale("de", "Deutsch", "German"),
            SupportedAppLocale("it", "Italiano", "Italian"),
            SupportedAppLocale("ja", "日本語", "Japanese"),
            SupportedAppLocale("ko", "한국어", "Korean"),
            SupportedAppLocale("zh-CN", "简体中文", "Chinese (Simplified)"),
            SupportedAppLocale("hi", "हिन्दी", "Hindi"),
            SupportedAppLocale("id", "Bahasa Indonesia", "Indonesian"),
            SupportedAppLocale("tr", "Türkçe", "Turkish"),
            SupportedAppLocale("ar", "العربية", "Arabic"),
        )

    fun getSelectedLocaleTag(context: Context): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = context.getSystemService(LocaleManager::class.java)
            val appLocales = localeManager?.applicationLocales
            return if (appLocales != null && !appLocales.isEmpty) {
                normalizeSupportedTag(appLocales[0].toLanguageTag())
            } else {
                SYSTEM_DEFAULT_TAG
            }
        }
        val stored =
            context
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_LOCALE_TAG, SYSTEM_DEFAULT_TAG)
                .orEmpty()
        return normalizeSupportedTag(stored)
    }

    fun setApplicationLocale(activity: Activity, languageTag: String) {
        val normalized = normalizeSupportedTag(languageTag)
        activity
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LOCALE_TAG, normalized)
            .apply()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = activity.getSystemService(LocaleManager::class.java)
            if (localeManager != null) {
                localeManager.applicationLocales =
                    if (normalized.isEmpty()) {
                        LocaleList.getEmptyLocaleList()
                    } else {
                        LocaleList.forLanguageTags(normalized)
                    }
                return
            }
        }
        activity.recreate()
    }

    fun wrapContext(base: Context): Context {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return base
        }
        val tag =
            base
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_LOCALE_TAG, SYSTEM_DEFAULT_TAG)
                .orEmpty()
        val normalized = normalizeSupportedTag(tag)
        return if (normalized.isEmpty()) base else createLocalizedContext(base, normalized)
    }

    fun createLocalizedContext(base: Context, languageTag: String): Context {
        val locale = Locale.forLanguageTag(languageTag)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }

    fun displayNameForTag(tag: String, systemDefaultLabel: String): String {
        val normalized = normalizeSupportedTag(tag)
        if (normalized.isEmpty()) return systemDefaultLabel
        return supportedLocales.firstOrNull { it.languageTag.equals(normalized, ignoreCase = true) }?.nativeName
            ?: systemDefaultLabel
    }

    fun normalizeSupportedTag(rawTag: String): String {
        if (rawTag.isBlank()) return SYSTEM_DEFAULT_TAG
        val cleaned = rawTag.trim().replace('_', '-')
        val exact = supportedLocales.firstOrNull { it.languageTag.equals(cleaned, ignoreCase = true) }
        val langOnly = cleaned.substringBefore('-').lowercase(Locale.ROOT)
        return exact?.languageTag
            ?: when (langOnly) {
                "in", "id" -> "id"
                "pt" -> "pt-BR"
                "zh" -> "zh-CN"
                else ->
                    supportedLocales
                        .firstOrNull { it.languageTag.equals(langOnly, ignoreCase = true) }
                        ?.languageTag
                        ?: SYSTEM_DEFAULT_TAG
            }
    }
}
