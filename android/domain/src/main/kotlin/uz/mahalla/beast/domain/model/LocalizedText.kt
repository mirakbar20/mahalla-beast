package uz.mahalla.beast.domain.model

data class LocalizedText(
    val ru: String = "",
    val uz: String = "",
    val en: String = "",
) {
    fun forLanguage(language: Language): String = when (language) {
        Language.RU -> ru.ifBlank { en.ifBlank { uz } }
        Language.UZ -> uz.ifBlank { ru.ifBlank { en } }
        Language.EN -> en.ifBlank { ru.ifBlank { uz } }
    }.ifBlank { ru }

    companion object {
        val Empty = LocalizedText()
    }
}
