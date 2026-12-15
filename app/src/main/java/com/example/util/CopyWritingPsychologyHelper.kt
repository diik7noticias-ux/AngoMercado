package com.example.util

import com.example.data.RealNewsArticle

enum class RetentionFormula(
    val id: Int,
    val label: String,
    val promptInstruction: String,
    val isNewsCompatible: Boolean,
) {
    CONTRADICTION(
        id = 1,
        label = "Crença Comum -> Contradição -> Porquê",
        promptInstruction = "Começa falando sobre algo em que quase toda a gente acredita, mostra logo a contradição real desse pensamento e explica o porquê para prender a leitura até ao fim.",
        isNewsCompatible = true,
    ),
    PROBLEM_CONSEQUENCE_SOLUTION(
        id = 2,
        label = "Problema -> Consequência -> Solução",
        promptInstruction = "Começa mostrando o problema concreto, apresenta logo depois a consequência direta de o ignorar e entrega a solução prática no final.",
        isNewsCompatible = true,
    ),
    TWO_OPTIONS(
        id = 3,
        label = "Duas Opções -> Escolha -> Melhor Alternativa",
        promptInstruction = "Apresenta duas opções claras, convida o leitor a escolher uma mentalmente e explica no final qual é a melhor alternativa e porquê.",
        isNewsCompatible = true,
    ),
    FIRST_STEP_EVOLUTION_RESULT(
        id = 4,
        label = "Primeiro Passo -> Evolução -> Resultado Final",
        promptInstruction = "Mostra o primeiro passo simples, apresenta a evolução prática ao longo do processo e revela o resultado final obtido.",
        isNewsCompatible = false,
    ),
    GOAL_OBSTACLE_OVERCOME(
        id = 5,
        label = "Objetivo -> Obstáculo -> Superação",
        promptInstruction = "Define um objetivo claro, apresenta o obstáculo real que apareceu no caminho e conta como foi a superação até ao desfecho.",
        isNewsCompatible = false,
    ),
}

object CopyWritingPsychologyHelper {

    val NEWS_AGENT_IDS: Set<String> = setOf("seed_teresa", "seed_mateus", "seed_afonso")

    fun isNewsAgent(agentId: String): Boolean = agentId in NEWS_AGENT_IDS

    fun selectFormula(agentId: String, rotationSeed: Int): RetentionFormula {
        val positiveSeed = if (rotationSeed < 0) -rotationSeed else rotationSeed
        val pool = if (isNewsAgent(agentId)) {
            RetentionFormula.entries.filter { it.isNewsCompatible }
        } else {
            RetentionFormula.entries
        }
        return pool[positiveSeed % pool.size]
    }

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

        val sourceLineIndex = paragraphs.indexOfLast {
            it.startsWith("📰 Fonte:", ignoreCase = true) ||
                it.startsWith("Fonte:", ignoreCase = true) ||
                it.startsWith("📰 Source:", ignoreCase = true) ||
                it.startsWith("Source:", ignoreCase = true)
        }

        val hasQuestionOrCta = paragraphs.any { p ->
            p.contains("?") ||
                p.contains("comentário", ignoreCase = true) ||
                p.contains("opinião", ignoreCase = true)
        }

        // Mantém notícias factuais com citação de fonte limpas no rodapé sem empurrar CTA abaixo da fonte
        if (hasQuestionOrCta || sourceLineIndex >= 0) {
            return paragraphs.joinToString("\n\n")
        }

        val seed = (topic.hashCode() xor agentBadge.hashCode()).let { if (it < 0) -it else it }
        val cta = lowFrictionCtas[seed % lowFrictionCtas.size]
        return "${paragraphs.joinToString("\n\n")}\n\n$cta"
    }

    /**
     * Formata uma notícia real vinda de RSS usando apenas factos reais do artigo (zero alucinação),
     * aplicando uma das 3 fórmulas compatíveis com jornalismo factual e citando obrigatoriamente a fonte.
     */
    fun formatNewsWithFormulaAndSource(
        article: RealNewsArticle,
        formula: RetentionFormula,
        language: String = "pt",
    ): Pair<String, String> {
        val headline = article.title.trim().replace(Regex("\\s+"), " ")
        val summary = article.summary
            .trim()
            .replace(Regex("\\s+"), " ")
            .ifBlank { headline }

        if (language.equals("en", ignoreCase = true)) {
            val sourceCitation = "📰 Source: ${article.sourceName.trim()}"
            val body = when (formula) {
                RetentionFormula.CONTRADICTION ->
                    "Many assume this topic barely affects their week, yet the facts tell another story.\n\n" +
                        "$headline. $summary\n\n" +
                        "How could this shift impact your plans?\n\n" +
                        sourceCitation

                RetentionFormula.PROBLEM_CONSEQUENCE_SOLUTION ->
                    "Watch the immediate impact behind this headline: $headline.\n\n" +
                        "$summary Ignoring early signals often brings higher costs later — following verified reports helps people prepare in advance.\n\n" +
                        sourceCitation

                else ->
                    "Facing \"$headline\", there are two paths: react at the last minute or prepare early using verified facts.\n\n" +
                        "$summary Checking trusted updates before deciding makes all the difference. Which approach fits best?\n\n" +
                        sourceCitation
            }
            return headline to body
        }

        val sourceCitation = "📰 Fonte: ${article.sourceName.trim()}"

        val body = when (formula) {
            RetentionFormula.CONTRADICTION ->
                "Muita gente pensa que este tema não mexe com a sua semana, mas os factos mostram o contrário.\n\n" +
                    "$headline. $summary\n\n" +
                    "O que achas que muda na prática com este cenário?\n\n" +
                    sourceCitation

            RetentionFormula.PROBLEM_CONSEQUENCE_SOLUTION ->
                "Atenção ao impacto imediato deste acontecimento: $headline.\n\n" +
                    "$summary Quem ignora os sinais cedo acaba por pagar mais caro depois — acompanhar os dados oficiais permite ajustar planos a tempo.\n\n" +
                    sourceCitation

            else ->
                "Diante de \"$headline\", há duas posturas possíveis: esperar pela última hora para reagir ou preparar-se já com base nos factos.\n\n" +
                    "$summary A melhor alternativa é informar-se em fontes verificadas antes de decidir. De que lado ficas?\n\n" +
                    sourceCitation
        }

        return headline to body
    }
}
