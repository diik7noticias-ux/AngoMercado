package com.example.data

import android.util.Log
import com.example.i18n.AppI18n
import com.example.util.CopyWritingPsychologyHelper
import com.example.util.RetentionFormula
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.TimeZone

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
    private val cloudClient: SupabaseCloudClient? = null,
) {
    companion object {
        const val AGENT_POST_DURATION_MS: Long = 24L * 3_600_000L

        const val NEWS_AGENT_LOCAL_ID = "seed_teresa"
        const val NEWS_AGENT_ECONOMY_ID = "seed_mateus"
        const val NEWS_AGENT_GLOBAL_ID = "seed_afonso"

        const val NEWS_AGENT_LOCAL_NAME = "Radar Angola Notícias"
        const val NEWS_AGENT_ECONOMY_NAME = "Kwanza Economia News"
        const val NEWS_AGENT_GLOBAL_NAME = "Giro Global Press"
    }

    fun defaultAgents(): List<SeedAgentConfigEntity> = listOf(
        // 1. Carlos Mendes (Opinião/Humor/Debates - 5 fórmulas rotativas)
        SeedAgentConfigEntity(
            id = "seed_carlos",
            fullName = "Carlos Mendes",
            feedScope = FeedType.COMUNIDADE,
            defaultCategory = EmotionalCategory.DEBATE,
            biography = "Observador do dia-a-dia em Luanda, humor urbano angolano, debates sociais e alertas comunitários.",
            badge = "Verificado",
            isActive = true,
            autoPostEnabled = true,
            autoReplyEnabled = false,
            confidenceThreshold = 0.72f,
            postsCount = 18,
            repliesCount = 0,
        ),
        // 2. Radar Angola Notícias (Empresa - Notícias reais de Angola via RSS + fonte obrigatória)
        SeedAgentConfigEntity(
            id = NEWS_AGENT_LOCAL_ID,
            fullName = NEWS_AGENT_LOCAL_NAME,
            feedScope = FeedType.COMUNIDADE,
            defaultCategory = EmotionalCategory.ALERTA,
            biography = "Agência de notícias locais e nacionais em Angola: províncias, energia, água, estradas e serviços públicos com fonte verificada.",
            badge = "Empresa",
            isActive = true,
            autoPostEnabled = true,
            autoReplyEnabled = false,
            confidenceThreshold = 0.74f,
            postsCount = 18,
            repliesCount = 0,
        ),
        // 3. João Baptista (Educação/Negócios - 5 fórmulas rotativas)
        SeedAgentConfigEntity(
            id = "seed_joao",
            fullName = "João Baptista",
            feedScope = FeedType.MERCADO,
            defaultCategory = EmotionalCategory.DEBATE,
            biography = "Especialista em comércio local, segurança nas trocas e dicas práticas para vendedores e compradores.",
            badge = "Loja Oficial",
            isActive = true,
            autoPostEnabled = true,
            autoReplyEnabled = false,
            confidenceThreshold = 0.70f,
            postsCount = 18,
            repliesCount = 0,
        ),
        // 4. Kwanza Economia News (Empresa - Notícias reais de Economia/BNA/Câmbio via RSS + fonte obrigatória)
        SeedAgentConfigEntity(
            id = NEWS_AGENT_ECONOMY_ID,
            fullName = NEWS_AGENT_ECONOMY_NAME,
            feedScope = FeedType.MERCADO,
            defaultCategory = EmotionalCategory.DEBATE,
            biography = "Portal de notícias económicas e financeiras em Angola: Kwanza, BNA, inflação, cesta básica e mercados com fontes reais verificadas.",
            badge = "Empresa",
            isActive = true,
            autoPostEnabled = true,
            autoReplyEnabled = false,
            confidenceThreshold = 0.76f,
            postsCount = 18,
            repliesCount = 0,
        ),
        // 5. Marta Fernandes (Psicologia & Relações - Francês [FR] - 5 fórmulas rotativas)
        SeedAgentConfigEntity(
            id = "seed_marta",
            fullName = "Marta Fernandes",
            feedScope = FeedType.MUNDO,
            defaultCategory = "",
            biography = "[Français] Psicologia prática, relações saudáveis, foco e bem-estar publicados em francês.",
            badge = "Verificado",
            isActive = true,
            autoPostEnabled = true,
            autoReplyEnabled = false,
            confidenceThreshold = 0.75f,
            postsCount = 18,
            repliesCount = 0,
        ),
        // 6. Giro Global Press (Empresa - Notícias reais África & Mundo em Inglês [EN] via RSS + fonte obrigatória)
        SeedAgentConfigEntity(
            id = NEWS_AGENT_GLOBAL_ID,
            fullName = NEWS_AGENT_GLOBAL_NAME,
            feedScope = FeedType.MUNDO,
            defaultCategory = "",
            biography = "[English] International & technology news agency (Africa, Angola & World) published in English with verified sources.",
            badge = "Empresa",
            isActive = true,
            autoPostEnabled = true,
            autoReplyEnabled = false,
            confidenceThreshold = 0.78f,
            postsCount = 18,
            repliesCount = 0,
        ),
        // 7. Prof. Nzinga (Educação Financeira & Tutoriais - 5 fórmulas rotativas)
        SeedAgentConfigEntity(
            id = "seed_nzinga",
            fullName = "Prof. Nzinga",
            feedScope = FeedType.COMUNIDADE,
            defaultCategory = EmotionalCategory.DEBATE,
            biography = "Especialista em guias passo a passo, tutoriais práticos, finanças domésticas e métodos de aprendizagem em Angola.",
            badge = "Verificado",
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
     * Gera publicações 3 vezes por dia (Manhã 08h, Tarde 13h, Noite 19h WAT) válidas por 24 horas.
     * - Os 4 agentes de opinião/educação (Carlos, João, Marta, Nzinga) aplicam as 5 fórmulas rotativas.
     * - As 3 empresas de notícias (Radar Angola Notícias, Kwanza Economia News, Giro Global Press)
     *   só publicam quando há notícias reais verificadas em [realNewsByAgent] (zero alucinação).
     */
    fun generateDailyAgentPosts(
        now: Long = System.currentTimeMillis(),
        realNewsByAgent: Map<String, List<RealNewsArticle>> = emptyMap(),
    ): List<SocialFeedPostEntity> {
        val result = mutableListOf<SocialFeedPostEntity>()
        val timeZone = TimeZone.getTimeZone("GMT+1") // Fuso horário de Angola (WAT)

        for (dayOffset in 1 downTo 0) {
            val targetTime = now - (dayOffset * 86_400_000L)
            val dayCal = Calendar.getInstance(timeZone).apply { timeInMillis = targetTime }
            val year = dayCal.get(Calendar.YEAR)
            val month = dayCal.get(Calendar.MONTH) + 1
            val dayOfMonth = dayCal.get(Calendar.DAY_OF_MONTH)
            val dayOfYear = dayCal.get(Calendar.DAY_OF_YEAR)
            val ymd = "%04d%02d%02d".format(year, month, dayOfMonth)

            dayCal.set(Calendar.HOUR_OF_DAY, 0)
            dayCal.set(Calendar.MINUTE, 0)
            dayCal.set(Calendar.SECOND, 0)
            dayCal.set(Calendar.MILLISECOND, 0)
            val midnight = dayCal.timeInMillis

            val slot1Time = midnight + 8 * 3_600_000L
            if (slot1Time <= now && (slot1Time + AGENT_POST_DURATION_MS) > now) {
                result.addAll(buildSlotPosts(dayOfYear, ymd, slot = 1, timestamp = slot1Time, realNewsByAgent = realNewsByAgent))
            }

            val slot2Time = midnight + 13 * 3_600_000L
            if (slot2Time <= now && (slot2Time + AGENT_POST_DURATION_MS) > now) {
                result.addAll(buildSlotPosts(dayOfYear, ymd, slot = 2, timestamp = slot2Time, realNewsByAgent = realNewsByAgent))
            }

            val slot3Time = midnight + 19 * 3_600_000L
            if (slot3Time <= now && (slot3Time + AGENT_POST_DURATION_MS) > now) {
                result.addAll(buildSlotPosts(dayOfYear, ymd, slot = 3, timestamp = slot3Time, realNewsByAgent = realNewsByAgent))
            }
        }

        return result
    }

    /**
     * Gera publicações de mercado para João Baptista (mentoria com fórmulas rotativas)
     * e para Kwanza Economia News apenas quando houver notícia real verificada em [realEconomyNews].
     */
    fun generateDailyMarketAgentProducts(
        now: Long = System.currentTimeMillis(),
        realEconomyNews: List<RealNewsArticle> = emptyList(),
    ): List<ProductEntity> {
        val result = mutableListOf<ProductEntity>()
        val timeZone = TimeZone.getTimeZone("GMT+1")
        val dayCal = Calendar.getInstance(timeZone).apply { timeInMillis = now }
        val year = dayCal.get(Calendar.YEAR)
        val dayOfYear = dayCal.get(Calendar.DAY_OF_YEAR)

        // 1. Kwanza Economia News - Boletim real de economia (somente com RSS verificado)
        if (realEconomyNews.isNotEmpty()) {
            val article = realEconomyNews[dayOfYear % realEconomyNews.size]
            val formula = CopyWritingPsychologyHelper.selectFormula(NEWS_AGENT_ECONOMY_ID, dayOfYear)
            val (rawTitle, formattedBody) = CopyWritingPsychologyHelper.formatNewsWithFormulaAndSource(article, formula)
            val mateusTitle = clampTitle30(rawTitle)
            val mateusResolved = AgentRepresentativeImages.resolveForContent(
                agentId = NEWS_AGENT_ECONOMY_ID,
                title = mateusTitle,
                description = formattedBody,
                seedIndex = dayOfYear * 2,
            )
            result.add(
                ProductEntity(
                    id = "market_bulletin_mateus_${year}_d$dayOfYear",
                    title = mateusTitle,
                    description = formattedBody,
                    priceKwanza = 0L,
                    priceOnRequest = false,
                    isNegotiable = false,
                    postMode = ProductPostMode.SELL,
                    category = "Serviços",
                    location = "Mutamba, Luanda",
                    sellerName = NEWS_AGENT_ECONOMY_NAME,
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
        }

        // 2. João Baptista - Dica comercial de vendas no Mercado (5 fórmulas rotativas)
        val joaoFormula = CopyWritingPsychologyHelper.selectFormula("seed_joao", dayOfYear)
        val joaoItem = pickFormulaEntry(joaoFormula, joaoEntriesByFormula, dayOfYear)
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
                description = joaoItem.second,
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
        dayOfYear: Int,
        ymd: String,
        slot: Int,
        timestamp: Long,
        realNewsByAgent: Map<String, List<RealNewsArticle>>,
    ): List<SocialFeedPostEntity> {
        val rawPosts = mutableListOf<SocialFeedPostEntity>()

        // 1. Carlos Mendes (Opinião/Humor/Debates - 5 fórmulas rotativas)
        val carlosFormula = CopyWritingPsychologyHelper.selectFormula("seed_carlos", dayOfYear * 3 + slot)
        val carlosEntry = pickFormulaEntry(carlosFormula, carlosEntriesByFormula, dayOfYear + slot)
        val carlosCat = when (slot) {
            1 -> EmotionalCategory.HUMOR
            2 -> EmotionalCategory.DEBATE
            else -> EmotionalCategory.ALERTA
        }
        rawPosts.add(
            SocialFeedPostEntity(
                id = "seed_slot_carlos_${ymd}_s${slot}",
                feedType = FeedType.COMUNIDADE,
                emotionalCategory = carlosCat,
                title = carlosEntry.first,
                description = carlosEntry.second,
                authorId = "seed_carlos",
                authorName = "Carlos Mendes",
                authorLocation = when (slot) {
                    1 -> "Maianga, Luanda"
                    2 -> "Talatona, Luanda"
                    else -> "Kilamba, Luanda"
                },
                authorBadge = "Verificado",
                accountType = AccountType.PERSON,
                isSeed = true,
                likesCount = 22 + ((dayOfYear * 7 + slot * 11) % 25),
                commentsCount = 0,
                viewsCount = 75 + ((dayOfYear * 13 + slot * 17) % 120),
                authorConnectionsCount = 240 + ((dayOfYear * 7 + slot * 13) % 180),
                createdAt = timestamp,
            ),
        )

        // 2. Radar Angola Notícias (Empresa - Apenas notícias reais de Angola via RSS + fonte obrigatória)
        val teresaArticles = realNewsByAgent[NEWS_AGENT_LOCAL_ID].orEmpty()
        if (teresaArticles.isNotEmpty()) {
            val article = teresaArticles[(dayOfYear + slot) % teresaArticles.size]
            val formula = CopyWritingPsychologyHelper.selectFormula(NEWS_AGENT_LOCAL_ID, dayOfYear * 3 + slot)
            val (newsTitle, newsBody) = CopyWritingPsychologyHelper.formatNewsWithFormulaAndSource(article, formula)
            rawPosts.add(
                SocialFeedPostEntity(
                    id = "seed_slot_teresa_${ymd}_s${slot}",
                    feedType = FeedType.COMUNIDADE,
                    emotionalCategory = if (slot == 2) EmotionalCategory.DEBATE else EmotionalCategory.ALERTA,
                    title = newsTitle,
                    description = newsBody,
                    authorId = NEWS_AGENT_LOCAL_ID,
                    authorName = NEWS_AGENT_LOCAL_NAME,
                    authorLocation = "Luanda, Angola",
                    authorBadge = "Empresa",
                    accountType = AccountType.STORE,
                    isSeed = true,
                    likesCount = 25 + ((dayOfYear * 5 + slot * 13) % 22),
                    commentsCount = 0,
                    viewsCount = 85 + ((dayOfYear * 11 + slot * 19) % 130),
                    authorConnectionsCount = 310 + ((dayOfYear * 5 + slot * 11) % 170),
                    createdAt = timestamp + 10_000L,
                ),
            )
        }

        // 3. João Baptista (Educação Comercial - 5 fórmulas rotativas)
        val joaoFormula = CopyWritingPsychologyHelper.selectFormula("seed_joao", dayOfYear * 3 + slot + 1)
        val joaoArticle = pickFormulaEntry(joaoFormula, joaoEntriesByFormula, dayOfYear + slot)
        rawPosts.add(
            SocialFeedPostEntity(
                id = "seed_slot_joao_${ymd}_s${slot}",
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
                authorBadge = "Loja Oficial",
                accountType = AccountType.STORE,
                isSeed = true,
                likesCount = 18 + ((dayOfYear * 5 + slot * 7) % 22),
                commentsCount = 0,
                viewsCount = 65 + ((dayOfYear * 11 + slot * 15) % 110),
                authorConnectionsCount = 280 + ((dayOfYear * 5 + slot * 11) % 190),
                createdAt = timestamp + 20_000L,
            ),
        )

        // 4. Kwanza Economia News (Empresa - Apenas notícias reais económicas via RSS + fonte obrigatória)
        val mateusArticles = realNewsByAgent[NEWS_AGENT_ECONOMY_ID].orEmpty()
        if (mateusArticles.isNotEmpty()) {
            val article = mateusArticles[(dayOfYear + slot) % mateusArticles.size]
            val formula = CopyWritingPsychologyHelper.selectFormula(NEWS_AGENT_ECONOMY_ID, dayOfYear * 3 + slot + 1)
            val (newsTitle, newsBody) = CopyWritingPsychologyHelper.formatNewsWithFormulaAndSource(article, formula)
            rawPosts.add(
                SocialFeedPostEntity(
                    id = "seed_slot_mateus_${ymd}_s${slot}",
                    feedType = FeedType.COMUNIDADE,
                    emotionalCategory = EmotionalCategory.DEBATE,
                    title = newsTitle,
                    description = newsBody,
                    authorId = NEWS_AGENT_ECONOMY_ID,
                    authorName = NEWS_AGENT_ECONOMY_NAME,
                    authorLocation = "Mutamba, Luanda",
                    authorBadge = "Empresa",
                    accountType = AccountType.STORE,
                    isSeed = true,
                    likesCount = 32 + ((dayOfYear * 9 + slot * 7) % 24),
                    commentsCount = 0,
                    viewsCount = 98 + ((dayOfYear * 17 + slot * 13) % 150),
                    authorConnectionsCount = 350 + ((dayOfYear * 9 + slot * 15) % 180),
                    createdAt = timestamp + 30_000L,
                ),
            )
        }

        // 5. Marta Fernandes (Psicologia & Relações - 5 fórmulas rotativas)
        val martaFormula = CopyWritingPsychologyHelper.selectFormula("seed_marta", dayOfYear * 3 + slot + 2)
        val martaArticle = pickFormulaEntry(martaFormula, martaEntriesByFormula, dayOfYear + slot)
        rawPosts.add(
            SocialFeedPostEntity(
                id = "seed_slot_marta_${ymd}_s${slot}",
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
                authorBadge = "Verificado",
                accountType = AccountType.PERSON,
                isSeed = true,
                likesCount = 28 + ((dayOfYear * 9 + slot * 13) % 28),
                commentsCount = 0,
                viewsCount = 92 + ((dayOfYear * 17 + slot * 19) % 140),
                authorConnectionsCount = 310 + ((dayOfYear * 9 + slot * 17) % 200),
                createdAt = timestamp + 40_000L,
            ),
        )

        // 6. Giro Global Press (Empresa - Apenas notícias reais África/Mundo em Inglês via RSS + fonte obrigatória)
        val afonsoArticles = realNewsByAgent[NEWS_AGENT_GLOBAL_ID].orEmpty()
        if (afonsoArticles.isNotEmpty()) {
            val article = afonsoArticles[(dayOfYear + slot) % afonsoArticles.size]
            val formula = CopyWritingPsychologyHelper.selectFormula(NEWS_AGENT_GLOBAL_ID, dayOfYear * 3 + slot + 2)
            val (newsTitle, newsBody) = CopyWritingPsychologyHelper.formatNewsWithFormulaAndSource(
                article = article,
                formula = formula,
                language = "en",
            )
            rawPosts.add(
                SocialFeedPostEntity(
                    id = "seed_slot_afonso_${ymd}_s${slot}",
                    feedType = FeedType.MUNDO,
                    emotionalCategory = "",
                    title = newsTitle,
                    description = newsBody,
                    authorId = NEWS_AGENT_GLOBAL_ID,
                    authorName = NEWS_AGENT_GLOBAL_NAME,
                    authorLocation = when (slot) {
                        1 -> "Luanda, Angola"
                        2 -> "Africa • Desk"
                        else -> "World • Desk"
                    },
                    authorBadge = "Empresa",
                    accountType = AccountType.STORE,
                    isSeed = true,
                    likesCount = 30 + ((dayOfYear * 7 + slot * 15) % 30),
                    commentsCount = 0,
                    viewsCount = 105 + ((dayOfYear * 19 + slot * 23) % 160),
                    authorConnectionsCount = 330 + ((dayOfYear * 7 + slot * 19) % 190),
                    createdAt = timestamp + 50_000L,
                ),
            )
        }

        // 7. Prof. Nzinga (Educação Financeira & Tutoriais - 5 fórmulas rotativas)
        val nzingaFormula = CopyWritingPsychologyHelper.selectFormula("seed_nzinga", dayOfYear * 3 + slot + 3)
        val nzingaArticle = pickFormulaEntry(nzingaFormula, nzingaEntriesByFormula, dayOfYear + slot)
        rawPosts.add(
            SocialFeedPostEntity(
                id = "seed_slot_nzinga_${ymd}_s${slot}",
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
                authorBadge = "Verificado",
                accountType = AccountType.PERSON,
                isSeed = true,
                likesCount = 24 + ((dayOfYear * 11 + slot * 9) % 24),
                commentsCount = 0,
                viewsCount = 88 + ((dayOfYear * 13 + slot * 21) % 135),
                authorConnectionsCount = 295 + ((dayOfYear * 7 + slot * 17) % 160),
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
            post.copy(
                title = clampedTitle,
                mediaPathsJson = ProductEntity.encodeStringListJson(resolved.images),
                description = psyDesc,
                emotionalCategory = if (post.emotionalCategory.isBlank()) resolved.categoryLabel else post.emotionalCategory,
                expiresAt = if (post.expiresAt > 0L) post.expiresAt else post.createdAt + AGENT_POST_DURATION_MS,
            )
        }
    }

    private fun pickFormulaEntry(
        formula: RetentionFormula,
        map: Map<RetentionFormula, List<Pair<String, String>>>,
        seed: Int,
    ): Pair<String, String> {
        val list = map[formula].orEmpty().ifEmpty { map.values.flatten() }
        val positiveSeed = if (seed < 0) -seed else seed
        return list[positiveSeed % list.size]
    }

    private fun clampTitle30(raw: String): String {
        val clean = raw.trim().replace(Regex("\\s+"), " ")
        if (clean.length <= 30) return clean
        val cut = clean.take(30)
        val lastSpace = cut.lastIndexOf(' ')
        return if (lastSpace >= 12) cut.substring(0, lastSpace).trimEnd(',', '.', ':', ';', '-') else cut
    }

    // --- REPOSITÓRIO EDITORIAL DOS 4 AGENTES DE OPINIÃO E EDUCAÇÃO COM AS 5 FÓRMULAS ---

    // 1. CARLOS MENDES (Humor Urbano, Debates & Segurança Comunitária)
    private val carlosEntriesByFormula: Map<RetentionFormula, List<Pair<String, String>>> = mapOf(
        RetentionFormula.CONTRADICTION to listOf(
            "Sair cedo nem sempre chega" to
                "Toda a gente acha que acordar às 5h30 resolve o trânsito de Luanda. Mas na prática, metade das filas acontece porque toda a gente sai à mesma hora no mesmo troço! O segredo não é só sair cedo — é combinar rotas alternativas e horários inteligentes. Na tua zona, a que horas o trânsito trava menos?",
            "Barato que sai caro no fim" to
                "Muita gente acredita que comprar no vendedor mais barato poupa dinheiro. O paradoxo? Quando o artigo avaria em 48 horas e ninguém atende o telefone, pagas o dobro do valor! Garantir contacto verificado e teste no ato sai sempre mais económico. Já caíste nessa?",
        ),
        RetentionFormula.PROBLEM_CONSEQUENCE_SOLUTION to listOf(
            "Cuidado com PDF editado" to
                "Entregar mercadoria só olhando para um print de transferência enviado no chat virou armadilha comum. A consequência é perder o produto e ficar sem resposta no número. A solução simples: abra o aplicativo do banco e confirme o saldo disponível antes de passar o saco. Já viste algum golpe assim?",
            "Gerador na varanda do prédio" to
                "Ligar gerador sem revisão perto das janelas do vizinho parece normal até a noite inteira virar dor de cabeça coletiva. O desgaste destrói a convivência do prédio. Combinar horários de silêncio e manutenção simples resolve metade das queixas do condomínio. No teu bairro já houve acordo parecido?",
        ),
        RetentionFormula.TWO_OPTIONS to listOf(
            "Sinal ou pagamento no ato?" to
                "Quando compras algo online em Luanda, há duas escolas: pagar um sinal antes para reservar ou pagar apenas em mãos num local público. Qual preferes? Na prática, encontros em bombas movimentadas ou shoppings com conferência na hora dão mais paz aos dois lados. Qual escolhes?",
            "Candongueiro ou sair a pé?" to
                "No pico das 17h na Deolinda Rodrigues: esperas 40 minutos por um carro 'que já só falta um' ou caminhas duas paragens à frente? Quem anda duas paragens apanha vaga com menos stress e metade da espera. O que costumas fazer?",
        ),
        RetentionFormula.FIRST_STEP_EVOLUTION_RESULT to listOf(
            "Rua limpa começa num saco" to
                "O primeiro passo aqui na rua foi simples: dois vizinhos colocaram tambores identificados junto ao muro. Na segunda semana, mais quatro casas passaram a separar garrafas e horários de recolha. Resultado final: zero valas entupidas na época das chuvas. Farias isso na tua rua?",
            "Compra segura sem pressa" to
                "Comecei por exigir testar sempre o carregador e o ecrã antes de abrir a carteira. Com o tempo, passei também a pedir encontro junto à esquadra ou centro comercial. O resultado: anos de compras em segunda mão sem uma única dor de cabeça. Que cuidado nunca dispensas?",
        ),
        RetentionFormula.GOAL_OBSTACLE_OVERCOME to listOf(
            "Chegar a tempo sem stress" to
                "O objetivo era cruzar a cidade para uma reunião às 8h sem perder a manhã inteira. O obstáculo? Um bloqueio inesperado na via principal logo às 7h. A superação veio ao avisar logo o grupo do bairro e desviar por via secundária antes do nó fechar. Costumas planear plano B de rota?",
            "Vender rápido sem burlas" to
                "Queria despachar um portátil antigo rápido sem perder tempo com curiosos. O obstáculo foram três perfis a insistirem em enviar estafeta com comprovativo falso. Superei filtrando apenas quem aceita entrega presencial e conferência no Multicaixa Express. Já enfrentaste isso?",
        ),
    )

    // 2. JOÃO BAPTISTA (Comércio Local, Vendas & Negociação)
    private val joaoEntriesByFormula: Map<RetentionFormula, List<Pair<String, String>>> = mapOf(
        RetentionFormula.CONTRADICTION to listOf(
            "Baixar preço não vende mais" to
                "A maioria dos vendedores acha que cortar o preço é a única forma de vender rápido. Mas o comprador desconfia do que parece barato demais e prefere quem responde em minutos com fotos reais! Clareza vende mais do que desconto forçado. Concordas?",
            "Vender fiado afunda a banca" to
                "Parece que vender fiado a conhecidos aumenta a clientela do mês. Na verdade, quando o capital fica preso na rua, ficas sem dinheiro para repor o stock que realmente gira! Trocar fiado por reserva organizada salva o negócio. Já passaste por isso?",
        ),
        RetentionFormula.PROBLEM_CONSEQUENCE_SOLUTION to listOf(
            "Fotos escuras travam vendas" to
                "Publicar um ótimo produto com foto tremida e sem detalhe faz o cliente deslizar o dedo em dois segundos. A consequência? Meses com o artigo parado mesmo sendo bom. A solução: fotografe perto da janela com luz natural e mostre três ângulos limpos. Já testaste?",
            "Misturar loja com feira" to
                "Tirar dinheiro da caixa todos os dias para despesas de casa destrói o giro sem dares conta. Quando chega a hora de comprar ao fornecedor, o dinheiro sumiu. A solução prática: define um valor fixo semanal para casa e não toques no resto da caixa. Fazes essa separação?",
        ),
        RetentionFormula.TWO_OPTIONS to listOf(
            "Responder seco ou acolher?" to
                "Cliente manda mensagem: 'Ainda disponível?'. Opção A: responder só 'Sim'. Opção B: 'Bom dia! Sim, está disponível em Talatona e entrego hoje'. Qual fecha mais? A opção B reduz dúvidas logo na primeira troca e dobra a taxa de fecho no mesmo dia. Como costumas responder?",
            "Desconto isolado ou kit?" to
                "Ao vender um telemóvel: baixas 5.000 Kz no preço ou ofereces capa + película pelo preço cheio? O kit preserva a tua margem e faz o cliente sentir que ganhou muito mais valor na compra. Qual funciona melhor na tua loja?",
        ),
        RetentionFormula.FIRST_STEP_EVOLUTION_RESULT to listOf(
            "Títulos que vendem sozinhos" to
                "O primeiro passo foi trocar 'Vendo telemóvel bom' por 'Samsung A54 128GB Caixa'. Na semana seguinte, as mensagens dobraram com compradores já decididos e menos perguntas soltas. Resultado final: venda fechada em 48 horas sem desgaste. Os teus títulos dizem logo o essencial?",
            "Pós-venda traz indicações" to
                "Comecei a mandar uma mensagem simples dois dias após cada entrega: 'Correu tudo bem com o produto?'. Em poucos meses, metade dos novos pedidos passou a vir de primos e amigos indicados. O resultado foi uma clientela fiel sem gastar em anúncio. Fazes pós-venda?",
        ),
        RetentionFormula.GOAL_OBSTACLE_OVERCOME to listOf(
            "Construir loja de confiança" to
                "O objetivo era conquistar clientes fixos mesmo competindo com dezenas de vendedores iguais. O obstáculo foi a desconfiança natural nas compras online. Superei mostrando defeitos reais antes do encontro, cumprindo a hora exata e entregando em embalagem limpa. O que gera mais confiança para ti?",
            "Ter sempre stock em alta" to
                "A meta era nunca perder venda por falta de mercadoria no fim do mês. O obstáculo era a subida repentina dos preços no fornecedor. A superação veio ao guardar 15% de cada venda numa reserva só para reposição antecipada. Já aplicas essa reserva?",
        ),
    )

    // 3. MARTA FERNANDES (Psychologie Pratique, Relations & Bien-être — Francês [FR])
    private val martaEntriesByFormula: Map<RetentionFormula, List<Pair<String, String>>> = mapOf(
        RetentionFormula.CONTRADICTION to listOf(
            "Dire oui à tout nous éloigne" to
                "Presque tout le monde croit que dire oui à tout maintient la paix. La contradiction ? Celui qui ne pose jamais de limites accumule une frustration silencieuse qui finit par tout casser. Des limites claires protègent le respect. L'as-tu déjà remarqué ?",
            "Être occupé n'est pas avancer" to
                "Beaucoup pensent qu'une journée remplie signifie progresser. En réalité, l'agitation sert souvent à repousser l'unique décision difficile qui changerait la semaine. Faire moins, avec une direction claire, donne plus de résultats. Que repousses-tu ?",
        ),
        RetentionFormula.PROBLEM_CONSEQUENCE_SOLUTION to listOf(
            "Attaquer par 'tu ne' bloque" to
                "Commencer une discussion difficile par 'tu ne fais jamais' active aussitôt la défense chez l'autre. Résultat : on se dispute sur qui a raison au lieu de résoudre le souci. Solution : décris le fait précis et ton ressenti sans accuser. Tu essaies ?",
            "Les écrans volent notre calme" to
                "Faire défiler les messages jusqu'au sommeil semble reposant, mais garde le cerveau en alerte. Le lendemain, la patience baisse et le stress monte. Couper le téléphone 30 minutes avant de dormir redonne de la clarté. Prêt pour cette pause ?",
        ),
        RetentionFormula.TWO_OPTIONS to listOf(
            "Réagir à chaud ou pauser ?" to
                "Face à une provocation à la maison ou au travail : réponds-tu sur le coup ou demandes-tu 15 minutes de pause pour respirer ? Celui qui respire évite des mots qui prennent des mois à guérir. Que choisis-tu d'habitude ?",
            "Pardonner égale faire confiance ?" to
                "Deux idées s'opposent : soit on pardonne et on rouvre tout aussitôt, soit on garde rancune. L'équilibre sain : pardonner pour libérer son esprit, tout en observant de vrais changements avant de refaire confiance. Qu'en penses-tu ?",
        ),
        RetentionFormula.FIRST_STEP_EVOLUTION_RESULT to listOf(
            "Un matin calme change tout" to
                "Premier pas : ne pas ouvrir de messages durant les 20 premières minutes après le réveil. Avec les jours, l'esprit ne démarre plus en mode urgence pour les autres. Résultat final : plus de concentration et moitié moins d'anxiété. Et tes matins ?",
            "Clarté financière en couple" to
                "Prendre 20 minutes par mois avec un cahier réduit les non-dits sur les dépenses. Peu à peu, chacun voit l'objectif commun au lieu de se reprocher l'effort. Résultat : moins de tensions et des projets solides. En parlez-vous ouvertement ?",
        ),
        RetentionFormula.GOAL_OBSTACLE_OVERCOME to listOf(
            "Protéger sa paix intérieure" to
                "L'objectif était de traverser une semaine intense sans ramener le stress à la maison. L'obstacle ? Les urgences de fin de journée. La solution a été un rituel de transition calme de 10 minutes avant de rentrer. Comment coupes-tu du travail ?",
            "Sortir de l'attente anxieuse" to
                "Le but était de relancer des projets remis depuis des mois. L'obstacle : vouloir tout prévoir à l'avance et rester bloqué. J'ai avancé en notant uniquement la prochaine petite action possible aujourd'hui. Quel petit pas fais-tu aujourd'hui ?",
        ),
    )

    // 4. PROF. NZINGA (Educação Financeira, Produtividade & Tutoriais Práticos)
    private val nzingaEntriesByFormula: Map<RetentionFormula, List<Pair<String, String>>> = mapOf(
        RetentionFormula.CONTRADICTION to listOf(
            "Faturar muito sem lucrar" to
                "Quase todo o iniciante acredita que vender todos os dias garante dinheiro no fim do mês. Mas misturar o total que entra na mão com o lucro líquido deixa a banca vazia quando é preciso repor mercadoria! Lucro é só o que sobra depois dos custos reais. Já fizeste essa conta?",
            "Poupar só o que sobra falha" to
                "Muita gente jura que vai poupar apenas o dinheiro que sobrar no dia 30. A realidade? Nunca sobra nada porque os pequenos gastos ocupam todo o espaço livre. A viragem é separar a poupança logo no dia em que o dinheiro entra. Como fazes por aí?",
        ),
        RetentionFormula.PROBLEM_CONSEQUENCE_SOLUTION to listOf(
            "Pequenos furos no orçamento" to
                "O problema financeiro raramente é apenas uma compra grande — são as dezenas de pequenas saídas diárias não anotadas. A consequência é chegar ao meio do mês sem saber onde foi o dinheiro. A solução: anote tudo por 7 dias seguidos numa folha simples e corte os 3 furos repetidos. Aceitas o desafio?",
            "Anúncio vago afasta compra" to
                "Escrever apenas 'Vendo artigo barato, chama PV' obriga o cliente interessado a perguntar preço, estado e zona. A maioria desiste pelo caminho. A solução: título com modelo exato, preço claro e município de entrega logo na descrição. Os teus anúncios têm tudo claro?",
        ),
        RetentionFormula.TWO_OPTIONS to listOf(
            "Comprar sozinho ou em grupo?" to
                "Para pequenas vendedoras e lojas: comprar stock pequeno sozinho a preço alto ou juntar 3 colegas de confiança para comprar caixa fechada no atacado? A compra em lote reduz o custo unitário e protege a margem sem aumentar o preço ao cliente. Qual modelo usas?",
            "Caderno simples ou de cabeça?" to
                "Preferes guardar entradas e dívidas 'de cabeça' ou gastar 3 minutos à noite num caderno ou bloco de notas? Quem confia só na memória perde o rasto de pequenas cobranças; quem anota descobre rápido qual produto realmente dá retorno. Já anotas os teus números?",
        ),
        RetentionFormula.FIRST_STEP_EVOLUTION_RESULT to listOf(
            "Regra 50-30-20 na prática" to
                "Primeiro passo: divida o rendimento mensal em 50% necessidades essenciais, 30% objetivos e flexibilidade, e 20% reserva. Ao longo de três meses, a pressão dos imprevistos diminui visivelmente. Resultado final: tranquilidade para negociar melhor sem aperto. Já aplicas alguma regra parecida?",
            "Negociar desconto em 3 passos" to
                "Passo 1: mostre previsão semanal de compra ao fornecedor. Passo 2: pague sempre na data exata combinada. Passo 3: após quatro entregas certas, peça condições especiais de parceiro. Resultado: melhores margens sem atrito. Costumas negociar assim?",
        ),
        RetentionFormula.GOAL_OBSTACLE_OVERCOME to listOf(
            "Tirar um projeto do papel" to
                "O objetivo era lançar um pequeno negócio sem esperar por grande capital inicial. O obstáculo era achar que precisava de loja montada e stock enorme logo no primeiro dia. A superação foi começar por encomenda com entrega rápida e reinvestir os primeiros lucros. Que ideia estás a segurar?",
            "Vencer a desorganização diária" to
                "A meta era terminar o trabalho antes das 18h com as contas fechadas. O obstáculo eram interrupções constantes sem lista de prioridades. Superei escolhendo apenas 3 tarefas inegociáveis logo às 8h da manhã antes de abrir redes sociais. Já testaste a regra das 3 tarefas?",
        ),
    )

    // --- MOTOR DE IA MULTI-MODELO VIA SUPABASE EDGE FUNCTION ---

    suspend fun testAllAiModels(): List<AiModelTestResult> = withContext(Dispatchers.IO) {
        val cloud = cloudClient?.takeIf { it.isConfigured }
        if (cloud != null) {
            val edgeAttempt = runCatching {
                cloud.invokeTestAiModelsCloud().getOrThrow()
            }.onFailure { err ->
                Log.w("SeedAgentsService", "Falha ao testar modelos na Edge Function: ${err.message}")
            }
            edgeAttempt.getOrNull()?.takeIf { it.isNotEmpty() }?.let { return@withContext it }
            val errReason = edgeAttempt.exceptionOrNull()?.message?.take(80) ?: AppI18n.get("sem resposta")
            val edgeUnavail = AppI18n.format("Edge Function indisponível (%s).", errReason)
            return@withContext listOf(
                AiModelTestResult("gemini", "Gemini (Supabase Edge)", false, 0L, edgeUnavail),
                AiModelTestResult("mistral", "Mistral (Supabase Edge)", false, 0L, edgeUnavail),
                AiModelTestResult("groq", "Groq Llama 3.3 (Supabase Edge)", false, 0L, edgeUnavail),
                AiModelTestResult("openrouter", "OpenRouter Gateway (Supabase Edge)", false, 0L, edgeUnavail),
            )
        }

        val notConfiguredMsg = AppI18n.get("Supabase não configurado.")
        listOf(
            AiModelTestResult("gemini", "Gemini (Supabase Edge)", false, 0L, notConfiguredMsg),
            AiModelTestResult("mistral", "Mistral (Supabase Edge)", false, 0L, notConfiguredMsg),
            AiModelTestResult("groq", "Groq Llama 3.3 (Supabase Edge)", false, 0L, notConfiguredMsg),
            AiModelTestResult("openrouter", "OpenRouter Gateway (Supabase Edge)", false, 0L, notConfiguredMsg),
        )
    }

    suspend fun generatePostForAgent(
        agent: SeedAgentConfigEntity,
        topic: String,
        requestedCategory: String,
    ): GeneratedAgentPost = withContext(Dispatchers.IO) {
        val targetFeed = when (agent.id) {
            "seed_marta", NEWS_AGENT_GLOBAL_ID -> FeedType.MUNDO
            "seed_joao", NEWS_AGENT_ECONOMY_ID -> FeedType.COMUNIDADE
            else -> FeedType.COMUNIDADE
        }
        val effectiveCategory = if (targetFeed == FeedType.MUNDO) {
            ""
        } else {
            requestedCategory.takeIf { it.isNotBlank() && it != EmotionalCategory.ALL }
                ?: agent.defaultCategory.ifBlank { EmotionalCategory.DEBATE }
        }
        val cleanTopic = topic.trim()

        // Toda chamada de IA passa exclusivamente pela Supabase Edge Function (zero chaves no app Android)
        val cloud = cloudClient?.takeIf { it.isConfigured }
        if (cloud != null) {
            val edgePost = runCatching {
                cloud.invokeSeedAgentGenerateCloud(
                    agentId = agent.id,
                    topic = cleanTopic,
                    category = effectiveCategory,
                ).getOrNull()
            }.onFailure { err ->
                Log.w("SeedAgentsService", "Edge Function seed-agents-ai indisponível: ${err.message}")
            }.getOrNull()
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

        val rotationSeed = (System.currentTimeMillis() / 60_000L).toInt()
        val formula = CopyWritingPsychologyHelper.selectFormula(agent.id, rotationSeed)

        // Para os 3 agentes de notícias: ZERO alucinação. Exige notícia real via RSS com fonte verificada.
        if (CopyWritingPsychologyHelper.isNewsAgent(agent.id)) {
            val realArticles = RealNewsFetcher.fetchNewsForAgent(agent.id, cleanTopic)
            val article = realArticles.firstOrNull()
                ?: throw IllegalStateException(
                    AppI18n.format(
                        "Sem notícias reais verificadas no RSS para %s neste momento. Nenhuma publicação inventada foi criada.",
                        agent.fullName,
                    ),
                )
            val (newsTitle, newsBody) = CopyWritingPsychologyHelper.formatNewsWithFormulaAndSource(
                article = article,
                formula = formula,
                language = if (agent.id == NEWS_AGENT_GLOBAL_ID) "en" else "pt",
            )
            return@withContext GeneratedAgentPost(
                title = clampTitle30(newsTitle),
                description = newsBody,
                feedType = targetFeed,
                emotionalCategory = effectiveCategory,
                agent = agent,
            )
        }

        // Para os 4 agentes de opinião/educação: fallback offline estruturado na fórmula sorteada
        val (title, body) = buildOpinionFormulaFallback(
            agentId = agent.id,
            formula = formula,
            topic = cleanTopic,
            effectiveCategory = effectiveCategory,
        )

        GeneratedAgentPost(
            title = clampTitle30(title),
            description = CopyWritingPsychologyHelper.applyPsychologicalCopywriting(body, agent.badge, title),
            feedType = targetFeed,
            emotionalCategory = effectiveCategory,
            agent = agent,
        )
    }

    private fun buildOpinionFormulaFallback(
        agentId: String,
        formula: RetentionFormula,
        topic: String,
        effectiveCategory: String,
    ): Pair<String, String> {
        val defaultPool = when (agentId) {
            "seed_joao" -> joaoEntriesByFormula
            "seed_marta" -> martaEntriesByFormula
            "seed_nzinga" -> nzingaEntriesByFormula
            else -> carlosEntriesByFormula
        }
        if (topic.isBlank()) {
            return pickFormulaEntry(formula, defaultPool, (System.currentTimeMillis() / 60_000L).toInt())
        }

        val t = clampTitle30(topic)
        if (agentId == "seed_marta") {
            val frBody = when (formula) {
                RetentionFormula.CONTRADICTION ->
                    "Presque tout le monde croit qu'avec '$t', il suffit de suivre l'habitude. La contradiction ? Répéter la même routine mène aux mêmes blocages. Observer avec recul change tout. L'as-tu déjà remarqué ?"

                RetentionFormula.PROBLEM_CONSEQUENCE_SOLUTION ->
                    "Ignorer les petits signaux sur '$t' semble anodin, mais la conséquence pèse vite sur le temps et l'énergie. La solution : poser un critère simple dès aujourd'hui. Qu'en penses-tu ?"

                RetentionFormula.TWO_OPTIONS ->
                    "Concernant '$t', deux choix : décider dans la précipitation ou prendre 5 minutes pour réfléchir calmement. Lequel choisis-tu ? La clarté évite bien des regrets."

                RetentionFormula.FIRST_STEP_EVOLUTION_RESULT ->
                    "Sur '$t', le premier pas est de simplifier l'essentiel au lieu d'attendre le moment parfait. Avec de petits gestes réguliers, la confiance grandit et le résultat suit. Par quoi commencer ?"

                RetentionFormula.GOAL_OBSTACLE_OVERCOME ->
                    "L'objectif avec '$t' est de gagner en sérénité — mais le plus grand obstacle reste la hâte. On avance vraiment en coupant le superflu pour agir pas à pas. Qu'est-ce qui te freine le plus ?"
            }
            return t to frBody
        }

        val body = when (formula) {
            RetentionFormula.CONTRADICTION ->
                "Quase toda a gente acredita que em '$t' basta ir no automático para dar certo. A contradição? Quem faz igual à maioria acaba preso nos mesmos bloqueios de sempre — olhar para os factos muda tudo. Já notaste isso por aí?"

            RetentionFormula.PROBLEM_CONSEQUENCE_SOLUTION ->
                "Um problema comum em '$t' é deixar pequenos sinais passar sem ajuste. A consequência aparece semanas depois em tempo perdido ou gasto extra. A solução prática é definir um critério simples já hoje antes de avançar. Concordas?"

            RetentionFormula.TWO_OPTIONS ->
                "Quando o assunto é '$t', tens duas opções: resolver rápido no improviso ou parar 5 minutos para escolher com critério. Qual costumas seguir? Na prática, quem analisa antes poupa duas vezes no fim. Qual é a tua escolha?"

            RetentionFormula.FIRST_STEP_EVOLUTION_RESULT ->
                "Em '$t', o primeiro passo é simplificar o essencial em vez de esperar condições perfeitas. Com pequenos ajustes constantes durante a semana, a confiança cresce e o resultado final aparece na rotina. Por onde começarias hoje?"

            RetentionFormula.GOAL_OBSTACLE_OVERCOME ->
                "O objetivo com '$t' é ganhar tranquilidade e constância — mas o maior obstáculo costuma ser a pressa de tentar tudo ao mesmo tempo. A superação acontece quando cortas o excesso e avanças passo a passo. Que obstáculo enfrentas nisso?"
        }

        val finalBody = if (agentId == "seed_carlos" && effectiveCategory == EmotionalCategory.HUMOR) {
            "$body 😅"
        } else {
            body
        }
        return t to finalBody
    }
}
