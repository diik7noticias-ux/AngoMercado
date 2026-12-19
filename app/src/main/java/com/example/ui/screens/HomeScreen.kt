package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BluetoothConnected
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FilterAltOff
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import kotlin.math.roundToInt
import com.example.data.AngolaGeography
import com.example.data.AppSettingsInfo
import com.example.data.AppVersionInfo
import com.example.data.ConnectionStatus
import com.example.data.EmotionalCategory
import com.example.data.FeedType
import com.example.data.ProductCommentEntity
import com.example.data.ProductEntity
import com.example.data.ProductRepository
import com.example.data.SellerProfileEntity
import com.example.data.SocialFeedCommentEntity
import com.example.data.SocialFeedPostEntity
import com.example.data.SponsorScope
import com.example.ui.GuestCommenterMemory
import com.example.ui.components.AuthorProfileBottomSheet
import com.example.ui.components.AuthorProfileSheetData
import com.example.ui.components.KonexaoFeedSkeletonList
import com.example.ui.components.ProductSocialCard
import com.example.ui.components.ThreadedCommentsBottomSheet
import com.example.ui.components.UnifiedSocialCard
import com.example.ui.components.inferAuthorAccountTier
import com.example.ui.components.isAuthorPresentOnline
import com.example.util.PublishAttachmentCodec
import kotlinx.coroutines.flow.Flow
import java.text.Normalizer

sealed interface UnifiedFeedItem {
    val stableKey: String
    val createdAt: Long

    data class MarketItem(val product: ProductEntity) : UnifiedFeedItem {
        override val stableKey: String get() = "market_${product.id}"
        override val createdAt: Long get() = product.createdAt
    }

    data class SocialItem(val post: SocialFeedPostEntity) : UnifiedFeedItem {
        override val stableKey: String get() = "social_${post.id}"
        override val createdAt: Long get() = post.createdAt
    }
}

object UnifiedFeedRankingHelper {
    const val CONNECTED_SPONSOR_INTERVAL = 5
    const val LOCAL_SPONSOR_INTERVAL = 3
    const val OTHER_SPONSOR_INTERVAL = 4

    internal fun matchesMarketProvince(product: ProductEntity, province: String): Boolean {
        if (province.isBlank() || province.equals("Todas", ignoreCase = true)) return false
        val originLoc = "${product.originMunicipality}, ${product.originProvince}".trim(',', ' ')
        val targetLoc = "${product.targetMunicipality}, ${product.targetProvince}".trim(',', ' ')
        return AngolaGeography.matchesProvince(originLoc, province) ||
            AngolaGeography.matchesProvince(targetLoc, province) ||
            AngolaGeography.matchesProvince(product.location, province)
    }

    internal fun matchesMarketMunicipality(product: ProductEntity, municipality: String, province: String): Boolean {
        if (municipality.isBlank() || municipality.equals("Todos", ignoreCase = true)) return false
        val originLoc = "${product.originMunicipality}, ${product.originProvince}".trim(',', ' ').ifBlank { product.location }
        val targetLoc = "${product.targetMunicipality}, ${product.targetProvince}".trim(',', ' ').ifBlank { product.location }
        return AngolaGeography.matchesMunicipality(originLoc, municipality, province) ||
            AngolaGeography.matchesMunicipality(targetLoc, municipality, province)
    }

    internal fun matchesSocialProvince(post: SocialFeedPostEntity, province: String): Boolean =
        province.isNotBlank() &&
            !province.equals("Todas", ignoreCase = true) &&
            AngolaGeography.matchesProvince(post.authorLocation, province)

    internal fun matchesSocialMunicipality(post: SocialFeedPostEntity, municipality: String, province: String): Boolean =
        municipality.isNotBlank() &&
            !municipality.equals("Todos", ignoreCase = true) &&
            AngolaGeography.matchesMunicipality(post.authorLocation, municipality, province)

    private fun isSponsorActiveAndEligible(
        item: UnifiedFeedItem,
        viewerProvince: String,
        now: Long,
    ): Boolean = when (item) {
        is UnifiedFeedItem.MarketItem -> {
            val p = item.product
            p.isSponsorActive(now) && (p.sponsorScope == SponsorScope.NATIONAL || matchesMarketProvince(p, viewerProvince))
        }
        is UnifiedFeedItem.SocialItem -> {
            val s = item.post
            s.isSponsorActive(now) && (s.sponsorScope == SponsorScope.NATIONAL || matchesSocialProvince(s, viewerProvince))
        }
    }

    private fun geoTier(
        item: UnifiedFeedItem,
        viewerProvince: String,
        viewerMunicipality: String,
    ): Int {
        val sameProv = when (item) {
            is UnifiedFeedItem.MarketItem -> matchesMarketProvince(item.product, viewerProvince)
            is UnifiedFeedItem.SocialItem -> matchesSocialProvince(item.post, viewerProvince)
        }
        val sameMun = sameProv && when (item) {
            is UnifiedFeedItem.MarketItem -> matchesMarketMunicipality(item.product, viewerMunicipality, viewerProvince)
            is UnifiedFeedItem.SocialItem -> matchesSocialMunicipality(item.post, viewerMunicipality, viewerProvince)
        }
        return when {
            sameMun -> 0
            sameProv -> 1
            else -> 2
        }
    }

    private fun isOwnOrConnected(
        item: UnifiedFeedItem,
        connectedPeerNames: Set<String>,
        ownAuthorName: String,
        ownDeviceId: String,
    ): Boolean {
        val ownNameKey = ownAuthorName.trim().lowercase()
        val ownDevKey = ownDeviceId.trim()
        return when (item) {
            is UnifiedFeedItem.MarketItem -> {
                val sellerKey = item.product.sellerName.trim().lowercase()
                (ownNameKey.isNotBlank() && sellerKey == ownNameKey) ||
                    (sellerKey.isNotBlank() && sellerKey in connectedPeerNames)
            }
            is UnifiedFeedItem.SocialItem -> {
                val authorKey = item.post.authorName.trim().lowercase()
                (ownDevKey.isNotBlank() && item.post.authorId.trim() == ownDevKey) ||
                    (ownNameKey.isNotBlank() && authorKey == ownNameKey) ||
                    (authorKey.isNotBlank() && authorKey in connectedPeerNames)
            }
        }
    }

