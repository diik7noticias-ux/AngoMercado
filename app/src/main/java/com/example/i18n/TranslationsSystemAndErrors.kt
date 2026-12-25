package com.example.i18n

internal val translationsSystemAndErrors: Map<String, Pair<String, String>> = mapOf(
    // Formatação temporal / FormatUtils / Countdown
    "Agora" to ("Just now" to "À l'instant"),
    "hoje %s" to ("today %s" to "aujourd'hui %s"),
    "ontem %s" to ("yesterday %s" to "hier %s"),
    "Hoje" to ("Today" to "Aujourd'hui"),
    "Esta Semana" to ("This Week" to "Cette semaine"),
    "Este Mês" to ("This Month" to "Ce mois-ci"),
    "Hoje às %s" to ("Today at %s" to "Aujourd'hui à %s"),
    "Ontem às %s" to ("Yesterday at %s" to "Hier à %s"),

    // Biometria
    "Disponível neste dispositivo (Impressão digital / Rosto / PIN do aparelho)" to (
        "Available on this device (Fingerprint / Face / Device PIN)" to
            "Disponible sur cet appareil (Empreinte / Visage / PIN de l'appareil)"
        ),
    "Nenhuma biometria ou bloqueio de ecrã configurado nas Definições do Android." to (
        "No biometrics or screen lock configured in Android Settings." to
            "Aucune biométrie ni verrouillage d'écran configuré dans les paramètres Android."
        ),
    "Sensor biométrico temporariamente indisponível." to (
        "Biometric sensor temporarily unavailable." to
            "Capteur biométrique temporairement indisponible."
        ),
    "Autenticação biométrica indisponível neste dispositivo." to (
        "Biometric authentication unavailable on this device." to
            "Authentification biométrique indisponible sur cet appareil."
        ),
    "Não foi possível iniciar o leitor biométrico neste ecrã." to (
        "Could not start the biometric reader on this screen." to
            "Impossible de démarrer le lecteur biométrique sur cet écran."
        ),
    "Autenticação cancelada." to ("Authentication cancelled." to "Authentification annulée."),
    "Autenticação Biométrica" to ("Biometric Authentication" to "Authentification biométrique"),
    "Confirme a sua identidade para continuar" to (
        "Confirm your identity to continue" to
            "Confirmez votre identité pour continuer"
        ),

    // Notificações & Repositórios
    "Conexão aceite!" to ("Connection accepted!" to "Connexion acceptée !"),
    "Novo pedido de conexão" to ("New connection request" to "Nouvelle demande de connexion"),
    "Produto Patrocinado na Vitrine!" to ("Product Sponsored in Showcase!" to "Produit sponsorisé en vitrine !"),
    "Publicado sem Patrocínio" to ("Published without Sponsorship" to "Publié sans sponsoring"),
    "Nova publicação de %s" to ("New publication by %s" to "Nouvelle publication de %s"),
    "Utilizador" to ("User" to "Utilisateur"),
    "Conexão" to ("Connection" to "Connexion"),
    "Não foi possível enviar o pedido." to ("Could not send the request." to "Impossible d'envoyer la demande."),
    "Este contacto está na sua lista de bloqueados." to (
        "This contact is in your blocked list." to
            "Ce contact figure dans votre liste de contacts bloqués."
        ),
    "Não é possível iniciar uma conversa consigo mesmo." to (
        "You cannot start a conversation with yourself." to
            "Vous ne pouvez pas démarrer une discussion avec vous-même."
        ),
    "Só pode reagir uma vez a este anúncio." to (
        "You can only react once to this ad." to
            "Vous ne pouvez réagir qu'une seule fois à cette annonce."
        ),
    "Só pode comentar uma vez neste anúncio. Toque em \"Responder\" num comentário para responder." to (
        "You can only comment once on this ad. Tap \"Reply\" on a comment to reply." to
            "Vous ne pouvez commenter qu'une seule fois sur cette annonce. Touchez « Répondre » sur un commentaire pour répondre."
        ),
    "Supabase não configurado neste dispositivo." to (
        "Online service is temporarily unavailable on this device." to
            "Le service en ligne est temporairement indisponible sur cet appareil."
        ),
    "Supabase não configurado." to ("Online service unavailable." to "Service en ligne indisponible."),
    "Tradução indisponível sem ligação ao Supabase." to (
        "Translation unavailable without an online connection." to
            "Traduction indisponible sans connexion en ligne."
        ),
    "Autenticação necessária para apagar documentos." to (
        "Authentication required to delete documents." to
            "Authentification requise pour supprimer les documents."
        ),
    "Não foi possível apagar os documentos." to (
        "Could not delete documents." to
            "Impossible de supprimer les documents."
        ),
    "Link expirado ou bloqueado pelo servidor Konexão." to (
        "Link expired or blocked by the Konexão server." to
            "Lien expiré ou bloqué par le serveur Konexão."
        ),
    "Link expirado ou bloqueado pelo servidor." to (
        "Link expired or blocked by the server." to
            "Lien expiré ou bloqué par le serveur."
        ),
    "Resposta vazia do servidor Konexão." to (
        "Empty response from Konexão server." to
            "Réponse vide du serveur Konexão."
        ),
    "Resposta inválida do servidor Konexão." to (
        "Invalid response from Konexão server." to
            "Réponse invalide du serveur Konexão."
        ),
    "O servidor Konexão rejeitou ou gravou o ficheiro com 0 bytes." to (
        "The Konexão server rejected or saved a 0-byte file." to
            "Le serveur Konexão a rejeté ou enregistré un fichier de 0 octet."
        ),
    "O servidor Konexão recusou o carregamento do ficheiro." to (
        "The Konexão server refused the file upload." to
            "Le serveur Konexão a refusé le téléversement du fichier."
        ),
    "Download bloqueado por segurança (.exe, .apk, .bat não permitidos)." to (
        "Download blocked for security (.exe, .apk, .bat not allowed)." to
            "Téléchargement bloqué par sécurité (.exe, .apk, .bat interdits)."
        ),
    "Ficheiro .zip bloqueado por conter executáveis proibidos." to (
        "ZIP file blocked for containing prohibited executables." to
            "Fichier .zip bloqué car il contient des exécutables interdits."
        ),
    "Pasta de transferências indisponível." to (
        "Downloads folder unavailable." to
            "Dossier de téléchargements indisponible."
        ),
    "Ficheiro aberto." to ("File opened." to "Fichier ouvert."),
    "Partilhar produto" to ("Share product" to "Partager le produit"),
    "Impulsionar produto" to ("Boost product" to "Mettre en avant le produit"),
    "Partilhar link da vitrine local" to ("Share local showcase link" to "Partager le lien de vitrine locale"),
    "Convidar amigo para a Konexão" to ("Invite friend to Konexão" to "Inviter un ami sur Konexão"),
    "Partilhar publicação" to ("Share publication" to "Partager la publication"),
)
