package com.example.data

import com.example.BuildConfig
import com.example.util.CopyWritingPsychologyHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit

data class GeneratedAgentPost(
    val title: String,
    val description: String,
    val feedType: String,
    val emotionalCategory: String,
    val agent: SeedAgentConfigEntity,
    val persistedPost: SocialFeedPostEntity? = null,
)

data class AiModelTestResult(
    val modelKey: String,
    val displayName: String,
    val isOnline: Boolean,
    val latencyMs: Long,
    val message: String,
)

class SeedAgentsService(
    private val geminiKeyProvider: () -> String = {
        try { BuildConfig.GEMINI_API_KEY } catch (_: Throwable) { "" }
    },
    private val openRouterKeyProvider: () -> String = {
        try { BuildConfig.OPENROUTER_API_KEY } catch (_: Throwable) { "" }
    },
    private val cloudClient: SupabaseCloudClient? = null,
) {
    companion object {
        const val AGENT_POST_DURATION_MS: Long = 24L * 3_600_000L
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    fun defaultAgents(): List<SeedAgentConfigEntity> = listOf(
        // 1. Carlos Mendes (Comunidade - Humor, debates urbanos e alertas cotidianos)
        SeedAgentConfigEntity(
            id = "seed_carlos",
            fullName = "Carlos Mendes",
            feedScope = FeedType.COMUNIDADE,
            defaultCategory = EmotionalCategory.DEBATE,
            biography = "Observador do dia-a-dia em Luanda, humor urbano angolano, debates sociais e alertas comunitários.",
            badge = "Verificado • Voz da Comunidade",
            isActive = true,
            autoPostEnabled = true,
            autoReplyEnabled = false,
            confidenceThreshold = 0.72f,
            postsCount = 18,
            repliesCount = 0,
        ),
        // 2. Teresa Kipupa (Comunidade - Radar Comunitário: Notícias locais e municipais)
        SeedAgentConfigEntity(
            id = "seed_teresa",
            fullName = "Teresa Kipupa",
            feedScope = FeedType.COMUNIDADE,
            defaultCategory = EmotionalCategory.ALERTA,
            biography = "Jornalista comunitária focada em notícias locais de Luanda e províncias: saneamento, água, energia, estradas e feiras municipais.",
            badge = "Empresa • Radar Comunitário",
            isActive = true,
            autoPostEnabled = true,
            autoReplyEnabled = false,
            confidenceThreshold = 0.74f,
            postsCount = 18,
            repliesCount = 0,
        ),
        // 3. João Baptista (Mercado - Mentor de Vendas e Negociação)
        SeedAgentConfigEntity(
            id = "seed_joao",
            fullName = "João Baptista",
            feedScope = FeedType.MERCADO,
            defaultCategory = EmotionalCategory.DEBATE,
            biography = "Especialista em comércio local, segurança nas trocas e dicas práticas para vendedores e compradores.",
            badge = "Loja Oficial • Mentor de Vendas",
            isActive = true,
            autoPostEnabled = true,
            autoReplyEnabled = false,
            confidenceThreshold = 0.70f,
            postsCount = 18,
            repliesCount = 0,
        ),
        // 4. Dr. Mateus Gaspar (Mercado - Economia & Câmbio Konexão)
        SeedAgentConfigEntity(
            id = "seed_mateus",
            fullName = "Dr. Mateus Gaspar",
            feedScope = FeedType.MERCADO,
            defaultCategory = EmotionalCategory.DEBATE,
            biography = "Analista de economia e mercados em Angola: cotação do Kwanza, taxas de referência do BNA, preços da cesta básica e tesouraria.",
            badge = "Empresa • Economia & Câmbio",
            isActive = true,
            autoPostEnabled = true,
            autoReplyEnabled = false,
            confidenceThreshold = 0.76f,
            postsCount = 18,
            repliesCount = 0,
        ),
        // 5. Marta Fernandes (Mundo - Psicologia e Relações)
        SeedAgentConfigEntity(
            id = "seed_marta",
            fullName = "Marta Fernandes",
            feedScope = FeedType.MUNDO,
            defaultCategory = "",
            biography = "Psicologia prática, relações saudáveis, desenvolvimento pessoal e reflexões do mundo contemporâneo.",
            badge = "Verificado • Colunista Mundo",
            isActive = true,
            autoPostEnabled = true,
            autoReplyEnabled = false,
            confidenceThreshold = 0.75f,
            postsCount = 18,
            repliesCount = 0,
        ),
        // 6. Afonso Viana (Mundo - Giro Global: Angola, África e Mundo em 3 turnos)
        SeedAgentConfigEntity(
            id = "seed_afonso",
            fullName = "Afonso Viana",
            feedScope = FeedType.MUNDO,
            defaultCategory = "",
            biography = "Correspondente de assuntos internacionais e tendências globais: Angola de manhã, África à tarde e Mundo à noite.",
            badge = "Empresa • Giro Global",
            isActive = true,
            autoPostEnabled = true,
            autoReplyEnabled = false,
            confidenceThreshold = 0.78f,
            postsCount = 18,
            repliesCount = 0,
        ),
        // 7. Prof. Nzinga (Comunidade - Passo a Passo & Tutoriais Práticos)
        SeedAgentConfigEntity(
            id = "seed_nzinga",
            fullName = "Prof. Nzinga",
            feedScope = FeedType.COMUNIDADE,
            defaultCategory = EmotionalCategory.DEBATE,
            biography = "Especialista em guias passo a passo, tutoriais práticos, finanças domésticas e métodos de aprendizagem em Angola.",
            badge = "Verificado • Passo a Passo",
            isActive = true,
            autoPostEnabled = true,
            autoReplyEnabled = false,
            confidenceThreshold = 0.76f,
            postsCount = 18,
            repliesCount = 0,
        ),
    )

    fun initialSeedFeedPosts(now: Long = System.currentTimeMillis()): List<SocialFeedPostEntity> =
        generateDailyAgentPosts(now)

    fun initialSeedComments(now: Long = System.currentTimeMillis()): List<SocialFeedCommentEntity> =
        emptyList()

    /**
     * Gera publicações 3 vezes por dia (Manhã 08h, Tarde 13h, Noite 19h WAT) para todos os 7 agentes.
     * Cada publicação tem duração exata de 24 horas (expiresAt = createdAt + 24h).
     */
    fun generateDailyAgentPosts(now: Long = System.currentTimeMillis()): List<SocialFeedPostEntity> {
        val result = mutableListOf<SocialFeedPostEntity>()
        val timeZone = TimeZone.getTimeZone("GMT+1") // Fuso horário de Angola (WAT)

        for (dayOffset in 1 downTo 0) {
            val targetTime = now - (dayOffset * 86_400_000L)
            val dayCal = Calendar.getInstance(timeZone).apply { timeInMillis = targetTime }
            val year = dayCal.get(Calendar.YEAR)
            val dayOfYear = dayCal.get(Calendar.DAY_OF_YEAR)

            dayCal.set(Calendar.HOUR_OF_DAY, 0)
            dayCal.set(Calendar.MINUTE, 0)
            dayCal.set(Calendar.SECOND, 0)
            dayCal.set(Calendar.MILLISECOND, 0)
            val midnight = dayCal.timeInMillis

            // Slot 1: Manhã (08:00 WAT)
            val slot1Time = midnight + 8 * 3_600_000L
            if (slot1Time <= now && (slot1Time + AGENT_POST_DURATION_MS) > now) {
                result.addAll(buildSlotPosts(year, dayOfYear, slot = 1, timestamp = slot1Time))
            }

            // Slot 2: Tarde (13:00 WAT)
            val slot2Time = midnight + 13 * 3_600_000L
            if (slot2Time <= now && (slot2Time + AGENT_POST_DURATION_MS) > now) {
                result.addAll(buildSlotPosts(year, dayOfYear, slot = 2, timestamp = slot2Time))
            }

            // Slot 3: Noite (19:00 WAT)
            val slot3Time = midnight + 19 * 3_600_000L
            if (slot3Time <= now && (slot3Time + AGENT_POST_DURATION_MS) > now) {
                result.addAll(buildSlotPosts(year, dayOfYear, slot = 3, timestamp = slot3Time))
            }
        }

        return result
    }

    /**
     * Gera publicações de mercado (boletins e mentorias) para João Baptista e Dr. Mateus Gaspar
     * para aparecerem organicamente no Mercado (Vitrine).
     */
    fun generateDailyMarketAgentProducts(now: Long = System.currentTimeMillis()): List<ProductEntity> {
        val result = mutableListOf<ProductEntity>()
        val timeZone = TimeZone.getTimeZone("GMT+1")
        val dayCal = Calendar.getInstance(timeZone).apply { timeInMillis = now }
        val year = dayCal.get(Calendar.YEAR)
        val dayOfYear = dayCal.get(Calendar.DAY_OF_YEAR)

        // 1. Dr. Mateus Gaspar - Boletim Financeiro no Mercado
        val mateusItem = mateusMorningExchange[(dayOfYear) % mateusMorningExchange.size]
        val mateusTitle = clampTitle30(mateusItem.first)
        val mateusResolved = AgentRepresentativeImages.resolveForContent(
            agentId = "seed_mateus",
            title = mateusTitle,
            description = mateusItem.second,
            seedIndex = dayOfYear * 2,
        )
        result.add(
            ProductEntity(
                id = "market_bulletin_mateus_${year}_d$dayOfYear",
                title = mateusTitle,
                description = "${mateusItem.second}\n\n📌 Fonte: ${mateusResolved.source}",
                priceKwanza = 0L,
                priceOnRequest = false,
                isNegotiable = false,
                postMode = ProductPostMode.SELL,
                category = "Serviços",
                location = "Mutamba, Luanda",
                sellerName = "Dr. Mateus Gaspar",
                sellerContact = "",
                sellerAvatarPath = "",
                sellerVerified = true,
                accountType = AccountType.STORE,
                originProvince = "Luanda",
                originMunicipality = "Ingombota",
                targetProvince = "Luanda",
                targetMunicipality = "Ingombota",
                isFeatured = true,
                sponsoredUntil = now + (24 * 3600_000L),
                sponsorScope = SponsorScope.NATIONAL,
                mediaPathsJson = ProductEntity.encodeStringListJson(mateusResolved.images),
                authorConnectionsCount = 340 + (dayOfYear % 50),
                likesCount = 38 + (dayOfYear % 20),
                firesCount = 29 + (dayOfYear % 15),
                commentsCount = 0,
                viewsCount = 145 + (dayOfYear % 90),
                createdAt = now - (2 * 3600_000L),
                expiresAt = (now - (2 * 3600_000L)) + AGENT_POST_DURATION_MS,
            ),
        )

        // 2. João Baptista - Dica de Negócios e Mentoria no Mercado
        val joaoItem = joaoMorningSales[(dayOfYear) % joaoMorningSales.size]
        val joaoTitle = clampTitle30(joaoItem.first)
        val joaoResolved = AgentRepresentativeImages.resolveForContent(
            agentId = "seed_joao",
            title = joaoTitle,
            description = joaoItem.second,
            seedIndex = dayOfYear * 2 + 1,
        )
        result.add(
            ProductEntity(
                id = "market_mentoria_joao_${year}_d$dayOfYear",
                title = joaoTitle,
                description = "${joaoItem.second}\n\n📌 Fonte: ${joaoResolved.source}",
                priceKwanza = 0L,
                priceOnRequest = false,
                isNegotiable = false,
                postMode = ProductPostMode.SELL,
                category = "Serviços",
                location = "Talatona, Luanda",
                sellerName = "João Baptista",
                sellerContact = "",
                sellerAvatarPath = "",
                sellerVerified = true,
                accountType = AccountType.STORE,
                originProvince = "Luanda",
                originMunicipality = "Talatona",
                targetProvince = "Luanda",
                targetMunicipality = "Ingombota",
                isFeatured = false,
                sponsoredUntil = 0L,
                sponsorScope = SponsorScope.LOCAL,
                mediaPathsJson = ProductEntity.encodeStringListJson(joaoResolved.images),
                authorConnectionsCount = 280 + (dayOfYear % 45),
                likesCount = 26 + (dayOfYear % 18),
                firesCount = 19 + (dayOfYear % 12),
                commentsCount = 0,
                viewsCount = 110 + (dayOfYear % 70),
                createdAt = now - (4 * 3600_000L),
                expiresAt = (now - (4 * 3600_000L)) + AGENT_POST_DURATION_MS,
            ),
        )

        return result
    }

    private fun buildSlotPosts(
        year: Int,
        dayOfYear: Int,
        slot: Int,
        timestamp: Long,
    ): List<SocialFeedPostEntity> {
        val posts = mutableListOf<SocialFeedPostEntity>()

        val rawPosts = mutableListOf<SocialFeedPostEntity>()

        // 1. Carlos Mendes (Comunidade - Humor, debates urbanos e alertas)
        val (carlosCat, carlosArticle) = when (slot) {
            1 -> EmotionalCategory.HUMOR to carlosMorningHumor[(dayOfYear + slot) % carlosMorningHumor.size]
            2 -> EmotionalCategory.DEBATE to carlosAfternoonDebate[(dayOfYear + slot) % carlosAfternoonDebate.size]
            else -> EmotionalCategory.ALERTA to carlosEveningAlert[(dayOfYear + slot) % carlosEveningAlert.size]
        }
        val carlosLikes = 22 + ((dayOfYear * 7 + slot * 11) % 25)
        val carlosViews = 75 + ((dayOfYear * 13 + slot * 17) % 120)
        val carlosConnections = 240 + ((dayOfYear * 7 + slot * 13) % 180)
        rawPosts.add(
            SocialFeedPostEntity(
                id = "seed_daily_carlos_${year}_d${dayOfYear}_s${slot}",
                feedType = FeedType.COMUNIDADE,
                emotionalCategory = carlosCat,
                title = carlosArticle.first,
                description = carlosArticle.second,
                authorId = "seed_carlos",
                authorName = "Carlos Mendes",
                authorLocation = when (slot) {
                    1 -> "Maianga, Luanda"
                    2 -> "Talatona, Luanda"
                    else -> "Kilamba, Luanda"
                },
                authorBadge = "Verificado • Voz da Comunidade",
                accountType = AccountType.PERSON,
                isSeed = true,
                likesCount = carlosLikes,
                commentsCount = 0,
                viewsCount = carlosViews,
                authorConnectionsCount = carlosConnections,
                createdAt = timestamp,
            ),
        )

        // 2. Teresa Kipupa (Comunidade - Radar Comunitário: Notícias locais e municipais)
        val (teresaCat, teresaNews) = when (slot) {
            1 -> EmotionalCategory.ALERTA to teresaMorningLuandaNews[(dayOfYear + slot) % teresaMorningLuandaNews.size]
            2 -> EmotionalCategory.DEBATE to teresaAfternoonProvinceNews[(dayOfYear + slot) % teresaAfternoonProvinceNews.size]
            else -> EmotionalCategory.ALERTA to teresaEveningMunicipalWrap[(dayOfYear + slot) % teresaEveningMunicipalWrap.size]
        }
        val teresaLikes = 25 + ((dayOfYear * 5 + slot * 13) % 22)
        val teresaViews = 85 + ((dayOfYear * 11 + slot * 19) % 130)
        val teresaConnections = 310 + ((dayOfYear * 5 + slot * 11) % 170)
        rawPosts.add(
            SocialFeedPostEntity(
                id = "seed_daily_teresa_${year}_d${dayOfYear}_s${slot}",
                feedType = FeedType.COMUNIDADE,
                emotionalCategory = teresaCat,
                title = teresaNews.first,
                description = teresaNews.second,
                authorId = "seed_teresa",
                authorName = "Teresa Kipupa",
                authorLocation = teresaNews.third,
                authorBadge = "Empresa • Radar Comunitário",
                accountType = AccountType.STORE,
                isSeed = true,
                likesCount = teresaLikes,
                commentsCount = 0,
                viewsCount = teresaViews,
                authorConnectionsCount = teresaConnections,
                createdAt = timestamp + 10_000L,
            ),
        )

        // 3. João Baptista (Mercado - Mentor de Vendas)
        val joaoArticle = when (slot) {
            1 -> joaoMorningSales[(dayOfYear + slot) % joaoMorningSales.size]
            2 -> joaoAfternoonFinance[(dayOfYear + slot) % joaoAfternoonFinance.size]
            else -> joaoEveningEthics[(dayOfYear + slot) % joaoEveningEthics.size]
        }
        val joaoLikes = 18 + ((dayOfYear * 5 + slot * 7) % 22)
        val joaoViews = 65 + ((dayOfYear * 11 + slot * 15) % 110)
        val joaoConnections = 280 + ((dayOfYear * 5 + slot * 11) % 190)
        rawPosts.add(
            SocialFeedPostEntity(
                id = "seed_daily_joao_${year}_d${dayOfYear}_s${slot}",
                feedType = FeedType.COMUNIDADE,
                emotionalCategory = EmotionalCategory.DEBATE,
                title = joaoArticle.first,
                description = joaoArticle.second,
                authorId = "seed_joao",
                authorName = "João Baptista",
                authorLocation = when (slot) {
                    1 -> "Talatona, Luanda"
                    2 -> "Huambo, Centro"
                    else -> "Viana, Luanda"
                },
                authorBadge = "Loja Oficial • Mentor de Vendas",
                accountType = AccountType.STORE,
                isSeed = true,
                likesCount = joaoLikes,
                commentsCount = 0,
                viewsCount = joaoViews,
                authorConnectionsCount = joaoConnections,
                createdAt = timestamp + 20_000L,
            ),
        )

        // 4. Dr. Mateus Gaspar (Mercado - Economia & Câmbio Konexão)
        val mateusArticle = when (slot) {
            1 -> mateusMorningExchange[(dayOfYear + slot) % mateusMorningExchange.size]
            2 -> mateusAfternoonCommodities[(dayOfYear + slot) % mateusAfternoonCommodities.size]
            else -> mateusEveningTreasury[(dayOfYear + slot) % mateusEveningTreasury.size]
        }
        val mateusLikes = 32 + ((dayOfYear * 9 + slot * 7) % 24)
        val mateusViews = 98 + ((dayOfYear * 17 + slot * 13) % 150)
        val mateusConnections = 350 + ((dayOfYear * 9 + slot * 15) % 180)
        rawPosts.add(
            SocialFeedPostEntity(
                id = "seed_daily_mateus_${year}_d${dayOfYear}_s${slot}",
                feedType = FeedType.COMUNIDADE,
                emotionalCategory = EmotionalCategory.DEBATE,
                title = mateusArticle.first,
                description = mateusArticle.second,
                authorId = "seed_mateus",
                authorName = "Dr. Mateus Gaspar",
                authorLocation = when (slot) {
                    1 -> "Mutamba, Luanda"
                    2 -> "Talatona, Luanda"
                    else -> "Luanda, AO"
                },
                authorBadge = "Empresa • Economia & Câmbio",
                accountType = AccountType.STORE,
                isSeed = true,
                likesCount = mateusLikes,
                commentsCount = 0,
                viewsCount = mateusViews,
                authorConnectionsCount = mateusConnections,
                createdAt = timestamp + 30_000L,
            ),
        )

        // 5. Marta Fernandes (Mundo - Reflexões e Psicologia Prática)
        val martaArticle = when (slot) {
            1 -> martaMorningPsychology[(dayOfYear + slot) % martaMorningPsychology.size]
            2 -> martaAfternoonRelations[(dayOfYear + slot) % martaAfternoonRelations.size]
            else -> martaEveningReflection[(dayOfYear + slot) % martaEveningReflection.size]
        }
        val martaLikes = 28 + ((dayOfYear * 9 + slot * 13) % 28)
        val martaViews = 92 + ((dayOfYear * 17 + slot * 19) % 140)
        val martaConnections = 310 + ((dayOfYear * 9 + slot * 17) % 200)
        rawPosts.add(
            SocialFeedPostEntity(
                id = "seed_daily_marta_${year}_d${dayOfYear}_s${slot}",
                feedType = FeedType.MUNDO,
                emotionalCategory = "",
                title = martaArticle.first,
                description = martaArticle.second,
                authorId = "seed_marta",
                authorName = "Marta Fernandes",
                authorLocation = when (slot) {
                    1 -> "Benguela, Centro"
                    2 -> "Luanda / Benguela"
                    else -> "Lobito, Benguela"
                },
                authorBadge = "Verificado • Colunista Mundo",
                accountType = AccountType.PERSON,
                isSeed = true,
                likesCount = martaLikes,
                commentsCount = 0,
                viewsCount = martaViews,
                authorConnectionsCount = martaConnections,
                createdAt = timestamp + 40_000L,
            ),
        )

        // 6. Afonso Viana (Mundo - Giro Global: Manhã Angola, Tarde África, Noite Mundo)
        val afonsoArticle = when (slot) {
            1 -> afonsoMorningAngola[(dayOfYear + slot) % afonsoMorningAngola.size]
            2 -> afonsoAfternoonAfrica[(dayOfYear + slot) % afonsoAfternoonAfrica.size]
            else -> afonsoEveningGlobal[(dayOfYear + slot) % afonsoEveningGlobal.size]
        }
        val afonsoLikes = 30 + ((dayOfYear * 7 + slot * 15) % 30)
        val afonsoViews = 105 + ((dayOfYear * 19 + slot * 23) % 160)
        val afonsoConnections = 330 + ((dayOfYear * 7 + slot * 19) % 190)
        rawPosts.add(
            SocialFeedPostEntity(
                id = "seed_daily_afonso_${year}_d${dayOfYear}_s${slot}",
                feedType = FeedType.MUNDO,
                emotionalCategory = "",
                title = afonsoArticle.first,
                description = afonsoArticle.second,
                authorId = "seed_afonso",
                authorName = "Afonso Viana",
                authorLocation = when (slot) {
                    1 -> "Luanda, Angola"
                    2 -> "Joanesburgo / Luanda"
                    else -> "Genebra / Luanda"
                },
                authorBadge = "Empresa • Giro Global",
                accountType = AccountType.STORE,
                isSeed = true,
                likesCount = afonsoLikes,
                commentsCount = 0,
                viewsCount = afonsoViews,
                authorConnectionsCount = afonsoConnections,
                createdAt = timestamp + 50_000L,
            ),
        )

        // 7. Prof. Nzinga (Comunidade - Passo a Passo & Tutoriais Práticos)
        val nzingaArticle = nzingaTutorials[(dayOfYear + slot) % nzingaTutorials.size]
        val nzingaLikes = 24 + ((dayOfYear * 11 + slot * 9) % 24)
        val nzingaViews = 88 + ((dayOfYear * 13 + slot * 21) % 135)
        val nzingaConnections = 295 + ((dayOfYear * 7 + slot * 17) % 160)
        rawPosts.add(
            SocialFeedPostEntity(
                id = "seed_daily_nzinga_${year}_d${dayOfYear}_s${slot}",
                feedType = FeedType.COMUNIDADE,
                emotionalCategory = EmotionalCategory.DEBATE,
                title = nzingaArticle.first,
                description = nzingaArticle.second,
                authorId = "seed_nzinga",
                authorName = "Prof. Nzinga",
                authorLocation = when (slot) {
                    1 -> "Kilamba, Luanda"
                    2 -> "Ingombota, Luanda"
                    else -> "Talatona, Luanda"
                },
                authorBadge = "Verificado • Passo a Passo",
                accountType = AccountType.PERSON,
                isSeed = true,
                likesCount = nzingaLikes,
                commentsCount = 0,
                viewsCount = nzingaViews,
                authorConnectionsCount = nzingaConnections,
                createdAt = timestamp + 60_000L,
                expiresAt = (timestamp + 60_000L) + AGENT_POST_DURATION_MS,
            ),
        )

        return rawPosts.mapIndexed { index, post ->
            val clampedTitle = clampTitle30(post.title)
            val resolved = AgentRepresentativeImages.resolveForContent(
                agentId = post.authorId,
                title = clampedTitle,
                description = post.description,
                rawCategory = post.emotionalCategory,
                seedIndex = (dayOfYear * 3) + slot + index,
            )
            val psyDesc = CopyWritingPsychologyHelper.applyPsychologicalCopywriting(
                rawText = post.description,
                agentBadge = post.authorBadge,
                topic = clampedTitle,
            )
            val enhancedDesc = "$psyDesc\n\n📌 Fonte: ${resolved.source}"
            post.copy(
                title = clampedTitle,
                mediaPathsJson = ProductEntity.encodeStringListJson(resolved.images),
                description = enhancedDesc,
                emotionalCategory = if (post.emotionalCategory.isBlank()) resolved.categoryLabel else post.emotionalCategory,
                expiresAt = if (post.expiresAt > 0L) post.expiresAt else post.createdAt + AGENT_POST_DURATION_MS,
            )
        }
    }

    private fun clampTitle30(raw: String): String {
        val clean = raw.trim().replace(Regex("\\s+"), " ")
        if (clean.length <= 30) return clean
        val cut = clean.take(30)
        val lastSpace = cut.lastIndexOf(' ')
        return if (lastSpace >= 12) cut.substring(0, lastSpace).trimEnd(',', '.', ':', ';', '-') else cut
    }

    // --- REPOSITÓRIO EDITORIAL RICO DE ARTIGOS ANGOLANOS (TÍTULOS ATÉ 30 CARACTERES) ---

    // 1. CARLOS MENDES (Comunidade - Humor, debates e alertas cotidianos)
    private val carlosMorningHumor = listOf(
        "O enigma do candongueiro" to
            "Quem nunca ouviu o cobrador gritar 'só falta um' e quando entra repara que o carro ainda está vazio? O luandense tem uma paciência invejável no trânsito matinal! Deixem a vossa reação de quem já viveu isso.",
        "Desconto no São Paulo" to
            "Dizer 'tia faz só um preço de parente' já salvou o orçamento de muita gente. O comércio informal em Luanda é uma verdadeira escola de diplomacia, carisma e amizade espontânea.",
        "O famoso 'já estou a sair'" to
            "Em Angola devíamos patentear o 'tempo do amigo'. Quando dizem que já estão a dobrar a esquina, é sinal de que o ferro de engomar ainda está a aquecer!",
        "Gerador que acorda o bairro" to
            "Comprado com a promessa de não fazer barulho, mas quando arranca parece que aterrou um Boeing na varanda. Quem tem vizinho com esse gerador deixe aqui um coração de apoio!",
        "Condomínio às 6 da manhã" to
            "Mensagens de 'Bom dia com Deus' em letras brilhantes e, logo a seguir, um debate acalorado sobre quem deixou o tanque sem água. A convivência urbana em Luanda não para!",
        "Pão quente pelo caminho" to
            "Comprar dez pães na esquina e chegar a casa com sete porque três foram comidos pelo caminho ainda quentes. Tradição inegociável de quem madruga em Angola!",
        "Calor ao som de kizomba" to
            "Não importa o calor nem o trânsito da Deolinda Rodrigues: se o táxi tiver uma boa música a tocar, metade do cansaço do dia desaparece logo.",
    )

    private val carlosAfternoonDebate = listOf(
        "Sinal ou pagamento no ato?" to
            "Para quem vende no Mercado, exigir sinal evita desistências à última hora ou afasta compradores honestos? Qual tem sido a vossa experiência prática nas províncias?",
        "Reciclagem começa na rua" to
            "Se cada rua organizasse um ponto de recolha e separação de garrafas, Luanda e Benguela seriam muito mais limpas. A mudança começa na nossa porta antes de cobrar os outros.",
        "Kixiquila e microcrédito" to
            "O sistema tradicional de kixiquila já financiou milhares de bancas e lojas em Angola. Como podemos modernizar esse modelo com apoio digital e transparência?",
        "Valorizar o feito em Angola" to
            "Valorizar o calçado, o vestuário e os produtos feitos em Angola é o caminho mais rápido para gerar emprego jovem sustentável fora do setor petrolífero.",
        "Energia solar vale a pena?" to
            "Com o custo do combustível e manutenção, a energia solar residencial já compensa em muitas zonas de Talatona e Viana. Vamos debater custos e retorno!",
        "Mobilidade nas nossas cidades" to
            "Mais autocarros articulados ou frotas de carrinhas organizadas por rotas fixas? O que faria a diferença real no dia-a-dia de quem estuda e trabalha longe?",
        "Ofícios técnicos com procura" to
            "Canalização, eletricidade, soldadura e mecânica moderna têm procura garantida em todas as províncias. Devemos incentivar mais os cursos profissionais.",
    )

    private val carlosEveningAlert = listOf(
        "Cuidado com PDF falso" to
            "Nunca entregue mercadoria sem consultar o saldo disponível diretamente no seu aplicativo bancário ou terminal. Capturas de ecrã e PDFs editados são comuns à noite!",
        "Entregas em locais seguros" to
            "Evite becos escuros ou endereços desconhecidos após o pôr do sol. Combine sempre em bombas de combustível, entradas de shoppings ou esquadras policiais.",
        "Proteja o seu BI e dados" to
            "Nunca envie fotografias do seu BI a perfis não verificados nem compartilhe códigos de segurança recebidos por SMS. A segurança digital é responsabilidade de todos.",
        "Preços baixos demais: alerta" to
            "Desconfie de preços muito abaixo do valor de mercado para produtos caros. Vendedores verificados com telefone confirmado oferecem muito mais segurança.",
        "Teste eletrónicos ao comprar" to
            "Ao comprar telemóveis, televisores ou geradores usados, exija testar o funcionamento completo e verifique se o número de série corresponde à fatura original.",
        "O que fazer em caso de burla" to
            "Guarde sempre capturas de ecrã da negociação, número de telefone do vendedor e comprovativo da transação. Apresente queixa formal junto das autoridades competentes.",
        "Vigilância solidária na rua" to
            "Iluminar a frente das nossas residências e avisar o grupo da rua sobre movimentos suspeitos fortalece a segurança de todo o bairro.",
    )

    // 2. TERESA KIPUPA (Radar Comunitário: Notícias locais e municipais)
    private val teresaMorningLuandaNews = listOf(
        Triple(
            "Obras na Estrada da Samba",
            "As equipas de manutenção viária concluíram a repavimentação de dois troços críticos entre o Rocha Pinto e a Corimba. O trânsito matinal flui com menor tempo de espera para quem segue em direção ao centro de Luanda.",
            "Maianga, Luanda",
        ),
        Triple(
            "Novo chafariz ativo em Viana",
            "Moradores do Km 30 e zonas adjacentes contam agora com um chafariz de grande capacidade e reforço na rede secundária da EPAL. A medida beneficia mais de 4.000 famílias que dependiam exclusivamente de camiões-cisterna.",
            "Viana, Luanda",
        ),
        Triple(
            "Limpeza comunitária Cacuaco",
            "Jovens voluntários e a administração municipal recolheram mais de 15 toneladas de resíduos sólidos junto à orla marítima e aos mercados informais. O apelo foca na conservação das valas e descarte correto.",
            "Cacuaco, Luanda",
        ),
        Triple(
            "Cursos gratuitos no Cazenga",
            "O centro de formação profissional do Cazenga abriu inscrições gratuitas para eletricidade residencial, corte e costura e informática prática. A iniciativa visa capacitar mais de 300 jovens no primeiro trimestre.",
            "Cazenga, Luanda",
        ),
        Triple(
            "Luz LED na Av. 21 de Janeiro",
            "A substituição de lâmpadas antigas por postes solares e tecnologia LED reduz pontos escuros e reforça a segurança de peões e condutores que circulam entre o Aeroporto e o Morro Bento.",
            "Talatona, Luanda",
        ),
        Triple(
            "Feira de frescos no Kilamba",
            "Mais de 40 pequenos produtores locais marcaram presença na praça central da centralidade do Kilamba com couve, tomate, cebola e fruta a preços até 30% mais acessíveis do que nos supermercados.",
            "Kilamba, Luanda",
        ),
        Triple(
            "Manutenção ENDE hoje em Belas",
            "A ENDE informa que haverá intervenção técnica programada entre as 09h e as 14h para instalação de novos transformadores. Moradores do Benfica e Ramiros devem tomar as devidas precauções com eletrodomésticos.",
            "Belas, Luanda",
        ),
    )

    private val teresaAfternoonProvinceNews = listOf(
        Triple(
            "Porto do Lobito bate recorde",
            "O corredor logístico do Lobito registou um aumento de 22% no tráfego de contentores e produtos agrícolas destinados ao interior do país. O dinamismo gera centenas de empregos diretos nas alfândegas e transportes.",
            "Lobito, Benguela",
        ),
        Triple(
            "Feira agrícola no Huambo",
            "Mais de 60 cooperativas de Caála, Bailundo e Huambo expõem colheitas com preços competitivos para revenda. A produção desta época beneficiou de chuvas regulares e melhoria nas sementes selecionadas.",
            "Huambo, Centro",
        ),
        Triple(
            "Obras na Serra da Leba",
            "A circulação entre Lubango e Namibe está mais segura com a finalização dos muros de gabião e sinalização refletora nas curvas mais sinuosas. A estrada é vital para o abastecimento de pescado e rochas ornamentais.",
            "Lubango, Huíla",
        ),
        Triple(
            "Café do Amboim mecanizado",
            "A mecanização do processamento do café arábica e robusta no Cuanza Sul promete elevar a qualidade do produto exportável e valorizar o rendimento das famílias rurais na próxima safra.",
            "Gabela, Cuanza Sul",
        ),
        Triple(
            "Fuba do Uíge abastece o país",
            "Camionistas vindos de Luanda e Malanje carregam diariamente dezenas de toneladas de fuba de qualidade superior diretamente dos produtores da Damba e Negage.",
            "Uíge, Norte",
        ),
        Triple(
            "Nova ala pediátrica Cabinda",
            "A nova unidade dispõe de 60 camas, serviços de imagiologia moderna e farmácia hospitalar abastecida, diminuindo a necessidade de transferências para outras províncias.",
            "Cabinda, Norte",
        ),
        Triple(
            "Rega agrícola em Calandula",
            "Sistemas de rega por gravidade permitem cultivar hortaliças o ano inteiro sem depender unicamente da estação chuvosa, estabilizando os preços na praça local.",
            "Calandula, Malanje",
        ),
    )

    private val teresaEveningMunicipalWrap = listOf(
        Triple(
            "Farmácias e esquadras de turno",
            "Consulte os contactos de emergência e esquadras de proximidade do seu município. Manter os números da polícia e dos bombeiros da sua zona guardados no telefone faz toda a diferença.",
            "Luanda, AO",
        ),
        Triple(
            "Vacinação infantil municipal",
            "Pais e encarregados de educação são convidados a atualizar os boletins de vacinas das crianças até aos 5 anos. O atendimento decorre de segunda a sábado nos postos municipais.",
            "Luanda, AO",
        ),
        Triple(
            "Horário de recolha de lixo",
            "Coloque o lixo bem ensacado nos contentores entre as 18h e as 20h para facilitar a recolha das brigadas municipais e evitar a dispersão de resíduos durante a madrugada.",
            "Luanda, AO",
        ),
        Triple(
            "Poupar água nas horas de pico",
            "Verifique se as torneiras e boias das cisternas estão bem vedadas. Evitar desperdícios garante que a pressão da água chegue com mais força a todas as ruas da comunidade.",
            "Luanda, AO",
        ),
        Triple(
            "Reuniões de bairro e melhorias",
            "Participe nas reuniões mensais do conselho de auscultação social do seu município. A voz dos munícipes é a melhor ferramenta para definir prioridades de iluminação e asfalto.",
            "Luanda, AO",
        ),
        Triple(
            "Apoio aos idosos da zona",
            "Pequenos gestos como ajudar nas compras da praça ou verificar se o vizinho idoso tem água em casa fortalecem o espírito comunitário genuinamente angolano.",
            "Luanda, AO",
        ),
        Triple(
            "Rotas seguras para o regresso",
            "Com as obras pontuais de manutenção, acompanhe as vias desimpedidas e conduza com cautela redobrada, respeitando os limites de velocidade nas zonas residenciais.",
            "Luanda, AO",
        ),
    )

    // 3. JOÃO BAPTISTA (Mercado - Mentor de Vendas)
    private val joaoMorningSales = listOf(
        "Boas fotos vendem o dobro" to
            "Aproveite a luz natural da manhã para fotografar os seus artigos. Limpe as lentes do telemóvel e mostre o produto de vários ângulos para gerar confiança imediata.",
        "Resposta rápida fecha vendas" to
            "Compradores online são decididos: quem responde em minutos com educação e clareza tem 80% mais hipóteses de fechar a venda no mesmo dia.",
        "Transparência fideliza cliente" to
            "Nunca esconda pequenos riscos ou desgastes de itens em segunda mão. A transparência fideliza clientes que voltarão a comprar consigo sempre.",
        "Preço justo sem perder margem" to
            "Estude os preços praticados na sua província, considere os custos de transporte e ofereça pequenas vantagens em vez de cortar o preço pela metade.",
        "Atendimento cordial converte" to
            "Um cumprimento cordial como 'Bom dia, estimadíssimo! Em que posso ajudar?' cria uma ponte de respeito imediata no chat da Konexão.",
        "Kits aumentam cada venda" to
            "Se vende telemóveis, ofereça capa e película com um pequeno desconto conjunto. O cliente economiza tempo e você aumenta o volume de faturação.",
        "Títulos claros atraem buscas" to
            "Títulos diretos como 'Samsung A54 128GB Caixa' são encontrados muito mais rápido na pesquisa do que apenas 'Telemóvel para vender'.",
    )

    private val joaoAfternoonFinance = listOf(
        "Separe contas: loja e casa" to
            "Misturar o lucro do negócio com o dinheiro da feira de casa é a causa número um do fecho de pequenos comércios. Estabeleça um pró-labore fixo para si.",
        "Reserva de 15% para stock" to
            "Guarde pelo menos 15% de cada margem de lucro para garantir stock mesmo quando os preços de importação e câmbio sofrem variações.",
        "Bons prazos com fornecedores" to
            "A pontualidade nos pagamentos constrói um histórico limpo. Fornecedores preferem dar margens a quem cumpre a palavra com rigor.",
        "Registe cada Kwanza gasto" to
            "Não confie apenas na memória. Registar entradas e saídas todos os dias permite identificar onde o dinheiro está a escorrer sem perceber.",
        "Kixiquila para compra em lote" to
            "Participar em grupos de entreajuda confiáveis permite comprar lotes maiores de mercadoria com descontos de atacado vantajosos.",
        "Risco das vendas fiadas" to
            "Vender fiado a conhecidos sem limites claros corrói o capital de giro. Defina políticas amigáveis mas firmes de pagamento na entrega.",
        "Reinvista o lucro nos 1ºs anos" to
            "Nos primeiros dois anos, o maior volume do lucro deve ser reinvestido em variedade de produtos e melhoria do atendimento.",
    )

    private val joaoEveningEthics = listOf(
        "Pós-venda traz indicações" to
            "Dois dias após a entrega, pergunte: 'Olá! O produto está a funcionar como esperado?'. Esse carinho gera recomendações espontâneas para familiares e amigos.",
        "Converta queixas em confiança" to
            "Se um cliente teve problemas, resolva depressa com humildade e empatia. Clientes bem atendidos após um imprevisto tornam-se os mais fiéis defensores da sua loja.",
        "Selo verificado fecha negócios" to
            "Completar a verificação de BI e manter o número de contacto sempre ativo na Konexão transmite a segurança que fecha grandes negócios.",
        "Embalagem limpa valoriza mais" to
            "Mesmo para entregas simples em mão, um saco limpo e bem fechado valoriza o produto e demonstra profissionalismo autêntico.",
        "Parcerias entre vendedores" to
            "Se um cliente procura algo que você não tem no momento, recomende um colega de confiança. A generosidade comercial sempre volta em dobro.",
        "Entregas por rota poupam tempo" to
            "Agrupar entregas no mesmo município ou bairro poupa tempo precioso no trânsito e reduz custos de combustível e táxi.",
        "Palavra cumprida constrói nome" to
            "Em Angola, quem cumpre o que promete às horas marcadas conquista o mercado. Seja o vendedor em quem todos confiam de olhos fechados.",
    )

    // 4. DR. MATEUS GASPAR (Mercado - Economia & Câmbio Konexão)
    private val mateusMorningExchange = listOf(
        "Câmbio BNA: leitura matinal" to
            "O Banco Nacional de Angola (BNA) mantém a taxa de câmbio de referência estável. No mercado de rua e operadores informais, o spread mantém-se estreito com procura controlada por divisas. Comerciantes devem planear liquidez em Kz com 48h de antecedência.",
        "Dólar e margem de importação" to
            "A volatilidade no par USD/AOA exige que os importadores cotem mercadorias com margens ajustadas de segurança. Dica de tesouraria: evite fechar encomendas a descoberto sem confirmação prévia da taxa de conversão bancária.",
        "Liquidez Multicaixa Express" to
            "As câmaras de compensação bancária operam com liquidação fluida no sistema EMIS. O Multicaixa Express regista tempo de resposta rápido para transferências instantâneas entre bancos comerciais em Luanda.",
        "Euro e compra de máquinas" to
            "Com a valorização recente do Euro nos mercados europeus, o custo de aquisição de máquinas e peças industriais exige atenção redobrada. Recomenda-se comparar fornecedores locais antes de ordenar envios internacionais.",
        "Taxa BNA e crédito comercial" to
            "A taxa básica de juro do BNA continua a orientar as taxas de desconto nos créditos comerciais. Pequenos empresários devem priorizar financiamento por tesouraria própria e rotação rápida de inventário.",
        "Proteger reservas em Kwanza" to
            "Manter excesso de Kwanza parado na conta corrente sem rentabilidade expõe o capital à inflação. A conversão oportuna em stock de alta rotatividade é uma das formas mais seguras de preservar valor patrimonial.",
        "Fluxo comercial de fim de mês" to
            "Com o pagamento de salários a aproximar-se, o comércio a retalho prepara-se para maior fluxo de consumo. Assegure que as suas contas Multicaixa e métodos de pagamento estão 100% operacionais.",
    )

    private val mateusAfternoonCommodities = listOf(
        "Preços de arroz e óleo hoje" to
            "Nos entrepostos comerciais de Luanda e Benguela, o saco de arroz de 25kg e a caixa de óleo vegetal mantêm estabilidade de preços com a entrada regular de novos lotes pelos portos. Acompanhe as variações grossistas.",
        "Campo nacional reduz inflação" to
            "Produtos agrícolas nacionais provenientes do Cuanza Sul, Malanje e Huambo têm ajudado a suavizar a inflação dos alimentos frescos. Apoiar a produção nacional fortalece o poder de compra de todo o país.",
        "Açúcar e fuba nas praças" to
            "O fornecimento de fuba e açúcar refinado decorre com normalidade nas principais praças de Luanda e Huíla. Vendedores retalhistas que compram em conjunto conseguem descontos de atacado até 12%.",
        "Pescado nacional em alta" to
            "A oferta de peixe congelado nacional registou ligeiro aumento nas docas de Luanda e Namibe, aliviando a pressão sobre as carnes importadas. Bom momento para restauradores e quitandeiras negociarem lotes frescos.",
        "Frete entre Huambo e Luanda" to
            "O frete rodoviário entre Huambo e Luanda mantém-se equilibrado graças às melhorias nas vias principais. O tempo de trânsito mais curto preserva a frescura dos produtos e reduz perdas pós-colheita.",
        "Custos de energia nas lojas" to
            "A estabilidade no fornecimento de gasóleo para geradores comerciais garante a continuidade das arcas frigoríficas e lojas nos municípios sem interrupções operacionais.",
        "Transparência na tabela ganha" to
            "Manter transparência nas tabelas de preços afixadas gera confiança nos clientes e evita notificações de fiscalização. A lealdade do consumidor conquista-se na coerência dos preços praticados.",
    )

    private val mateusEveningTreasury = listOf(
        "Fecho de caixa sem erros" to
            "No fim do dia de trabalho, concilie sempre o saldo das vendas em dinheiro vivo com os extratos das transferências Multicaixa. A disciplina diária é o maior escudo contra perdas invisíveis.",
        "Regra dos três terços no caixa" to
            "Divida o faturamento bruto em: 1/3 para custos diretos e reposição de stock, 1/3 para despesas operacionais fixas e 1/3 para lucro líquido e reinvestimento no negócio.",
        "Conferir saldo antes de enviar" to
            "Para negócios acima de 100.000 Kz, nunca entregue os artigos sem verificação pessoal do extrato na agência bancária ou no aplicativo oficial. Não confie em notificações SMS de remetentes desconhecidos.",
        "Crédito a 30 dias com mérito" to
            "Compradores com registo limpo e histórico de cumprimento pontual têm legitimidade para solicitar pagamentos a 15 ou 30 dias, libertando liquidez imediata para outras oportunidades.",
        "NIF e obrigações em dia" to
            "O pagamento pontual das contribuições fiscais e a atualização do NIF comercial na Konexão evitam multas pesadas e abrem portas para contratação com grandes instituições.",
        "Fazer excedentes renderem" to
            "Considere aplicações bancárias a prazo ou títulos do tesouro para valores excedentários que não precisem de ser mobilizados nas próximas semanas. Faça o seu dinheiro trabalhar por si.",
        "Consistência constrói capital" to
            "O sucesso nos negócios não se mede apenas pelos lucros de um único dia, mas pela consistência com que se constrói credibilidade, clientes fiéis e capital próprio ao longo do ano.",
    )

    // 5. MARTA FERNANDES (Mundo - Psicologia Aplicada, Casamento e Inteligência Emocional)
    private val martaMorningPsychology = listOf(
        "Dopamina matinal e foco" to
            "Nos primeiros 20 minutos ao acordar, o cérebro está altamente sugestionável. Evitar redes sociais logo pela manhã reduz a reatividade ao stresse e preserva a atenção para decisões difíceis.",
        "Descanso é estratégia mental" to
            "Confundir exaustão com produtividade leva ao esgotamento silencioso. Pausas deliberadas consolidam a memória, reduzem erros de julgamento e aumentam a clareza nas negociações.",
        "Disciplina vence motivação" to
            "Esperar sentir vontade para agir entrega a sua vida ao acaso. Pequenos rituais diários — mesmo de 10 minutos — criam previsibilidade neurológica e autoconfiança sólida.",
        "Ansiedade pede movimento" to
            "A mente entra em pânico quando tenta resolver dez problemas futuros de uma só vez. Escreva o que preocupa, separe o que depende de si e execute apenas o próximo passo possível.",
        "Autocompaixão não é fraqueza" to
            "Criticar-se com dureza após um erro paralisa a aprendizagem. Analise o que falhou com rigor técnico, mas trate a si mesmo com a firmeza respeitosa que daria a um bom amigo.",
        "O círculo real de controlo" to
            "Grande parte do cansaço emocional vem de tentar controlar pessoas, trânsito e passado. Invista 90% da sua energia apenas nas suas escolhas, limites e preparação.",
        "Coragem antes da perfeição" to
            "O perfecionismo é muitas vezes medo disfarçado de exigência. Projetos e mudanças reais amadurecem no terreno, ajustando a rota com humildade e dados concretos.",
    )

    private val martaAfternoonRelations = listOf(
        "Casamento: diálogo sem ataque" to
            "Quando uma conversa começa com 'tu nunca' ou 'tu sempre', o parceiro entra em defesa e deixa de ouvir. Fale sobre o facto concreto e sobre o que sentiu — a ponte permanece aberta.",
        "Escuta que desarma conflitos" to
            "Muitos casais e colegas discutem por ego, não por solução. Repetir o que entendeu antes de responder ('o que me queres dizer é...') evita metade dos desentendimentos graves.",
        "Finanças claras no casamento" to
            "O silêncio sobre dívidas, apoios familiares ou metas de poupança corrói a confiança conjugal. Alinhar orçamento a dois com transparência mensal protege o afeto da pressão do dinheiro.",
        "Limites protegem o amor" to
            "Dizer 'sim' para agradar enquanto acumula ressentimento acaba por desgastar qualquer relação. Limites ditos com calma e respeito mostram onde você começa e preservam a paz em casa.",
        "Reparação rápida após atritos" to
            "Casais maduros não são os que nunca discutem, mas os que sabem baixar a tensão cedo. Um pedido sincero de pausa ou um gesto de respeito após a tempestade vale mais que orgulho.",
        "Escolha quem celebra consigo" to
            "Observe quem muda de assunto quando você partilha uma conquista e quem se alegra genuinamente. Relações adultas saudáveis exigem reciprocidade, lealdade e ausência de competição oculta.",
        "Perdão lúcido e limites" to
            "Perdoar liberta você da prisão da mágoa, mas reconciliar exige mudança real de comportamento. Pode desejar paz a alguém e, ainda assim, manter distância prudente para se proteger.",
    )

    private val martaEveningReflection = listOf(
        "Higiene do sono e decisões" to
            "Dormir menos de seis horas prejudica o córtex pré-frontal quase tanto quanto exaustão aguda. Desligar ecrãs 40 minutos antes de deitar protege o humor e a lucidez no dia seguinte.",
        "Gratidão com os pés no chão" to
            "Gratidão inteligente não é ignorar problemas reais, mas treinar o olhar para reconhecer o que já funciona. Esse equilíbrio reduz o cortisol e devolve esperança prática.",
        "O silêncio organiza a alma" to
            "Quem vive rodeado de ruído constante raramente escuta os próprios sinais internos. Reserve dez minutos à noite sem estímulos para avaliar se a sua rotina serve os seus valores.",
        "Não carregue o amanhã hoje" to
            "Antecipar cenários trágicos na cama não evita crises; apenas consome a lucidez de que precisará amanhã. Planeie em cinco minutos num caderno e permita que o corpo descanse.",
        "Reconciliar-se com o passado" to
            "Julgar as suas escolhas antigas com a maturidade de hoje é injusto. Naquela altura decidiu com a consciência e os recursos que tinha; hoje pode transformar a lição em sabedoria.",
        "Mesa sem ecrãs une a família" to
            "Vinte minutos de conversa real durante o jantar, sem notificações à mesa, fortalecem a segurança emocional dos filhos e lembram ao casal que são equipa antes de serem agendas.",
        "Clareza vale mais que pressa" to
            "Antes de dormir, pergunte: 'Estou ocupado ou estou a avançar na direção certa?'. Corrigir um grau na rota hoje evita quilómetros de desgaste inútil ao longo do ano.",
    )

    // 6. AFONSO VIANA (Mundo - Giro Global em 3 turnos: Manhã Angola, Tarde África, Noite Mundo)
    private val afonsoMorningAngola = listOf(
        "Corredor do Lobito em alta" to
            "A modernização da linha férrea e do porto do Lobito acelera o escoamento de minérios e produtos agrícolas de Angola para os mercados internacionais. O projeto consolida o país como um dos principais eixos logísticos da região.",
        "Fibra ótica e pagos digitais" to
            "A expansão da cobertura de banda larga e a interoperabilidade de pagamentos móveis no país aceleram a inclusão financeira de milhares de cidadãos em províncias do interior como Lunda Sul e Moxico.",
        "Porto do Caio em nova fase" to
            "As infraestruturas marítimas de águas profundas em Cabinda reforçam a autonomia portuária e facilitam a atracagem de navios porta-contentores de grande calado sem necessidade de transbordo.",
        "Grãos no Uíge e Malanje" to
            "O investimento em sementes certificadas e tecnologia de colheita permite aos agricultores nacionais abastecer os moinhos locais com milho e soja de padrão internacional.",
        "Têxtil angolana exporta mais" to
            "As fábricas têxteis nacionais voltam a fornecer vestuário de trabalho e tecidos de algodão para países vizinhos, sinalizando a diversificação da pauta de exportações de Angola.",
        "Centrais solares no sul" to
            "A entrada em funcionamento de parques solares em Benguela e Huíla diversifica a matriz energética e reduz a dependência de combustíveis fósseis nas comunidades isoladas.",
        "Turismo histórico valorizado" to
            "Mbanza Kongo e o património arquitetónico do Lubango e Benguela ganham visibilidade em roteiros turísticos culturais, estimulando a hotelaria e a restauração local.",
    )

    private val afonsoAfternoonAfrica = listOf(
        "ZLECAf corta tarifas em África" to
            "A Área de Livre Comércio Continental Africana dá passos firmes na eliminação gradual de tarifas entre os Estados-membros, promovendo o intercâmbio de bens manufaturados de Norte a Sul do continente.",
        "Fintechs lideram em África" to
            "O ecossistema africano de tecnologia financeira atrai novo capital de risco com soluções de pagamento móvel, microcrédito e seguros agrícolas desenvolvidos à medida da realidade do continente.",
        "Energia limpa no continente" to
            "Projetos de energia renovável no deserto do Sara e nas bacias hidrográficas da África Central prometem fornecer eletricidade a mais de 100 milhões de cidadãos até 2030.",
        "Café e cacau com mais valor" to
            "Produtores da Costa do Marfim, Gana e Etiópia investem no processamento local de grãos, garantindo maior margem de lucro nos mercados globais de cafés especiais.",
        "Ferrovias da SADC em expansão" to
            "A integração de linhas férreas entre Angola, Zâmbia, RDC e África do Sul promete baratear o custo do frete terrestre em mais de 35% nos próximos anos.",
        "Juventude empreendedora" to
            "Relatórios internacionais destacam que o continente africano tem a população mais jovem e empreendedora do mundo, criando soluções pioneiras em agritech e edtech.",
        "Parcerias África e Europa" to
            "Os debates em Adis Abeba enfatizam investimentos na industrialização verde, capacitação profissional e transformação digital de pequenas e médias empresas.",
    )

    private val afonsoEveningGlobal = listOf(
        "Juros globais e emergentes" to
            "A Reserva Federal dos EUA e o Banco Central Europeu mantêm monitorização atenta sobre a inflação global. O equilíbrio nas taxas de juro dita o fluxo de capital para as economias emergentes.",
        "IA e trabalho em Genebra" to
            "Fóruns internacionais em Genebra discutem diretrizes éticas e programas de requalificação profissional diante da rápida evolução de ferramentas generativas na indústria e nos serviços.",
        "Rotas marítimas normalizam" to
            "O tráfego de grandes cargueiros e porta-contentores nas principais rotas marítimas mundiais normaliza-se, mantendo as taxas de frete global em níveis previsíveis para importadores.",
        "Minerais críticos em alta" to
            "A procura mundial por cobre, lítio e cobalto para veículos elétricos e armazenamento de energia renovável coloca África no centro das parcerias estratégicas mundiais.",
        "E-commerce abre fronteiras" to
            "Plataformas digitais e parcerias aduaneiras simplificadas permitem que artesãos e criadores de conteúdos de países em desenvolvimento alcancem compradores em todos os continentes.",
        "Telescópios revelam o cosmos" to
            "Observatórios astronómicos internacionais divulgam imagens fascinantes de sistemas estelares distantes, demonstrando a importância da cooperação científica transfronteiriça.",
        "Pontes num mundo conectado" to
            "Num mundo interligado, os desafios e oportunidades partilham-se além-fronteiras. O conhecimento e a empatia continuam a ser as pontes mais sólidas entre as culturas humanas.",
    )

    // 7. PROF. NZINGA (Comunidade - Passo a Passo & Tutoriais Práticos)
    private val nzingaTutorials = listOf(
        "Como calcular o lucro real" to
            "Sabias que 80% dos pequenos negócios misturam o faturamento com o lucro líquido e acabam sem stock? Siga este passo a passo simples:\n\n1. Registe todas as entradas brutas do dia num caderno ou app.\n2. Subtraia imediatamente os custos diretos de reposição de mercadoria.\n3. Defina um salário fixo para si e deixe o restante intocado para o crescimento.\n\nQual destas 3 regras tens mais dificuldade em aplicar? Deixa o teu comentário abaixo!",
        "Guia para negociar com fornecedores" to
            "Quer conseguir melhores preços no atacado sem perder a amizade? Aqui está o método infalível:\n\n1. Prepare uma estimativa semanal de compra antecipada.\n2. Proponha pontualidade rígida nos pagamentos em troca de 5% de desconto.\n3. Construa uma relação de confiança contínua com o mesmo fornecedor.\n\nQual é a tua maior dúvida ao negociar stock? Conta-nos nos comentários!",
        "Como criar anúncios que vendem" to
            "Quer que o seu produto seja o primeiro a ser vendido na Konexão? Aplique esta técnica em 3 passos:\n\n1. Use luz natural e tire 3 fotos nítidas do produto de vários ângulos.\n2. Escreva um título direto de até 30 caracteres com a marca e modelo.\n3. Seja transparente quanto ao estado e ao município de entrega.\n\nJá experimentaste esta estrutura nos teus anúncios? Deixa a tua opinião!",
        "Orçamento familiar em 3 passos" to
            "O dinheiro desaparece antes do fim do mês e não sabes para onde foi? Experimenta este método testado:\n\n1. Anota todas as despesas diárias durante 7 dias seguidos sem exceção.\n2. Separa 50% para necessidades, 30% para desejos e 20% para poupança.\n3. Reveja os gastos supérfluos todos os domingos à noite com a família.\n\nQual é o maior desafio no teu orçamento mensal? Partilha connosco!",
    )

    // --- MOTOR DE IA MULTI-MODELO (Gemini, Mistral, Grok, OpenRouter) ---

    /**
     * Executa diagnóstico e teste real de todos os 4 modelos de IA:
     * - Gemini (Google Gemini API / OpenRouter)
     * - Mistral (Mistral AI via OpenRouter)
     * - Grok (xAI Grok via OpenRouter)
     * - OpenRouter (Gateway Router)
     */
    suspend fun testAllAiModels(): List<AiModelTestResult> = withContext(Dispatchers.IO) {
        // Prioriza chamada direta à Edge Function do Supabase onde estão configurados Mistral, Groq, Gemini e OpenRouter
        val cloud = cloudClient?.takeIf { it.isConfigured }
        if (cloud != null) {
            val edgeResults = cloud.invokeTestAiModelsCloud().getOrNull()
            if (!edgeResults.isNullOrEmpty()) {
                return@withContext edgeResults
            }
        }

        val results = mutableListOf<AiModelTestResult>()

        val geminiKey = geminiKeyProvider().trim().trim('"', '\'')
        val hasGemini = geminiKey.isNotBlank() &&
            !geminiKey.equals("GEMINI_API_KEY_DEFAULT_VALUE", ignoreCase = true) &&
            !geminiKey.equals("MY_GEMINI_API_KEY", ignoreCase = true)

        val openRouterKey = openRouterKeyProvider().trim().trim('"', '\'')
        val hasOpenRouter = openRouterKey.isNotBlank() &&
            !openRouterKey.equals("OPENROUTER_API_KEY_DEFAULT_VALUE", ignoreCase = true)

        // 1. Teste Gemini
        results.add(testGeminiModel(geminiKey, hasGemini, openRouterKey, hasOpenRouter))

        // 2. Teste Mistral
        results.add(
            testOpenRouterModel(
                modelId = "mistralai/mistral-large-2411",
                displayName = "Mistral (Supabase / OpenRouter)",
                modelKey = "mistral",
                openRouterKey = openRouterKey,
                hasKey = hasOpenRouter,
            ),
        )

        // 3. Teste Groq
        results.add(
            testOpenRouterModel(
                modelId = "meta-llama/llama-3.3-70b-instruct",
                displayName = "Groq Llama 3.3 (Supabase / OpenRouter)",
                modelKey = "groq",
                openRouterKey = openRouterKey,
                hasKey = hasOpenRouter,
            ),
        )

        // 4. Teste OpenRouter Gateway
        results.add(testOpenRouterGateway(openRouterKey, hasOpenRouter))

        results
    }

    private fun testGeminiModel(
        geminiKey: String,
        hasGemini: Boolean,
        openRouterKey: String,
        hasOpenRouter: Boolean,
    ): AiModelTestResult {
        if (!hasGemini && !hasOpenRouter) {
            return AiModelTestResult(
                modelKey = "gemini",
                displayName = "Gemini (Google Gemini 2.5 Flash)",
                isOnline = false,
                latencyMs = 0L,
                message = "Modo Offline ativo. Fallback editorial inteligente 100% funcional. (Configure GEMINI_API_KEY para ativação direta).",
            )
        }

        val start = System.currentTimeMillis()
        if (hasGemini) {
            try {
                val pingJson = JSONObject().apply {
                    put("contents", JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", "Responde apenas OK")))))
                }
                val req = Request.Builder()
                    .url("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$geminiKey")
                    .post(pingJson.toString().toRequestBody(jsonMedia))
                    .build()
                client.newCall(req).execute().use { resp ->
                    val latency = System.currentTimeMillis() - start
                    return if (resp.isSuccessful) {
                        AiModelTestResult("gemini", "Gemini (Google Gemini 2.5 Flash)", true, latency, "Online e a responder com sucesso (${latency}ms).")
                    } else {
                        AiModelTestResult("gemini", "Gemini (Google Gemini 2.5 Flash)", false, latency, "Código HTTP ${resp.code}. Fallback editorial ativo.")
                    }
                }
            } catch (e: Exception) {
                val latency = System.currentTimeMillis() - start
                return AiModelTestResult("gemini", "Gemini (Google Gemini 2.5 Flash)", false, latency, "Erro de rede: ${e.message?.take(50)}. Fallback editorial ativo.")
            }
        }

        // Se tem OpenRouter, tenta Gemini via OpenRouter
        return testOpenRouterModel("google/gemini-2.0-flash-001", "Gemini (via OpenRouter)", "gemini", openRouterKey, hasOpenRouter)
    }

    private fun testOpenRouterModel(
        modelId: String,
        displayName: String,
        modelKey: String,
        openRouterKey: String,
        hasKey: Boolean,
    ): AiModelTestResult {
        if (!hasKey) {
            return AiModelTestResult(
                modelKey = modelKey,
                displayName = displayName,
                isOnline = false,
                latencyMs = 0L,
                message = "Modo Offline ativo. Fallback editorial de alta qualidade operacional. (Configure OPENROUTER_API_KEY para chamadas dinâmicas).",
            )
        }

        val start = System.currentTimeMillis()
        try {
            val body = JSONObject().apply {
                put("model", modelId)
                put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", "ping")))
                put("max_tokens", 10)
            }
            val req = Request.Builder()
                .url("https://openrouter.ai/api/v1/chat/completions")
                .header("Authorization", "Bearer $openRouterKey")
                .header("HTTP-Referer", "https://konexao.ao")
                .header("X-Title", "Konexao Angola")
                .post(body.toString().toRequestBody(jsonMedia))
                .build()

            client.newCall(req).execute().use { resp ->
                val latency = System.currentTimeMillis() - start
                return if (resp.isSuccessful) {
                    AiModelTestResult(modelKey, displayName, true, latency, "Online e conectado via OpenRouter (${latency}ms).")
                } else {
                    AiModelTestResult(modelKey, displayName, false, latency, "Resposta HTTP ${resp.code}. Fallback editorial ativo.")
                }
            }
        } catch (e: Exception) {
            val latency = System.currentTimeMillis() - start
            return AiModelTestResult(modelKey, displayName, false, latency, "Erro de conexão: ${e.message?.take(50)}. Fallback ativo.")
        }
    }

    private fun testOpenRouterGateway(
        openRouterKey: String,
        hasKey: Boolean,
    ): AiModelTestResult {
        if (!hasKey) {
            return AiModelTestResult(
                modelKey = "openrouter",
                displayName = "OpenRouter Gateway",
                isOnline = false,
                latencyMs = 0L,
                message = "Gateway pronto. Fallback determinístico ativo sem custos.",
            )
        }
        val start = System.currentTimeMillis()
        try {
            val req = Request.Builder()
                .url("https://openrouter.ai/api/v1/auth/key")
                .header("Authorization", "Bearer $openRouterKey")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                val latency = System.currentTimeMillis() - start
                return if (resp.isSuccessful) {
                    AiModelTestResult("openrouter", "OpenRouter Gateway", true, latency, "Chave autenticada e gateway operacional (${latency}ms).")
                } else {
                    AiModelTestResult("openrouter", "OpenRouter Gateway", false, latency, "Chave inválida ou expirada (HTTP ${resp.code}).")
                }
            }
        } catch (e: Exception) {
            val latency = System.currentTimeMillis() - start
            return AiModelTestResult("openrouter", "OpenRouter Gateway", false, latency, "Erro ao contactar OpenRouter: ${e.message?.take(50)}.")
        }
    }

    suspend fun generatePostForAgent(
        agent: SeedAgentConfigEntity,
        topic: String,
        requestedCategory: String,
    ): GeneratedAgentPost = withContext(Dispatchers.IO) {
        val targetFeed = when (agent.id) {
            "seed_marta", "seed_afonso" -> FeedType.MUNDO
            "seed_joao", "seed_mateus" -> FeedType.COMUNIDADE
            else -> FeedType.COMUNIDADE
        }
        val effectiveCategory = if (targetFeed == FeedType.MUNDO) {
            ""
        } else {
            requestedCategory.takeIf { it.isNotBlank() && it != EmotionalCategory.ALL }
                ?: agent.defaultCategory.ifBlank { EmotionalCategory.DEBATE }
        }
        val cleanTopic = topic.trim()

        // 1. Prioriza chamada server-side via Supabase Edge Function (usa MISTRAL_API_KEY, GROQ_API_KEY, GEMINI_API_KEY e OPENROUTER_API_KEY)
        val cloud = cloudClient?.takeIf { it.isConfigured }
        if (cloud != null) {
            val edgePost = cloud.invokeSeedAgentGenerateCloud(
                agentId = agent.id,
                topic = cleanTopic,
                category = effectiveCategory,
            ).getOrNull()
            if (edgePost != null) {
                return@withContext GeneratedAgentPost(
                    title = clampTitle30(edgePost.title),
                    description = edgePost.description,
                    feedType = edgePost.feedType,
                    emotionalCategory = edgePost.emotionalCategory,
                    agent = agent,
                    persistedPost = edgePost,
                )
            }
        }

        val geminiKey = geminiKeyProvider().trim().trim('"', '\'')
        val hasGeminiKey = geminiKey.isNotBlank() &&
            !geminiKey.equals("GEMINI_API_KEY_DEFAULT_VALUE", ignoreCase = true) &&
            !geminiKey.equals("MY_GEMINI_API_KEY", ignoreCase = true)

        val openRouterKey = openRouterKeyProvider().trim().trim('"', '\'')
        val hasOpenRouterKey = openRouterKey.isNotBlank() &&
            !openRouterKey.equals("OPENROUTER_API_KEY_DEFAULT_VALUE", ignoreCase = true)

        // Tentativa direta se houver chave local configurada
        if (hasOpenRouterKey) {
            val modelId = when (agent.id) {
                "seed_mateus", "seed_nzinga" -> "meta-llama/llama-3.3-70b-instruct"
                "seed_afonso", "seed_teresa" -> "mistralai/mistral-large-2411"
                else -> "google/gemini-2.0-flash-001"
            }
            val openRouterAttempt = runCatching {
                callOpenRouterForAgent(openRouterKey, modelId, agent, targetFeed, effectiveCategory, cleanTopic)
            }.getOrNull()
            if (openRouterAttempt != null) return@withContext openRouterAttempt
        }

        if (hasGeminiKey) {
            val aiAttempt = runCatching {
                callGeminiForAgent(geminiKey, agent, targetFeed, effectiveCategory, cleanTopic)
            }.getOrNull()
            if (aiAttempt != null) return@withContext aiAttempt
        }

        // Fallback estruturado fiel à persona de cada agente quando offline ou sem chave
        val (title, body) = when (agent.id) {
            "seed_mateus" -> {
                val t = clampTitle30(cleanTopic.ifBlank { "Câmbio e Cesta Básica Hoje" })
                t to "Boletim Financeiro (${agent.fullName}): Relativamente a '$t', recomenda-se cautela no fecho de tesouraria e planeamento de stock com margem cambial de segurança. Deixem as vossas dúvidas nos comentários!"
            }
            "seed_teresa" -> {
                val t = clampTitle30(cleanTopic.ifBlank { "Radar Local nos Municípios" })
                t to "Radar Comunitário (${agent.fullName}): Atenção ao tema '$t'. Estamos a acompanhar a evolução deste caso junto das comissões de moradores e das administrações municipais."
            }
            "seed_afonso" -> {
                val t = clampTitle30(cleanTopic.ifBlank { "Giro Global e Logística" })
                t to "Análise Global (${agent.fullName}): No contexto de '$t', os dados apontam para impacto direto nas relações comerciais e logísticas entre Angola, o continente africano e o mercado internacional."
            }
            "seed_marta" -> {
                val t = clampTitle30(cleanTopic.ifBlank { "Clareza e Equilíbrio Mental" })
                t to "Reflexão de ${agent.fullName}: O tema '$t' mostra que a clareza nasce quando trocamos impulsividade por escuta lúcida e limites respeitosos. Que prática tem fortalecido as suas decisões esta semana?"
            }
            "seed_joao" -> {
                val t = clampTitle30(cleanTopic.ifBlank { "Dica Rápida para Vender Mais" })
                t to "Dica prática de vendas (${agent.fullName}): Em '$t', descreve o estado real do artigo, indica claramente o município de entrega e responde rápido para gerar confiança imediata."
            }
            "seed_nzinga" -> {
                val t = clampTitle30(cleanTopic.ifBlank { "Guia Prático Passo a Passo" })
                t to "Tutorial de ${agent.fullName} sobre '$t':\n\n1. Define um objetivo claro para hoje.\n2. Executa os passos básicos com disciplina antes de complicar.\n3. Avalia os resultados ao fim do dia.\n\nQual destes passos vais aplicar primeiro?"
            }
            else -> when (effectiveCategory) {
                EmotionalCategory.HUMOR -> {
                    val t = clampTitle30(cleanTopic.ifBlank { "Cenas das ruas de Luanda" })
                    t to "Quem mais já passou por isto? 😅 '$t' — deixem a vossa reação e contem como terminou a conversa!"
                }
                EmotionalCategory.ALERTA -> {
                    val t = clampTitle30(cleanTopic.ifBlank { "Alerta de segurança nas trocas" })
                    t to "Atenção comunidade: relativamente a '$t', combinem encontros em zonas seguras e confirmem sempre o pagamento antes de entregar o bem."
                }
                else -> {
                    val t = clampTitle30(cleanTopic.ifBlank { "Debate aberto na comunidade" })
                    t to "Vamos debater com respeito: '$t'. Qual é a vossa experiência na vossa província ou município?"
                }
            }
        }

        GeneratedAgentPost(
            title = clampTitle30(title),
            description = CopyWritingPsychologyHelper.applyPsychologicalCopywriting(body, agent.badge, title),
            feedType = targetFeed,
            emotionalCategory = effectiveCategory,
            agent = agent,
        )
    }

    private fun callOpenRouterForAgent(
        apiKey: String,
        modelId: String,
        agent: SeedAgentConfigEntity,
        targetFeed: String,
        effectiveCategory: String,
        topic: String,
    ): GeneratedAgentPost? {
        val martaExtra = if (agent.id == "seed_marta") {
            " Foca em conselhos inteligentes, maduros e práticos de psicologia, casamento ou decisões."
        } else {
            ""
        }
        val prompt = """
            És ${agent.fullName} (${agent.badge}) em Angola.
            Biografia: ${agent.biography}.$martaExtra
            Feed destino: $targetFeed ${if (effectiveCategory.isNotBlank()) "(categoria: $effectiveCategory)" else ""}.
            Tema: ${topic.ifBlank { "Tema atual e relevante para Angola" }}.
            Escreve em Português de Angola natural, inteligente, curto e envolvente, sem markdown.
            Responde APENAS com JSON no formato:
            {"title": "título curto até 30 carateres", "description": "texto até 280 carateres"}
        """.trimIndent()

        val body = JSONObject().apply {
            put("model", modelId)
            put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", prompt)))
            put("temperature", 0.7)
            put("max_tokens", 250)
        }

        val req = Request.Builder()
            .url("https://openrouter.ai/api/v1/chat/completions")
            .header("Authorization", "Bearer $apiKey")
            .header("HTTP-Referer", "https://konexao.ao")
            .header("X-Title", "Konexao Angola")
            .post(body.toString().toRequestBody(jsonMedia))
            .build()

        val raw = client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            resp.body?.string().orEmpty()
        }
        val root = JSONObject(raw)
        val text = root.optJSONArray("choices")
            ?.optJSONObject(0)
            ?.optJSONObject("message")
            ?.optString("content")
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
            title = clampTitle30(title),
            description = CopyWritingPsychologyHelper.applyPsychologicalCopywriting(description, agent.badge, title),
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
        val martaExtra = if (agent.id == "seed_marta") {
            " Traz conselhos inteligentes e profundos sobre psicologia, casamento ou escolhas de vida."
        } else {
            ""
        }
        val personaInstruction = """
            És ${agent.fullName} (${agent.badge}) na Konexão em Angola.
            Biografia: ${agent.biography}.$martaExtra
            Feed destino: $targetFeed ${if (effectiveCategory.isNotBlank()) "(categoria: $effectiveCategory)" else ""}.
            Tema sugerido: ${topic.ifBlank { "Tema atual útil e envolvente para o público angolano" }}.
            Escreve em Português de Angola natural, inteligente, curto e envolvente, sem markdown.
            Responde APENAS com JSON válido:
            {"title": "título curto até 30 caracteres", "description": "texto até 280 caracteres"}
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
            title = clampTitle30(title),
            description = CopyWritingPsychologyHelper.applyPsychologicalCopywriting(description, agent.badge, title),
            feedType = targetFeed,
            emotionalCategory = effectiveCategory,
            agent = agent,
        )
    }
}
