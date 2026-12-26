package com.example.i18n

internal val translationsExtendedPart5: Map<String, Pair<String, String>> = mapOf(
    // Documentos de verificação de empresa (ProfileOverviewCard)
    "Certidão Comercial" to ("Commercial Certificate" to "Extrait commercial"),
    "Alvará Comercial" to ("Business License" to "Licence commerciale"),
    "Cartão NIF" to ("Tax ID Card" to "Carte fiscale (NIF)"),
    "BI Rep. (Frente)" to ("Rep. ID (Front)" to "PI Rep. (Recto)"),
    "BI Rep. (Verso)" to ("Rep. ID (Back)" to "PI Rep. (Verso)"),
    "Estatutos / DR" to ("Articles / Gazette" to "Statuts / Journal officiel"),
    "Selfie Representante" to ("Representative Selfie" to "Selfie du représentant"),

    // Títulos de topo das secções do Menu (MenuScreen)
    "Menu Konexão" to ("Konexão Menu" to "Menu Konexão"),
    "Perfil • Edição Livre (30d)" to ("Profile • Free Edit (30d)" to "Profil • Édition libre (30j)"),
    "A Carteira" to ("Wallet" to "Portefeuille"),
    "Publicações • Mercado" to ("Posts • Market" to "Publications • Marché"),
    "Mais Procurados" to ("Most Searched" to "Les plus recherchés"),
    "Segurança & Biometria" to ("Security & Biometrics" to "Sécurité & Biométrie"),
    "Política de Privacidade" to ("Privacy Policy" to "Politique de confidentialité"),

    // Estados de conexão na publicação social (SocialPostDetailScreen)
    "Pedido enviado" to ("Request sent" to "Demande envoyée"),
    "Aceitar conexão" to ("Accept connection" to "Accepter la connexion"),
    "Conectar p/ conversar" to ("Connect to chat" to "Se connecter pour discuter"),

    // Selos e nomes padrão
    "Vendedor" to ("Seller" to "Vendeur"),
    "Utilizador Konexão" to ("Konexão User" to "Utilisateur Konexão"),

    // Placeholder do seletor de dia de nascimento (BirthDateSelectorRow)
    "DD" to ("DD" to "JJ"),

    // Canais de notificação do Android (LocalNotificationHelper)
    "Estado de Pagamentos" to ("Payment Status" to "État des paiements"),
    "Alertas imediatos quando um comprovativo é confirmado ou rejeitado." to (
        "Instant alerts when a receipt is confirmed or rejected." to
            "Alertes immédiates lorsqu'un reçu est confirmé ou rejeté."
        ),
    "Conexões e Pedidos" to ("Connections & Requests" to "Connexions et demandes"),
    "Mensagens Diretas" to ("Direct Messages" to "Messages directs"),
    "Notificações de novas mensagens com resposta rápida." to (
        "New message notifications with quick reply." to
            "Notifications de nouveaux messages avec réponse rapide."
        ),
    "Publicações e Comentários" to ("Posts & Comments" to "Publications et commentaires"),
    "Alertas de publicações de conexões, comentários e pedidos." to (
        "Alerts for connection posts, comments, and requests." to
            "Alertes pour les publications de connexions, commentaires et demandes."
        ),

    // Notificações persistidas (ProductRepository / SocialAndChatRepository)
    "Código de Convite Aplicado!" to ("Invite Code Applied!" to "Code d'invitation appliqué !"),
    "Convite não aplicado" to ("Invite not applied" to "Invitation non appliquée"),
    "Documentos em Análise" to ("Documents Under Review" to "Documents en cours d'examen"),
    "Os seus documentos foram recebidos e guardados com segurança. Um administrador irá confirmar a aprovação em breve." to (
        "Your documents were received and stored securely. An administrator will confirm approval shortly." to
            "Vos documents ont été reçus et enregistrés en toute sécurité. Un administrateur confirmera l'approbation sous peu."
        ),
    "Comprovativo em Análise" to ("Receipt Under Review" to "Reçu en cours d'examen"),
    "Carteira Carregada!" to ("Wallet Topped Up!" to "Portefeuille rechargé !"),
    "Pagamento Confirmado!" to ("Payment Confirmed!" to "Paiement confirmé !"),
    "Plano Ativado com a Carteira!" to ("Plan Activated with Wallet!" to "Forfait activé avec le portefeuille !"),
    "Anúncio Patrocinado! 🔥" to ("Sponsored Listing! 🔥" to "Annonce sponsorisée ! 🔥"),
    "Publicação Impulsionada! ⚡" to ("Post Boosted! ⚡" to "Publication boostée ! ⚡"),
    "Comprovativo Não Aprovado" to ("Receipt Not Approved" to "Reçu non approuvé"),
    "Bónus de boas-vindas • Verificação BI" to ("Welcome bonus • ID Verification" to "Bonus de bienvenue • Vérification PI"),
    "Conta Verificada + 300 DT!" to ("Account Verified + 300 DT!" to "Compte vérifié + 300 DT !"),
    "Verificação Recusada" to ("Verification Rejected" to "Vérification refusée"),
    "Erro ao sincronizar publicação" to ("Could not sync post right now." to "Impossible de synchroniser la publication pour le moment."),

    // Dossiês amigáveis de análise de comprovativos (sem expor detalhes internos)
    "destino confere com a conta Konexão" to ("destination matches Konexão account" to "le destinataire correspond au compte Konexão"),
    "confirmar conta de destino" to ("confirm destination account" to "confirmer le compte destinataire"),
    "Dossiê registado via Supabase SQL; leitura automática de IA inativa — aguarda conferência manual do Administrador." to (
        "Submitted and awaiting manual Administrator review." to
            "Soumis et en attente de vérification manuelle par l'administrateur."
        ),
    "Ligação Supabase indisponível — aguarda conferência manual do Administrador." to (
        "Automatic verification is temporarily unavailable — awaiting manual Administrator review." to
            "La vérification automatique est temporairement indisponible — en attente de vérification manuelle par l'administrateur."
        ),
    "Ficheiro de comprovativo ilegível — aguarda conferência manual." to (
        "Receipt image could not be read automatically — awaiting manual review." to
            "L'image du reçu n'a pas pu être lue automatiquement — en attente de vérification manuelle."
        ),
    "A IA não devolveu JSON estruturado; aguarda conferência do Administrador." to (
        "Automatic analysis was inconclusive — awaiting manual Administrator review." to
            "L'analyse automatique n'a pas été concluante — en attente de vérification manuelle par l'administrateur."
        ),

    // Mensagens amigáveis para erros de serviço/rede sem expor stack técnica
    "Não foi possível concluir a operação agora. Tente novamente dentro de instantes." to (
        "We could not complete this request right now. Please try again in a moment." to
            "Nous n'avons pas pu finaliser cette action pour le moment. Veuillez réessayer dans un instant."
        ),
    "Sem ligação segura ao serviço. Verifique a sua internet e tente novamente." to (
        "No secure connection to the service. Check your internet and try again." to
            "Aucune connexion sécurisée au service. Vérifiez votre connexion Internet et réessayez."
        ),
    "Serviço temporariamente indisponível. Tente novamente dentro de instantes." to (
        "Service is temporarily unavailable. Please try again in a moment." to
            "Le service est temporairement indisponible. Veuillez réessayer dans un instant."
        ),
    "Não tem permissão para realizar esta ação." to (
        "You do not have permission to perform this action." to
            "Vous n'avez pas l'autorisation d'effectuer cette action."
        ),
    "A sua sessão expirou ou é inválida. Inicie sessão novamente." to (
        "Your session has expired or is invalid. Please sign in again." to
            "Votre session a expiré ou est invalide. Veuillez vous reconnecter."
        ),
    "Este comprovativo já foi utilizado anteriormente noutra conta!" to (
        "This receipt has already been used on another account!" to
            "Ce reçu a déjà été utilisé sur un autre compte !"
        ),
    "Conversa não encontrada." to ("Chat not found." to "Discussion introuvable."),
    "Erro ao atualizar estado." to ("Could not update status right now." to "Impossible de mettre à jour l'état pour le moment."),
    "Ocorreu um problema ao verificar os seus documentos. Tente novamente mais tarde." to (
        "There was a problem verifying your documents. Please try again later." to
            "Un problème est survenu lors de la vérification de vos documents. Veuillez réessayer plus tard."
        ),
    "Não foi possível enviar o ficheiro neste momento. Tente novamente." to (
        "Could not upload the file right now. Please try again." to
            "Impossible de téléverser le fichier pour le moment. Veuillez réessayer."
        ),
    "Não foi possível guardar os dados agora. Verifique a sua ligação e tente novamente." to (
        "Could not save your data right now. Check your connection and try again." to
            "Impossible d'enregistrer les données pour le moment. Vérifiez votre connexion et réessayez."
        ),
    "Não foi possível verificar a integridade do ficheiro." to (
        "Could not verify the file's integrity." to
            "Impossible de vérifier l'intégrité du fichier."
        ),
    "Limite total de 4 ficheiros atingido. %d ficheiro(s) extra ignorado(s)." to (
        "Total limit of 4 files reached. %d extra file(s) ignored." to
            "Limite totale de 4 fichiers atteinte. %d fichier(s) supplémentaire(s) ignoré(s)."
        ),
    "Mídia e Ficheiros (máx. 4)" to ("Media & Files (max. 4)" to "Médias et fichiers (max. 4)"),
    "Limite de 4 ficheiros atingido (remova um para anexar outro)" to (
        "Limit of 4 files reached (remove one to attach another)" to
            "Limite de 4 fichiers atteinte (supprimez-en un pour en joindre un autre)"
        ),
    "Pode adicionar no máximo 4 ficheiros por publicação (independentemente do tipo)." to (
        "You can add at most 4 files per post (regardless of type)." to
            "Vous pouvez ajouter au maximum 4 fichiers par publication (quel que soit le type)."
        ),

    // Chip de duração de destaque na carteira (WalletComponents)
    "%dd • %s" to ("%dd • %s" to "%dj • %s"),

    // Motivos de denúncia (AngoMercadoApp)
    "Conteúdo impróprio" to ("Inappropriate content" to "Contenu inapproprié"),
    "Burla ou fraude" to ("Scam or fraud" to "Arnaque ou fraude"),
    "Spam / Repetitivo" to ("Spam / Repetitive" to "Spam / Répétitif"),
    "Informação falsa" to ("False information" to "Fausse information"),

    // Notificações de boas-vindas ao criar conta (AngoMercadoViewModel)
    "Bem-vindo à Konexão (Loja)!" to ("Welcome to Konexão (Store)!" to "Bienvenue sur Konexão (Boutique) !"),
    "Bem-vindo à Konexão!" to ("Welcome to Konexão!" to "Bienvenue sur Konexão !"),
    "A sua conta foi criada! Para concluir a verificação de Loja (BI + Selfie + NIF) ou Empresa (mín. 4 documentos), aceda a Verificar Conta no Perfil usando a câmara." to (
        "Your account has been created! To complete Store (ID + Selfie + Tax ID) or Company (min. 4 documents) verification, go to Verify Account in Profile using the camera." to
            "Votre compte a été créé ! Pour finaliser la vérification Boutique (PI + Selfie + NIF) ou Entreprise (min. 4 documents), accédez à Vérifier le compte dans le Profil avec la caméra."
        ),
    "A sua conta Básico foi criada! Publique na Comunidade, conecte-se com membros e verifique o BI no Perfil quando quiser." to (
        "Your Basic account has been created! Post in the Community, connect with members, and verify your ID in Profile whenever you like." to
            "Votre compte Basique a été créé ! Publiez dans la Communauté, connectez-vous avec des membres et vérifiez votre PI dans le Profil quand vous le souhaitez."
        ),

    // Nomes e rótulos de fallback (Repositórios / Validação)
    "Membro Konexão" to ("Konexão Member" to "Membre Konexão"),
    "Não informada" to ("Not provided" to "Non renseignée"),
    "Conteúdo" to ("Content" to "Contenu"),
    "Comentário" to ("Comment" to "Commentaire"),
    "Nome do Produto" to ("Product Name" to "Nom du produit"),
    "Nome" to ("Name" to "Nom"),
    "nome" to ("name" to "nom"),
    "Assunto" to ("Subject" to "Objet"),
    "Mensagem" to ("Message" to "Message"),

    // Recomendações, dossiês e motivos padrão de rejeição (ProductRepository / AdminScreen)
    "Recomendação IA: Aprovar" to ("AI Recommendation: Approve" to "Recommandation IA : Approuver"),
    "Recomendação IA: Rejeitar" to ("AI Recommendation: Reject" to "Recommandation IA : Rejeter"),
    "Recomendação IA: Revisão Manual" to ("AI Recommendation: Manual Review" to "Recommandation IA : Révision manuelle"),
    "Documentos enviados e arquivados para revisão do Administrador." to (
        "Documents submitted and archived for Administrator review." to
            "Documents envoyés et archivés pour examen par l'administrateur."
        ),
    "Dossiê criado para conferência do Administrador." to (
        "File created for Administrator review." to
            "Dossier créé pour vérification par l'administrateur."
        ),
    "Alerta:" to ("Alert:" to "Alerte :"),
    "Não foi possível confirmar o valor na conta." to (
        "Could not confirm the amount in the account." to
            "Impossible de confirmer le montant sur le compte."
        ),
    "Foto do BI ilegível ou selfie não coincide." to (
        "ID photo is unreadable or the selfie does not match." to
            "La photo de la PI est illisible ou le selfie ne correspond pas."
        ),
)