    /**
     * Organiza o Feed Unificado respeitando:
     * 1) Conectados + publicações do próprio utilizador (mais recente -> mais antiga),
     *    intercalando 1 Patrocinado a cada 5 posts (e 1 no fecho se houver 3-4 conectados).
     * 2) Localização (mesmo município -> mesma província, mais recente -> mais antiga),
     *    intercalando 1 Patrocinado a cada 3 posts locais.
     * 3) Restante do feed / outras províncias (mais recente -> mais antiga),
     *    intercalando 1 Patrocinado a cada 4 posts.
     */
    fun rankAndInterleave(
        items: List<UnifiedFeedItem>,
        viewerProvince: String,
        viewerMunicipality: String = "",
        connectedPeerNames: Set<String> = emptySet(),
        ownAuthorName: String = "",
        ownDeviceId: String = "",
        now: Long = System.currentTimeMillis(),
    ): List<UnifiedFeedItem> {
        if (items.isEmpty()) return emptyList()

        val sponsoredRaw = mutableListOf<UnifiedFeedItem>()
        val connectedOrganic = mutableListOf<UnifiedFeedItem>()
        val localOrganic = mutableListOf<UnifiedFeedItem>()
        val otherOrganic = mutableListOf<UnifiedFeedItem>()

        items.forEach { item ->
            if (isSponsorActiveAndEligible(item, viewerProvince, now)) {
                sponsoredRaw += item
            } else if (isOwnOrConnected(item, connectedPeerNames, ownAuthorName, ownDeviceId)) {
                connectedOrganic += item
            } else if (geoTier(item, viewerProvince, viewerMunicipality) <= 1) {
                localOrganic += item
            } else {
                otherOrganic += item
            }
        }

        val sponsorQueue = ArrayDeque(
            sponsoredRaw.sortedWith(
                compareBy<UnifiedFeedItem> { geoTier(it, viewerProvince, viewerMunicipality) }
                    .thenByDescending { it.createdAt }
                    .thenBy { it.stableKey },
            ),
        )

        val sortedConnected = connectedOrganic.sortedWith(
            compareByDescending<UnifiedFeedItem> { it.createdAt }
                .thenBy { it.stableKey },
        )
        val sortedLocal = localOrganic.sortedWith(
            compareBy<UnifiedFeedItem> { geoTier(it, viewerProvince, viewerMunicipality) }
                .thenByDescending { it.createdAt }
                .thenBy { it.stableKey },
        )
        val sortedOther = otherOrganic.sortedWith(
            compareByDescending<UnifiedFeedItem> { it.createdAt }
                .thenBy { it.stableKey },
        )

        val result = ArrayList<UnifiedFeedItem>(items.size)
        fun popSponsor(): UnifiedFeedItem? = if (sponsorQueue.isNotEmpty()) sponsorQueue.removeFirst() else null

        var connectedCount = 0
        var sponsorInConnectedCount = 0
        sortedConnected.forEach { item ->
            result += item
            connectedCount++
            if (connectedCount % CONNECTED_SPONSOR_INTERVAL == 0) {
                popSponsor()?.let {
                    result += it
                    sponsorInConnectedCount++
                }
            }
        }
        if (connectedCount in 3 until CONNECTED_SPONSOR_INTERVAL && sponsorInConnectedCount == 0) {
            popSponsor()?.let { result += it }
        }

        var localCount = 0
        sortedLocal.forEach { item ->
            result += item
            localCount++
            if (localCount % LOCAL_SPONSOR_INTERVAL == 0) {
                popSponsor()?.let { result += it }
            }
        }

        var otherCount = 0
        sortedOther.forEach { item ->
            result += item
            otherCount++
            if (otherCount % OTHER_SPONSOR_INTERVAL == 0) {
                popSponsor()?.let { result += it }
            }
        }

        while (sponsorQueue.isNotEmpty()) {
            result += sponsorQueue.removeFirst()
        }

        return result
    }
}

object HomeCategoryFilter {
    const val ALL = "Visão Geral"
    const val BUSINESS = "Negócios"
    const val ELECTRONICS = "Eletrónica"
    const val FASHION = "Moda"
    const val HOME = "Casa"
    const val VEHICLES = "Veículos"
    const val SERVICES = "Serviços"
    const val HUMOR = "Humor"
    const val DEBATE = "Debate"
    const val ALERT = "Alerta"
    const val NEWS = "Notícias"
    const val MOTIVATIONS = "Motivações"
    const val RELATIONSHIPS = "Relacionamentos"

    private val COMBINING_MARKS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")

    // Nível 1 sem botão "Todos" explícito: o app abre na visão geral por padrão.
    val level1Options = listOf(
        BUSINESS,
        ELECTRONICS,
        FASHION,
        HOME,
        VEHICLES,
        SERVICES,
        HUMOR,
        DEBATE,
        ALERT,
        NEWS,
        MOTIVATIONS,
        RELATIONSHIPS,
    )

    val subcategoriesByCategory: Map<String, List<String>> = mapOf(
        BUSINESS to listOf("Eletrónica", "Moda", "Casa", "Alimentação", "Serviços", "Veículos", "Outros"),
        ELECTRONICS to listOf("Telemóveis", "Computadores", "TV & Áudio", "Acessórios"),
        FASHION to listOf("Roupa", "Calçado", "Bolsas & Relógios", "Beleza"),
        HOME to listOf("Móveis", "Eletrodomésticos", "Decoração"),
        VEHICLES to listOf("Carros", "Motas", "Peças & Acessórios"),
        SERVICES to listOf("Tecnologia", "Construção", "Transporte", "Aulas & Cursos"),
    )

    private val categoryKeywords: Map<String, List<String>> = mapOf(
        BUSINESS to listOf(
            "negocio", "negocios", "empresa", "empresas", "loja", "lojas", "comercio", "comercial",
            "empreendedor", "empreendedorismo", "venda", "vendas", "vendo", "vender", "compra", "compro",
            "promocao", "promocoes", "desconto", "oferta", "ofertas", "preco", "precos", "kwanza",
            "stock", "atacado", "retalho", "encomenda", "encomendas", "cliente", "clientes",
            "investimento", "lucro", "parceria", "fatura", "mercado", "produto", "produtos", "anuncio",
        ),
        ELECTRONICS to listOf(
            "eletronica", "eletronico", "eletronicos", "telemovel", "telemoveis", "celular", "celulares",
            "smartphone", "smartphones", "iphone", "iphones", "samsung", "xiaomi", "redmi", "tecno",
            "infinix", "huawei", "telefone", "telefones", "computador", "computadores", "laptop",
            "portatil", "portateis", "notebook", "macbook", "desktop", "pc", "pcs", "hp", "dell",
            "lenovo", "asus", "acer", "tablet", "ipad", "tv", "tvs", "televisao", "televisor",
            "smart tv", "som", "audio", "coluna", "colunas", "auscultador", "auscultadores", "fone",
            "fones", "bluetooth", "microfone", "acessorio", "acessorios", "carregador", "cabo", "cabos",
            "powerbank", "power bank", "teclado", "rato", "mouse", "ssd", "pendrive", "consola",
            "playstation", "ps4", "ps5", "xbox", "camera", "impressora", "router", "wifi", "bateria",
        ),
        FASHION to listOf(
            "moda", "modas", "roupa", "roupas", "vestuario", "camisa", "camisas", "camisola",
            "camisolas", "calca", "calcas", "vestido", "vestidos", "fato", "fatos", "casaco",
            "casacos", "blusa", "blusas", "t-shirt", "tshirt", "saia", "saias", "shorts", "jeans",
            "calcado", "sapato", "sapatos", "tenis", "sandalia", "sandalias", "chinelo", "chinelos",
            "bota", "botas", "sapatilha", "sapatilhas", "bolsa", "bolsas", "mochila", "mochilas",
            "carteira", "carteiras", "relogio", "relogios", "oculos", "mala", "malas", "perfume",
            "perfumes", "creme", "maquiagem", "maquilhagem", "cabelo", "peruca", "perucas", "tranca",
            "cosmetico", "cosmeticos", "beleza", "salao", "barbearia", "estilo", "joia", "joias",
        ),
        HOME to listOf(
            "casa", "casas", "residencia", "residencias", "residencial", "moradia", "moradias",
            "apartamento", "apartamentos", "vivenda", "vivendas", "quarto", "quartos", "anexo",
            "aluguer", "arrenda", "arrendar", "arrendamento", "renda", "imovel", "imoveis",
            "imobiliaria", "terreno", "terrenos", "quintal", "condominio", "lar", "habitacao",
            "mobilia", "mobilias", "movel", "moveis", "sofa", "sofas", "cama", "camas", "mesa",
            "mesas", "cadeira", "cadeiras", "armario", "armarios", "guarda-roupa", "colchao",
            "colchoes", "geleira", "geleiras", "frigorifico", "arca", "fogao", "microondas",
            "maquina de lavar", "ar condicionado", "ventoinha", "ventoinhas", "eletrodomestico",
            "eletrodomesticos", "decoracao", "tapete", "tapetes", "cortina", "cortinas", "quadro",
            "candeeiro", "espelho", "cozinha", "banheiro", "t2", "t3", "t4",
        ),
        VEHICLES to listOf(
            "veiculo", "veiculos", "carro", "carros", "viatura", "viaturas", "automovel", "automoveis",
            "toyota", "hyundai", "kia", "suzuki", "mercedes", "bmw", "mitsubishi", "nissan", "ford",
            "hilux", "rav4", "corolla", "elantra", "land cruiser", "prado", "suv", "pickup",
            "carrinha", "mota", "motas", "moto", "motos", "motorizada", "scooter", "yamaha", "honda",
            "triciclo", "kupapata", "bicicleta", "peca", "pecas", "pneu", "pneus", "oleo", "jante",
            "jantes", "farol", "oficina", "mecanico", "mecanica", "gasolina", "gasoleo", "combustivel",
        ),
        SERVICES to listOf(
            "servico", "servicos", "tecnologia", "manutencao", "formatacao", "reparacao", "conserto",
            "design", "site", "sites", "website", "software", "aplicativo", "cctv", "instalacao",
            "construcao", "pedreiro", "pintor", "canalizacao", "canalizador", "eletricista", "obra",
            "obras", "reforma", "transporte", "mudanca", "mudancas", "entrega", "entregas", "taxi",
            "frete", "estafeta", "aula", "aulas", "curso", "cursos", "formacao", "explicacao",
            "explicacoes", "ingles", "professor", "professora", "contabilidade", "advogado",
            "fotografia", "fotografo", "filmagem", "evento", "eventos", "buffet", "limpeza",
            "jardinagem", "consultoria",
        ),
        HUMOR to listOf(
            "humor", "piada", "piadas", "comedia", "engracado", "engracada", "meme", "memes",
            "riso", "risos", "risada", "kkk", "kkkk", "haha", "hahaha", "brincadeira", "zoeira",
            "parodia", "sarcastico", "divertido", "alegria", "rir", "sorrir", "gargalhada", "anedota",
        ),
        DEBATE to listOf(
            "debate", "debates", "opiniao", "opinioes", "discussao", "concordam", "concordas",
            "o que acham", "qual a vossa", "polemica", "reflexao", "ponto de vista", "argumento",
            "sociedade", "ideia", "ideias", "tema", "pergunta", "votacao", "enquete", "pensamento",
        ),
        ALERT to listOf(
            "alerta", "alertas", "aviso", "avisos", "cuidado", "urgente", "atencao", "burla",
            "burlas", "golpe", "fraude", "transito", "engarrafamento", "acidente", "corte de luz",
            "corte de agua", "sem energia", "sem agua", "ende", "epal", "seguranca", "perigo",
            "desaparecido", "procura-se", "perdido", "documentos perdidos", "emergencia", "inundacao",
        ),
        NEWS to listOf(
            "noticia", "noticias", "jornal", "jornalismo", "atualidade", "actualidade", "informacao",
            "comunicado", "oficial", "governo", "ministro", "economia", "inflacao", "cambio",
            "petroleo", "sonangol", "desporto", "futebol", "girabola", "palancas", "saude",
            "educacao", "tecnologia", "internacional", "ultima hora", "giro global",
        ),
        MOTIVATIONS to listOf(
            "motivacao", "motivacoes", "motivar", "inspiracao", "inspirar", "conselho", "conselhos",
            "mentor", "mentoria", "superacao", "superar", "acredita", "acreditar", "forca", "foco",
            "sucesso", "objetivo", "objectivo", "meta", "metas", "sonho", "sonhos", "vencer",
            "vitoria", "coragem", "fe", "deus", "disciplina", "persistencia", "gratidao",
            "determinacao", "nunca desistas",
        ),
        RELATIONSHIPS to listOf(
            "relacionamento", "relacionamentos", "namoro", "namorar", "namorado", "namorada",
            "casamento", "casar", "amor", "amar", "paixao", "amizade", "amigo", "amigos", "familia",
            "familias", "conhecer pessoas", "solteiro", "solteira", "procurando", "encontro",
            "companheiro", "companheira", "carinho", "respeito", "dialogo", "casal", "saudade",
        ),
    )

