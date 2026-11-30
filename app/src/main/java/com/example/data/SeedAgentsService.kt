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
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit

data class GeneratedAgentPost(
    val title: String,
    val description: String,
    val feedType: String,
    val emotionalCategory: String,
    val agent: SeedAgentConfigEntity,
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
) {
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
            badge = "Voz da Comunidade",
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
            badge = "Radar Comunitário",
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
            badge = "Mentor de Vendas",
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
            badge = "Economia & Câmbio",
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
            badge = "Colunista Mundo",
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
            badge = "Giro Global",
            isActive = true,
            autoPostEnabled = true,
            autoReplyEnabled = false,
            confidenceThreshold = 0.78f,
            postsCount = 18,
            repliesCount = 0,
        ),
    )

    fun initialSeedFeedPosts(now: Long = System.currentTimeMillis()): List<SocialFeedPostEntity> =
        generateDailyAgentPosts(now)

    fun initialSeedComments(now: Long = System.currentTimeMillis()): List<SocialFeedCommentEntity> =
        emptyList()

    /**
     * Algoritmo determinístico, ultrarrápido e sem custos de API:
     * Publica 3 vezes por dia (Manhã 08h, Tarde 13h, Noite 19h) para cada um dos 6 agentes.
     * Cobre o dia atual (conforme a hora atual) e os últimos 2 dias com rotação rica e contextual.
     */
    fun generateDailyAgentPosts(now: Long = System.currentTimeMillis()): List<SocialFeedPostEntity> {
        val result = mutableListOf<SocialFeedPostEntity>()
        val timeZone = TimeZone.getTimeZone("GMT+1") // Fuso horário de Angola (WAT)

        val cal = Calendar.getInstance(timeZone)
        cal.timeInMillis = now

        for (dayOffset in 2 downTo 0) {
            val targetTime = now - (dayOffset * 86_400_000L)
            val dayCal = Calendar.getInstance(timeZone).apply { timeInMillis = targetTime }
            val year = dayCal.get(Calendar.YEAR)
            val dayOfYear = dayCal.get(Calendar.DAY_OF_YEAR)

            dayCal.set(Calendar.HOUR_OF_DAY, 0)
            dayCal.set(Calendar.MINUTE, 0)
            dayCal.set(Calendar.SECOND, 0)
            dayCal.set(Calendar.MILLISECOND, 0)
            val midnight = dayCal.timeInMillis

            // Slot 1: Manhã (08:00)
            val slot1Time = midnight + 8 * 3_600_000L
            if (slot1Time <= now) {
                result.addAll(buildSlotPosts(year, dayOfYear, slot = 1, timestamp = slot1Time))
            }

            // Slot 2: Tarde (13:00)
            val slot2Time = midnight + 13 * 3_600_000L
            if (slot2Time <= now) {
                result.addAll(buildSlotPosts(year, dayOfYear, slot = 2, timestamp = slot2Time))
            }

            // Slot 3: Noite (19:00)
            val slot3Time = midnight + 19 * 3_600_000L
            if (slot3Time <= now) {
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
        val mateusResolved = AgentRepresentativeImages.resolveForContent(
            agentId = "seed_mateus",
            title = mateusItem.first,
            description = mateusItem.second,
            seedIndex = dayOfYear * 2,
        )
        result.add(
            ProductEntity(
                id = "market_bulletin_mateus_${year}_d$dayOfYear",
                title = mateusItem.first,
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
                expiresAt = now + (48 * 3600_000L),
            ),
        )

        // 2. João Baptista - Dica de Negócios e Mentoria no Mercado
        val joaoItem = joaoMorningSales[(dayOfYear) % joaoMorningSales.size]
        val joaoResolved = AgentRepresentativeImages.resolveForContent(
            agentId = "seed_joao",
            title = joaoItem.first,
            description = joaoItem.second,
            seedIndex = dayOfYear * 2 + 1,
        )
        result.add(
            ProductEntity(
                id = "market_mentoria_joao_${year}_d$dayOfYear",
                title = joaoItem.first,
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
                expiresAt = now + (48 * 3600_000L),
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
                authorBadge = "Voz da Comunidade",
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
                authorBadge = "Radar Comunitário",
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
                authorBadge = "Mentor de Vendas",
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
                authorBadge = "Economia & Câmbio",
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
                authorBadge = "Colunista Mundo",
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
                authorBadge = "Giro Global",
                isSeed = true,
                likesCount = afonsoLikes,
                commentsCount = 0,
                viewsCount = afonsoViews,
                authorConnectionsCount = afonsoConnections,
                createdAt = timestamp + 50_000L,
            ),
        )

        return rawPosts.mapIndexed { index, post ->
            val resolved = AgentRepresentativeImages.resolveForContent(
                agentId = post.authorId,
                title = post.title,
                description = post.description,
                rawCategory = post.emotionalCategory,
                seedIndex = (dayOfYear * 3) + slot + index,
            )
            val enhancedDesc = "${post.description}\n\n📌 Fonte: ${resolved.source}"
            post.copy(
                mediaPathsJson = ProductEntity.encodeStringListJson(resolved.images),
                description = enhancedDesc,
                emotionalCategory = if (post.emotionalCategory.isBlank()) resolved.categoryLabel else post.emotionalCategory,
            )
        }
    }

    // --- REPOSITÓRIO EDITORIAL RICO DE ARTIGOS ANGOLANOS ---

    // 1. CARLOS MENDES (Comunidade - Humor, debates e alertas cotidianos)
    private val carlosMorningHumor = listOf(
        "O enigma do candongueiro que só arranca quando está 'quase a encher'" to
            "Quem nunca ouviu o cobrador gritar 'só falta um' e quando entra repara que o carro ainda está vazio? O luandense tem uma paciência invejável no trânsito matinal! Deixem a vossa reação de quem já viveu isso.",
        "A arte de pedir desconto no São Paulo com um sorriso no rosto" to
            "Dizer 'tia faz só um preço de parente' já salvou o orçamento de muita gente. O comércio informal em Luanda é uma verdadeira escola de diplomacia, carisma e amizade espontânea.",
        "O amigo que manda 'já estou a sair' mas ainda está a procurar meias" to
            "Em Angola devíamos patentear o 'tempo do amigo'. Quando dizem que já estão a dobrar a esquina, é sinal de que o ferro de engomar ainda está a aquecer!",
        "A saga do gerador silencioso que acorda o bairro inteiro" to
            "Comprado com a promessa de não fazer barulho, mas quando arranca parece que aterrou um Boeing na varanda. Quem tem vizinho com esse gerador deixe aqui um coração de apoio!",
        "Reuniões de condomínio no WhatsApp às 6 da manhã" to
            "Mensagens de 'Bom dia com Deus' em letras brilhantes e, logo a seguir, um debate acalorado sobre quem deixou o tanque sem água. A convivência urbana em Luanda não para!",
        "Quando o pão quentinho da padaria não sobrevive até casa" to
            "Comprar dez pães na esquina e chegar a casa com sete porque três foram comidos pelo caminho ainda quentes. Tradição inegociável de quem madruga em Angola!",
        "A previsão do tempo em Luanda: calor com probabilidade de kizomba" to
            "Não importa o calor nem o trânsito da Deolinda Rodrigues: se o táxi tiver uma boa música a tocar, metade do cansaço do dia desaparece logo.",
    )

    private val carlosAfternoonDebate = listOf(
        "Sinal antecipado vs Pagamento no ato: qual protege melhor o vendedor?" to
            "Para quem vende no Mercado, exigir sinal evita desistências à última hora ou afasta compradores honestos? Qual tem sido a vossa experiência prática nas províncias?",
        "Reciclagem de plástico e limpeza comunitária: o poder dos bairros" to
            "Se cada rua organizasse um ponto de recolha e separação de garrafas, Luanda e Benguela seriam muito mais limpas. A mudança começa na nossa porta antes de cobrar os outros.",
        "Microcrédito e Kixiquila: como alavancar negócios locais sem juros bancários" to
            "O sistema tradicional de kixiquila já financiou milhares de bancas e lojas em Angola. Como podemos modernizar esse modelo com apoio digital e transparência?",
        "Feiras de artesanato e produção nacional: consumir o que é nosso" to
            "Valorizar o calçado, o vestuário e os produtos feitos em Angola é o caminho mais rápido para gerar emprego jovem sustentável fora do setor petrolífero.",
        "Água e energia nos municípios: como gerir cisternas e painéis solares" to
            "Com o custo do combustível e manutenção, a energia solar residencial já compensa em muitas zonas de Talatona e Viana. Vamos debater custos e retorno!",
        "Transportes públicos vs Mobilidade partilhada: o futuro da cidade" to
            "Mais autocarros articulados ou frotas de carrinhas organizadas por rotas fixas? O que faria a diferença real no dia-a-dia de quem estuda e trabalha longe?",
        "Capacitação técnica para jovens: profissões práticas que nunca faltam trabalho" to
            "Canalização, eletricidade, soldadura e mecânica moderna têm procura garantida em todas as províncias. Devemos incentivar mais os cursos profissionais.",
    )

    private val carlosEveningAlert = listOf(
        "Atenção ao golpe do falso comprovativo de Multicaixa Express em PDF" to
            "Nunca entregue mercadoria sem consultar o saldo disponível diretamente no seu aplicativo bancário ou terminal. Capturas de ecrã e PDFs editados são comuns à noite!",
        "Entregas em locais movimentados: a regra que salva vidas e negócios" to
            "Evite becos escuros ou endereços desconhecidos após o pôr do sol. Combine sempre em bombas de combustível, entradas de shoppings ou esquadras policiais.",
        "Proteja os dados do seu Bilhete de Identidade e conta bancária" to
            "Nunca envie fotografias do seu BI a perfis não verificados nem compartilhe códigos de segurança recebidos por SMS. A segurança digital é responsabilidade de todos.",
        "Verificação de identidade e credibilidade nas compras pela internet" to
            "Desconfie de preços muito abaixo do valor de mercado para produtos caros. Vendedores verificados com telefone confirmado oferecem muito mais segurança.",
        "Compras de segunda mão: teste aparelhos eletrónicos antes de pagar" to
            "Ao comprar telemóveis, televisores ou geradores usados, exija testar o funcionamento completo e verifique se o número de série corresponde à fatura original.",
        "Como agir em caso de burla ou perda de encomendas" to
            "Guarde sempre capturas de ecrã da negociação, número de telefone do vendedor e comprovativo da transação. Apresente queixa formal junto das autoridades competentes.",
        "Solidariedade comunitária: zelar pela segurança dos vizinhos" to
            "Iluminar a frente das nossas residências e avisar o grupo da rua sobre movimentos suspeitos fortalece a segurança de todo o bairro.",
    )

    // 2. TERESA KIPUPA (Radar Comunitário: Notícias locais e municipais - Prioridade Município 1º, Província 2º)
    private val teresaMorningLuandaNews = listOf(
        Triple(
            "Obras na Estrada da Samba avançam e melhoram ligação a Talatona",
            "As equipas de manutenção viária concluíram a repavimentação de dois troços críticos entre o Rocha Pinto e a Corimba. O trânsito matinal flui com menor tempo de espera para quem segue em direção ao centro de Luanda.",
            "Maianga, Luanda",
        ),
        Triple(
            "Novo posto de abastecimento de água entra em funcionamento em Viana",
            "Moradores do Km 30 e zonas adjacentes contam agora com um chafariz de grande capacidade e reforço na rede secundária da EPAL. A medida beneficia mais de 4.000 famílias que dependiam exclusivamente de camiões-cisterna.",
            "Viana, Luanda",
        ),
        Triple(
            "Campanha de limpeza comunitária mobiliza bairros de Cacuaco",
            "Jovens voluntários e a administração municipal recolheram mais de 15 toneladas de resíduos sólidos junto à orla marítima e aos mercados informais. O apelo foca na conservação das valas e descarte correto.",
            "Cacuaco, Luanda",
        ),
        Triple(
            "Requalificação do polo comunitário do Cazenga traz novos cursos",
            "O centro de formação profissional do Cazenga abriu inscrições gratuitas para eletricidade residencial, corte e costura e informática prática. A iniciativa visa capacitar mais de 300 jovens no primeiro trimestre.",
            "Cazenga, Luanda",
        ),
        Triple(
            "Nova iluminação pública LED instalada na Avenida 21 de Janeiro",
            "A substituição de lâmpadas antigas por postes solares e tecnologia LED reduz pontos escuros e reforça a segurança de peões e condutores que circulam entre o Aeroporto e o Morro Bento.",
            "Talatona, Luanda",
        ),
        Triple(
            "Feira de hortícolas frescas abastece famílias no Kilamba",
            "Mais de 40 pequenos produtores locais marcaram presença na praça central da centralidade do Kilamba com couve, tomate, cebola e fruta a preços até 30% mais acessíveis do que nos supermercados.",
            "Kilamba, Luanda",
        ),
        Triple(
            "Atenção: corte temporário para manutenção na rede de média tensão em Belas",
            "A ENDE informa que haverá intervenção técnica programada entre as 09h e as 14h para instalação de novos transformadores. Moradores do Benfica e Ramiros devem tomar as devidas precauções com eletrodomésticos.",
            "Belas, Luanda",
        ),
    )

    private val teresaAfternoonProvinceNews = listOf(
        Triple(
            "Benguela: Porto do Lobito bate recorde de movimentação de mercadorias",
            "O corredor logístico do Lobito registou um aumento de 22% no tráfego de contentores e produtos agrícolas destinados ao interior do país. O dinamismo gera centenas de empregos diretos nas alfândegas e transportes.",
            "Lobito, Benguela",
        ),
        Triple(
            "Huambo: Feira da Batata e Milho reúne agricultores do Planalto Central",
            "Mais de 60 cooperativas de Caála, Bailundo e Huambo expõem colheitas com preços competitivos para revenda. A produção desta época beneficiou de chuvas regulares e melhoria nas sementes selecionadas.",
            "Huambo, Centro",
        ),
        Triple(
            "Huíla: Obras de contenção na Estrada da Serra da Leba garantem segurança",
            "A circulação entre Lubango e Namibe está mais segura com a finalização dos muros de gabião e sinalização refletora nas curvas mais sinuosas. A estrada é vital para o abastecimento de pescado e rochas ornamentais.",
            "Lubango, Huíla",
        ),
        Triple(
            "Cuanza Sul: Cooperativas de café no Amboim recebem novos despolpadores",
            "A mecanização do processamento do café arábica e robusta no Cuanza Sul promete elevar a qualidade do produto exportável e valorizar o rendimento das famílias rurais na próxima safra.",
            "Gabela, Cuanza Sul",
        ),
        Triple(
            "Uíge: Feira da Mandioca e Fuba de Bombó impulsiona comércio interprovincial",
            "Camionistas vindos de Luanda e Malanje carregam diariamente dezenas de toneladas de fuba de qualidade superior diretamente dos produtores da Damba e Negage.",
            "Uíge, Norte",
        ),
        Triple(
            "Cabinda: Hospital Geral reforça atendimento pediátrico com nova ala",
            "A nova unidade dispõe de 60 camas, serviços de imagiologia moderna e farmácia hospitalar abastecida, diminuindo a necessidade de transferências para outras províncias.",
            "Cabinda, Norte",
        ),
        Triple(
            "Malanje: Projeto de irrigação nas Quedas de Calandula apoia agricultura familiar",
            "Sistemas de rega por gravidade permitem cultivar hortaliças o ano inteiro sem depender unicamente da estação chuvosa, estabilizando os preços na praça local.",
            "Calandula, Malanje",
        ),
    )

    private val teresaEveningMunicipalWrap = listOf(
        Triple(
            "Resumo Comunitário: Farmácias de serviço e esquadras ativas no município",
            "Consulte os contactos de emergência e esquadras de proximidade do seu município. Manter os números da polícia e dos bombeiros da sua zona guardados no telefone faz toda a diferença.",
            "Luanda, AO",
        ),
        Triple(
            "Campanha de vacinação de rotina nos centros de saúde municipais",
            "Pais e encarregados de educação são convidados a atualizar os boletins de vacinas das crianças até aos 5 anos. O atendimento decorre de segunda a sábado nos postos municipais.",
            "Luanda, AO",
        ),
        Triple(
            "Recolha noturna de lixo: horários e recomendações para o seu bairro",
            "Coloque o lixo bem ensacado nos contentores entre as 18h e as 20h para facilitar a recolha das brigadas municipais e evitar a dispersão de resíduos durante a madrugada.",
            "Luanda, AO",
        ),
        Triple(
            "Sensibilização para poupança de água nas horas de pico",
            "Verifique se as torneiras e boias das cisternas estão bem vedadas. Evitar desperdícios garante que a pressão da água chegue com mais força a todas as ruas da comunidade.",
            "Luanda, AO",
        ),
        Triple(
            "Conselhos de moradores: como propor melhorias na administração local",
            "Participe nas reuniões mensais do conselho de auscultação social do seu município. A voz dos munícipes é a melhor ferramenta para definir prioridades de iluminação e asfalto.",
            "Luanda, AO",
        ),
        Triple(
            "Solidariedade de bairro: apoio aos idosos e pessoas com mobilidade reduzida",
            "Pequenos gestos como ajudar nas compras da praça ou verificar se o vizinho idoso tem água em casa fortalecem o espírito comunitário genuinamente angolano.",
            "Luanda, AO",
        ),
        Triple(
            "Boletim de trânsito noturno: rotas alternativas para o regresso a casa",
            "Com as obras pontuais de manutenção, acompanhe as vias desimpedidas e conduza com cautela redobrada, respeitando os limites de velocidade nas zonas residenciais.",
            "Luanda, AO",
        ),
    )

    // 3. JOÃO BAPTISTA (Mercado - Mentor de Vendas)
    private val joaoMorningSales = listOf(
        "Fotografias bem iluminadas vendem o dobro no Mercado" to
            "Aproveite a luz natural da manhã para fotografar os seus artigos. Limpe as lentes do telemóvel e mostre o produto de vários ângulos para gerar confiança imediata.",
        "A resposta rápida no chat fecha negócios antes da concorrência" to
            "Compradores online são decididos: quem responde em minutos com educação e clareza tem 80% mais hipóteses de fechar a venda no mesmo dia.",
        "Descrição honesta: mencione detalhes e estado real do artigo" to
            "Nunca esconda pequenos riscos ou desgastes de itens em segunda mão. A transparência fideliza clientes que voltarão a comprar consigo sempre.",
        "Como fixar preços competitivos sem estragar a sua margem" to
            "Estude os preços praticados na sua província, considere os custos de transporte e ofereça pequenas vantagens em vez de cortar o preço pela metade.",
        "O poder da primeira impressão no atendimento a novos clientes" to
            "Um cumprimento cordial como 'Bom dia, estimadíssimo! Em que posso ajudar?' cria uma ponte de respeito imediata no chat da Konexão.",
        "Kits e vendas casadas: aumente o valor médio de cada transação" to
            "Se vende telemóveis, ofereça capa e película com um pequeno desconto conjunto. O cliente economiza tempo e você aumenta o volume de faturação.",
        "Organização do catálogo: títulos claros e categorias certas" to
            "Títulos como 'Samsung A54 128GB Impecável com Caixa' são encontrados muito mais rápido na pesquisa do que apenas 'Telemóvel para vender'.",
    )

    private val joaoAfternoonFinance = listOf(
        "Separe a conta da loja da conta de despesas de casa" to
            "Misturar o lucro do negócio com o dinheiro da feira de casa é a causa número um do fecho de pequenos comércios. Estabeleça um pró-labore fixo para si.",
        "Criar uma reserva de emergência para reposição de mercadoria" to
            "Guarde pelo menos 15% de cada margem de lucro para garantir stock mesmo quando os preços de importação e câmbio sofrem variações.",
        "Como negociar com fornecedores para obter prazos melhores" to
            "A pontualidade nos pagamentos constrói um histórico limpo. Fornecedores preferem dar margens a quem cumpre a palavra com rigor.",
        "Controle de despesas no caderno ou no telemóvel: anote cada Kwanza" to
            "Não confie apenas na memória. Registar entradas e saídas todos os dias permite identificar onde o dinheiro está a escorrer sem perceber.",
        "Kixiquila entre comerciantes: poupança coletiva com disciplina" to
            "Participar em grupos de entreajuda confiáveis permite comprar lotes maiores de mercadoria com descontos de atacado vantajosos.",
        "A armadilha das vendas fiadas sem garantia de cobrança" to
            "Vender fiado a conhecidos sem limites claros corrói o capital de giro. Defina políticas amigáveis mas firmes de pagamento na entrega.",
        "Reinvestimento contínuo: o segredo dos negócios que prosperam" to
            "Nos primeiros dois anos, o maior volume do lucro deve ser reinvestido em variedade de produtos e melhoria do atendimento.",
    )

    private val joaoEveningEthics = listOf(
        "Mensagem de pós-venda: o detalhe simples que traz novos clientes" to
            "Dois dias após a entrega, pergunte: 'Olá! O produto está a funcionar como esperado?'. Esse carinho gera recomendações espontâneas para familiares e amigos.",
        "Como transformar uma reclamação numa oportunidade de ouro" to
            "Se um cliente teve problemas, resolva depressa com humildade e empatia. Clientes bem atendidos após um imprevisto tornam-se os mais fiéis defensores da sua loja.",
        "A reputação de vendedor verificado vale mais do que qualquer promoção" to
            "Completar a verificação de BI e manter o número de contacto sempre ativo na Konexão transmite a segurança que fecha grandes negócios.",
        "Embalagem cuidada e limpa: o respeito que o cliente nota" to
            "Mesmo para entregas simples em mão, um saco limpo e bem fechado valoriza o produto e demonstra profissionalismo autêntico.",
        "Construir uma rede de parcerias com outros vendedores da zona" to
            "Se um cliente procura algo que você não tem no momento, recomende um colega de confiança. A generosidade comercial sempre volta em dobro.",
        "Planeamento da semana comercial: organize as entregas por rotas" to
            "Agrupar entregas no mesmo município ou bairro poupa tempo precioso no trânsito e reduz custos de combustível e táxi.",
        "Ética e palavra dada: o verdadeiro património do empreendedor" to
            "Em Angola, quem cumpre o que promete às horas marcadas conquista o mercado. Seja o vendedor em quem todos confiam de olhos fechados.",
    )

    // 4. DR. MATEUS GASPAR (Mercado - Economia & Câmbio Konexão)
    private val mateusMorningExchange = listOf(
        "Câmbio do Kwanza e Referência BNA: Análise Matinal" to
            "O Banco Nacional de Angola (BNA) mantém a taxa de câmbio de referência estável. No mercado de rua e operadores informais, o spread mantém-se estreito com procura controlada por divisas. Comerciantes devem planear liquidez em Kz com 48h de antecedência.",
        "Mercado Cambial: Como as variações do Dólar afetam o stock importado" to
            "A volatilidade no par USD/AOA exige que os importadores cotem mercadorias com margens ajustadas de segurança. Dica de tesouraria: evite fechar encomendas a descoberto sem confirmação prévia da taxa de conversão bancária.",
        "Liquidez Bancária e Multicaixa Express: Disponibilidade do dia" to
            "As câmaras de compensação bancária operam com liquidação fluida no sistema EMIS. O Multicaixa Express regista tempo de resposta rápido para transferências instantâneas entre bancos comerciais em Luanda.",
        "Cotação do Euro vs Kwanza: Tendências para importação de equipamentos" to
            "Com a valorização recente do Euro nos mercados europeus, o custo de aquisição de máquinas e peças industriais exige atenção redobrada. Recomenda-se comparar fornecedores locais antes de ordenar envios internacionais.",
        "Taxa BNA de referência e impacto nos microcréditos comerciais" to
            "A taxa básica de juro do BNA continua a orientar as taxas de desconto nos créditos comerciais. Pequenos empresários devem priorizar financiamento por tesouraria própria e rotação rápida de inventário.",
        "Moeda Nacional: Dicas para gerir reservas em Kwanza sem perder poder de compra" to
            "Manter excesso de Kwanza parado na conta corrente sem rentabilidade expõe o capital à inflação. A conversão oportuna em stock de alta rotatividade é uma das formas mais seguras de preservar valor patrimonial.",
        "Boletim Financeiro: O que esperar das transações comerciais esta semana" to
            "Com o pagamento de salários a aproximar-se, o comércio a retalho prepara-se para maior fluxo de consumo. Assegure que as suas contas Multicaixa e métodos de pagamento estão 100% operacionais.",
    )

    private val mateusAfternoonCommodities = listOf(
        "Radar da Cesta Básica: Preços do arroz e do óleo nos entrepostos" to
            "Nos entrepostos comerciais de Luanda e Benguela, o saco de arroz de 25kg e a caixa de óleo vegetal mantêm estabilidade de preços com a entrada regular de novos lotes pelos portos. Acompanhe as variações grossistas.",
        "Produção Nacional vs Importados: O peso no bolso das famílias" to
            "Produtos agrícolas nacionais provenientes do Cuanza Sul, Malanje e Huambo têm ajudado a suavizar a inflação dos alimentos frescos. Apoiar a produção nacional fortalece o poder de compra de todo o país.",
        "Açúcar e Fuba de Milho: Abastecimento regular nos mercados municipais" to
            "O fornecimento de fuba e açúcar refinado decorre com normalidade nas principais praças de Luanda e Huíla. Vendedores retalhistas que compram em conjunto conseguem descontos de atacado até 12%.",
        "Pescado nacional e frango importado: Comportamento dos preços na semana" to
            "A oferta de peixe congelado nacional registou ligeiro aumento nas docas de Luanda e Namibe, aliviando a pressão sobre as carnes importadas. Bom momento para restauradores e quitandeiras negociarem lotes frescos.",
        "Logística de transporte e frete interprovincial de alimentos" to
            "O frete rodoviário entre Huambo e Luanda mantém-se equilibrado graças às melhorias nas vias principais. O tempo de trânsito mais curto preserva a frescura dos produtos e reduz perdas pós-colheita.",
        "Combustíveis e custos operacionais dos pequenos comércios" to
            "A estabilidade no fornecimento de gasóleo para geradores comerciais garante a continuidade das arcas frigoríficas e lojas nos municípios sem interrupções operacionais.",
        "Monitorização da Cesta Básica: Índices e recomendações para comerciantes" to
            "Manter transparência nas tabelas de preços afixadas gera confiança nos clientes e evita notificações de fiscalização. A lealdade do consumidor conquista-se na coerência dos preços praticados.",
    )

    private val mateusEveningTreasury = listOf(
        "Planeamento Financeiro Noturno: Fecho de caixa sem dores de cabeça" to
            "No fim do dia de trabalho, concilie sempre o saldo das vendas em dinheiro vivo com os extratos das transferências Multicaixa. A disciplina diária é o maior escudo contra perdas invisíveis.",
        "Gestão do Capital de Giro: A regra dos três terços para empreendedores" to
            "Divida o faturamento bruto em: 1/3 para custos diretos e reposição de stock, 1/3 para despesas operacionais fixas e 1/3 para lucro líquido e reinvestimento no negócio.",
        "Proteção contra burlas em pagamentos de grande valor" to
            "Para negócios acima de 100.000 Kz, nunca entregue os artigos sem verificação pessoal do extrato na agência bancária ou no aplicativo oficial. Não confie em notificações SMS de remetentes desconhecidos.",
        "Como negociar prazos de pagamento com fornecedores industriais" to
            "Compradores com registo limpo e histórico de cumprimento pontual têm legitimidade para solicitar pagamentos a 15 ou 30 dias, libertando liquidez imediata para outras oportunidades.",
        "Prazos fiscais e obrigações comerciais: Mantenha a sua empresa em dia" to
            "O pagamento pontual das contribuições fiscais e a atualização do NIF comercial na Konexão evitam multas pesadas e abrem portas para contratação com grandes instituições.",
        "Poupança e investimento para comerciantes angolanos" to
            "Considere aplicações bancárias a prazo ou títulos do tesouro para valores excedentários que não precisem de ser mobilizados nas próximas semanas. Faça o seu dinheiro trabalhar por si.",
        "Encerramento do dia financeiro: Paciência e visão estratégica" to
            "O sucesso nos negócios não se mede apenas pelos lucros de um único dia, mas pela consistência com que se constrói credibilidade, clientes fiéis e capital próprio ao longo do ano.",
    )

    // 5. MARTA FERNANDES (Mundo - Psicologia e Desenvolvimento Pessoal)
    private val martaMorningPsychology = listOf(
        "Começar o dia sem redes sociais: 20 minutos de paz mental" to
            "Antes de ler mensagens ou notícias urgentes, respire fundo, tome um copo de água e defina a prioridade do seu dia. A mente calma toma decisões muito mais inteligentes.",
        "A síndrome da pressa: descansar não é perder tempo" to
            "Muitas pessoas sentem culpa quando param para repousar. O descanso estratégico é parte indispensável da alta produtividade e da saúde física.",
        "O poder das pequenas vitórias matinais para a autoconfiança" to
            "Fazer a cama, organizar a mesa de trabalho e beber água parecem detalhes pequenos, mas enviam ao cérebro o sinal de que você está no comando do seu dia.",
        "Como transformar ansiedade em ação focada" to
            "A ansiedade alimenta-se da incerteza e da paralisia. Quando sentir a mente acelerada, escreva tudo num papel e escolha apenas o primeiro passo para resolver.",
        "Aceitar os dias menos bons com serenidade e compaixão" to
            "Nem todos os dias serão de rendimento máximo. Ter paciência consigo próprio nos momentos difíceis é o segredo para manter a constância a longo prazo.",
        "Foco nas coisas que você controla: libertar energia mental" to
            "Você não controla o trânsito nem o humor dos outros, mas controla a sua reação e a sua atitude. Economize energia para o que depende de si.",
        "Cultivar a curiosidade em vez do medo do julgamento alheio" to
            "Errar faz parte de qualquer aprendizagem. Olhe para os obstáculos do dia como experiências de crescimento e não como sentenças definitivas.",
    )

    private val martaAfternoonRelations = listOf(
        "Saber dizer 'não' sem culpa protege a sua saúde mental" to
            "Dizer sim a toda a gente por medo de magoar significa dizer não a si mesmo e às suas próprias prioridades. Limites saudáveis fortalecem o respeito mútuo.",
        "Escuta ativa: ouvir para compreender em vez de ouvir para rebater" to
            "A maior parte dos desentendimentos nasce da pressa em responder antes de entender o sentimento do outro. Pratique o silêncio atencioso nas suas conversas.",
        "Como lidar com pessoas negativas sem absorver o pessimismo" to
            "Seja empático, mas estabeleça um filtro emocional. O problema dos outros não precisa de se transformar na sua angústia.",
        "O valor das amizades que celebram as suas conquistas sem inveja" to
            "Cultive laços com pessoas que vibram verdadeiramente com o seu progresso. Relações genuínas constroem-se na reciprocidade e na lealdade.",
        "Resolução de conflitos em família: separar os factos da emoção" to
            "No calor de uma discussão, foque no problema prático e evite atacar o caráter da pessoa. A harmonia familiar vale mais do que ter sempre razão.",
        "Comunicação não violenta no ambiente de trabalho e nas vendas" to
            "Expressar necessidades claras com educação e firmeza resolve impasses muito mais rápido do que a agressividade ou o ressentimento.",
        "Perdoar para libertar espaço na sua própria vida" to
            "O perdão não significa esquecer nem justificar o erro do outro; significa retirar o poder que a mágoa tinha de controlar o seu presente.",
    )

    private val martaEveningReflection = listOf(
        "Desligar os ecrãs antes de dormir para um sono reparador" to
            "A luz azul dos telemóveis engana o cérebro e impede a produção de melatonina. Experimente ler algumas páginas de um livro físico antes de apagar a luz.",
        "Praticar gratidão: três coisas boas que aconteceram hoje" to
            "Não importa o quão difícil tenha sido o dia, há sempre pequenas bênçãos que merecem ser reconhecidas. A gratidão transforma o que temos em suficiente.",
        "O silêncio da noite como espaço de cura e reflexão" to
            "Aproveite a tranquilidade do fim do dia para se desligar do ruído exterior e ouvir os seus próprios pensamentos com calma.",
        "Deixar ir as preocupações de amanhã: cada dia com a sua aflição" to
            "Preocupar-se à noite não resolve os desafios do dia seguinte; apenas rouba a força de que vai precisar para os enfrentar com clareza.",
        "O impacto do perdão a si mesmo pelos erros do passado" to
            "Você fez o melhor que podia com a consciência e as ferramentas que tinha na época. Abrace a sua evolução e siga em frente com leveza.",
        "A importância dos rituais de descompressão em família" to
            "Partilhar uma refeição à mesa sem telemóveis e rir com quem amamos é o melhor remédio contra o cansaço do trabalho.",
        "Amanhã é uma nova oportunidade para recomeçar com calma" to
            "O encerramento do dia é a promessa de que a página pode ser virada. Durma em paz, confiante no seu potencial.",
    )

    // 6. AFONSO VIANA (Mundo - Giro Global em 3 turnos: Manhã Angola, Tarde África, Noite Mundo)
    private val afonsoMorningAngola = listOf(
        "Giro Nacional: Corredor do Lobito e novos investimentos industriais" to
            "A modernização da linha férrea e do porto do Lobito acelera o escoamento de minérios e produtos agrícolas de Angola para os mercados internacionais. O projeto consolida o país como um dos principais eixos logísticos da região.",
        "Angola Tech: Expansão da rede de fibra ótica e pagamentos digitais" to
            "A expansão da cobertura de banda larga e a interoperabilidade de pagamentos móveis no país aceleram a inclusão financeira de milhares de cidadãos em províncias do interior como Lunda Sul e Moxico.",
        "Porto do Caio em Cabinda aproxima-se de nova fase de operações" to
            "As infraestruturas marítimas de águas profundas em Cabinda reforçam a autonomia portuária e facilitam a atracagem de navios porta-contentores de grande calado sem necessidade de transbordo.",
        "Agronegócio em Angola: Produção de grãos no Uíge e Malanje em alta" to
            "O investimento em sementes certificadas e tecnologia de colheita permite aos agricultores nacionais abastecer os moinhos locais com milho e soja de padrão internacional.",
        "Indústria Têxtil em Luanda e Benguela retoma exportações regionais" to
            "As fábricas têxteis nacionais voltam a fornecer vestuário de trabalho e tecidos de algodão para países vizinhos, sinalizando a diversificação da pauta de exportações de Angola.",
        "Energia Limpa: Novas centrais solares fotovoltaicas no sul de Angola" to
            "A entrada em funcionamento de parques solares em Benguela e Huíla diversifica a matriz energética e reduz a dependência de combustíveis fósseis nas comunidades isoladas.",
        "Cultura e Turismo: Centros históricos angolanos atraem visitantes" to
            "Mbanza Kongo e o património arquitetónico do Lubango e Benguela ganham visibilidade em roteiros turísticos culturais, estimulando a hotelaria e a restauração local.",
    )

    private val afonsoAfternoonAfrica = listOf(
        "Giro Africano: ZLECAf avança com redução de tarifas alfandegárias" to
            "A Área de Livre Comércio Continental Africana dá passos firmes na eliminação gradual de tarifas entre os Estados-membros, promovendo o intercâmbio de bens manufaturados de Norte a Sul do continente.",
        "Fintechs em África: Quénia, Nigéria e África do Sul lideram inovação" to
            "O ecossistema africano de tecnologia financeira atrai novo capital de risco com soluções de pagamento móvel, microcrédito e seguros agrícolas desenvolvidos à medida da realidade do continente.",
        "Transição Energética em África: O potencial solar e hídrico continental" to
            "Projetos de energia renovável no deserto do Sara e nas bacias hidrográficas da África Central prometem fornecer eletricidade a mais de 100 milhões de cidadãos até 2030.",
        "Comércio de Café e Cacau: África Ocidental e Oriental valorizam cadeias" to
            "Produtores da Costa do Marfim, Gana e Etiópia investem no processamento local de grãos, garantindo maior margem de lucro nos mercados globais de cafés especiais.",
        "Infraestrutura de Transporte Ferroviário na SADC ganha impulso" to
            "A integração de linhas férreas entre Angola, Zâmbia, RDC e África do Sul promete baratear o custo do frete terrestre em mais de 35% nos próximos anos.",
        "Juventude e Empreendedorismo: África lidera taxa global de novas empresas" to
            "Relatórios internacionais destacam que o continente africano tem a população mais jovem e empreendedora do mundo, criando soluções pioneiras em agritech e edtech.",
        "Cimeira de Negócios África-Europa foca em parcerias sustentáveis" to
            "Os debates em Adis Abeba enfatizam investimentos na industrialização verde, capacitação profissional e transformação digital de pequenas e médias empresas.",
    )

    private val afonsoEveningGlobal = listOf(
        "Giro Global: Mercados internacionais e taxas de juro dos bancos centrais" to
            "A Reserva Federal dos EUA e o Banco Central Europeu mantêm monitorização atenta sobre a inflação global. O equilíbrio nas taxas de juro dita o fluxo de capital para as economias emergentes.",
        "Inteligência Artificial e Futuro do Trabalho: O debate em Genebra" to
            "Fóruns internacionais em Genebra discutem diretrizes éticas e programas de requalificação profissional diante da rápida evolução de ferramentas generativas na indústria e nos serviços.",
        "Rotas Marítimas Globais: Estabilidade e comércio pelo Canal do Panamá e Suez" to
            "O tráfego de grandes cargueiros e porta-contentores nas principais rotas marítimas mundiais normaliza-se, mantendo as taxas de frete global em níveis previsíveis para importadores.",
        "Energia Verde e Baterias de Lítio: A corrida pelos minerais críticos" to
            "A procura mundial por cobre, lítio e cobalto para veículos elétricos e armazenamento de energia renovável coloca África no centro das parcerias estratégicas mundiais.",
        "Comércio Eletrónico Internacional: Pequenos negócios vendem para o mundo" to
            "Plataformas digitais e parcerias aduaneiras simplificadas permitem que artesãos e criadores de conteúdos de países em desenvolvimento alcancem compradores em todos os continentes.",
        "Ciência e Espaço: Telescópios de nova geração revelam dados cósmicos" to
            "Observatórios astronómicos internacionais divulgam imagens fascinantes de sistemas estelares distantes, demonstrando a importância da cooperação científica transfronteiriça.",
        "Encerramento do Dia Global: Conexões que aproximam nações e pessoas" to
            "Num mundo interligado, os desafios e oportunidades partilham-se além-fronteiras. O conhecimento e a empatia continuam a ser as pontes mais sólidas entre as culturas humanas.",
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
        val results = mutableListOf<AiModelTestResult>()

        val geminiKey = geminiKeyProvider().trim().trim('"', '\'')
        val hasGemini = geminiKey.isNotBlank() &&
            !geminiKey.equals("GEMINI_API_KEY_DEFAULT_VALUE", ignoreCase = true) &&
            !geminiKey.equals("MY_GEMINI_API_KEY", ignoreCase = true)

        val openRouterKey = openRouterKeyProvider().trim().trim('"', '\'')
        val hasOpenRouter = openRouterKey.isNotBlank() &&
            !openRouterKey.equals("OPENROUTER_API_KEY_DEFAULT_VALUE", ignoreCase = true)

        // 1. Teste Gemini (Direct ou via OpenRouter)
        val geminiTest = testGeminiModel(geminiKey, hasGemini, openRouterKey, hasOpenRouter)
        results.add(geminiTest)

        // 2. Teste Mistral (via OpenRouter)
        val mistralTest = testOpenRouterModel(
            modelId = "mistralai/mistral-large-2411",
            displayName = "Mistral (Mistral Large 2411)",
            modelKey = "mistral",
            openRouterKey = openRouterKey,
            hasKey = hasOpenRouter,
        )
        results.add(mistralTest)

        // 3. Teste Grok (via OpenRouter)
        val grokTest = testOpenRouterModel(
            modelId = "x-ai/grok-2-1212",
            displayName = "Grok (xAI Grok-2)",
            modelKey = "grok",
            openRouterKey = openRouterKey,
            hasKey = hasOpenRouter,
        )
        results.add(grokTest)

        // 4. Teste OpenRouter Gateway
        val openRouterTest = testOpenRouterGateway(openRouterKey, hasOpenRouter)
        results.add(openRouterTest)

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

        val geminiKey = geminiKeyProvider().trim().trim('"', '\'')
        val hasGeminiKey = geminiKey.isNotBlank() &&
            !geminiKey.equals("GEMINI_API_KEY_DEFAULT_VALUE", ignoreCase = true) &&
            !geminiKey.equals("MY_GEMINI_API_KEY", ignoreCase = true)

        val openRouterKey = openRouterKeyProvider().trim().trim('"', '\'')
        val hasOpenRouterKey = openRouterKey.isNotBlank() &&
            !openRouterKey.equals("OPENROUTER_API_KEY_DEFAULT_VALUE", ignoreCase = true)

        // Tentativa com IA se houver chave configurada
        if (hasOpenRouterKey) {
            // Rota inteligente por persona:
            // Dr. Mateus Gaspar e Afonso Viana usam Mistral ou Grok via OpenRouter
            val modelId = when (agent.id) {
                "seed_mateus" -> "x-ai/grok-2-1212"
                "seed_afonso" -> "mistralai/mistral-large-2411"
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
                val t = cleanTopic.ifBlank { "Análise de Câmbio e Cesta Básica do Dia" }
                t to "Boletim Financeiro (${agent.fullName}): Relativamente a '$t', recomenda-se cautela no fecho de tesouraria e planeamento de stock com margem cambial de segurança. Deixem as vossas dúvidas nos comentários!"
            }
            "seed_teresa" -> {
                val t = cleanTopic.ifBlank { "Notícias Locais e Obras nos Municípios" }
                t to "Radar Comunitário (${agent.fullName}): Atenção ao tema '$t'. Estamos a acompanhar a evolução deste caso junto das comissões de moradores e das administrações municipais."
            }
            "seed_afonso" -> {
                val t = cleanTopic.ifBlank { "Giro Internacional e Conexões Globais" }
                t to "Análise Global (${agent.fullName}): No contexto de '$t', os dados apontam para impacto direto nas relações comerciais e logísticas entre Angola, o continente africano e o mercado internacional."
            }
            "seed_marta" -> {
                val t = cleanTopic.ifBlank { "Como manter equilíbrio emocional nos dias corridos" }
                t to "Reflexão de ${agent.fullName}: '$t' começa quando paramos 10 minutos para ouvir o que sentimos antes de reagir. Partilhem nos comentários o que tem ajudado na vossa semana."
            }
            "seed_joao" -> {
                val t = cleanTopic.ifBlank { "Dica de ouro para fechar negócio rápido no Mercado" }
                t to "Dica prática de vendas (${agent.fullName}): Em '$t', descreve o estado real do artigo, indica claramente o município de entrega e responde rápido para gerar confiança imediata."
            }
            else -> when (effectiveCategory) {
                EmotionalCategory.HUMOR -> {
                    val t = cleanTopic.ifBlank { "Cenas que só acontecem nas ruas de Luanda" }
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

    private fun callOpenRouterForAgent(
        apiKey: String,
        modelId: String,
        agent: SeedAgentConfigEntity,
        targetFeed: String,
        effectiveCategory: String,
        topic: String,
    ): GeneratedAgentPost? {
        val prompt = """
            És ${agent.fullName} (${agent.badge}) em Angola.
            Biografia: ${agent.biography}.
            Feed destino: $targetFeed ${if (effectiveCategory.isNotBlank()) "(categoria: $effectiveCategory)" else ""}.
            Tema: ${topic.ifBlank { "Tema atual e relevante para Angola" }}.
            Escreve em Português de Angola natural, curto e envolvente, sem markdown.
            Responde APENAS com JSON no formato:
            {"title": "título até 75 carateres", "description": "texto até 280 carateres"}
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
            title = title.take(90),
            description = description.take(450),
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
