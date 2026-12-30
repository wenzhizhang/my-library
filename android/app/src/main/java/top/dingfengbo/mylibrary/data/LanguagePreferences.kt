package top.dingfengbo.mylibrary.data

import android.content.Context
import android.content.res.Configuration
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import top.dingfengbo.mylibrary.R

enum class AppLanguage(val tag: String, val locale: Locale, val labelRes: Int) {
  SimplifiedChinese(
    tag = "zh-Hans",
    locale = Locale.forLanguageTag("zh-CN"),
    labelRes = R.string.language_simplified_chinese,
  ),
  TraditionalChinese(
    tag = "zh-Hant",
    locale = Locale.forLanguageTag("zh-TW"),
    labelRes = R.string.language_traditional_chinese,
  ),
  English(
    tag = "en",
    locale = Locale.ENGLISH,
    labelRes = R.string.language_english,
  );

  companion object {
    fun fromTag(tag: String?): AppLanguage? = entries.firstOrNull { it.tag == tag }
  }
}

/** Device-local language choice applied by wrapping the Activity's base context. */
class LanguagePreferences(context: Context) {
  private val appContext = context.applicationContext
  private val prefs = appContext.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)

  val language: AppLanguage
    get() = resolveLanguage(prefs.getString(LanguageKey, null), appContext)

  fun set(language: AppLanguage) {
    prefs.edit().putString(LanguageKey, language.tag).apply()
  }

  companion object {
    private const val PrefsName = "app_language"
    private const val LanguageKey = "language_tag"

    fun wrap(context: Context): Context {
      val stored =
        context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE).getString(LanguageKey, null)
      val language = AppLanguage.fromTag(stored) ?: return context
      Locale.setDefault(language.locale)
      return localizedContext(context, language)
    }

    fun localizedContext(context: Context, language: AppLanguage): Context {
      val locale = language.locale
      val config = Configuration(context.resources.configuration)
      config.setLocale(locale)
      config.setLayoutDirection(locale)
      return context.createConfigurationContext(config)
    }
  }
}

/** Holds the active language and persists changes made from the settings screen. */
class LanguageController(private val preferences: LanguagePreferences) {
  private val _language = MutableStateFlow(preferences.language)
  val language: StateFlow<AppLanguage> = _language.asStateFlow()

  fun set(language: AppLanguage) {
    if (language == _language.value) return
    preferences.set(language)
    _language.value = language
  }
}

private fun resolveLanguage(storedTag: String?, context: Context): AppLanguage {
  AppLanguage.fromTag(storedTag)?.let { return it }
  val locale = context.resources.configuration.locales[0]
  return when {
    locale.language == "en" -> AppLanguage.English
    locale.language == "zh" &&
      (locale.script == "Hant" ||
        locale.country == "TW" ||
        locale.country == "HK" ||
        locale.country == "MO") -> AppLanguage.TraditionalChinese
    else -> AppLanguage.SimplifiedChinese
  }
}
