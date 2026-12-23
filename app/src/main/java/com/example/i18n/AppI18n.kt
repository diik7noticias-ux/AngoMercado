package com.example.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.PT }

object AppI18n {

    private val _languageFlow = MutableStateFlow(AppLanguage.PT)
    val languageFlow: StateFlow<String> = _languageFlow.asStateFlow()

    var currentLanguageState by mutableStateOf(AppLanguage.PT)
        private set

    val currentLanguage: String
        get() = currentLanguageState

    internal val dictionary: Map<String, Pair<String, String>> by lazy {
        LinkedHashMap<String, Pair<String, String>>(600).apply {
            putAll(translationsCoreAndNav)
            putAll(translationsHomeFeedAndPublish)
            putAll(translationsChatNotifProfile)
            putAll(translationsMenuWalletAdmin)
            putAll(translationsSystemAndErrors)
        }
    }

    fun setLanguage(rawCode: String): String {
        val normalized = AppLanguage.normalize(rawCode)
        currentLanguageState = normalized
        _languageFlow.value = normalized
        runCatching {
            Locale.setDefault(AppLanguage.localeFor(normalized))
        }
        return normalized
    }

    fun get(pt: String, lang: String = currentLanguageState): String {
        val norm = AppLanguage.normalize(lang)
        if (norm == AppLanguage.PT || pt.isEmpty()) return pt
        val entry = dictionary[pt] ?: return pt
        return when (norm) {
            AppLanguage.EN -> entry.first.ifBlank { pt }
            AppLanguage.FR -> entry.second.ifBlank { pt }
            else -> pt
        }
    }

    fun format(pt: String, vararg args: Any?, lang: String = currentLanguageState): String {
        val template = get(pt, lang)
        return runCatching {
            String.format(AppLanguage.localeFor(lang), template, *args)
        }.getOrElse { template }
    }

    fun categoryDisplay(raw: String, lang: String = currentLanguageState): String {
        val clean = raw.trim()
        if (clean.isEmpty()) return clean
        val normalizedLookup = when (clean.lowercase(Locale.ROOT)) {
            "all" -> "Todos"
            "humor" -> "Humor"
            "debate" -> "Debate"
            "alerta" -> "Alerta"
            else -> clean
        }
        return get(normalizedLookup, lang)
    }

    fun badgeOrTierDisplay(raw: String, lang: String = currentLanguageState): String {
        val clean = raw.trim()
        if (clean.isEmpty()) return clean
        return get(clean, lang)
    }

    fun genderDisplay(raw: String, lang: String = currentLanguageState): String {
        val clean = raw.trim()
        if (clean.isEmpty()) return clean
        return get(clean, lang)
    }

    fun maritalStatusDisplay(raw: String, lang: String = currentLanguageState): String {
        val clean = raw.trim()
        if (clean.isEmpty()) return clean
        return get(clean, lang)
    }

    fun locationFilterDisplay(raw: String, lang: String = currentLanguageState): String {
        val clean = raw.trim()
        return when (clean) {
            "Todas" -> get("Todas (Angola)", lang)
            "Todos" -> get("Todos os municípios", lang)
            else -> clean
        }
    }

    fun monthShortDisplay(code: String, lang: String = currentLanguageState): String {
        val norm = AppLanguage.normalize(lang)
        val num = code.trim().toIntOrNull() ?: return code
        return when (norm) {
            AppLanguage.EN -> when (num) {
                1 -> "Jan"; 2 -> "Feb"; 3 -> "Mar"; 4 -> "Apr"; 5 -> "May"; 6 -> "Jun"
                7 -> "Jul"; 8 -> "Aug"; 9 -> "Sep"; 10 -> "Oct"; 11 -> "Nov"; 12 -> "Dec"
                else -> code
            }
            AppLanguage.FR -> when (num) {
                1 -> "Jan"; 2 -> "Fév"; 3 -> "Mar"; 4 -> "Avr"; 5 -> "Mai"; 6 -> "Juin"
                7 -> "Juil"; 8 -> "Août"; 9 -> "Sep"; 10 -> "Oct"; 11 -> "Nov"; 12 -> "Déc"
                else -> code
            }
            else -> when (num) {
                1 -> "Jan"; 2 -> "Fev"; 3 -> "Mar"; 4 -> "Abr"; 5 -> "Mai"; 6 -> "Jun"
                7 -> "Jul"; 8 -> "Ago"; 9 -> "Set"; 10 -> "Out"; 11 -> "Nov"; 12 -> "Dez"
                else -> code
            }
        }
    }

