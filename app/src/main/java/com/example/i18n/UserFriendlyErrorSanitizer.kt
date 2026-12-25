package com.example.i18n

/**
 * Converts low-level backend, database, HTTP, RPC, or network exception messages into
 * friendly, localized (`PT`, `EN`, `FR`) messages that never reveal internal infrastructure
 * (such as Supabase, SQL, RPC, Edge Functions, table names, tokens, or raw HTTP payloads).
 */
internal object UserFriendlyErrorSanitizer {

    // Note: intentionally omit \b around parentheses so " (500)" / "HTTP 403" always match.
    private val httpCodeInParensRegex = Regex("""\(\s*[45]\d{2}\s*\)""")
    private val httpCodeLabelRegex = Regex("""(?i)\bhttp\s+[45]\d{2}\b""")

    private val technicalLeakRegex = Regex(
        pattern = "(?i)\\b(supabase|postgres|postgresql|postgrest|sql\\s+editor|sql|rpc|edge\\s*function|app_settings|force_update|translate-post|analyze-receipt-ai|get_super_admin_device_stats|set_app_force_update|filebin|okhttp|retrofit|sockettimeout|unknownhost|sslhandshake|certpath|jsonobject|jsonexception|stacktrace|bodystr|secrets\\s+do\\s+ai\\s+studio|supabase_url|supabase_anon_key|rest\\s+api|sqlstate)\\b",
    )

    private val errorPrefixRegex = Regex(
        pattern = "(?i)^(erro|falha|não foi possível|nao foi possivel|serviço.*indisponível|servico.*indisponivel|sem permissão|sem permissao|sessão inválida|sessao invalida|sessão expirada|sessao expirada|não autorizado|nao autorizado|transferências entre contas requerem|tradução indisponível|traducao indisponivel|supabase não configurado|supabase nao configurado|a função de tradução|falha na edge function|falha na análise|token de sessão|exception|illegalstateexception|ioexception)",
    )

    private val networkFailureRegex = Regex(
        pattern = "(?i)(timeout|timed out|unknownhost|unable to resolve host|failed to connect|network is unreachable|connection reset|connection refused|sslhandshake|certpath|pinning)",
    )

    private fun pick(norm: String, pt: String, en: String, fr: String): String = when (norm) {
        AppLanguage.EN -> en
        AppLanguage.FR -> fr
        else -> pt
    }

