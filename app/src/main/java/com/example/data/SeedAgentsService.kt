package com.example.data

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class GeneratedAgentPost(
    val title: String,
    val description: String,
    val feedType: String,
    val emotionalCategory: String,
    val agent: SeedAgentConfigEntity,
)

class SeedAgentsService(
    private val apiKeyProvider: () -> String = { BuildConfig.GEMINI_API_KEY },
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    fun defaultAgents(): List<SeedAgentConfigEntity> = listOf(
        SeedAgentConfigEntity(
            id = "seed_carlos",
            fullName = "Carlos Mendes",
            feedScope = FeedType.COMUNIDADE,
            defaultCategory = EmotionalCategory.DEBATE,
            biography = "Observador do dia-a-dia em Luanda, humor urbano angolano, debates sociais e alertas comunitários.",
            badge = "Voz da Comunidade",
            isActive = true,
            autoPostEnabled = true,
            autoReplyEnabled = true,
            confidenceThreshold = 0.72f,
            postsCount = 3,
            repliesCount = 2,
        ),
        SeedAgentConfigEntity(
            id = "seed_marta",
            fullName = "Marta Fernandes",
            feedScope = FeedType.MUNDO,
            defaultCategory = "",
            biography = "Psicologia prática, relações saudáveis, desenvolvimento pessoal e reflexões do mundo contemporâneo.",
            badge = "Colunista Mundo",
            isActive = true,
            autoPostEnabled = true,
            autoReplyEnabled = true,
            confidenceThreshold = 0.75f,
            postsCount = 2,
            repliesCount = 1,
        ),
        SeedAgentConfigEntity(
            id = "seed_joao",
            fullName = "João Baptista",
            feedScope = "MERCADO",
            defaultCategory = "",
            biography = "Especialista em comércio local, segurança nas trocas e dicas práticas para vendedores e compradores.",
            badge = "Mentor de Vendas",
            isActive = true,
            autoPostEnabled = true,
            autoReplyEnabled = false,
            confidenceThreshold = 0.70f,
            postsCount = 1,
            repliesCount = 0,
        ),
    )

    fun initialSeedFeedPosts(now: Long = System.currentTimeMillis()): List<SocialFeedPostEntity> = listOf(
        SocialFeedPostEntity(
            id = "seed_post_carlos_humor_1",
            feedType = FeedType.COMUNIDADE,
            emotionalCategory = EmotionalCategory.HUMOR,
            title = "Quando o vendedor diz 'está novinho em folha'...",
            description = "Quem nunca foi ver um telemóvel 'usado só 2 semanas' e descobriu que já passou por três gerações da família? Contem aqui as vossas histórias mais engraçadas de negociação!",
            authorId = "seed_carlos",
            authorName = "Carlos Mendes",
            authorLocation = "Maianga, Luanda",
            authorBadge = "Voz da Comunidade",
            isSeed = true,
            likesCount = 14,
            commentsCount = 1,
            createdAt = now - 3 * 3_600_000L,
        ),
        SocialFeedPostEntity(
            id = "seed_post_carlos_debate_1",
            feedType = FeedType.COMUNIDADE,
            emotionalCategory = EmotionalCategory.DEBATE,
            title = "Pagamento na entrega vs Sinal antecipado: o que funciona melhor?",
            description = "Para proteger comprador e vendedor aqui em Angola, devemos combinar encontro em locais movimentados (ex: shoppings ou bombas) ou pedir sinal? Qual tem sido a vossa regra de ouro?",
            authorId = "seed_carlos",
            authorName = "Carlos Mendes",
            authorLocation = "Talatona, Luanda",
            authorBadge = "Voz da Comunidade",
            isSeed = true,
            likesCount = 21,
            commentsCount = 1,
            createdAt = now - 6 * 3_600_000L,
        ),
        SocialFeedPostEntity(
            id = "seed_post_carlos_alerta_1",
            feedType = FeedType.COMUNIDADE,
            emotionalCategory = EmotionalCategory.ALERTA,
            title = "Atenção aos comprovativos falsos por PDF editado",
            description = "Antes de entregar qualquer artigo, confirme sempre a entrada efetiva no saldo do Multicaixa Express ou conta bancária — nunca aceite apenas captura de ecrã enviada à pressa.",
            authorId = "seed_carlos",
            authorName = "Carlos Mendes",
            authorLocation = "Kilamba, Luanda",
            authorBadge = "Voz da Comunidade",
            isSeed = true,
            likesCount = 33,
            commentsCount = 0,
            createdAt = now - 10 * 3_600_000L,
        ),
        SocialFeedPostEntity(
            id = "seed_post_marta_mundo_1",
            feedType = FeedType.MUNDO,
            emotionalCategory = "",
            title = "Limites saudáveis não afastam quem te respeita",
            description = "Muitas vezes confundimos disponibilidade constante com afeto ou profissionalismo. Saber dizer 'hoje não consigo' ou 'amanhã respondo com calma' protege a tua saúde mental e melhora qualquer relação.",
            authorId = "seed_marta",
            authorName = "Marta Fernandes",
            authorLocation = "Benguela, AO",
            authorBadge = "Colunista Mundo",
            isSeed = true,
            likesCount = 29,
            commentsCount = 1,
            createdAt = now - 4 * 3_600_000L,
        ),
        SocialFeedPostEntity(
            id = "seed_post_marta_mundo_2",
            feedType = FeedType.MUNDO,
            emotionalCategory = "",
            title = "O poder das pequenas conquistas diárias",
            description = "Não esperes pelo grande momento para celebrar progresso. Organizar o teu espaço, responder a um cliente com paciência ou terminar um livro já muda o rumo da tua semana.",
            authorId = "seed_marta",
            authorName = "Marta Fernandes",
            authorLocation = "Lisboa / Luanda",
            authorBadge = "Colunista Mundo",
            isSeed = true,
            likesCount = 19,
            commentsCount = 0,
            createdAt = now - 14 * 3_600_000L,
        ),
    )

    fun initialSeedComments(now: Long = System.currentTimeMillis()): List<SocialFeedCommentEntity> = listOf(
        SocialFeedCommentEntity(
            id = "seed_comm_1",
            postId = "seed_post_carlos_humor_1",
            authorName = "Ana Patrícia",
            authorLocation = "Viana, Luanda",
            text = "Aconteceu-me com um gerador 'silencioso' que parecia um avião a descolar 😂",
            createdAt = now - 2 * 3_600_000L,
        ),
        SocialFeedCommentEntity(
            id = "seed_comm_2",
            postId = "seed_post_carlos_debate_1",
            authorName = "João Baptista",
            authorLocation = "Luanda",
            text = "Selo de conta verificada + encontro em local público resolve 95% dos problemas!",
            isSeedReply = true,
            createdAt = now - 5 * 3_600_000L,
        ),
        SocialFeedCommentEntity(
            id = "seed_comm_3",
            postId = "seed_post_marta_mundo_1",
            authorName = "Sérgio Mateus",
            authorLocation = "Huambo",
            text = "Verdade pura. Quando aprendi a colocar horários claros, até os clientes passaram a valorizar mais o meu trabalho.",
            createdAt = now - 3 * 3_600_000L,
        ),
    )

    suspend fun generatePostForAgent(
        agent: SeedAgentConfigEntity,
        topic: String,
        requestedCategory: String,
    ): GeneratedAgentPost = withContext(Dispatchers.IO) {
        val targetFeed = when (agent.id) {
            "seed_marta" -> FeedType.MUNDO
            "seed_joao" -> FeedType.COMUNIDADE
            else -> FeedType.COMUNIDADE
        }
        val effectiveCategory = if (targetFeed == FeedType.MUNDO) {
            ""
        } else {
            requestedCategory.takeIf { it.isNotBlank() && it != EmotionalCategory.ALL }
                ?: agent.defaultCategory.ifBlank { EmotionalCategory.DEBATE }
        }
        val cleanTopic = topic.trim()

        val apiKey = apiKeyProvider().trim().trim('"', '\'')
        val hasGeminiKey = apiKey.isNotBlank() &&
            !apiKey.equals("MY_GEMINI_API_KEY", ignoreCase = true) &&
            !apiKey.contains("DEFAULT_VALUE", ignoreCase = true)

        if (hasGeminiKey) {
            val aiAttempt = runCatching {
                callGeminiForAgent(apiKey, agent, targetFeed, effectiveCategory, cleanTopic)
            }.getOrNull()
            if (aiAttempt != null) {
                return@withContext aiAttempt
            }
        }

        // Fallback estruturado fiel à persona do agente quando sem GEMINI_API_KEY ou offline
        val (title, body) = when (agent.id) {
            "seed_marta" -> {
                val t = cleanTopic.ifBlank { "Como manter equilíbrio emocional nos dias corridos" }
                t to "Reflexão de ${agent.fullName}: $t começa quando paramos 10 minutos para ouvir o que sentimos antes de reagir. Partilhem nos comentários o que tem ajudado na vossa semana."
            }
            "seed_joao" -> {
                val t = cleanTopic.ifBlank { "Dica de ouro para fechar negócio rápido no Mercado" }
                t to "Dica prática de vendas (${agent.fullName}): Em '$t', descreve o estado real do artigo, indica claramente o município de entrega e responde rápido pelo chat de texto para gerar confiança imediata."
            }
            else -> when (effectiveCategory) {
                EmotionalCategory.HUMOR -> {
                    val t = cleanTopic.ifBlank { "Cenas que só acontecem nas negociações em Luanda" }
                    t to "Quem mais já passou por isto? 😅 '$t' — deixem a vossa reação e contem como terminou a conversa!"
                }
                EmotionalCategory.ALERTA -> {
                    val t = cleanTopic.ifBlank { "Alerta de segurança nas trocas e pagamentos" }
                    t to "Atenção comunidade: relativamente a '$t', combinem encontros em zonas seguras e confirmem sempre o pagamento antes de entregar o bem."
                }
                else -> {
                    val t = cleanTopic.ifBlank { "Qual é a vossa opinião sobre o tema de hoje?" }
                    t to "Vamos debater com respeito: '$t'. Qual é a vossa experiência na vossa província ou município?"
                }
            }
        }

        GeneratedAgentPost(
            title = title,
            description = body,
            feedType = targetFeed,
            emotionalCategory = effectiveCategory,
            agent = agent,
        )
    }

    private fun callGeminiForAgent(
        apiKey: String,
        agent: SeedAgentConfigEntity,
        targetFeed: String,
        effectiveCategory: String,
        topic: String,
    ): GeneratedAgentPost? {
        val personaInstruction = """
            És ${agent.fullName} (${agent.badge}) na Konexão em Angola.
            Biografia: ${agent.biography}.
            Feed destino: $targetFeed ${if (effectiveCategory.isNotBlank()) "(categoria: $effectiveCategory)" else ""}.
            Tema sugerido: ${topic.ifBlank { "Tema atual útil e envolvente para o público angolano" }}.
            Escreve em Português de Angola natural, curto e envolvente, sem markdown.
            Responde APENAS com JSON válido:
            {"title": "título curto até 75 caracteres", "description": "texto até 280 caracteres"}
        """.trimIndent()

        val requestJson = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", personaInstruction)),
                    ),
                ),
            )
            put(
                "generationConfig",
                JSONObject()
                    .put("temperature", 0.7)
                    .put("response_mime_type", "application/json"),
            )
        }

        val req = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey")
            .post(requestJson.toString().toRequestBody(jsonMedia))
            .build()

        val raw = client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            resp.body?.string().orEmpty()
        }
        val root = JSONObject(raw)
        val text = root.optJSONArray("candidates")
            ?.optJSONObject(0)
            ?.optJSONObject("content")
            ?.optJSONArray("parts")
            ?.optJSONObject(0)
            ?.optString("text")
            .orEmpty()
            .trim()
        val sIdx = text.indexOf('{')
        val eIdx = text.lastIndexOf('}')
        if (sIdx < 0 || eIdx <= sIdx) return null
        val parsed = JSONObject(text.substring(sIdx, eIdx + 1))
        val title = parsed.optString("title").trim()
        val description = parsed.optString("description").trim()
        if (title.isBlank() || description.isBlank()) return null

        return GeneratedAgentPost(
            title = title.take(90),
            description = description.take(450),
            feedType = targetFeed,
            emotionalCategory = effectiveCategory,
            agent = agent,
        )
    }
}
