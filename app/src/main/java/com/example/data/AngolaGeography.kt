package com.example.data

import java.text.Normalizer

/**
 * Divisão Político-Administrativa (DPA) oficial de Angola em vigor desde 2025 (Lei n.º 14/24):
 * 21 províncias e 326 municípios.
 */
object AngolaGeography {
    val provinces = listOf(
        "Luanda",
        "Benguela",
        "Huambo",
        "Huíla",
        "Icolo e Bengo",
        "Cabinda",
        "Cuanza Sul",
        "Cuanza Norte",
        "Bengo",
        "Bié",
        "Cuando",
        "Cubango",
        "Cunene",
        "Lunda Norte",
        "Lunda Sul",
        "Malanje",
        "Moxico",
        "Moxico Leste",
        "Namibe",
        "Uíge",
        "Zaire",
    )

    private val municipalitiesMap = mapOf(
        "Luanda" to listOf(
            "Ingombota",
            "Belas",
            "Cacuaco",
            "Camama",
            "Cazenga",
            "Hoji ya Henda",
            "Kilamba",
            "Kilamba Kiaxi",
            "Maianga",
            "Mulenvos",
            "Mussulo",
            "Rangel",
            "Samba",
            "Sambizanga",
            "Talatona",
            "Viana",
        ),
        "Icolo e Bengo" to listOf(
            "Catete",
            "Bom Jesus",
            "Cabiri",
            "Cabo Ledo",
            "Calumbo",
            "Quiçama",
            "Sequele",
        ),
        "Bengo" to listOf(
            "Dande (Caxito)",
            "Ambriz",
            "Barra do Dande",
            "Bula Atumba",
            "Muxaluando",
            "Nambuangongo",
            "Pango Aluquém",
            "Panguila",
            "Piri",
            "Quibaxe",
            "Quicunzo",
            "Úcua",
        ),
        "Benguela" to listOf(
            "Benguela",
            "Babaera",
            "Baía Farta",
            "Balombo",
            "Biópio",
            "Bocoio",
            "Bolonguera",
            "Caimbambo",
            "Canhamela",
            "Capupa",
            "Catengue",
            "Catumbela",
            "Chicuma",
            "Chila",
            "Chindumbo",
            "Chongoroi",
            "Cubal",
            "Dombe Grande",
            "Egito Praia",
            "Ganda",
            "Iambala",
            "Lobito",
            "Navegantes",
        ),
        "Bié" to listOf(
            "Cuíto",
            "Andulo",
            "Belo Horizonte",
            "Calucinga",
            "Camacupa",
            "Cambândua",
            "Catabola",
            "Chicala",
            "Chinguar",
            "Chipeta",
            "Chitembo",
            "Cuemba",
            "Cunhinga",
            "Luando",
            "Lúbia",
            "Mumbué",
            "Nharêa",
            "Ringoma",
            "Umpulo",
        ),
        "Cabinda" to listOf(
            "Cabinda",
            "Belize",
            "Buco-Zau",
            "Cacongo",
            "Liambo",
            "Massabi",
            "Miconje",
            "Necuto",
            "Ngoio",
            "Tando Zinze",
        ),
        "Cuando" to listOf(
            "Mavinga",
            "Cuito Cuanavale",
            "Dima",
            "Dirico",
            "Luengue",
            "Luiana",
            "Mucusso",
            "Rivungo",
            "Xipundo",
        ),
        "Cubango" to listOf(
            "Menongue",
            "Caiundo",
            "Calai",
            "Chinguanja",
            "Cuangar",
            "Cuchi",
            "Cutato",
            "Longa",
            "Mavengue",
            "Nancova",
            "Savate",
        ),
        "Cuanza Norte" to listOf(
            "Cazengo (Ndalatando)",
            "Aldeia Nova",
            "Ambaca",
            "Banga",
            "Bolongongo",
            "Caculo Cabaça",
            "Cambambe",
            "Cêrca",
            "Golungo Alto",
            "Lucala",
            "Luinga",
            "Massangano",
            "Ngonguembo",
            "Quiculungo",
            "Samba Caju",
            "Tango",
            "Terreiro",
        ),
        "Cuanza Sul" to listOf(
            "Sumbe",
            "Amboiva",
            "Boa Entrada",
            "Calulo",
            "Cassongue",
            "Conda",
            "Condé",
            "Ebo",
            "Gabela",
            "Gangula",
            "Gungo",
            "Lonhe",
            "Munenga",
            "Mussende",
            "Pambangala",
            "Porto Amboim",
            "Quenha",
            "Quibala",
            "Quilenda",
            "Quirimbo",
            "Quissongo",
            "Sanga",
            "Seles",
            "Waku Kungo",
        ),
        "Cunene" to listOf(
            "Cuanhama (Ondjiva)",
            "Cafima",
            "Cahama",
            "Chiéde",
            "Chissuata",
            "Chitado",
            "Curoca",
            "Cuvelai",
            "Humbe",
            "Mupa",
            "Namacunde",
            "Naulila",
            "Nehone",
            "Ombadja",
        ),
        "Huambo" to listOf(
            "Huambo",
            "Alto Hama",
            "Bailundo",
            "Bimbe",
            "Caála",
            "Catchiungo",
            "Chicala Choloanga",
            "Chilata",
            "Chinjenje",
            "Cuima",
            "Ekunha",
            "Galanga",
            "Londuimbali",
            "Longonjo",
            "Mungo",
            "Sambo",
            "Ucuma",
        ),
        "Huíla" to listOf(
            "Lubango",
            "Cacula",
            "Caconda",
            "Caluquembe",
            "Capelongo",
            "Capunda Cavilongo",
            "Chibia",
            "Chicomba",
            "Chicungo",
            "Chipindo",
            "Chituto",
            "Cuvango",
            "Dongo",
            "Galangue",
            "Gambos",
            "Hoque",
            "Humpata",
            "Jamba Mineira",
            "Matala",
            "Palanca",
            "Quilengues",
            "Quipungo",
            "Vití Vivali",
        ),
        "Lunda Norte" to listOf(
            "Dundo",
            "Cafunfo",
            "Camaxilo",
            "Cambulo",
            "Canzar",
            "Capenda Camulemba",
            "Cassanje Calucala",
            "Caungula",
            "Chitato",
            "Cuango",
            "Cuilo",
            "Lóvua",
            "Lubalo",
            "Luangue",
            "Lucapa",
            "Luremo",
            "Mussungue",
            "Xá Cassau",
            "Xá Muteba",
        ),
        "Lunda Sul" to listOf(
            "Saurimo",
            "Alto Chicapa",
            "Cacolo",
            "Cassai-Sul",
            "Cassengo",
            "Cazage",
            "Chiluage",
            "Dala",
            "Luma Cassai",
            "Muangueji",
            "Muconda",
            "Muriege",
            "Sombo",
            "Xassengue",
        ),
        "Malanje" to listOf(
            "Malanje",
            "Caculama",
            "Cacuso",
            "Cahombo",
            "Calandula",
            "Cambo Suinginge",
            "Cambundi Catembo",
            "Cangandala",
            "Capunda",
            "Cateco Cangola",
            "Cuale",
            "Cunda dya Baze",
            "Kiwaba Nzoji",
            "Luquembo",
            "Marimba",
            "Massango",
            "Mbanji ya Ngola",
            "Milando",
            "Muquixe",
            "Ngola Luiji",
            "Pungo a Ndongo",
            "Quela",
            "Quêssua",
            "Quihuhu",
            "Quirima",
            "Quitapa",
            "Xandel",
        ),
        "Moxico" to listOf(
            "Luena",
            "Alto Cuito",
            "Camanongue",
            "Cangamba",
            "Cangumbe",
            "Chiúme",
            "Léua",
            "Lucusse",
            "Lumbala Nguimbo",
            "Lutembo",
            "Lutuai",
            "Ninda",
        ),
        "Moxico Leste" to listOf(
            "Cazombo",
            "Caianda",
            "Cameia",
            "Lago Dilolo",
            "Lóvua do Zambeze",
            "Luacano",
            "Luau",
            "Macondo",
            "Nana Candundo",
        ),
        "Namibe" to listOf(
            "Moçâmedes",
            "Bibala",
            "Cacimbas",
            "Camucuio",
            "Iona",
            "Lucira",
            "Sacomar",
            "Tômbwa",
            "Virei",
        ),
        "Uíge" to listOf(
            "Uíge",
            "Alto Zaza",
            "Ambuíla",
            "Bembe",
            "Bungo",
            "Cangola",
            "Damba",
            "Dange Quitexe",
            "Lucunga",
            "Maquela do Zombo",
            "Massau",
            "Milunga",
            "Mucaba",
            "Negage",
            "Nova Esperança",
            "Nsosso",
            "Puri",
            "Quimbele",
            "Quipedro",
            "Sacandica",
            "Sanza Pombo",
            "Songo",
            "Vista Alegre",
        ),
        "Zaire" to listOf(
            "Mbanza Kongo",
            "Cuimba",
            "Lufico",
            "Luvo",
            "Nóqui",
            "Nzeto",
            "Quêlo",
            "Quindeje",
            "Serra de Canda",
            "Soyo",
            "Tomboco",
        ),
    )

