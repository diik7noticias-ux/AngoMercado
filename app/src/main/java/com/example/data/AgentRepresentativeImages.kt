package com.example.data

object AgentRepresentativeImages {

    data class ContentImageResult(
        val images: List<String>,
        val source: String,
        val categoryLabel: String,
    )

    fun resolveForContent(
        agentId: String,
        title: String,
        description: String,
        rawCategory: String = "",
        seedIndex: Int = 0,
    ): ContentImageResult {
        val text = "$title $description".lowercase()

        // 1. Iluminação pública / LED / Energia / Eletricidade / ENDE
        val baseResult = when {
            text.contains("iluminação") || text.contains("led") || text.contains("lâmpada") ||
                text.contains("21 de janeiro") || text.contains("ende") || text.contains("energia") ||
                text.contains("transformador") || text.contains("tensão") || text.contains("poste") ->
                ContentImageResult(
                    images = listOf(
                        "https://images.unsplash.com/photo-1519501025264-65ba15a82390?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1509391365360-2e959784a276?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1517649763962-0c623266ddc0?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1524661135-423995f22d0b?w=800&auto=format&fit=crop&q=80",
                    ),
                    source = "Gabinete Provincial de Infraestruturas de Luanda & ENDE",
                    categoryLabel = "Energia & Obras",
                )

            // 2. Estradas / Obras viárias / Samba / Serra da Leba / Asfalto / Trânsito
            text.contains("estrada") || text.contains("samba") || text.contains("serra da leba") ||
                text.contains("obras") || text.contains("repavimentação") || text.contains("asfalto") ||
                text.contains("corimba") || text.contains("troço") || text.contains("rocha pinto") ->
                ContentImageResult(
                    images = listOf(
                        "https://images.unsplash.com/photo-1545459720-aac8509eb02c?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1506521781263-d8422e82f27a?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1581094288338-2314dddb7ece?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1569336415962-a4bd9f69cd83?w=800&auto=format&fit=crop&q=80",
                    ),
                    source = "Instituto Nacional de Estradas de Angola (INEA)",
                    categoryLabel = "Vias & Trânsito",
                )

            // 3. Água potável / EPAL / Chafariz / Viana / Abastecimento
            text.contains("água") || text.contains("epal") || text.contains("chafariz") ||
                text.contains("abastecimento") || text.contains("cisterna") || text.contains("torneira") ->
                ContentImageResult(
                    images = listOf(
                        "https://images.unsplash.com/photo-1548839140-29a749e1bc4e?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1516937941344-00b4e0337589?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1581092160607-ee22621dd758?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1488521787991-ed7bbaae773c?w=800&auto=format&fit=crop&q=80",
                    ),
                    source = "Empresa Pública de Águas de Luanda (EPAL)",
                    categoryLabel = "Água & Saneamento",
                )

            // 4. Limpeza comunitária / Cacuaco / Ambiente / Resíduos
            text.contains("limpeza") || text.contains("resíduos") || text.contains("cacuaco") ||
                text.contains("lixo") || text.contains("orla marítima") || text.contains("valas") ->
                ContentImageResult(
                    images = listOf(
                        "https://images.unsplash.com/photo-1532996122724-e3c354a0b15b?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1618477461853-cf6ed80faba5?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1595278069441-2cf29f8005a4?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1542601906990-b4d3fb778b09?w=800&auto=format&fit=crop&q=80",
                    ),
                    source = "Administração Municipal de Cacuaco & Agência de Resíduos",
                    categoryLabel = "Comunidade & Ambiente",
                )

            // 5. Formação profissional / Cazenga / Cursos / Capacitação
            text.contains("formação") || text.contains("cazenga") || text.contains("cursos") ||
                text.contains("corte e costura") || text.contains("eletricidade") || text.contains("capacitar") ->
                ContentImageResult(
                    images = listOf(
                        "https://images.unsplash.com/photo-1581092335397-9583fe92d232?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1531482615713-2afd69097998?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1524178232363-1fb2b075b655?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1523240795612-9a054b0db644?w=800&auto=format&fit=crop&q=80",
                    ),
                    source = "INEFOP & Centro Comunitário do Cazenga",
                    categoryLabel = "Educação & Cursos",
                )

            // 6. Hortícolas / Agricultura / Kilamba / Feira da Batata / Café do Cuanza Sul
            text.contains("hortícola") || text.contains("feira") || text.contains("kilamba") ||
                text.contains("batata") || text.contains("milho") || text.contains("café") ||
                text.contains("planalto") || text.contains("safra") || text.contains("produtores") ->
                ContentImageResult(
                    images = listOf(
                        "https://images.unsplash.com/photo-1488459716781-31db52582fe9?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1542838132-92c53300491e?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1500937386664-56d1dfef3854?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1514432324607-a09d9b4aefdd?w=800&auto=format&fit=crop&q=80",
                    ),
                    source = "Cooperativas Agrícolas & Ministério da Agricultura",
                    categoryLabel = "Agricultura & Feiras",
                )

            // 7. Porto do Lobito / Porto do Caio / Logística / Marítimo
            text.contains("porto") || text.contains("lobito") || text.contains("corredor") ||
                text.contains("caio") || text.contains("contentores") || text.contains("navios") ||
                text.contains("alfândega") || text.contains("cabinda") ->
                ContentImageResult(
                    images = listOf(
                        "https://images.unsplash.com/photo-1586528116311-ad8dd3c8310d?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1559136555-9303baea8ebd?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1474487548417-781cb71495f3?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1553413077-190dd305871c?w=800&auto=format&fit=crop&q=80",
                    ),
                    source = "Administração Portuária do Lobito & Caminho de Ferro",
                    categoryLabel = "Logística & Comércio",
                )

            // 8. Saúde / Hospital / Farmácia / Vacina
            text.contains("hospital") || text.contains("saúde") || text.contains("médico") ||
                text.contains("camas") || text.contains("farmácia") || text.contains("consulta") ||
                text.contains("vacina") || text.contains("epidemiológico") ->
                ContentImageResult(
                    images = listOf(
                        "https://images.unsplash.com/photo-1586773860418-d37222d8fce3?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1587854692152-cbe660dbde88?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1576091160399-112ba8d25d1d?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1516549655169-df83a0774514?w=800&auto=format&fit=crop&q=80",
                    ),
                    source = "Ministério da Saúde de Angola (MINSA)",
                    categoryLabel = "Saúde & Cuidados",
                )

            // 9. Marta Fernandes - Conselhos Matrimoniais / Casamento / Relações / Família
            agentId == "seed_marta" && (text.contains("casamento") || text.contains("casal") ||
                text.contains("família") || text.contains("conflito") || text.contains("discussão") ||
                text.contains("não") || text.contains("escuta") || text.contains("perdoar") ||
                text.contains("perdão") || text.contains("diálogo") || text.contains("atrito") ||
                text.contains("parceiro") || text.contains("jantar") || text.contains("filhos") ||
                text.contains("amizade") || text.contains("relaç")) ->
                ContentImageResult(
                    images = listOf(
                        "https://images.unsplash.com/photo-1516589178581-6cd7833ae3b2?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1529156069898-49953e39b3ac?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1511895426328-dc8714191300?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1515934751635-c81c6bc9a2d8?w=800&auto=format&fit=crop&q=80",
                    ),
                    source = "Dra. Marta Fernandes • Centro de Terapia e Família",
                    categoryLabel = "Conselho Matrimonial",
                )

            // 10. Marta Fernandes - Psicologia / Paz Mental / Gratidão / Ansiedade / Sono / Disciplina
            agentId == "seed_marta" ->
                ContentImageResult(
                    images = listOf(
                        "https://images.unsplash.com/photo-1506126613408-eca07ce68773?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1544717305-2782549b5136?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1499750310107-5fef28a66643?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1470246973918-29a93221c455?w=800&auto=format&fit=crop&q=80",
                    ),
                    source = "Dra. Marta Fernandes • Sociedade Angolana de Psicologia",
                    categoryLabel = "Psicologia & Bem-Estar",
                )

            // 11. Dr. Mateus Gaspar - Economia / Câmbio / BNA / Dólar / Euro / Inflação
            agentId == "seed_mateus" ->
                ContentImageResult(
                    images = listOf(
                        "https://images.unsplash.com/photo-1611974789855-9c2a0a7236a3?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1590283603385-17ffb3a7f29f?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1559526324-4b87b5e36e44?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1454165804606-c3d57bc86b40?w=800&auto=format&fit=crop&q=80",
                    ),
                    source = "Banco Nacional de Angola (BNA) & Reuters Finance",
                    categoryLabel = "Economia & Câmbio",
                )

            // 12. João Baptista - Vendas / Negócios / Comércio / Multicaixa
            agentId == "seed_joao" ->
                ContentImageResult(
                    images = listOf(
                        "https://images.unsplash.com/photo-1556742049-0a67d553c2a5?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1556742044-3c52d6e88c62?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1507679799987-c73779587ccf?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1553413077-190dd305871c?w=800&auto=format&fit=crop&q=80",
                    ),
                    source = "Associação Comercial de Luanda & EMIS Multicaixa",
                    categoryLabel = "Vendas & Negócios",
                )

            // 13. Carlos Mendes - Candongueiro / Trânsito / Humor / Luanda
            agentId == "seed_carlos" ->
                ContentImageResult(
                    images = listOf(
                        "https://images.unsplash.com/photo-1517649763962-0c623266ddc0?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1543269865-cbf427effbad?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1519501025264-65ba15a82390?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1506521781263-d8422e82f27a?w=800&auto=format&fit=crop&q=80",
                    ),
                    source = "Crónica Urbana • Carlos Mendes (Comunidade Luandense)",
                    categoryLabel = if (rawCategory == EmotionalCategory.HUMOR) "Humor & Cultura" else "Debate Urbano",
                )

            // 14. Afonso Viana - Giro Global / Mundo / Tecnologia
            agentId == "seed_afonso" ->
                ContentImageResult(
                    images = listOf(
                        "https://images.unsplash.com/photo-1451187580459-43490279c0fa?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1504711434969-e33886168f5c?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1526374965328-7f61d4dc18c5?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1518770660439-4636190af475?w=800&auto=format&fit=crop&q=80",
                    ),
                    source = "Giro Global • Reuters & União Africana",
                    categoryLabel = "Giro Global",
                )

            else -> {
                val fallbackSets = listOf(
                    listOf(
                        "https://images.unsplash.com/photo-1577495508048-b635879837f1?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1488521787991-ed7bbaae773c?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1531206715517-5c0ba140b2b8?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1517486808906-6ca8b3f04846?w=800&auto=format&fit=crop&q=80",
                    ),
                    listOf(
                        "https://images.unsplash.com/photo-1519501025264-65ba15a82390?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1506521781263-d8422e82f27a?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1542601906990-b4d3fb778b09?w=800&auto=format&fit=crop&q=80",
                        "https://images.unsplash.com/photo-1524661135-423995f22d0b?w=800&auto=format&fit=crop&q=80",
                    ),
                )
                ContentImageResult(
                    images = fallbackSets[seedIndex.coerceAtLeast(0) % fallbackSets.size],
                    source = "Agência Noticiosa & Konexão Angola",
                    categoryLabel = "Informação Comunitária",
                )
            }
        }

        val imgs = baseResult.images
        if (imgs.size <= 1) return baseResult
        val offset = seedIndex.coerceAtLeast(0) % imgs.size
        val rotated = if (offset == 0) imgs else imgs.drop(offset) + imgs.take(offset)
        return baseResult.copy(images = rotated)
    }

    fun getImages(agentId: String): List<String> =
        resolveForContent(agentId, "", "", "").images

    fun getSource(agentId: String): String =
        resolveForContent(agentId, "", "", "").source
}
