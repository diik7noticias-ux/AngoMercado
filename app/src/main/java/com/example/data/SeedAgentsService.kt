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
            autoReplyEnabled = false,
            confidenceThreshold = 0.72f,
            postsCount = 9,
            repliesCount = 0,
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
            autoReplyEnabled = false,
            confidenceThreshold = 0.75f,
            postsCount = 9,
            repliesCount = 0,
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
            postsCount = 9,
            repliesCount = 0,
        ),
    )

    fun initialSeedFeedPosts(now: Long = System.currentTimeMillis()): List<SocialFeedPostEntity> =
        generateDailyAgentPosts(now)

    fun initialSeedComments(now: Long = System.currentTimeMillis()): List<SocialFeedCommentEntity> =
        emptyList()

    /**
     * Algoritmo determinístico, ultrarrápido e sem custos de API:
     * Publica 3 vezes por dia (Manhã 08h, Tarde 13h, Noite 19h) para cada agente temático.
     * Cobre o dia atual (conforme a hora atual) e os últimos 2 dias com rotação rica de temas angolanos.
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

    private fun buildSlotPosts(
        year: Int,
        dayOfYear: Int,
        slot: Int,
        timestamp: Long,
    ): List<SocialFeedPostEntity> {
        val posts = mutableListOf<SocialFeedPostEntity>()

        // 1. Carlos Mendes (Comunidade)
        val (carlosCat, carlosArticle) = when (slot) {
            1 -> EmotionalCategory.HUMOR to carlosMorningHumor[(dayOfYear + slot) % carlosMorningHumor.size]
            2 -> EmotionalCategory.DEBATE to carlosAfternoonDebate[(dayOfYear + slot) % carlosAfternoonDebate.size]
            else -> EmotionalCategory.ALERTA to carlosEveningAlert[(dayOfYear + slot) % carlosEveningAlert.size]
        }
        val carlosLikes = 18 + ((dayOfYear * 7 + slot * 11) % 25)
        val carlosViews = 65 + ((dayOfYear * 13 + slot * 17) % 120)
        posts.add(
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
                createdAt = timestamp,
            ),
        )

        // 2. Marta Fernandes (Mundo - Reflexões e Psicologia)
        val martaArticle = when (slot) {
            1 -> martaMorningPsychology[(dayOfYear + slot) % martaMorningPsychology.size]
            2 -> martaAfternoonRelations[(dayOfYear + slot) % martaAfternoonRelations.size]
            else -> martaEveningReflection[(dayOfYear + slot) % martaEveningReflection.size]
        }
        val martaLikes = 22 + ((dayOfYear * 9 + slot * 13) % 28)
        val martaViews = 80 + ((dayOfYear * 17 + slot * 19) % 140)
        posts.add(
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
                createdAt = timestamp,
            ),
        )

        // 3. João Baptista (Mercado & Mentoria de Negócios)
        val joaoArticle = when (slot) {
            1 -> joaoMorningSales[(dayOfYear + slot) % joaoMorningSales.size]
            2 -> joaoAfternoonFinance[(dayOfYear + slot) % joaoAfternoonFinance.size]
            else -> joaoEveningEthics[(dayOfYear + slot) % joaoEveningEthics.size]
        }
        val joaoLikes = 15 + ((dayOfYear * 5 + slot * 7) % 22)
        val joaoViews = 55 + ((dayOfYear * 11 + slot * 15) % 110)
        posts.add(
            SocialFeedPostEntity(
                id = "seed_daily_joao_${year}_d${dayOfYear}_s${slot}",
                feedType = FeedType.COMUNIDADE,
                emotionalCategory = EmotionalCategory.DEBATE,
                title = joaoArticle.first,
                description = joaoArticle.second,
                authorId = "seed_joao",
                authorName = "João Baptista",
                authorLocation = when (slot) {
                    1 -> "Huambo, Centro"
                    2 -> "Lubango, Huíla"
                    else -> "Viana, Luanda"
                },
                authorBadge = "Mentor de Vendas",
                isSeed = true,
                likesCount = joaoLikes,
                commentsCount = 0,
                viewsCount = joaoViews,
                createdAt = timestamp,
            ),
        )

        return posts
    }

    // --- REPOSITÓRIO EDITORIAL RICO DE ARTIGOS ANGOLANOS ---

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
