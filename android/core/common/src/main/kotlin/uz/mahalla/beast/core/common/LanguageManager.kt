package uz.mahalla.beast.core.common

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

interface LanguageManager {
    fun apply(languageCode: String)
    fun currentLanguageCode(): String
}

class AppCompatLanguageManager(private val context: Context) : LanguageManager {

    override fun apply(languageCode: String) {
        val locales = LocaleListCompat.forLanguageTags(languageCode)
        AppCompatDelegate.setApplicationLocales(locales)
    }

    override fun currentLanguageCode(): String {
        val locales = AppCompatDelegate.getApplicationLocales()
        val tag = if (!locales.isEmpty) locales[0]?.language else null
        return tag ?: Locale.getDefault().language
    }
}

object SupportedLanguages {
    const val RU = "ru"
    const val UZ = "uz"
    const val EN = "en"

    val all = listOf(RU, UZ, EN)

    fun normalize(code: String?): String {
        val candidate = code?.lowercase(Locale.ROOT)?.take(2)
        return if (candidate in all) candidate!! else RU
    }
}
