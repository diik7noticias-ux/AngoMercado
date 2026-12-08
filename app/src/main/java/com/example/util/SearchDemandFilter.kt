package com.example.util

import java.text.Normalizer

/**
 * Filtra pesquisas sem finalidade comercial (sentimentos, saudações, pronomes, spam)
 * para que a notificação "Clientes procuram ..." seja relevante apenas para lojas e vendas reais.
 */
object SearchDemandFilter {

    private val SHORT_COMMERCIAL_WHITELIST = setOf(
        "tv", "pc", "ps4", "ps5", "ssd", "ram", "led", "usb", "gas", "pao", "ovo", "sal", "cha", "uva",
    )

    private val NON_COMMERCIAL_STOPWORDS = setOf(
        // Emoções, relações e termos pessoais
        "amor", "amores", "amo", "amar", "paixao", "apaixonado", "apaixonada", "saudade", "saudades",
        "coracao", "sentimento", "sentimentos", "triste", "tristeza", "alegria", "feliz", "felicidade",
        "solidao", "carinho", "beijo", "beijos", "abraco", "abracos", "namoro", "namorado", "namorada",
        "casamento", "amante", "amigo", "amiga", "amigos", "amizade", "familia", "mae", "pai",
        "filho", "filha", "irmao", "irma",
        // Religião e expressões gerais
        "deus", "jesus", "cristo", "oracao", "igreja", "bencao", "amem",
        // Saudações e conversa
        "ola", "bom", "boa", "dia", "tarde", "noite", "tudo", "bem", "obrigado", "obrigada",
        "por", "favor", "desculpa", "tchau", "adeus",
        // Palavras abstratas, pronomes e conectivos
        "vida", "alma", "mente", "tempo", "hoje", "amanha", "ontem", "agora", "sempre", "nunca",
        "nada", "ninguem", "alguem", "coisa", "coisas", "pessoas", "pessoa",
        "como", "onde", "quando", "porque", "quem", "qual", "quais", "quanto", "quanta",
        "sim", "nao", "talvez", "aqui", "ali", "muito", "pouco", "mais", "menos",
        "meu", "minha", "meus", "minhas", "teu", "tua", "teus", "tuas", "seu", "sua", "seus", "suas",
        "nosso", "nossa", "nossos", "nossas", "eu", "tu", "ele", "ela", "nos", "vos", "eles", "elas",
        "voce", "voces", "este", "esta", "isso", "isto", "aquele", "aquela",
        "um", "uma", "uns", "umas", "o", "a", "os", "as", "de", "do", "da", "dos", "das",
        "em", "no", "na", "nos", "nas", "para", "pra", "com", "sem", "que", "e", "ou",
        // Ruído e conteúdo impróprio
        "teste", "testando", "test", "asdf", "qwer", "kkkk", "haha", "hehe", "hihi", "rsrs",
        "sexo", "porn", "porno", "puta", "merda", "caralho",
    )

    fun normalize(raw: String): String {
        val decomposed = Normalizer.normalize(raw.trim().lowercase(), Normalizer.Form.NFD)
        return decomposed.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun isEligibleCommercialQuery(rawQuery: String): Boolean {
        val clean = normalize(rawQuery)
        if (clean.length < 2) return false
        if (clean.contains("http://") || clean.contains("https://") || clean.contains("@")) return false

        // Evitar spam de caracteres repetidos (ex.: "aaaa", "kkkkkk")
        val lettersAndDigits = clean.filter { it.isLetterOrDigit() }
        if (lettersAndDigits.length < 2) return false
        if (lettersAndDigits.toSet().size == 1 && lettersAndDigits.length >= 3) return false
        if (clean.all { it.isDigit() }) return false

        val tokens = clean.split(" ")
            .map { it.trim { ch -> !ch.isLetterOrDigit() } }
            .filter { it.isNotBlank() }
        if (tokens.isEmpty() || tokens.size > 5) return false

        if (tokens.size == 1) {
            val single = tokens.first()
            if (single in NON_COMMERCIAL_STOPWORDS) return false
            if (single.length < 4 && single !in SHORT_COMMERCIAL_WHITELIST && !single.any { it.isDigit() }) {
                return false
            }
            return single.any { it.isLetter() }
        }

        // Em frases curtas (ex: "meu amor", "bom dia"), exigir pelo menos 1 termo comercial fora das stopwords
        val meaningfulTokens = tokens.filter { token ->
            token !in NON_COMMERCIAL_STOPWORDS &&
                (token.length >= 3 || token in SHORT_COMMERCIAL_WHITELIST || token.any { it.isDigit() })
        }
        return meaningfulTokens.isNotEmpty()
    }
}
