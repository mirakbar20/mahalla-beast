package uz.mahalla.beast.core.common

import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

object SupportedLanguages {
    const val RU = "ru"
    const val UZ = "uz"
    const val EN = "en"

    val all = listOf(RU, UZ, EN)

    fun normalize(code: String?): String {
        val candidate = code?.lowercase(Locale.ROOT)?.take(2)
        return if (candidate in all) candidate!! else RU
    }

    /** The language of the phone, or Russian when the app does not speak it. */
    fun ofDevice(): String = normalize(Locale.getDefault().language)
}

/** Switches the whole app to [code]. Does nothing when it already speaks it, because a switch rebuilds the screen. */
fun Configuration.switchAppLanguage(code: String) {
    if (locales[0]?.language != code) AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(code))
}
