package com.example.i18n

/**
 * Translates persisted notifications, wallet transaction descriptions,
 * AI dossier summaries, biometric labels, and dynamic server/RPC errors
 * dynamically according to the active UI language (`PT`, `EN`, `FR`).
 */
internal object DynamicTranslator {

    private fun translateAreaLabel(area: String, norm: String): String = when (area.trim()) {
        "Mundo", "World", "Monde" -> when (norm) {
            AppLanguage.EN -> "World"
            AppLanguage.FR -> "Monde"
            else -> area
        }
        "Comunidade", "Community", "Communauté" -> when (norm) {
            AppLanguage.EN -> "Community"
            AppLanguage.FR -> "Communauté"
            else -> area
        }
        "Mercado", "Market", "Marché" -> when (norm) {
            AppLanguage.EN -> "Market"
            AppLanguage.FR -> "Marché"
            else -> area
        }
        else -> area
    }

    private fun translatePlanName(plan: String, norm: String): String = when (plan.trim()) {
        "Plano Diário (24 horas)" -> AppI18n.get("Plano Diário (24 horas)", norm)
        "Plano Semanal (7 dias)" -> AppI18n.get("Plano Semanal (7 dias)", norm)
        "Plano Mensal (30 dias)" -> AppI18n.get("Plano Mensal (30 dias)", norm)
        else -> AppI18n.get(plan.trim(), norm)
    }

    private fun translateDurationLabel(dur: String, norm: String): String = when (dur.trim()) {
        "12 horas" -> when (norm) {
            AppLanguage.EN -> "12 hours"
            AppLanguage.FR -> "12 heures"
            else -> dur
        }
        "1 dia" -> when (norm) {
            AppLanguage.EN -> "1 day"
            AppLanguage.FR -> "1 jour"
            else -> dur
        }
        "3 dias" -> when (norm) {
            AppLanguage.EN -> "3 days"
            AppLanguage.FR -> "3 jours"
            else -> dur
        }
        else -> dur
    }

    private fun translateScopeLabel(scope: String, norm: String): String = when (scope.trim()) {
        "Todo o Angola" -> AppI18n.get("Todo o Angola", norm)
        "Região Local" -> AppI18n.get("Região Local", norm)
        else -> AppI18n.get(scope.trim(), norm)
    }

    private fun translateRiskLevel(risk: String, norm: String): String = when (risk.trim().uppercase()) {
        "LOW", "BAIXO" -> when (norm) {
            AppLanguage.EN -> "low"
            AppLanguage.FR -> "faible"
            else -> risk
        }
        "MEDIUM", "MEDIO", "MÉDIO" -> when (norm) {
            AppLanguage.EN -> "medium"
            AppLanguage.FR -> "moyen"
            else -> risk
        }
        "HIGH", "ALTO" -> when (norm) {
            AppLanguage.EN -> "high"
            AppLanguage.FR -> "élevé"
            else -> risk
        }
        "PENDING", "PENDENTE" -> when (norm) {
            AppLanguage.EN -> "pending"
            AppLanguage.FR -> "en attente"
            else -> risk
        }
        else -> risk
    }

