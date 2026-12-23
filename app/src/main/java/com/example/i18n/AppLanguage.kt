package com.example.i18n

import java.util.Locale

data class AppLanguageOption(
    val code: String,
    val shortBadge: String,
    val nativeName: String,
    val regionNote: String,
)

object AppLanguage {
    const val PT = "pt"
    const val EN = "en"
    const val FR = "fr"

    val options: List<AppLanguageOption> = listOf(
        AppLanguageOption(
            code = PT,
            shortBadge = "PT",
            nativeName = "Português",
            regionNote = "Padrão • Angola",
        ),
        AppLanguageOption(
            code = EN,
            shortBadge = "EN",
            nativeName = "English",
            regionNote = "International",
        ),
        AppLanguageOption(
            code = FR,
            shortBadge = "FR",
            nativeName = "Français",
            regionNote = "International",
        ),
    )

    fun normalize(raw: String?): String = when (raw?.trim()?.lowercase(Locale.ROOT)?.take(2)) {
        EN -> EN
        FR -> FR
        else -> PT
    }

    fun nativeLabel(code: String): String = when (normalize(code)) {
        EN -> "English"
        FR -> "Français"
        else -> "Português"
    }

    fun shortCode(code: String): String = when (normalize(code)) {
        EN -> "EN"
        FR -> "FR"
        else -> "PT"
    }

    fun localeFor(code: String): Locale = when (normalize(code)) {
        EN -> Locale.ENGLISH
        FR -> Locale.FRENCH
        else -> Locale("pt", "AO")
    }
}