    private val provincesByLengthDesc = provinces.sortedByDescending { normalizeGeo(it).length }

    fun getMunicipalities(province: String): List<String> {
        return municipalitiesMap[province] ?: when (normalizeGeo(province)) {
            "cuando cubango" -> municipalitiesMap["Cubango"] ?: listOf(province)
            else -> listOf(province)
        }
    }

    fun normalizeGeo(raw: String): String {
        val nfd = Normalizer.normalize(raw.trim().lowercase(), Normalizer.Form.NFD)
        return nfd
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace("-", " ")
            .replace("kwanza", "cuanza")
            .replace("kuando", "cuando")
            .replace("kubango", "cubango")
            .replace("kuito", "cuito")
            .replace("kwanhama", "cuanhama")
            .replace("kiwaba", "cuaba")
            .replace("cunda", "kunda")
            .replace("kunda dya", "kunda dia")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun containsWholePhrase(haystack: String, needle: String): Boolean {
        if (haystack.isBlank() || needle.isBlank()) return false
        val regex = Regex("(^|[^a-z0-9])${Regex.escape(needle)}($|[^a-z0-9])")
        return regex.containsMatchIn(haystack)
    }

    fun findProvinceForText(raw: String): String? {
        val norm = normalizeGeo(raw)
        if (norm.isBlank()) return null

        // Compatibilidade legada: antigo Cuando Cubango -> Cuando (se citar município do Cuando) ou Cubango (sede Menongue)
        if (containsWholePhrase(norm, "cuando cubango")) {
            val cuandoMuns = municipalitiesMap["Cuando"].orEmpty()
            if (cuandoMuns.any { mun -> munTokens(mun).any { containsWholePhrase(norm, it) } }) {
                return "Cuando"
            }
            return "Cubango"
        }

        // Verificar províncias compostas mais longas antes das mais curtas (ex: "Icolo e Bengo" antes de "Bengo", "Moxico Leste" antes de "Moxico")
        provincesByLengthDesc.firstOrNull { prov ->
            val pNorm = normalizeGeo(prov)
            norm == pNorm || containsWholePhrase(norm, pNorm)
        }?.let { return it }

        // Caso não cite o nome oficial da província, inferir pelo município (também mais específico primeiro)
        val sortedEntries = municipalitiesMap.entries
            .flatMap { (prov, muns) -> muns.map { prov to it } }
            .sortedByDescending { normalizeGeo(it.second).length }
        for ((prov, mun) in sortedEntries) {
            if (munTokens(mun).any { token -> containsWholePhrase(norm, token) }) {
                return prov
            }
        }
        return null
    }

    fun extractProvinceLabel(rawLocation: String, fallback: String = "Luanda"): String {
        val trimmed = rawLocation.trim()
        if (trimmed.isBlank()) return fallback
        findProvinceForText(trimmed)?.let { return it }
        val lastSegment = trimmed.substringAfterLast(',').trim()
        return lastSegment.takeIf {
            it.isNotBlank() &&
                !it.equals("AO", ignoreCase = true) &&
                !it.equals("Angola", ignoreCase = true)
        } ?: fallback
    }

    fun matchesProvince(authorLocation: String, province: String): Boolean {
        val normProv = normalizeGeo(province)
        if (normProv.isBlank() || normProv == "todas") return true
        val normLoc = normalizeGeo(authorLocation)
        if (normLoc.isBlank()) return false

        // Compatibilidade legada: anúncios antigos marcados como "Cuando Cubango"
        if (normProv in listOf("cubango", "cuando") && containsWholePhrase(normLoc, "cuando cubango")) {
            val cuandoMuns = municipalitiesMap["Cuando"].orEmpty()
            val hasCuandoMun = cuandoMuns.any { m -> munTokens(m).any { containsWholePhrase(normLoc, it) } }
            return if (normProv == "cuando") hasCuandoMun else !hasCuandoMun
        }

        // Evitar falso positivo de "Icolo e Bengo" -> "Bengo" e "Moxico Leste" -> "Moxico"
        val cleanedForOverlap = when (normProv) {
            "bengo" -> normLoc.replace("icolo e bengo", " ")
            "moxico" -> normLoc.replace("moxico leste", " ")
            else -> normLoc
        }

        if (containsWholePhrase(cleanedForOverlap, normProv)) return true

        val muns = getMunicipalities(province)
        return muns.any { mun -> munTokens(mun).any { token -> containsWholePhrase(cleanedForOverlap, token) } }
    }

    fun matchesMunicipality(authorLocation: String, municipality: String, province: String = ""): Boolean {
        val normMun = normalizeGeo(municipality)
        if (normMun.isBlank() || normMun == "todos" || normMun == "todas") return true

        val normLoc = normalizeGeo(authorLocation)
        val primaryPart = normalizeGeo(authorLocation.substringBefore(',').substringBefore('/'))
        val normProv = normalizeGeo(province)
        val targetTokens = munTokens(municipality)

        val isCapitalOverlap = normProv.isNotBlank() && (
            normProv == normMun ||
                (normProv == "luanda" && normMun in listOf("ingombota", "luanda")) ||
                (normProv == "namibe" && normMun == "mocamedes")
            )

        if (isCapitalOverlap) {
            val otherMuns = getMunicipalities(province).filter { candidate ->
                val normCandidate = normalizeGeo(candidate)
                normCandidate != normMun &&
                    !(normProv == "luanda" && normMun == "luanda" && normCandidate == "ingombota")
            }
            val belongsToOtherMun = otherMuns.any { other ->
                munTokens(other).any { t -> containsWholePhrase(primaryPart, t) }
            }
            if (belongsToOtherMun) return false

            val nonProvinceTokens = targetTokens.filter { it != normProv }
            if (nonProvinceTokens.any { containsWholePhrase(normLoc, it) }) return true
            if (normProv == "luanda" && normMun in listOf("luanda", "ingombota")) {
                return primaryPart in listOf("luanda", "ingombota", "mutamba", "kinaxixi")
            }
            if (normProv == "namibe" && normMun == "mocamedes") {
                return primaryPart in listOf("mocamedes", "namibe")
            }
            return containsWholePhrase(primaryPart, normMun)
        }

        return targetTokens.any { token -> containsWholePhrase(normLoc, token) }
    }

    private fun munTokens(municipality: String): List<String> {
        val clean = normalizeGeo(municipality)
            .replace("(", " ")
            .replace(")", " ")
            .trim()
        val base = municipality.substringBefore('(').trim()
        val inside = municipality.substringAfter('(', "").substringBefore(')').trim()
        val normBase = normalizeGeo(base)

        val aliases = buildList {
            if (normBase == "ingombota") {
                add("mutamba")
                add("kinaxixi")
            }
            if (normBase.startsWith("kilamba kiaxi")) add("kilamba kiaxi")
            if (normBase == "kilamba") add("centralidade do kilamba")
            if (normBase == "quibaxe") add("dembos")
            if (normBase == "cambambe") add("dondo")
            if (normBase == "waku kungo") add("cela")
            if (normBase == "gabela") add("amboim")
            if (normBase == "calulo") add("libolo")
            if (normBase == "dundo") add("chitato")
            if (normBase == "jamba mineira") add("jamba")
            if (normBase == "dange quitexe") add("quitexe")
            if (normBase == "mocamedes") add("namibe")
        }

        return (listOf(base, inside, clean) + aliases)
            .map { normalizeGeo(it) }
            .filter { it.length >= 3 }
            .distinct()
    }
}
