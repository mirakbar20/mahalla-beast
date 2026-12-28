package uz.mahalla.beast.core.ui

import uz.mahalla.beast.domain.model.Language
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

fun formatDate(instant: Instant?, language: Language): String = format(instant, "d MMM", language)

/** "January", and not "of January" where a language tells them apart. */
fun formatMonth(instant: Instant?, language: Language): String =
    format(instant, "LLLL", language).replaceFirstChar { it.titlecase(Locale.forLanguageTag(language.code)) }

fun formatDateTime(instant: Instant?, language: Language): String = format(instant, "d MMM, HH:mm", language)

private fun format(instant: Instant?, pattern: String, language: Language): String {
    if (instant == null) return ""
    return DateTimeFormatter.ofPattern(pattern, Locale.forLanguageTag(language.code))
        .format(instant.atZone(ZoneId.systemDefault()))
}

fun formatFullDate(instant: Instant, language: Language): String = format(instant, "d MMM yyyy", language)

fun formatDay(day: LocalDate, language: Language): String =
    DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag(language.code)).format(day)