    private val subcategoryKeywords: Map<String, List<String>> = mapOf(
        "Alimentação" to listOf(
            "comida", "alimento", "alimentacao", "arroz", "feijao", "oleo", "farinha", "acucar",
            "fruta", "frutas", "peixe", "carne", "frango", "bolo", "bolos", "doce", "doces",
            "salgado", "salgados", "marmita", "restaurante", "sumo", "agua", "cafe", "pao",
        ),
        "Outros" to listOf("outro", "outros", "diversos", "varios", "geral"),
        "Telemóveis" to listOf(
            "telemovel", "telemoveis", "celular", "celulares", "smartphone", "iphone", "samsung",
            "xiaomi", "redmi", "tecno", "infinix", "huawei", "telefone",
        ),
        "Computadores" to listOf(
            "computador", "computadores", "laptop", "portatil", "portateis", "notebook", "macbook",
            "desktop", "pc", "pcs", "hp", "dell", "lenovo", "asus", "acer", "tablet", "ipad",
        ),
        "TV & Áudio" to listOf(
            "tv", "tvs", "televisao", "televisor", "smart tv", "som", "audio", "coluna", "colunas",
            "auscultador", "auscultadores", "fone", "fones", "bluetooth", "microfone",
        ),
        "Acessórios" to listOf(
            "acessorio", "acessorios", "carregador", "cabo", "cabos", "capa", "pelicula",
            "powerbank", "power bank", "teclado", "rato", "mouse", "ssd",
        ),
        "Roupa" to listOf(
            "roupa", "roupas", "camisa", "camisas", "camisola", "calca", "calcas", "vestido",
            "vestidos", "fato", "fatos", "casaco", "casacos", "blusa", "t-shirt", "tshirt",
            "saia", "saias", "shorts", "jeans",
        ),
        "Calçado" to listOf(
            "calcado", "sapato", "sapatos", "tenis", "sandalia", "sandalias", "chinelo", "chinelos",
            "bota", "botas", "sapatilha", "sapatilhas",
        ),
        "Bolsas & Relógios" to listOf(
            "bolsa", "bolsas", "mochila", "mochilas", "carteira", "carteiras", "relogio", "relogios",
            "oculos", "mala", "malas",
        ),
        "Beleza" to listOf("perfume", "perfumes", "creme", "maquiagem", "maquilhagem", "cabelo", "peruca", "cosmetico"),
        "Móveis" to listOf("movel", "moveis", "sofa", "sofas", "cama", "camas", "mesa", "mesas", "cadeira", "cadeiras", "armario", "colchao"),
        "Eletrodomésticos" to listOf("geleira", "frigorifico", "arca", "fogao", "microondas", "maquina de lavar", "ar condicionado", "ventoinha"),
        "Decoração" to listOf("decoracao", "tapete", "tapetes", "cortina", "cortinas", "quadro", "candeeiro", "espelho"),
        "Carros" to listOf("carro", "carros", "viatura", "toyota", "hyundai", "kia", "suzuki", "mercedes", "bmw", "hilux", "rav4", "corolla", "elantra", "suv"),
        "Motas" to listOf("mota", "motas", "moto", "motos", "motorizada", "scooter", "yamaha", "honda", "triciclo"),
        "Peças & Acessórios" to listOf("peca", "pecas", "pneu", "pneus", "bateria", "oleo", "jante", "farol"),
        "Tecnologia" to listOf("tecnologia", "manutencao", "formatacao", "reparacao", "design", "site", "sites", "software", "cctv"),
        "Construção" to listOf("construcao", "pedreiro", "pintor", "canalizacao", "eletricista", "obra", "obras", "reforma"),
        "Transporte" to listOf("transporte", "mudanca", "mudancas", "entrega", "entregas", "taxi", "frete", "aluguer"),
        "Aulas & Cursos" to listOf("aula", "aulas", "curso", "cursos", "formacao", "explicacao", "ingles", "professor"),
    )

    fun normalizeForKeywordSearch(raw: String): String {
        if (raw.isBlank()) return ""
        val decomposed = Normalizer.normalize(raw.lowercase(), Normalizer.Form.NFD)
        return COMBINING_MARKS_REGEX.replace(decomposed, "")
    }

    internal fun containsKeyword(normalizedHaystack: String, rawKeyword: String): Boolean {
        val kw = normalizeForKeywordSearch(rawKeyword).trim()
        if (kw.isEmpty() || normalizedHaystack.isEmpty()) return false
        val pattern = if (kw.length <= 4) {
            "\\b${Regex.escape(kw)}\\b"
        } else {
            "\\b${Regex.escape(kw)}"
        }
        return Regex(pattern).containsMatchIn(normalizedHaystack)
    }