    fun translate(
        raw: String,
        norm: String,
        dictionary: Map<String, Pair<String, String>>,
    ): String {
        // Sanitize technical backend/SQL/HTTP errors in ALL languages (including PT)
        // so users never see internal infrastructure details.
        UserFriendlyErrorSanitizer.sanitizeIfTechnical(raw, norm)?.let { return it }

        if (norm == AppLanguage.PT || raw.isBlank()) return raw

        val exact = dictionary[raw]
        if (exact != null) {
            return if (norm == AppLanguage.EN) exact.first.ifBlank { raw } else exact.second.ifBlank { raw }
        }

        // 1. Common error / rate-limit / security patterns
        Regex("^Aguarde (\\d+) segundos.*").find(raw)?.let { m ->
            val secs = m.groupValues[1]
            return when (norm) {
                AppLanguage.EN -> "Please wait $secs seconds before trying again."
                AppLanguage.FR -> "Veuillez patienter $secs secondes avant de réessayer."
                else -> raw
            }
        }
        Regex("^Muitas ações num curto espaço de tempo\\. Aguarde (\\d+)s antes de tentar novamente\\.$").find(raw)?.let { m ->
            val secs = m.groupValues[1]
            return when (norm) {
                AppLanguage.EN -> "Too many actions in a short time. Wait ${secs}s before trying again."
                AppLanguage.FR -> "Trop d'actions en peu de temps. Veuillez patienter ${secs}s avant de réessayer."
                else -> raw
            }
        }
        Regex("^Faltam (\\d+) dia\\(s\\).*").find(raw)?.let { m ->
            val days = m.groupValues[1]
            return when (norm) {
                AppLanguage.EN -> "$days day(s) remaining before changing sensitive details."
                AppLanguage.FR -> "Il reste $days jour(s) avant de pouvoir modifier les données sensibles."
                else -> raw
            }
        }
        if (raw.contains("PIN incorreto", ignoreCase = true)) {
            return when (norm) {
                AppLanguage.EN -> "Incorrect PIN. Check your digits and try again."
                AppLanguage.FR -> "Code PIN incorrect. Vérifiez vos chiffres et réessayez."
                else -> raw
            }
        }
        if (raw.contains("Código de acesso", ignoreCase = true) && raw.contains("inválido", ignoreCase = true)) {
            return when (norm) {
                AppLanguage.EN -> "Invalid master code or phone number."
                AppLanguage.FR -> "Code master ou numéro de téléphone invalide."
                else -> raw
            }
        }

        // 2. Notification titles & messages (persisted in Room / Supabase)
        Regex("^🔎 Clientes procuram \"(.+)\"$").find(raw)?.let { m ->
            val term = m.groupValues[1]
            return when (norm) {
                AppLanguage.EN -> "🔎 Customers are looking for \"$term\""
                AppLanguage.FR -> "🔎 Des clients recherchent \"$term\""
                else -> raw
            }
        }
        Regex("^(\\d+) utilizadores procuraram \"(.+?)\"(?: em (.+?))? sem resultados\\. Tem este item para publicar\\?$").find(raw)?.let { m ->
            val count = m.groupValues[1]
            val term = m.groupValues[2]
            val prov = m.groupValues[3]
            return when (norm) {
                AppLanguage.EN -> {
                    val provPart = if (prov.isNotBlank()) " in $prov" else ""
                    "$count users searched for \"$term\"$provPart with no results. Do you have this item to publish?"
                }
                AppLanguage.FR -> {
                    val provPart = if (prov.isNotBlank()) " à $prov" else ""
                    "$count utilisateurs ont recherché \"$term\"$provPart sans résultat. Avez-vous cet article à publier ?"
                }
                else -> raw
            }
        }
        Regex("^Comprovativo enviado com bloqueio anti-reutilização \\((.+?) • Op\\. (.+?)\\)\\. Aguarda confirmação do Administrador\\.$").find(raw)?.let { m ->
            val amtRaw = m.groupValues[1]
            val opRef = m.groupValues[2]
            val amtTranslated = if (amtRaw == "valor a confirmar no Painel Admin") {
                AppI18n.get("valor a confirmar no Painel Admin", norm)
            } else {
                amtRaw
            }
            return when (norm) {
                AppLanguage.EN -> "Receipt submitted with anti-reuse lock ($amtTranslated • Op. $opRef). Awaiting Admin confirmation."
                AppLanguage.FR -> "Reçu envoyé avec verrouillage anti-réutilisation ($amtTranslated • Op. $opRef). En attente de confirmation de l'administrateur."
                else -> raw
            }
        }
        Regex("^Comprovativo enviado para o (.+?) \\((\\d+) DT\\) \\(Op\\. (.+?)\\)\\. Aguarda confirmação do Administrador\\.$").find(raw)?.let { m ->
            val plan = translatePlanName(m.groupValues[1], norm)
            val cost = m.groupValues[2]
            val opRef = m.groupValues[3]
            return when (norm) {
                AppLanguage.EN -> "Receipt submitted for $plan ($cost DT) (Op. $opRef). Awaiting Admin confirmation."
                AppLanguage.FR -> "Reçu envoyé pour $plan ($cost DT) (Op. $opRef). En attente de confirmation de l'administrateur."
                else -> raw
            }
        }
        Regex("^Foram creditados (\\d+) DT na sua Carteira Konexão \\(Op\\. (.+?)\\)\\.$").find(raw)?.let { m ->
            val amt = m.groupValues[1]
            val op = m.groupValues[2]
            return when (norm) {
                AppLanguage.EN -> "$amt DT has been credited to your Konexão Wallet (Op. $op)."
                AppLanguage.FR -> "$amt DT ont été crédités sur votre Portefeuille Konexão (Op. $op)."
                else -> raw
            }
        }
        Regex("^O seu (.+?) \\(Op\\. (.+?)\\) foi aprovado e ativado na sua conta\\.$").find(raw)?.let { m ->
            val plan = translatePlanName(m.groupValues[1], norm)
            val op = m.groupValues[2]
            return when (norm) {
                AppLanguage.EN -> "Your $plan (Op. $op) has been approved and activated on your account."
                AppLanguage.FR -> "Votre $plan (Op. $op) a été approuvé et activé sur votre compte."
                else -> raw
            }
        }
        Regex("^O seu (.+?) foi ativado usando o saldo da carteira \\(-(\\d+) DT\\)\\.$").find(raw)?.let { m ->
            val plan = translatePlanName(m.groupValues[1], norm)
            val cost = m.groupValues[2]
            return when (norm) {
                AppLanguage.EN -> "Your $plan has been activated using your wallet balance (-$cost DT)."
                AppLanguage.FR -> "Votre $plan a été activé avec le solde du portefeuille (-$cost DT)."
                else -> raw
            }
        }
        Regex("^\"(.+?)\" subiu para o topo da vitrine por (.+?) \\(-(\\d+) DT\\)\\.$").find(raw)?.let { m ->
            val title = m.groupValues[1]
            val dur = translateDurationLabel(m.groupValues[2], norm)
            val cost = m.groupValues[3]
            return when (norm) {
                AppLanguage.EN -> "\"$title\" moved to the top of the showcase for $dur (-$cost DT)."
                AppLanguage.FR -> "\"$title\" est passé en haut de la vitrine pour $dur (-$cost DT)."
                else -> raw
            }
        }
        Regex("^\"(.+?)\" ganhou destaque \\((.+?)\\) por (\\d+) dia(?:s)? \\(-(\\d+) DT\\)\\.$").find(raw)?.let { m ->
            val title = m.groupValues[1]
            val scope = translateScopeLabel(m.groupValues[2], norm)
            val days = m.groupValues[3].toIntOrNull() ?: 1
            val cost = m.groupValues[4]
            return when (norm) {
                AppLanguage.EN -> "\"$title\" got boosted ($scope) for $days ${if (days == 1) "day" else "days"} (-$cost DT)."
                AppLanguage.FR -> "\"$title\" a été boosté ($scope) pour $days ${if (days == 1) "jour" else "jours"} (-$cost DT)."
                else -> raw
            }
        }
        Regex("^\"(.+?)\" foi publicado com patrocínio de (\\d+) dia\\(s\\) \\(-(\\d+) DT\\)\\.$").find(raw)?.let { m ->
            val title = m.groupValues[1]
            val days = m.groupValues[2]
            val cost = m.groupValues[3]
            return when (norm) {
                AppLanguage.EN -> "\"$title\" was published with $days-day sponsorship (-$cost DT)."
                AppLanguage.FR -> "\"$title\" a été publié avec un parrainage de $days jour(s) (-$cost DT)."
                else -> raw
            }
        }
        Regex("^Não foi possível confirmar o patrocínio no servidor\\. O anúncio \"(.+?)\" foi publicado normalmente\\.$").find(raw)?.let { m ->
            val title = m.groupValues[1]
            return when (norm) {
                AppLanguage.EN -> "Could not confirm sponsorship on the server. The listing \"$title\" was published normally."
                AppLanguage.FR -> "Impossible de confirmer le parrainage sur le serveur. L'annonce \"$title\" a été publiée normalement."
                else -> raw
            }
        }
        Regex("^Op\\. ([^:]+): (.+)$").find(raw)?.let { m ->
            val op = m.groupValues[1]
            val reason = translate(m.groupValues[2], norm, dictionary)
            return "Op. $op: $reason"
        }
        Regex("^Os seus documentos foram confirmados pela administração! Recebeu (\\d+) DT na carteira e o selo da sua conta\\.$").find(raw)?.let { m ->
            val bonus = m.groupValues[1]
            return when (norm) {
                AppLanguage.EN -> "Your documents were approved by administration! You received $bonus DT in your wallet and your account badge."
                AppLanguage.FR -> "Vos documents ont été approuvés par l'administration ! Vous avez reçu $bonus DT dans votre portefeuille et le badge de votre compte."
                else -> raw
            }
        }
        Regex("^Motivo: (.+?)\\.+ Por favor envie novas fotos nítidas com a câmara\\.$").find(raw)?.let { m ->
            val rawReason = m.groupValues[1].trim()
            val reason = translate(rawReason, norm, dictionary).let { translated ->
                if (translated == rawReason && !rawReason.endsWith(".")) {
                    translate("$rawReason.", norm, dictionary).removeSuffix(".")
                } else {
                    translated.removeSuffix(".")
                }
            }
            return when (norm) {
                AppLanguage.EN -> "Reason: $reason. Please submit clear new photos using the camera."
                AppLanguage.FR -> "Motif : $reason. Veuillez envoyer de nouvelles photos nettes avec la caméra."
                else -> raw
            }
        }
        Regex("^O seu convite \\((.+?)\\) foi validado e (.+?) recebeu \\+(\\d+) DT na carteira!$").find(raw)?.let { m ->
            val inviter = m.groupValues[1]
            val acc = m.groupValues[2]
            val bonus = m.groupValues[3]
            return when (norm) {
                AppLanguage.EN -> "Your invite ($inviter) was validated and $acc received +$bonus DT in their wallet!"
                AppLanguage.FR -> "Votre invitation ($inviter) a été validée et $acc a reçu +$bonus DT dans son portefeuille !"
                else -> raw
            }
        }
        Regex("^Novo [Cc]omentário em \"(.+)\"$").find(raw)?.let { m ->
            val title = m.groupValues[1]
            return when (norm) {
                AppLanguage.EN -> "New Comment on \"$title\""
                AppLanguage.FR -> "Nouveau commentaire sur \"$title\""
                else -> raw
            }
        }
        Regex("^Nova [Rr]esposta em \"(.+)\"$").find(raw)?.let { m ->
            val title = m.groupValues[1]
            return when (norm) {
                AppLanguage.EN -> "New Reply on \"$title\""
                AppLanguage.FR -> "Nouvelle réponse sur \"$title\""
                else -> raw
            }
        }
        Regex("^(.+?) comentou na tua publicação: \"(.+)\"$", RegexOption.DOT_MATCHES_ALL).find(raw)?.let { m ->
            val author = m.groupValues[1]
            val text = m.groupValues[2]
            return when (norm) {
                AppLanguage.EN -> "$author commented on your post: \"$text\""
                AppLanguage.FR -> "$author a commenté votre publication : \"$text\""
                else -> raw
            }
        }
        Regex("^(.+?) comentou: \"(.+)\"$", RegexOption.DOT_MATCHES_ALL).find(raw)?.let { m ->
            val author = m.groupValues[1]
            val text = m.groupValues[2]
            return when (norm) {
                AppLanguage.EN -> "$author commented: \"$text\""
                AppLanguage.FR -> "$author a commenté : \"$text\""
                else -> raw
            }
        }
        Regex("^Nova publicação de (.+)$").find(raw)?.let { m ->
            val author = m.groupValues[1]
            return when (norm) {
                AppLanguage.EN -> "New post from $author"
                AppLanguage.FR -> "Nouvelle publication de $author"
                else -> raw
            }
        }
        Regex("^\"(.+)\" no Mercado$").find(raw)?.let { m ->
            val title = m.groupValues[1]
            return when (norm) {
                AppLanguage.EN -> "\"$title\" in Market"
                AppLanguage.FR -> "\"$title\" sur le Marché"
                else -> raw
            }
        }
        Regex("^\"(.+)\" em (Comunidade|Mundo)$").find(raw)?.let { m ->
            val title = m.groupValues[1]
            val area = translateAreaLabel(m.groupValues[2], norm)
            return when (norm) {
                AppLanguage.EN -> "\"$title\" in $area"
                AppLanguage.FR -> "\"$title\" dans $area"
                else -> raw
            }
        }
        Regex("^(.+?) também se conectou contigo\\. Já podem conversar!$").find(raw)?.let { m ->
            val peer = if (m.groupValues[1] == "Um utilizador") AppI18n.get("Um utilizador", norm) else m.groupValues[1]
            return when (norm) {
                AppLanguage.EN -> "$peer also connected with you. You can now chat!"
                AppLanguage.FR -> "$peer s'est aussi connecté(e) avec vous. Vous pouvez désormais discuter !"
                else -> raw
            }
        }
        Regex("^(.+?) também se conectou contigo\\. Já podes enviar mensagem!$").find(raw)?.let { m ->
            val peer = m.groupValues[1]
            return when (norm) {
                AppLanguage.EN -> "$peer also connected with you. You can send a message now!"
                AppLanguage.FR -> "$peer s'est aussi connecté(e) avec vous. Vous pouvez envoyer un message !"
                else -> raw
            }
        }
        Regex("^(.+?) aceitou o teu pedido de conexão\\. Já podes enviar mensagem!?$").find(raw)?.let { m ->
            val peer = m.groupValues[1]
            return when (norm) {
                AppLanguage.EN -> "$peer accepted your connection request. You can send a message now!"
                AppLanguage.FR -> "$peer a accepté votre demande de connexion. Vous pouvez envoyer un message !"
                else -> raw
            }
        }
        Regex("^(.+?) aceitou a tua conexão! Já podes enviar mensagem\\.$").find(raw)?.let { m ->
            val peer = m.groupValues[1]
            return when (norm) {
                AppLanguage.EN -> "$peer accepted your connection! You can send a message now."
                AppLanguage.FR -> "$peer a accepté votre connexion ! Vous pouvez envoyer un message."
                else -> raw
            }
        }
        Regex("^(.+?) aceitou o teu pedido de conexão\\.?$").find(raw)?.let { m ->
            val peer = m.groupValues[1]
            return when (norm) {
                AppLanguage.EN -> "$peer accepted your connection request."
                AppLanguage.FR -> "$peer a accepté votre demande de connexion."
                else -> raw
            }
        }
        Regex("^(.+?) quer conectar-se contigo\\. Aceite em Menu > Konexões > Pedidos\\.$").find(raw)?.let { m ->
            val peer = m.groupValues[1]
            return when (norm) {
                AppLanguage.EN -> "$peer wants to connect with you. Accept in Menu > Konexões > Requests."
                AppLanguage.FR -> "$peer souhaite se connecter avec vous. Acceptez dans Menu > Konexões > Demandes."
                else -> raw
            }
        }

        // 3. Wallet transaction descriptions (persisted)
        Regex("^Transferência para (.+)$").find(raw)?.let { m ->
            val rest = m.groupValues[1]
            return when (norm) {
                AppLanguage.EN -> "Transfer to $rest"
                AppLanguage.FR -> "Transfert vers $rest"
                else -> raw
            }
        }
        Regex("^Carregamento aprovado \\(Op\\. (.+?)\\)$").find(raw)?.let { m ->
            val op = m.groupValues[1]
            return when (norm) {
                AppLanguage.EN -> "Top-up approved (Op. $op)"
                AppLanguage.FR -> "Rechargement approuvé (Op. $op)"
                else -> raw
            }
        }
        Regex("^Aquisição do (.+)$").find(raw)?.let { m ->
            val plan = translatePlanName(m.groupValues[1], norm)
            return when (norm) {
                AppLanguage.EN -> "Purchase of $plan"
                AppLanguage.FR -> "Achat du $plan"
                else -> raw
            }
        }
        Regex("^Patrocínio \\((\\d+) dia(?:s)?\\): (.+)$").find(raw)?.let { m ->
            val days = m.groupValues[1].toIntOrNull() ?: 1
            val item = m.groupValues[2]
            return when (norm) {
                AppLanguage.EN -> "Sponsorship ($days ${if (days == 1) "day" else "days"}): $item"
                AppLanguage.FR -> "Parrainage ($days ${if (days == 1) "jour" else "jours"}) : $item"
                else -> raw
            }
        }
        Regex("^Patrocínio \\((.+?)\\): (.+)$").find(raw)?.let { m ->
            val dur = translateDurationLabel(m.groupValues[1], norm)
            val item = m.groupValues[2]
            return when (norm) {
                AppLanguage.EN -> "Sponsorship ($dur): $item"
                AppLanguage.FR -> "Parrainage ($dur) : $item"
                else -> raw
            }
        }
        Regex("^Impulsionar \\((.+?) • (\\d+)d\\): (.+)$").find(raw)?.let { m ->
            val scope = translateScopeLabel(m.groupValues[1], norm)
            val days = m.groupValues[2]
            val item = m.groupValues[3]
            return when (norm) {
                AppLanguage.EN -> "Boost ($scope • ${days}d): $item"
                AppLanguage.FR -> "Booster ($scope • ${days}j) : $item"
                else -> raw
            }
        }

        // 4. Receipt & BI verification AI dossier summaries (persisted)
        Regex("^(.+?)\\s+Alerta:\\s*(.+)$", RegexOption.DOT_MATCHES_ALL).find(raw)?.let { m ->
            val base = translate(m.groupValues[1].trim(), norm, dictionary)
            val alertReason = translate(m.groupValues[2].trim(), norm, dictionary)
            val alertLabel = AppI18n.get("Alerta:", norm)
            return "$base $alertLabel $alertReason"
        }
        Regex("^Recomendação IA: (Aprovar|Rejeitar|Revisão Manual) \\((.+?)\\)\\.\\s*(.*)$", RegexOption.DOT_MATCHES_ALL).find(raw)?.let { m ->
            val rec = when (m.groupValues[1]) {
                "Aprovar" -> AppI18n.get("Aprovar", norm)
                "Rejeitar" -> AppI18n.get("Rejeitar", norm)
                else -> when (norm) {
                    AppLanguage.EN -> "Manual Review"
                    AppLanguage.FR -> "Révision manuelle"
                    else -> "Revisão Manual"
                }
            }
            val conf = m.groupValues[2]
            val reasonRaw = m.groupValues[3].trim()
            val reason = if (reasonRaw.isNotBlank()) translate(reasonRaw, norm, dictionary) else ""
            val prefix = when (norm) {
                AppLanguage.EN -> "AI Recommendation: $rec ($conf)."
                AppLanguage.FR -> "Recommandation IA : $rec ($conf)."
                else -> "Recomendação IA: $rec ($conf)."
            }
            return if (reason.isNotBlank()) "$prefix $reason" else prefix
        }
        Regex("^Leitura automática \\((.+?)\\): (.+?) por (.+?); (.+?) \\(risco (.+?)\\)\\.$").find(raw)?.let { m ->
            val channel = if (m.groupValues[1] == "canal bancário") AppI18n.get("canal bancário", norm) else m.groupValues[1]
            val valStr = if (m.groupValues[2] == "valor não lido") AppI18n.get("valor não lido", norm) else m.groupValues[2]
            val payer = if (m.groupValues[3] == "pagador não identificado") AppI18n.get("pagador não identificado", norm) else m.groupValues[3]
            val dest = AppI18n.get(m.groupValues[4], norm)
            val risk = translateRiskLevel(m.groupValues[5], norm)
            return when (norm) {
                AppLanguage.EN -> "Automatic reading ($channel): $valStr by $payer; $dest (risk $risk)."
                AppLanguage.FR -> "Lecture automatique ($channel) : $valStr par $payer ; $dest (risque $risk)."
                else -> raw
            }
        }
        Regex("^Leitura automática de IA via servidor indisponível.*$").find(raw)?.let {
            return when (norm) {
                AppLanguage.EN -> "Automatic verification is temporarily unavailable — forwarded for Administrator review."
                AppLanguage.FR -> "La vérification automatique est temporairement indisponible — transmise à l'administrateur."
                else -> "Verificação automática temporariamente indisponível — encaminhado para conferência do Administrador."
            }
        }

        // 5. Chat context & attachment fallback snippets
        Regex("^(Procura|Negócio|Tema|Sobre): (.+)$").find(raw)?.let { m ->
            val label = AppI18n.get(m.groupValues[1], norm)
            return "$label: ${m.groupValues[2]}"
        }
        Regex("^Conversa com (.+)$").find(raw)?.let { m ->
            return when (norm) {
                AppLanguage.EN -> "Chat with ${m.groupValues[1]}"
                AppLanguage.FR -> "Discussion avec ${m.groupValues[1]}"
                else -> raw
            }
        }

        // 6. Friendly opaque fallback for any remaining submission wrapper errors
        Regex("^Não foi possível enviar para o servidor: (.+)$").find(raw)?.let { m ->
            val inner = translate(m.groupValues[1], norm, dictionary)
            return when (norm) {
                AppLanguage.EN -> "Could not complete submission: $inner"
                AppLanguage.FR -> "Impossible de finaliser l'envoi : $inner"
                else -> "Não foi possível concluir o envio: $inner"
            }
        }

        return raw
    }
}
