package com.example.util

import com.example.i18n.AppI18n
import java.security.MessageDigest

/**
 * Sanitização centralizada e limites estritos de caracteres para prevenir
 * injeção de código/HTML/SQL, caracteres de controlo invisíveis e payloads excessivos.
 */
object InputSanitizer {
    const val MAX_SEARCH_QUERY = 60
    const val MAX_PRODUCT_TITLE = 30
    const val MAX_PRODUCT_DESCRIPTION = 1500
    const val MAX_SELLER_NAME = 60
    const val MAX_CONTACT_PHONE = 18
    const val MAX_LOCATION = 80
    const val MAX_BIO = 180
    const val MAX_BI_NUMBER = 20
    const val MAX_COMMENT_TEXT = 400
    const val MAX_AUTHOR_NAME = 50
    const val MAX_PAYMENT_REF = 40
    const val MAX_REJECTION_REASON = 200
    const val MAX_TRANSFER_NOTE = 80
    const val MAX_ACCOUNT_NUMBER = 20
    const val MAX_EMAIL = 100
    const val MAX_ADMIN_DISPLAY_NAME = 60
    const val MAX_IBAN = 36
    const val MAX_BENEFICIARY = 80
    const val MAX_PASSWORD = 64
    const val MIN_SELLER_PIN = 6
    const val MAX_SELLER_PIN = 8

    private val CONTROL_AND_BIDI_REGEX = Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F\\u007F\\u202A-\\u202E\\u2066-\\u2069]")
    private val HTML_TAG_REGEX = Regex("<\\s*/?\\s*[a-zA-Z!/?][^>]{0,120}>")
    private val SPAM_AD_DOMAINS = listOf(
        "bit.ly/ad", "adf.ly", "ouo.io", "sh.st", "exe.io", "cllk.me", "linkshrink.net",
        "adfly", "clicknupload", "turbobit", "uploaded.net", "mega-ads", "free-cash-prize",
        "win-iphone", "claim-reward-now", "crypto-giveaway-airdrop", "free-money-bonus"
    )
    private val DANGEROUS_PATTERNS = listOf(
        Regex("<\\s*script", RegexOption.IGNORE_CASE),
        Regex("</\\s*script", RegexOption.IGNORE_CASE),
        Regex("javascript\\s*:", RegexOption.IGNORE_CASE),
        Regex("vbscript\\s*:", RegexOption.IGNORE_CASE),
        Regex("data\\s*:\\s*text/html", RegexOption.IGNORE_CASE),
        Regex("on(error|load|click|mouseover|focus|submit)\\s*=", RegexOption.IGNORE_CASE),
        Regex("<\\s*(iframe|object|embed|svg|style|link|meta)", RegexOption.IGNORE_CASE),
        Regex(";\\s*(drop|delete|truncate|alter|insert|update)\\s+", RegexOption.IGNORE_CASE),
        Regex("\\bunion\\s+(all\\s+)?select\\b", RegexOption.IGNORE_CASE),
        Regex("--\\s*$", RegexOption.MULTILINE),
        Regex("/\\*.*\\*/", RegexOption.DOT_MATCHES_ALL),
    )

    fun containsDangerousMarkup(input: String): Boolean {
        if (input.isBlank()) return false
        return DANGEROUS_PATTERNS.any { it.containsMatchIn(input) }
    }

    fun containsSpamOrAdLinks(input: String): Boolean {
        if (input.isBlank()) return false
        val lower = input.lowercase()
        return SPAM_AD_DOMAINS.any { lower.contains(it) }
    }

    /**
     * Limpa caracteres de controlo/invisíveis e aplica o limite máximo de caracteres durante a digitação.
     */
    fun clampInput(raw: String, maxLength: Int, allowNewlines: Boolean = false): String {
        var cleaned = raw.replace(CONTROL_AND_BIDI_REGEX, "")
        if (!allowNewlines) {
            cleaned = cleaned.replace('\n', ' ').replace('\r', ' ')
        }
        return if (cleaned.length > maxLength) cleaned.take(maxLength) else cleaned
    }

    /**
     * Normaliza texto para gravação segura na base de dados local e remota.
     */
    fun sanitizeText(raw: String, maxLength: Int, allowNewlines: Boolean = false): String {
        val noCtrl = clampInput(raw, maxLength * 2, allowNewlines)
        val noHtml = noCtrl.replace(HTML_TAG_REGEX, "")
        val collapsed = if (allowNewlines) {
            noHtml.replace(Regex("[ \\t]{2,}"), " ")
                .replace(Regex("\\n{3,}"), "\n\n")
        } else {
            noHtml.replace(Regex("\\s{2,}"), " ")
        }
        return collapsed.trim().take(maxLength)
    }

    /**
     * Valida e sanitiza um campo de texto rejeitando explicitamente sequências de injeção.
     */
    fun requireSafeText(
        raw: String,
        fieldLabel: String,
        maxLength: Int,
        required: Boolean = true,
        allowNewlines: Boolean = false,
    ): String {
        val localizedField = AppI18n.get(fieldLabel)
        require(!containsDangerousMarkup(raw)) {
            AppI18n.format("O campo \"%s\" contém sequências ou código não permitidos por segurança.", localizedField)
        }
        val clean = sanitizeText(raw, maxLength, allowNewlines)
        if (required) {
            require(clean.isNotEmpty()) {
                AppI18n.format("Preencha o campo \"%s\".", localizedField)
            }
        }
        return clean
    }

    fun sanitizePhone(raw: String, maxLength: Int = MAX_CONTACT_PHONE): String {
        val filtered = raw.filter { it.isDigit() || it == '+' || it == ' ' || it == '-' }
        return filtered.take(maxLength)
    }

    fun sanitizeDigits(raw: String, maxLength: Int): String =
        raw.filter { it.isDigit() }.take(maxLength)

    fun sanitizeBiNumber(raw: String): String =
        raw.uppercase().filter { it.isLetterOrDigit() }.take(MAX_BI_NUMBER)

    fun sanitizeAccountNumber(raw: String): String =
        raw.uppercase().filter { it.isLetterOrDigit() || it == '-' }.take(MAX_ACCOUNT_NUMBER)

    fun sanitizeEmail(raw: String): String =
        clampInput(raw, MAX_EMAIL, allowNewlines = false).trim().lowercase()

    fun isValidSellerPin(pin: String): Boolean =
        pin.length in MIN_SELLER_PIN..MAX_SELLER_PIN && pin.all { it.isDigit() }

    /**
     * Pré-hash determinístico com separação de domínio do PIN de vendedor (nunca envia ou guarda o PIN em texto limpo).
     */
    fun preHashSellerPin(pin: String): String {
        val clean = pin.trim()
        if (clean.isBlank()) return ""
        val input = "angomercado_seller_pin_v1:$clean"
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