    private fun buildPublicationSearchText(
        title: String,
        rawDescription: String,
        extraContentTags: String = "",
    ): String {
        val parsed = PublishAttachmentCodec.extract(rawDescription)
        val attachmentNames = parsed.attachments.joinToString(" ") { it.fileName }
        return normalizeForKeywordSearch(
            listOf(title, parsed.cleanText, attachmentNames, extraContentTags)
                .filter { it.isNotBlank() }
                .joinToString(" "),
        )
    }

    private fun matchesKeywordList(normalizedHaystack: String, keywords: List<String>): Boolean =
        keywords.any { kw -> containsKeyword(normalizedHaystack, kw) }

    fun matchesSubcategory(
        subcategory: String,
        title: String,
        rawDescription: String,
        categoryField: String = "",
    ): Boolean {
        val normSub = normalizeForKeywordSearch(subcategory).trim()
        if (normSub.isEmpty()) return true
        if (normalizeForKeywordSearch(categoryField).trim() == normSub) return true
        val haystack = buildPublicationSearchText(title, rawDescription, categoryField)
        val keywords = subcategoryKeywords[subcategory]
            ?: categoryKeywords[subcategory]
        if (!keywords.isNullOrEmpty()) {
            return matchesKeywordList(haystack, keywords)
        }
        return containsKeyword(haystack, normSub)
    }

    fun matchesMarketItem(
        product: ProductEntity,
        category: String,
        subcategory: String?,
    ): Boolean {
        if (category == ALL) {
            return subcategory.isNullOrBlank() ||
                matchesSubcategory(subcategory, product.title, product.description, product.category)
        }
        val haystack = buildPublicationSearchText(
            title = product.title,
            rawDescription = product.description,
            extraContentTags = product.category,
        )
        val baseMatches = when (category) {
            BUSINESS -> true
            ELECTRONICS, FASHION, HOME, VEHICLES, SERVICES -> {
                product.category.trim().equals(category, ignoreCase = true) ||
                    matchesKeywordList(haystack, categoryKeywords[category].orEmpty())
            }
            else -> matchesKeywordList(haystack, categoryKeywords[category].orEmpty())
        }
        if (!baseMatches) return false
        return subcategory.isNullOrBlank() ||
            matchesSubcategory(subcategory, product.title, product.description, product.category)
    }

