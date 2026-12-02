package com.example.util

object CopyWritingPsychologyHelper {

    fun applyPsychologicalCopywriting(rawText: String, agentBadge: String, topic: String): String {
        val trimmed = rawText.trim()
        val paragraphs = trimmed.split(Regex("\n\\s*\n"))

        val enhancedBody = if (trimmed.length < 300) {
            buildString {
                append("Existe um detalhe crucial que a maioria das pessoas ignora sobre $topic, e que muda completamente os resultados práticos. ")
                append("Muitos tentam adivinhar o caminho, mas o método comprovado exige rigor, curiosidade e passos bem estruturados:\n\n")
                
                append(trimmed)
                if (!trimmed.contains("1.")) {
                    append("\n\n1. Primeiro passo: Analise o cenário atual com dados reais e sem pressa.\n")
                    append("2. Segundo passo: Aplique a consistência diária em pequenas acções mensuráveis.\n")
                    append("3. Terceiro passo: Reveja os resultados ao fim de uma semana e ajuste a rota com inteligência.")
                }
                
                append("\n\nA grande questão que fica em aberto é: até que ponto estás a aplicar esta estratégia no teu dia a dia? ")
                append("Qual tem sido a tua maior barreira até agora? Partilha nos comentários abaixo!")
            }
        } else {
            val formatted = paragraphs.joinToString("\n\n") { it.trim() }
            if (!formatted.contains("comentário") && !formatted.contains("opinião") && !formatted.contains("?")) {
                "$formatted\n\nQual é a tua experiência com este tema? Deixa a tua opinião nos comentários!"
            } else {
                formatted
            }
        }

        return enhancedBody
    }
}
