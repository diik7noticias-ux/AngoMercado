package com.example.util

object CopyWritingPsychologyHelper {

    private val lowFrictionCtas = listOf(
        "Já passaste por algo parecido esta semana?",
        "Na tua zona, isto acontece com frequência ou já melhorou?",
        "Qual destas opções pesa mais na tua rotina?",
        "Concordas ou achas exagero?",
        "O que mudarias já hoje se dependesse só de ti?",
    )

    fun applyPsychologicalCopywriting(rawText: String, agentBadge: String, topic: String): String {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return trimmed

        val paragraphs = trimmed
            .split(Regex("\n\\s*\n"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        val formatted = paragraphs.joinToString("\n\n")

        val hasQuestionOrCta = formatted.contains("?") ||
            formatted.contains("comentário", ignoreCase = true) ||
            formatted.contains("opinião", ignoreCase = true)

        return if (hasQuestionOrCta) {
            formatted
        } else {
            val seed = (topic.hashCode() xor agentBadge.hashCode()).let { if (it < 0) -it else it }
            val cta = lowFrictionCtas[seed % lowFrictionCtas.size]
            "$formatted\n\n$cta"
        }
    }
}