    fun matchesSocialItem(
        post: SocialFeedPostEntity,
        category: String,
        subcategory: String?,
    ): Boolean {
        if (category == ALL) {
            return subcategory.isNullOrBlank() ||
                matchesSubcategory(subcategory, post.title, post.description)
        }
        // Pesquisa estritamente pelo conteúdo da publicação (nunca pelo nome da pessoa/autor)
        val haystack = buildPublicationSearchText(
            title = post.title,
            rawDescription = post.description,
        )
        val emotionalLower = post.emotionalCategory.trim().lowercase()
        val baseMatches = when (category) {
            HUMOR -> emotionalLower == EmotionalCategory.HUMOR ||
                matchesKeywordList(haystack, categoryKeywords[HUMOR].orEmpty())
            DEBATE -> emotionalLower == EmotionalCategory.DEBATE ||
                matchesKeywordList(haystack, categoryKeywords[DEBATE].orEmpty())
            ALERT -> emotionalLower == EmotionalCategory.ALERTA ||
                matchesKeywordList(haystack, categoryKeywords[ALERT].orEmpty())
            NEWS -> post.feedType == FeedType.MUNDO ||
                matchesKeywordList(haystack, categoryKeywords[NEWS].orEmpty())
            else -> matchesKeywordList(haystack, categoryKeywords[category].orEmpty())
        }
        if (!baseMatches) return false
        return subcategory.isNullOrBlank() ||
            matchesSubcategory(subcategory, post.title, post.description)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    products: List<ProductEntity>,
    comunidadePosts: List<SocialFeedPostEntity>,
    mundoPosts: List<SocialFeedPostEntity>,
    repository: ProductRepository,
    sellerProfile: SellerProfileEntity?,
    selectedProvince: String,
    selectedMunicipality: String,
    searchQuery: String,
    hasActiveSearchDraft: Boolean = false,
    filterResetNonce: Int = 0,
    viewerProvince: String,
    viewerMunicipality: String,
    isSearchBarOpen: Boolean,
    onCollapseSearchKeepText: () -> Unit,
    onProvinceSelected: (String) -> Unit,
    onClearAllFilters: () -> Unit,
    isInitialLoading: Boolean,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onProductClick: (String) -> Unit,
    onSocialPostClick: (SocialFeedPostEntity) -> Unit = {},
    onRecordProductView: (String) -> Unit,
    onToggleProductLike: (ProductEntity) -> Unit,
    onToggleProductFire: (ProductEntity) -> Unit,
    onReactProduct: (ProductEntity, String) -> Unit = { p, emoji ->
        if (emoji == "🔥") onToggleProductFire(p) else onToggleProductLike(p)
    },
    onRenewProduct: (ProductEntity) -> Unit,
    onObserveProductComments: (String) -> Flow<List<ProductCommentEntity>>,
    onSyncProductComments: (String) -> Unit,
    onAddProductComment: (
        productId: String,
        authorName: String,
        authorLocation: String,
        text: String,
        parentCommentId: String?,
        guestProvince: String?,
        guestMunicipality: String?,
        onResult: (Result<Unit>) -> Unit,
    ) -> Unit,
    onOpenMarketChat: (ProductEntity) -> Unit,
    onConnectSeller: (ProductEntity, (Boolean) -> Unit) -> Unit,
    onToggleSaveProduct: (ProductEntity) -> Unit,
    onEditProduct: (ProductEntity) -> Unit = {},
    onDeleteProduct: (ProductEntity) -> Unit = {},
    onSponsorProduct: (ProductEntity) -> Unit = {},
    onReportProduct: (ProductEntity) -> Unit,
    onRecordSocialView: (String) -> Unit,
    onToggleSocialLike: (SocialFeedPostEntity) -> Unit,
    onToggleSocialDislike: (SocialFeedPostEntity) -> Unit,
    onReactSocial: (SocialFeedPostEntity, String) -> Unit = { s, emoji ->
        if (emoji == "😢") onToggleSocialDislike(s) else onToggleSocialLike(s)
    },
    onObserveSocialComments: (String) -> Flow<List<SocialFeedCommentEntity>>,
    onAddSocialComment: (SocialFeedPostEntity, String, String, String, String?, (Result<Unit>) -> Unit) -> Unit,
    onOpenSocialChat: (SocialFeedPostEntity) -> Unit,
    onConnectSocialAuthor: (SocialFeedPostEntity, (Boolean) -> Unit) -> Unit,
    onUnfollowAgent: (SocialFeedPostEntity) -> Unit,
    onToggleSaveSocial: (SocialFeedPostEntity) -> Unit,
    onEditSocial: (SocialFeedPostEntity) -> Unit = {},
    onDeleteSocial: (SocialFeedPostEntity) -> Unit = {},
    onSponsorSocial: (SocialFeedPostEntity) -> Unit = {},
    onReportSocial: (SocialFeedPostEntity) -> Unit,
    onAcceptConnection: (String) -> Unit,
    onCancelConnectionRequest: (String) -> Unit,
    onDisconnectAuthor: (String) -> Unit = {},
    onGoToPublish: () -> Unit,
    guestCommenter: GuestCommenterMemory,
    deviceProvince: String?,
    onDeviceProvinceResolved: (String) -> Unit,
    onRequestDeviceProvincePermission: () -> Unit,
    savedTargetIds: Set<String>,
    connectedPeerNames: Set<String>,
    connectionStatusByPeer: Map<String, String>,
    onlineAuthorKeys: Set<String> = emptySet(),
    isOnline: Boolean = true,
    isBluetoothP2pActive: Boolean = false,
    latestAppVersion: AppVersionInfo? = null,
    appSettings: AppSettingsInfo = AppSettingsInfo(),
    onEnsureTopBarVisible: () -> Unit = {},
    onBottomBarVisibilityFractionChanged: (Float) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()
    var bottomBarMaxHeightPx by remember { mutableIntStateOf(0) }
    var bottomBarHiddenPx by remember { mutableFloatStateOf(0f) }

    var selectedCategory by remember { mutableStateOf(HomeCategoryFilter.ALL) }
    var selectedSubcategory by remember { mutableStateOf<String?>(null) }
    val activeSubcategories = remember(selectedCategory) {
        HomeCategoryFilter.subcategoriesByCategory[selectedCategory].orEmpty()
    }

    var activeCommentProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var activeContactProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var activeAuthorProduct by remember { mutableStateOf<ProductEntity?>(null) }

    var activeCommentPost by remember { mutableStateOf<SocialFeedPostEntity?>(null) }
    var activeAuthorPost by remember { mutableStateOf<SocialFeedPostEntity?>(null) }

    val allSocialPosts = remember(comunidadePosts, mundoPosts) {
        (comunidadePosts + mundoPosts).distinctBy { it.id }
    }

    val effectiveViewerProvince = remember(selectedProvince, viewerProvince, sellerProfile?.originProvince) {
        selectedProvince.takeIf { it.isNotBlank() && it != "Todas" }
            ?: sellerProfile?.originProvince?.takeIf { it.isNotBlank() }
            ?: viewerProvince.ifBlank { "Luanda" }
    }

    val effectiveViewerMunicipality = remember(
        selectedMunicipality,
        selectedProvince,
        viewerMunicipality,
        sellerProfile?.originMunicipality,
        sellerProfile?.originProvince,
    ) {
        when {
            selectedMunicipality.isNotBlank() && selectedMunicipality != "Todos" -> selectedMunicipality
            selectedProvince == "Todas" -> sellerProfile?.originMunicipality?.takeIf { it.isNotBlank() } ?: viewerMunicipality
            sellerProfile?.originProvince.equals(selectedProvince, ignoreCase = true) -> sellerProfile?.originMunicipality.orEmpty()
            else -> ""
        }
    }

    val resetHomeFiltersAndSearch: () -> Unit = {
        selectedCategory = HomeCategoryFilter.ALL
        selectedSubcategory = null
        onClearAllFilters()
    }

    LaunchedEffect(filterResetNonce) {
        if (filterResetNonce > 0) {
            selectedCategory = HomeCategoryFilter.ALL
            selectedSubcategory = null
            runCatching { listState.scrollToItem(0) }
        }
    }

    val hasAnyHomeFilter = selectedProvince != "Todas" ||
        selectedMunicipality != "Todos" ||
        searchQuery.isNotBlank() ||
        hasActiveSearchDraft ||
        selectedCategory != HomeCategoryFilter.ALL ||
        selectedSubcategory != null

    val unifiedItems = remember(
        products,
        allSocialPosts,
        selectedProvince,
        selectedMunicipality,
        selectedCategory,
        selectedSubcategory,
        searchQuery,
        effectiveViewerProvince,
        effectiveViewerMunicipality,
        connectedPeerNames,
        sellerProfile?.name,
        sellerProfile?.deviceId,
    ) {
        val now = System.currentTimeMillis()
        val queryNeedle = searchQuery.trim().lowercase()

        val marketItems = products
            .asSequence()
            .filter { !it.isExpired(now) }
            .filter { product ->
                HomeCategoryFilter.matchesMarketItem(product, selectedCategory, selectedSubcategory)
            }
            .filter { product ->
                val isNationalSponsor = product.isSponsorActive(now) && product.sponsorScope == SponsorScope.NATIONAL
                val matchesProv = selectedProvince == "Todas" ||
                    isNationalSponsor ||
                    UnifiedFeedRankingHelper.matchesMarketProvince(product, selectedProvince)
                val matchesMun = selectedMunicipality == "Todos" || isNationalSponsor || run {
                    val munCtx = if (selectedProvince == "Todas") "" else selectedProvince
                    val originLoc = "${product.originMunicipality}, ${product.originProvince}".trim(',', ' ')
                    val targetLoc = "${product.targetMunicipality}, ${product.targetProvince}".trim(',', ' ')
                    AngolaGeography.matchesMunicipality(originLoc, selectedMunicipality, munCtx) ||
                        AngolaGeography.matchesMunicipality(targetLoc, selectedMunicipality, munCtx)
                }
                val matchesQuery = queryNeedle.isEmpty() ||
                    product.title.lowercase().contains(queryNeedle) ||
                    product.description.lowercase().contains(queryNeedle) ||
                    product.sellerName.lowercase().contains(queryNeedle) ||
                    product.category.lowercase().contains(queryNeedle) ||
                    product.originProvince.lowercase().contains(queryNeedle) ||
                    product.originMunicipality.lowercase().contains(queryNeedle)
                matchesProv && matchesMun && matchesQuery
            }
            .map { UnifiedFeedItem.MarketItem(it) }
            .toList()

        val socialItems = allSocialPosts
            .asSequence()
            .filter { !it.isExpired(now) }
            .filter { post ->
                HomeCategoryFilter.matchesSocialItem(post, selectedCategory, selectedSubcategory)
            }
            .filter { post ->
                val isNationalSponsor = post.isSponsorActive(now) && post.sponsorScope == SponsorScope.NATIONAL
                val matchesProv = selectedProvince == "Todas" ||
                    isNationalSponsor ||
                    UnifiedFeedRankingHelper.matchesSocialProvince(post, selectedProvince) ||
                    (post.isSeed && selectedMunicipality == "Todos") ||
                    (selectedCategory == HomeCategoryFilter.NEWS && post.feedType == FeedType.MUNDO)
                val matchesMun = selectedMunicipality == "Todos" ||
                    isNationalSponsor ||
                    AngolaGeography.matchesMunicipality(
                        post.authorLocation,
                        selectedMunicipality,
                        if (selectedProvince == "Todas") "" else selectedProvince,
                    )
                val matchesQuery = queryNeedle.isEmpty() ||
                    post.title.lowercase().contains(queryNeedle) ||
                    post.description.lowercase().contains(queryNeedle) ||
                    post.authorName.lowercase().contains(queryNeedle) ||
                    post.authorLocation.lowercase().contains(queryNeedle)
                matchesProv && matchesMun && matchesQuery
            }
            .map { UnifiedFeedItem.SocialItem(it) }
            .toList()

        UnifiedFeedRankingHelper.rankAndInterleave(
            items = marketItems + socialItems,
            viewerProvince = effectiveViewerProvince,
            viewerMunicipality = effectiveViewerMunicipality,
            connectedPeerNames = connectedPeerNames,
            ownAuthorName = sellerProfile?.name.orEmpty(),
            ownDeviceId = sellerProfile?.deviceId.orEmpty(),
            now = now,
        )
    }

    var isCategoryRowVisible by remember { mutableStateOf(true) }
    var categoryScrollAccumPx by remember { mutableFloatStateOf(0f) }

    val bottomBarNestedScroll = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (bottomBarMaxHeightPx > 0 && consumed.y != 0f) {
                    val maxH = bottomBarMaxHeightPx.toFloat()
                    // Ao rolar para baixo no feed (consumed.y < 0): barra inferior esconde (hiddenPx -> maxH).
                    // Ao rolar para cima no feed (consumed.y > 0): barra inferior aparece (hiddenPx -> 0f).
                    bottomBarHiddenPx = (bottomBarHiddenPx - consumed.y).coerceIn(0f, maxH)
                }
                if (consumed.y != 0f) {
                    val sameDirection = (categoryScrollAccumPx >= 0f && consumed.y >= 0f) ||
                        (categoryScrollAccumPx <= 0f && consumed.y <= 0f)
                    categoryScrollAccumPx = if (sameDirection) {
                        categoryScrollAccumPx + consumed.y
                    } else {
                        consumed.y
                    }
                    if (categoryScrollAccumPx < -28f) {
                        isCategoryRowVisible = false
                    } else if (categoryScrollAccumPx > 18f) {
                        isCategoryRowVisible = true
                    }
                }
                return Offset.Zero
            }
        }
    }

    val bottomBarVisibleFraction = if (bottomBarMaxHeightPx > 0) {
        (1f - (bottomBarHiddenPx / bottomBarMaxHeightPx.toFloat())).coerceIn(0f, 1f)
    } else {
        1f
    }

    LaunchedEffect(bottomBarVisibleFraction) {
        onBottomBarVisibilityFractionChanged(bottomBarVisibleFraction)
    }

    LaunchedEffect(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset) {
        if (listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 24) {
            isCategoryRowVisible = true
            categoryScrollAccumPx = 0f
        }
    }

    LaunchedEffect(listState.isScrollInProgress) {
        if (!listState.isScrollInProgress && bottomBarMaxHeightPx > 0) {
            val maxH = bottomBarMaxHeightPx.toFloat()
            val current = bottomBarHiddenPx.coerceIn(0f, maxH)
            if (current > 0f && current < maxH) {
                val target = if (current >= maxH * 0.5f) maxH else 0f
                animate(
                    initialValue = current,
                    targetValue = target,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                ) { value, _ ->
                    bottomBarHiddenPx = value
                }
            }
        }
    }

    LaunchedEffect(unifiedItems.isEmpty(), hasAnyHomeFilter) {
        if (unifiedItems.isEmpty()) {
            onEnsureTopBarVisible()
            bottomBarHiddenPx = 0f
            isCategoryRowVisible = true
            categoryScrollAccumPx = 0f
        } else if (hasAnyHomeFilter && !isCategoryRowVisible) {
            isCategoryRowVisible = true
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Barra de filtros hierárquicos: esconde suavemente ao rolar para baixo e reaparece ao rolar para cima/topo
        AnimatedVisibility(
            visible = isCategoryRowVisible || isSearchBarOpen,
            enter = fadeIn() + expandVertically(expandFrom = Alignment.Top),
            exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Top),
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_fixed_filters_header"),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    LazyRow(
                        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.testTag("home_category_level1_row"),
                    ) {
                    if (hasAnyHomeFilter) {
                        item(key = "home_clear_filters_chip") {
                            FilterChip(
                                selected = true,
                                onClick = resetHomeFiltersAndSearch,
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.FilterAltOff,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                label = {
                                    Text(
                                        text = "Limpar filtro",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                        ),
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.onErrorContainer,
                                ),
                                modifier = Modifier.testTag("home_clear_filters_chip"),
                            )
                        }
                    }
                    items(HomeCategoryFilter.level1Options, key = { it }) { category ->
                        val selected = selectedCategory == category
                        FilterChip(
                            selected = selected,
                            onClick = {
                                if (selected) {
                                    selectedCategory = HomeCategoryFilter.ALL
                                    selectedSubcategory = null
                                } else {
                                    selectedCategory = category
                                    selectedSubcategory = null
                                }
                            },
                            label = {
                                Text(
                                    text = category,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                            modifier = Modifier.testTag("home_category_chip_$category"),
                        )
                    }
                }

                AnimatedVisibility(
                    visible = activeSubcategories.isNotEmpty(),
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    LazyRow(
                        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 0.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.testTag("home_category_level2_row"),
                    ) {
                        items(activeSubcategories, key = { "${selectedCategory}_$it" }) { sub ->
                            val subSelected = selectedSubcategory == sub
                            FilterChip(
                                selected = subSelected,
                                onClick = {
                                    selectedSubcategory = if (subSelected) null else sub
                                },
                                label = {
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (subSelected) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                                modifier = Modifier.testTag("home_subcategory_chip_$sub"),
                            )
                        }
                    }
                }

                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                )
            }
        }
        }

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .nestedScroll(bottomBarNestedScroll)
                .pointerInput(isSearchBarOpen) {
                    if (isSearchBarOpen) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            keyboardController?.hide()
                            onCollapseSearchKeepText()
                        }
                    }
                }
                .testTag("home_pull_refresh"),
        ) {
            if (isInitialLoading || isRefreshing) {
                KonexaoFeedSkeletonList(
                    showMediaPlaceholder = true,
                    testTag = "home_shimmer_skeleton",
                    modifier = Modifier.fillMaxSize(),
                )
            } else if (unifiedItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.widthIn(max = 380.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(68.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(34.dp),
                                )
                            }
                        }
                        Text(
                            text = "Sem publicações para estes filtros",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = if (searchQuery.isNotBlank()) {
                                "Não encontrámos resultados para \"$searchQuery\". Experimente limpar os filtros ou publicar agora."
                            } else {
                                "Experimente mudar a província ou categoria, ou seja o primeiro a partilhar na Konexão!"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (hasAnyHomeFilter) {
                                OutlinedButton(
                                    onClick = resetHomeFiltersAndSearch,
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Text("Limpar filtros")
                                }
                            }
                            Button(
                                onClick = onGoToPublish,
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(Icons.Outlined.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Publicar")
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("home_unified_feed"),
                ) {
                    items(unifiedItems, key = { it.stableKey }) { item ->
                        when (item) {
                            is UnifiedFeedItem.MarketItem -> {
                                val product = item.product
                                val isOwner = remember(sellerProfile, product.sellerContact, product.sellerName) {
                                    sellerProfile != null && (
                                        (sellerProfile.contact.isNotBlank() && sellerProfile.contact == product.sellerContact) ||
                                            (sellerProfile.name.isNotBlank() && sellerProfile.name.equals(product.sellerName, ignoreCase = true))
                                        )
                                }
                                val isAuthorOnline = isAuthorPresentOnline(
                                    onlineAuthorKeys = onlineAuthorKeys,
                                    authorName = product.sellerName,
                                    authorContact = product.sellerContact,
                                    isSeed = false,
                                    isSelf = isOwner,
                                    isLocalDeviceOnline = isOnline,
                                )
                                ProductSocialCard(
                                    product = product,
                                    repository = repository,
                                    isOwner = isOwner,
                                    isSaved = product.id in savedTargetIds,
                                    isAuthorOnline = isAuthorOnline,
                                    currentInviteCode = sellerProfile?.accountNumber.orEmpty(),
                                    onClick = null,
                                    onAuthorClick = {
                                        onRecordProductView(product.id)
                                        activeAuthorProduct = product
                                    },
                                    onToggleLike = { onToggleProductLike(product) },
                                    onToggleFire = { onToggleProductFire(product) },
                                    onSelectReaction = { emoji -> onReactProduct(product, emoji) },
                                    onOpenComments = {
                                        onRecordProductView(product.id)
                                        activeCommentProduct = product
                                    },
                                    onOpenContact = {
                                        onRecordProductView(product.id)
                                        activeContactProduct = product
                                    },
                                    onRenewProduct = { onRenewProduct(product) },
                                    onToggleSave = { onToggleSaveProduct(product) },
                                    onEditProduct = { onEditProduct(product) },
                                    onDeleteProduct = { onDeleteProduct(product) },
                                    onSponsorProduct = { onSponsorProduct(product) },
                                    onReportProduct = { onReportProduct(product) },
                                )
                            }

                            is UnifiedFeedItem.SocialItem -> {
                                val post = item.post
                                val isOwner = !post.isSeed && sellerProfile != null && (
                                    (post.authorId.isNotBlank() && post.authorId == sellerProfile.deviceId) ||
                                        (sellerProfile.name.isNotBlank() && sellerProfile.name.equals(post.authorName, ignoreCase = true))
                                    )
                                val isAuthorOnline = isAuthorPresentOnline(
                                    onlineAuthorKeys = onlineAuthorKeys,
                                    authorDeviceId = post.authorId,
                                    authorName = post.authorName,
                                    isSeed = post.isSeed,
                                    isSelf = isOwner,
                                    isLocalDeviceOnline = isOnline,
                                )
                                UnifiedSocialCard(
                                    post = post,
                                    repository = repository,
                                    isSaved = post.id in savedTargetIds,
                                    isOwner = isOwner,
                                    isAuthorOnline = isAuthorOnline,
                                    currentInviteCode = sellerProfile?.accountNumber.orEmpty(),
                                    onAuthorClick = {
                                        onRecordSocialView(post.id)
                                        activeAuthorPost = post
                                    },
                                    onToggleLike = { onToggleSocialLike(post) },
                                    onToggleDislike = { onToggleSocialDislike(post) },
                                    onSelectReaction = { emoji -> onReactSocial(post, emoji) },
                                    onOpenComments = {
                                        onRecordSocialView(post.id)
                                        activeCommentPost = post
                                    },
                                    onToggleSave = { onToggleSaveSocial(post) },
                                    onEditPost = { onEditSocial(post) },
                                    onDeletePost = { onDeleteSocial(post) },
                                    onSponsorPost = { onSponsorSocial(post) },
                                    onReportPost = { onReportSocial(post) },
                                    onOpenDetails = null,
                                )
                            }
                        }
                    }
                }
            }
        }

        KonexaoStatusBar(
            isOnline = isOnline,
            isBluetoothP2pActive = isBluetoothP2pActive,
            latestAppVersion = latestAppVersion,
            appSettings = appSettings,
            onPublishClick = onGoToPublish,
            hiddenOffsetPx = bottomBarHiddenPx,
            onHeightMeasured = { measuredPx ->
                if (measuredPx > 0 && bottomBarMaxHeightPx != measuredPx) {
                    bottomBarMaxHeightPx = measuredPx
                    bottomBarHiddenPx = bottomBarHiddenPx.coerceIn(0f, measuredPx.toFloat())
                }
            },
        )
    }

    // Modal de comentários de Produto
    activeCommentProduct?.let { selectedProd ->
        val product = products.firstOrNull { it.id == selectedProd.id } ?: selectedProd
        LaunchedEffect(product.id) {
            onSyncProductComments(product.id)
        }
        val commentsFlow = remember(product.id) { onObserveProductComments(product.id) }
        val comments by commentsFlow.collectAsStateWithLifecycle(initialValue = emptyList())

        ThreadedCommentsBottomSheet(
            product = product,
            comments = comments,
            sellerProfile = sellerProfile,
            guestCommenter = guestCommenter,
            deviceProvince = deviceProvince,
            onDeviceProvinceResolved = onDeviceProvinceResolved,
            onRequestDeviceProvincePermission = onRequestDeviceProvincePermission,
            onDismiss = { activeCommentProduct = null },
            onAddComment = { authorName, authorLocation, text, parentCommentId, guestProv, guestMun, onResult ->
                onAddProductComment(
                    product.id,
                    authorName,
                    authorLocation,
                    text,
                    parentCommentId,
                    guestProv,
                    guestMun,
                    onResult,
                )
            },
        )
    }

    // Diálogo Contactar (Ligar / WhatsApp / Conversar)
    activeContactProduct?.let { product ->
        HomeContactOwnerDialog(
            product = product,
            isLoggedIn = sellerProfile != null,
            onStartInternalChat = {
                activeContactProduct = null
                resetHomeFiltersAndSearch()
                onOpenMarketChat(product)
            },
            onDismiss = { activeContactProduct = null },
        )
    }

    // Perfil do Autor (Produto)
    activeAuthorProduct?.let { product ->
        val authorPosts = remember(products, product.sellerName) {
            products.filter { it.sellerName.equals(product.sellerName, ignoreCase = true) }
        }
        val totalViews = remember(authorPosts) { authorPosts.sumOf { it.viewsCount } }
        val totalReactions = remember(authorPosts) { authorPosts.sumOf { it.likesCount + it.firesCount } }
        val peerKey = product.sellerName.trim().lowercase()
        val connStatus = connectionStatusByPeer[peerKey]
            ?: if (peerKey in connectedPeerNames) ConnectionStatus.ACCEPTED else null
        val isConnected = connStatus == ConnectionStatus.ACCEPTED
        val isSelf = sellerProfile != null && (
            (sellerProfile.contact.isNotBlank() && sellerProfile.contact == product.sellerContact) ||
                (sellerProfile.name.isNotBlank() && sellerProfile.name.equals(product.sellerName, ignoreCase = true))
            )
        val initialTier = inferAuthorAccountTier(
            badge = when {
                product.isStoreAuthor() && product.sellerVerified -> "Empresa Verificada"
                product.isStoreAuthor() -> "Loja Oficial"
                product.sellerVerified -> "Verificado"
                else -> "Básico"
            },
            isVerified = product.sellerVerified,
            remoteProfile = if (isSelf) sellerProfile else null,
        )
        AuthorProfileBottomSheet(
            author = AuthorProfileSheetData(
                name = product.sellerName.ifBlank { "Vendedor Konexão" },
                location = "${product.originMunicipality}, ${product.originProvince}",
                badge = if (product.isStoreAuthor()) "Loja Oficial" else "Membro",
                avatarPath = product.sellerAvatarPath,
                accountTier = initialTier,
                isVerified = product.sellerVerified,
                companyNif = if (isSelf) sellerProfile?.companyNif.orEmpty() else "",
                bio = if (isSelf) sellerProfile?.bio.orEmpty() else "",
                maritalStatus = if (isSelf) sellerProfile?.maritalStatus.orEmpty() else "",
                sourceArea = "Negócios",
                lookupContact = product.sellerContact,
                postsCount = authorPosts.size.coerceAtLeast(1),
                totalViews = totalViews,
                totalReactions = totalReactions,
                connectionsCount = if (isSelf) {
                    maxOf(product.authorConnectionsCount, sellerProfile?.connectionsCount ?: 0)
                } else {
                    product.authorConnectionsCount
                },
                isConnected = isConnected,
                connectionStatus = connStatus,
                isOnline = isAuthorPresentOnline(
                    onlineAuthorKeys = onlineAuthorKeys,
                    authorName = product.sellerName,
                    authorContact = product.sellerContact,
                    isSeed = false,
                    isSelf = isSelf,
                    isLocalDeviceOnline = isOnline,
                ),
                isSelf = isSelf,
                onConnect = { onDone -> onConnectSeller(product, onDone) },
                onAcceptIncoming = { onAcceptConnection(product.sellerName) },
                onCancelRequest = { onCancelConnectionRequest(product.sellerName) },
                onDisconnect = { onDisconnectAuthor(product.sellerName) },
                onStartChat = {
                    activeAuthorProduct = null
                    resetHomeFiltersAndSearch()
                    onOpenMarketChat(product)
                },
            ),
            repository = repository,
            onDismiss = { activeAuthorProduct = null },
        )
    }

    // Modal de comentários de Post Social
    activeCommentPost?.let { selected ->
        val currentPost = allSocialPosts.firstOrNull { it.id == selected.id } ?: selected
        val comments by onObserveSocialComments(currentPost.id).collectAsStateWithLifecycle(initialValue = emptyList())
        SocialPostCommentsSheet(
            post = currentPost,
            comments = comments,
            sellerProfile = sellerProfile,
            guestCommenter = guestCommenter,
            deviceProvince = deviceProvince,
            onDeviceProvinceResolved = onDeviceProvinceResolved,
            onRequestDeviceProvincePermission = onRequestDeviceProvincePermission,
            onDismiss = { activeCommentPost = null },
            onSendComment = { authorName, authorLocation, text, parentCommentId, onResult ->
                onAddSocialComment(
                    currentPost,
                    authorName,
                    authorLocation,
                    text,
                    parentCommentId,
                    onResult,
                )
            },
        )
    }

    // Perfil do Autor (Post Social)
    activeAuthorPost?.let { post ->
        val authorPosts = remember(allSocialPosts, post.authorName) {
            allSocialPosts.filter { it.authorName.equals(post.authorName, ignoreCase = true) }
        }
        val totalViews = remember(authorPosts) { authorPosts.sumOf { it.viewsCount } }
        val totalReactions = remember(authorPosts) { authorPosts.sumOf { it.likesCount + it.dislikesCount } }
        val peerKey = post.authorName.trim().lowercase()
        val isConnected = peerKey in connectedPeerNames
        val connStatus = connectionStatusByPeer[peerKey]
            ?: if (isConnected) ConnectionStatus.ACCEPTED else null
        val isSelf = !post.isSeed && sellerProfile != null && (
            (post.authorId.isNotBlank() && post.authorId == sellerProfile.deviceId) ||
                (sellerProfile.name.isNotBlank() && sellerProfile.name.equals(post.authorName, ignoreCase = true))
            )
        val isVerifiedBadge = post.authorBadge.contains("Verificad", ignoreCase = true)
        val initialTier = inferAuthorAccountTier(
            badge = post.authorBadge.ifBlank { if (post.isStoreAuthor()) "Loja Oficial" else "Membro" },
            isVerified = isVerifiedBadge,
            isSeed = post.isSeed,
            remoteProfile = if (isSelf) sellerProfile else null,
        )
        AuthorProfileBottomSheet(
            author = AuthorProfileSheetData(
                name = post.authorName,
                location = post.authorLocation,
                badge = if (post.isSeed && post.authorBadge.isNotBlank()) post.authorBadge else if (post.isStoreAuthor()) "Loja Oficial" else "Membro",
                avatarPath = post.authorAvatar,
                accountTier = initialTier,
                isVerified = isVerifiedBadge,
                companyNif = if (isSelf) sellerProfile?.companyNif.orEmpty() else "",
                bio = if (isSelf) sellerProfile?.bio.orEmpty() else "",
                maritalStatus = if (isSelf) sellerProfile?.maritalStatus.orEmpty() else "",
                sourceArea = "Konexão",
                lookupDeviceId = post.authorId,
                lookupContact = if (isSelf) sellerProfile?.contact.orEmpty() else "",
                postsCount = authorPosts.size.coerceAtLeast(1),
                totalViews = totalViews,
                totalReactions = totalReactions,
                connectionsCount = if (isSelf) {
                    maxOf(post.authorConnectionsCount, sellerProfile?.connectionsCount ?: 0)
                } else {
                    post.authorConnectionsCount
                },
                isConnected = isConnected,
                connectionStatus = connStatus,
                isOnline = isAuthorPresentOnline(
                    onlineAuthorKeys = onlineAuthorKeys,
                    authorDeviceId = post.authorId,
                    authorName = post.authorName,
                    authorContact = if (isSelf) sellerProfile?.contact.orEmpty() else "",
                    isSeed = post.isSeed,
                    isSelf = isSelf,
                    isLocalDeviceOnline = isOnline,
                ),
                isSeed = post.isSeed,
                isSelf = isSelf,
                onConnect = { onDone -> onConnectSocialAuthor(post, onDone) },
                onAcceptIncoming = { onAcceptConnection(post.authorName) },
                onCancelRequest = { onCancelConnectionRequest(post.authorName) },
                onDisconnect = { onDisconnectAuthor(post.authorName) },
                onUnfollowAgent = { onUnfollowAgent(post) },
                onStartChat = {
                    activeAuthorPost = null
                    resetHomeFiltersAndSearch()
                    onOpenSocialChat(post)
                },
            ),
            repository = repository,
            onDismiss = { activeAuthorPost = null },
        )
    }
}