    /**
     * Checks if [raw] looks like an internal/technical error or leaks platform mechanics.
     * If so, returns a friendly message in [norm] language; otherwise returns null.
     *
     * Normal user-facing copy (notifications like "Comprovativo em Análise",
     * "Anúncio Patrocinado!", policy paragraphs, comments, etc.) is never intercepted.
     */
    fun sanitizeIfTechnical(raw: String, norm: String): String? {
        val text = raw.trim()
        if (text.isEmpty()) return null
        val lower = text.lowercase()

        // Explicit pass-through for known safe educational / UI status strings that contain
        // words like "Supabase" only when NOT formatted as an error (none left after cleanup).
        val hasHttpError = httpCodeInParensRegex.containsMatchIn(text) || httpCodeLabelRegex.containsMatchIn(text)
        val hasTechToken = technicalLeakRegex.containsMatchIn(text)
        val hasNetworkError = networkFailureRegex.containsMatchIn(text)
        val isErrorLike = hasHttpError || hasTechToken || hasNetworkError || errorPrefixRegex.containsMatchIn(text)

        // Exact user-safe business errors that don't always carry technical markers
        if ("comprovativo já foi utilizado" in lower || "já foi utilizado anteriormente" in lower) {
            return pick(
                norm,
                "Este comprovativo já foi utilizado anteriormente noutra conta!",
                "This receipt has already been used on another account!",
                "Ce reçu a déjà été utilisé sur un autre compte !",
            )
        }
        if (lower == "conversa não encontrada.") {
            return pick(norm, "Conversa não encontrada.", "Chat not found.", "Discussion introuvable.")
        }

        // Never hijack normal notifications, titles, comments, or descriptive text.
        if (!isErrorLike) return null

        // Specific friendly mappings for known error categories
        if ("supabase não configurado" in lower || "supabase nao configurado" in lower ||
            "transferências entre contas requerem" in lower || "transferencias entre contas requerem" in lower
        ) {
            return pick(
                norm,
                "Serviço temporariamente indisponível. Verifique a sua ligação à internet e tente novamente.",
                "Service is temporarily unavailable. Check your internet connection and try again.",
                "Le service est temporairement indisponible. Vérifiez votre connexion Internet et réessayez.",
            )
        }
        if ("tradução indisponível" in lower || "traducao indisponivel" in lower ||
            "translate-post" in lower || "função de tradução" in lower
        ) {
            return pick(
                norm,
                "Tradução temporariamente indisponível. Tente novamente mais tarde.",
                "Translation is temporarily unavailable. Please try again later.",
                "La traduction est temporairement indisponible. Veuillez réessayer plus tard.",
            )
        }
        if ("sem permissão" in lower || "permission denied" in lower || "unauthorized" in lower ||
            "forbidden" in lower || "(403)" in lower || "http 403" in lower
        ) {
            return pick(
                norm,
                "Não tem permissão para realizar esta ação.",
                "You do not have permission to perform this action.",
                "Vous n'avez pas l'autorisation d'effectuer cette action.",
            )
        }
        if ("sessão inválida" in lower || "sessão expirada" in lower || "token de sessão" in lower ||
            "jwt" in lower || "(401)" in lower || "http 401" in lower
        ) {
            return pick(
                norm,
                "A sua sessão expirou ou é inválida. Inicie sessão novamente.",
                "Your session has expired or is invalid. Please sign in again.",
                "Votre session a expiré ou est invalide. Veuillez vous reconnecter.",
            )
        }
        if ("ssl" in lower || "tls" in lower || "certific" in lower || "pinning" in lower) {
            return pick(
                norm,
                "Sem ligação segura ao serviço. Verifique a sua internet e tente novamente.",
                "No secure connection to the service. Check your internet and try again.",
                "Aucune connexion sécurisée au service. Vérifiez votre connexion Internet et réessayez.",
            )
        }
        if (hasNetworkError) {
            return pick(
                norm,
                "Não foi possível ligar ao serviço. Verifique a sua internet e tente novamente.",
                "Could not connect to the service. Check your internet and try again.",
                "Impossible de se connecter au service. Vérifiez votre connexion Internet et réessayez.",
            )
        }
        if ("serviço de verificação indisponível" in lower || "analisar documentos" in lower ||
            "apagar documentos" in lower || "análise de comprovativo" in lower || "analyze-receipt-ai" in lower
        ) {
            return pick(
                norm,
                "Ocorreu um problema ao verificar os seus documentos. Tente novamente mais tarde.",
                "There was a problem verifying your documents. Please try again later.",
                "Un problème est survenu lors de la vérification de vos documents. Veuillez réessayer plus tard.",
            )
        }
        if ("upload" in lower || "envio seguro do ficheiro" in lower || "carregar para o servidor" in lower ||
            "campo 'bin'" in lower || "campo 'file'" in lower || "metadados inválidos" in lower || "filebin" in lower
        ) {
            return pick(
                norm,
                "Não foi possível enviar o ficheiro neste momento. Tente novamente.",
                "Could not upload the file right now. Please try again.",
                "Impossible de téléverser le fichier pour le moment. Veuillez réessayer.",
            )
        }
        if ("código de acesso" in lower || "recuperar conta" in lower || "validar recuperação" in lower) {
            return pick(
                norm,
                "Não foi possível validar os dados de acesso agora. Confira os dados e tente novamente.",
                "Could not validate your access details right now. Check them and try again.",
                "Impossible de valider vos informations d'accès pour le moment. Vérifiez-les et réessayez.",
            )
        }
        if ("guardar pin" in lower || "pin inválido" in lower) {
            return pick(
                norm,
                "Não foi possível atualizar o seu PIN agora. Tente novamente.",
                "Could not update your PIN right now. Please try again.",
                "Impossible de mettre à jour votre PIN pour le moment. Veuillez réessayer.",
            )
        }
        if ("ativar plano" in lower || "patrocinar" in lower || "impulsionar" in lower) {
            return pick(
                norm,
                "Não foi possível concluir a ativação agora. Verifique o seu saldo e tente novamente.",
                "Could not complete activation right now. Check your balance and try again.",
                "Impossible de finaliser l'activation pour le moment. Vérifiez votre solde et réessayez.",
            )
        }
        if ("aprovar bi" in lower || "recusar bi" in lower || "atualizar bi" in lower || "comprovativo" in lower) {
            return pick(
                norm,
                "Não foi possível processar o seu pedido de verificação agora. Tente novamente mais tarde.",
                "Could not process your verification request right now. Please try again later.",
                "Impossible de traiter votre demande de vérification pour le moment. Veuillez réessayer plus tard.",
            )
        }
        if ("sincronizar" in lower || "atualizar publicação" in lower || "post social" in lower ||
            "comentário" in lower || "publicar na nuvem" in lower || "gravar procura" in lower
        ) {
            return pick(
                norm,
                "Não foi possível guardar os dados agora. Verifique a sua ligação e tente novamente.",
                "Could not save your data right now. Check your connection and try again.",
                "Impossible d'enregistrer les données pour le moment. Vérifiez votre connexion et réessayez.",
            )
        }
        if ("atualizar estado" in lower || "estado entrega" in lower || "enviar mensagem" in lower ||
            "apagar mensagem" in lower || "apagar conversa" in lower
        ) {
            return pick(
                norm,
                "Não foi possível atualizar a conversa neste momento. Tente novamente.",
                "Could not update this chat right now. Please try again.",
                "Impossible de mettre à jour cette discussion pour le moment. Veuillez réessayer.",
            )
        }
        if ("serviço indisponível" in lower || Regex("""(\(\s*50[0-4]\s*\)|http\s+50[0-4])""", RegexOption.IGNORE_CASE).containsMatchIn(text)) {
            return pick(
                norm,
                "Serviço temporariamente indisponível. Tente novamente dentro de instantes.",
                "Service is temporarily unavailable. Please try again in a moment.",
                "Le service est temporairement indisponible. Veuillez réessayer dans un instant.",
            )
        }
        if (hasHttpError || hasTechToken) {
            return pick(
                norm,
                "Não foi possível concluir a operação agora. Tente novamente dentro de instantes.",
                "We could not complete this request right now. Please try again in a moment.",
                "Nous n'avons pas pu finaliser cette action pour le moment. Veuillez réessayer dans un instant.",
            )
        }
        if (lower.startsWith("erro sql ") || lower.startsWith("erro ao ") || lower.startsWith("falha ao ") ||
            lower.startsWith("erro feed") || lower.startsWith("erro procuras") || lower.startsWith("erro notificações") ||
            lower.startsWith("erro guardar") || lower.startsWith("erro registo") || lower.startsWith("erro agente") ||
            lower.startsWith("erro comentários") || lower.startsWith("falha na edge function")
        ) {
            return pick(
                norm,
                "Não foi possível concluir a operação agora. Tente novamente dentro de instantes.",
                "We could not complete this request right now. Please try again in a moment.",
                "Nous n'avons pas pu finaliser cette action pour le moment. Veuillez réessayer dans un instant.",
            )
        }
        return null
    }
}