    fun monthFullDisplay(code: String, lang: String = currentLanguageState): String {
        val norm = AppLanguage.normalize(lang)
        val num = code.trim().toIntOrNull() ?: return code
        val pad = num.toString().padStart(2, '0')
        val name = when (norm) {
            AppLanguage.EN -> when (num) {
                1 -> "January"; 2 -> "February"; 3 -> "March"; 4 -> "April"; 5 -> "May"; 6 -> "June"
                7 -> "July"; 8 -> "August"; 9 -> "September"; 10 -> "October"; 11 -> "November"; 12 -> "December"
                else -> pad
            }
            AppLanguage.FR -> when (num) {
                1 -> "Janvier"; 2 -> "Février"; 3 -> "Mars"; 4 -> "Avril"; 5 -> "Mai"; 6 -> "Juin"
                7 -> "Juillet"; 8 -> "Août"; 9 -> "Septembre"; 10 -> "Octobre"; 11 -> "Novembre"; 12 -> "Décembre"
                else -> pad
            }
            else -> when (num) {
                1 -> "Janeiro"; 2 -> "Fevereiro"; 3 -> "Março"; 4 -> "Abril"; 5 -> "Maio"; 6 -> "Junho"
                7 -> "Julho"; 8 -> "Agosto"; 9 -> "Setembro"; 10 -> "Outubro"; 11 -> "Novembro"; 12 -> "Dezembro"
                else -> pad
            }
        }
        return "$name ($pad)"
    }

    fun roleLabelDisplay(role: String, lang: String = currentLanguageState): String = when (role) {
        "SUPER_ADMIN" -> get("Administrador Principal", lang)
        "FINANCE" -> get("Gestor Financeiro", lang)
        "VERIFIER" -> get("Verificador de BI", lang)
        "MODERATOR" -> get("Moderador de Vitrine", lang)
        else -> get("Função Personalizada", lang)
    }

    fun translateDynamic(raw: String, lang: String = currentLanguageState): String {
        val norm = AppLanguage.normalize(lang)
        if (norm == AppLanguage.PT || raw.isBlank()) return raw

        val exact = dictionary[raw]
        if (exact != null) {
            return if (norm == AppLanguage.EN) exact.first else exact.second
        }

        // Padrões dinâmicos comuns de erros e notificações
        Regex("^Aguarde (\\d+) segundos.*").find(raw)?.let { m ->
            val secs = m.groupValues[1]
            return when (norm) {
                AppLanguage.EN -> "Please wait $secs seconds before trying again."
                AppLanguage.FR -> "Veuillez patienter $secs secondes avant de réessayer."
                else -> raw
            }
        }
        Regex("^Faltam (\\d+) dia\\(s\\).*").find(raw)?.let { m ->
            val days = m.groupValues[1]
            return when (norm) {
                AppLanguage.EN -> "$days day(s) remaining before changing sensitive details."
                AppLanguage.FR -> "Il reste $days jour(s) avant de pouvoir modifier les données sensibles."
                else -> raw
            }
        }
        if (raw.contains("PIN incorreto", ignoreCase = true)) {
            return when (norm) {
                AppLanguage.EN -> "Incorrect PIN. Check your digits and try again."
                AppLanguage.FR -> "Code PIN incorrect. Vérifiez vos chiffres et réessayez."
                else -> raw
            }
        }
        if (raw.contains("Código de acesso", ignoreCase = true) && raw.contains("inválido", ignoreCase = true)) {
            return when (norm) {
                AppLanguage.EN -> "Invalid master code or phone number."
                AppLanguage.FR -> "Code master ou numéro de téléphone invalide."
                else -> raw
            }
        }
        return raw
    }
}

@Composable
fun tr(pt: String): String {
    val lang = LocalAppLanguage.current
    return AppI18n.get(pt, lang)
}

@Composable
fun tr(pt: String, vararg args: Any?): String {
    val lang = LocalAppLanguage.current
    return AppI18n.format(pt, *args, lang = lang)
}

@Composable
fun trFormat(pt: String, vararg args: Any?): String = tr(pt, *args)

@Composable
fun trCategory(raw: String): String {
    val lang = LocalAppLanguage.current
    return AppI18n.categoryDisplay(raw, lang)
}

@Composable
fun trBadge(raw: String): String {
    val lang = LocalAppLanguage.current
    return AppI18n.badgeOrTierDisplay(raw, lang)
}

@Composable
fun trDynamic(raw: String): String {
    val lang = LocalAppLanguage.current
    return AppI18n.translateDynamic(raw, lang)
}