@Composable
private fun HomeContactOwnerDialog(
    product: ProductEntity,
    isLoggedIn: Boolean,
    onStartInternalChat: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val whatsappContact = product.sellerContact.trim()
    val callContact = product.alternativeContact.trim().ifBlank { whatsappContact }
    val waDigitsRaw = whatsappContact.filter { it.isDigit() }
    val waInternational = if (waDigitsRaw.startsWith("244")) {
        waDigitsRaw
    } else if (waDigitsRaw.length == 9) {
        "244$waDigitsRaw"
    } else {
        waDigitsRaw
    }
    val callDigits = callContact.filter { it.isDigit() || it == '+' }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(50.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Phone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
        },
        title = {
            Text(
                text = "Contactar Anunciante",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = product.sellerName.ifBlank { "Anunciante Konexão" },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    text = "Local: ${product.originMunicipality}, ${product.originProvince} (Angola)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (whatsappContact.isNotBlank()) {
                    Text(
                        text = "WhatsApp: $whatsappContact",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFF1B8E3E),
                    )
                }
                if (product.alternativeContact.isNotBlank()) {
                    Text(
                        text = "Chamadas: ${product.alternativeContact}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onStartInternalChat,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("contact_dialog_chat_button"),
                ) {
                    Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (isLoggedIn) {
                            "Conversar na Konexão"
                        } else {
                            "Conversar na Konexão (requer conta)"
                        },
                    )
                }
                if (waInternational.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            val waUrl = "https://wa.me/$waInternational?text=${Uri.encode("Olá! Vi \"${product.title}\" na Konexão e gostaria de mais informações.")}"
                            val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse(waUrl))
                            runCatching {
                                context.startActivity(waIntent)
                            }.onFailure {
                                Toast.makeText(context, "WhatsApp não instalado no aparelho.", Toast.LENGTH_SHORT).show()
                            }
                            onDismiss()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("contact_dialog_whatsapp_button"),
                    ) {
                        Text("Abrir WhatsApp")
                    }
                }
                if (callDigits.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$callDigits"))
                            context.startActivity(dialIntent)
                            onDismiss()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("contact_dialog_call_button"),
                    ) {
                        Icon(Icons.Outlined.Phone, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Ligar Agora")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Fechar")
            }
        },
    )
}

@Composable
private fun KonexaoStatusBar(
    isOnline: Boolean,
    isBluetoothP2pActive: Boolean = false,
    latestAppVersion: AppVersionInfo?,
    appSettings: AppSettingsInfo = AppSettingsInfo(),
    onPublishClick: () -> Unit,
    hiddenOffsetPx: Float = 0f,
    onHeightMeasured: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isDark = isSystemInDarkTheme()
    val isForceUpdate = appSettings.forceUpdate
    val hasVersionUpdate = latestAppVersion != null && latestAppVersion.versionCode > BuildConfig.VERSION_CODE
    val hasUpdate = isForceUpdate || hasVersionUpdate
    val okGreen = if (isDark) Color(0xFF4ADE80) else Color(0xFF16A34A)
    val offlineRed = Color(0xFFEF4444)

    Surface(
        tonalElevation = 2.dp,
        shadowElevation = 4.dp,
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds()
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                onHeightMeasured(placeable.height)
                val clampedOffset = hiddenOffsetPx.coerceIn(0f, placeable.height.toFloat())
                val visibleHeight = (placeable.height - clampedOffset).roundToInt().coerceAtLeast(0)
                layout(placeable.width, visibleHeight) {
                    placeable.placeRelative(0, 0)
                }
            }
            .testTag("konexao_status_bar"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Esquerda: Botão verde "🚀 Atualizar Nova Versão" (force_update) ou "🚀 Nova Versão" ou "Versão atualizada"
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (hasUpdate) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFF16A34A),
                            contentColor = Color.White,
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    val candidateUrl = if (isForceUpdate) {
                                        appSettings.downloadUrl
                                    } else {
                                        latestAppVersion?.downloadUrl
                                    }
                                    val targetUrl = candidateUrl
                                        ?.takeIf { it.startsWith("http://") || it.startsWith("https://") }
                                        ?: "https://bit.ly/KonexaoOficial"
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)))
                                    }.onFailure {
                                        Toast.makeText(
                                            context,
                                            "Não foi possível abrir o link de atualização.",
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    }
                                }
                                .testTag("status_bar_update_button"),
                        ) {
                            Text(
                                text = if (isForceUpdate) "🚀 Atualizar Nova Versão" else "🚀 Nova Versão",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    } else {
                        Text(
                            text = "Versão atualizada",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = okGreen,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("status_bar_up_to_date"),
                        )
                    }
                }

                // Centro: Botão compacto de destaque "Publicar" com ícone "+"
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onPublishClick)
                        .testTag("status_bar_publish_button"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Publicar",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Publicar",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimary,
                            maxLines = 1,
                        )
                    }
                }

                // Direita: espaço livre equilibrado para o botão Globo no canto inferior direito
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}
