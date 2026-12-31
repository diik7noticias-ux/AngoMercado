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
    "Oferta" to ("Offer" to "Offre"),
    "Ainda não tem publicações." to ("You don't have any posts yet." to "Vous n'avez pas encore de publications."),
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

    // Painel Administrativo — Etapa 1 (Denúncias & Feedback + Moderação Unificada)
    "Denúncias (%d)" to ("Reports (%d)" to "Signalements (%d)"),
    "Abertas" to ("Open" to "Ouverts"),
    "Resolvidas" to ("Resolved" to "Résolus"),
    "Aberta" to ("Open" to "Ouvert"),
    "Resolvida" to ("Resolved" to "Résolu"),
    "Marcar resolvida" to ("Mark resolved" to "Marquer résolu"),
    "Denúncia marcada como resolvida." to ("Report marked as resolved." to "Signalement marqué comme résolu."),
    "Registo marcado como resolvido." to ("Entry marked as resolved." to "Élément marqué comme résolu."),
    "Sem denúncias ou sugestões para este filtro." to (
        "No reports or suggestions for this filter." to
            "Aucun signalement ni suggestion pour ce filtre."
        ),
    "Alvo: %s" to ("Target: %s" to "Cible : %s"),
    "Enviado por: %s" to ("Sent by: %s" to "Envoyé par : %s"),
    "Ver conteúdo" to ("View content" to "Voir le contenu"),
    "Eliminar publicação" to ("Delete post" to "Supprimer la publication"),
    "Eliminar esta publicação?" to ("Delete this post?" to "Supprimer cette publication ?"),
    "Publicação removida pelo admin." to ("Post removed by admin." to "Publication supprimée par l'administrateur."),
    "Moderação de Publicações (%d)" to ("Posts Moderation (%d)" to "Modération des publications (%d)"),
    "Pesquisar por título, autor ou tema..." to (
        "Search by title, author, or topic..." to
            "Rechercher par titre, auteur ou sujet..."
        ),
    "Ofertas" to ("Offers" to "Offres"),
    "Nenhuma publicação encontrada." to ("No posts found." to "Aucune publication trouvée."),
    "Denúncias abertas" to ("Open reports" to "Signalements ouverts"),
    "Feed unificado" to ("Unified feed" to "Fil unifié"),

    // Painel Administrativo — Etapa 2 (Contas & Auditoria)
    "Contas" to ("Accounts" to "Comptes"),
    "Auditoria" to ("Audit Log" to "Journal d'audit"),
    "Total" to ("Total" to "Total"),
    "Verificada" to ("Verified" to "Vérifié"),
    "Verificadas" to ("Verified" to "Vérifiés"),
    "Lojas" to ("Stores" to "Boutiques"),
    "Lojas / Empresas" to ("Stores / Companies" to "Boutiques / Entreprises"),
    "Pesquisar por nome, contacto ou província..." to (
        "Search by name, contact, or province..." to
            "Rechercher par nom, contact ou province..."
        ),
    "Modo local: apenas o perfil deste dispositivo está disponível sem ligação à nuvem." to (
        "Local mode: only this device's profile is available without a cloud connection." to
            "Mode local : seul le profil de cet appareil est disponible sans connexion cloud."
        ),
    "Não foi possível carregar as contas." to (
        "Could not load accounts." to
            "Impossible de charger les comptes."
        ),
    "Nenhuma conta encontrada." to ("No accounts found." to "Aucun compte trouvé."),
    "BI pendente" to ("ID pending" to "PI en attente"),
    "BI recusado" to ("ID rejected" to "PI refusée"),
    "Sem verificação" to ("Unverified" to "Non vérifié"),
    "ID: %s" to ("ID: %s" to "ID : %s"),
    "ID copiado!" to ("ID copied!" to "ID copié !"),
    "Copiar ID" to ("Copy ID" to "Copier l'ID"),
    "Revogar BI" to ("Revoke ID" to "Révoquer la PI"),
    "Recusar Verificação" to ("Reject Verification" to "Refuser la vérification"),
    "Revogar verificação (%s)" to ("Revoke verification (%s)" to "Révoquer la vérification (%s)"),
    "Verificação revogada pela administração." to (
        "Verification revoked by administration." to
            "Vérification révoquée par l'administration."
        ),
    "Indique o motivo que será registado e comunicado ao utilizador." to (
        "Enter the reason that will be logged and sent to the user." to
            "Indiquez le motif qui sera enregistré et communiqué à l'utilisateur."
        ),
    "Registos" to ("Entries" to "Entrées"),
    "BI" to ("ID" to "PI"),
    "Configuração" to ("Settings" to "Configuration"),
    "Pesquisar por administrador, alvo ou ação..." to (
        "Search by admin, target, or action..." to
            "Rechercher par administrateur, cible ou action..."
        ),
    "Sem ações registadas para este filtro." to (
        "No logged actions for this filter." to
            "Aucune action enregistrée pour ce filtre."
        ),
    "Recibo aprovado" to ("Receipt approved" to "Reçu approuvé"),
    "Recibo rejeitado" to ("Receipt rejected" to "Reçu rejeté"),
    "BI aprovado" to ("ID approved" to "PI approuvée"),
    "Oferta removida" to ("Offer removed" to "Offre supprimée"),
    "Publicação removida" to ("Post removed" to "Publication supprimée"),
    "Denúncia resolvida" to ("Report resolved" to "Signalement résolu"),
    "Dados bancários atualizados" to ("Payment details updated" to "Coordonnées bancaires mises à jour"),
    "Membro da equipa guardado" to ("Team member saved" to "Membre de l'équipe enregistré"),
    "Membro da equipa removido" to ("Team member removed" to "Membre de l'équipe supprimé"),
    "Por favor, confirme que guardou o seu Código Master para continuar." to (
        "Please confirm that you have saved your Master Access Code to continue." to
            "Veuillez confirmer que vous avez sauvegardé votre code maître pour continuer."
        ),
    "Por favor, marque a caixa confirmando que guardou o seu Código Master." to (
        "Please check the box confirming that you have saved your Master Access Code." to
            "Veuillez cocher la case confirmant que vous avez sauvegardé votre code maître."
        ),

    // Painel Administrativo — Etapa 3 (Procuras & Comunicados) + Cadastro refinado
    "Recomendada" to ("Recommended" to "Recommandé"),
    "Selecione uma data de nascimento válida (Mês, Dia com 2 dígitos e Ano com 4 dígitos)." to (
        "Enter a valid birth date (Month, 2-digit Day, and 4-digit Year)." to
            "Saisissez une date de naissance valide (Mois, Jour sur 2 chiffres et Année sur 4 chiffres)."
        ),
    "1. PROVÍNCIA / ESTADO" to ("1. PROVINCE / STATE" to "1. PROVINCE / ÉTAT"),
    "2. MUNICÍPIO / CONCELHO" to ("2. MUNICIPALITY / DISTRICT" to "2. MUNICIPALITÉ / COMMUNE"),
    "3. BAIRRO / FREGUESIA" to ("3. NEIGHBORHOOD / AREA" to "3. QUARTIER / SECTEUR"),
    "Procuras & Avisos" to ("Demand & Alerts" to "Demande & Avis"),
    "Comunicado Global" to ("Global Broadcast" to "Annonce globale"),
    "Comunicado enviado" to ("Broadcast sent" to "Annonce envoyée"),
    "Envia uma notificação em tempo real para todas as contas registadas." to (
        "Sends a real-time notification to all registered accounts." to
            "Envoie une notification en temps réel à tous les comptes inscrits."
        ),
    "Ligação à nuvem necessária para enviar comunicados globais." to (
        "Cloud connection required to send global broadcasts." to
            "Connexion cloud requise pour envoyer des annonces globales."
        ),
    "Aviso do sistema" to ("System alert" to "Alerte système"),
    "Novidade / Destaque" to ("News / Highlight" to "Nouveauté / À la une"),
    "Procura em alta" to ("Trending demand" to "Forte demande"),
    "Título do comunicado" to ("Broadcast title" to "Titre de l'annonce"),
    "Ex: Nova funcionalidade disponível" to (
        "Ex: New feature available" to
            "Ex : Nouvelle fonctionnalité disponible"
        ),
    "Escreva um aviso curto e claro para todos os utilizadores..." to (
        "Write a short, clear notice for all users..." to
            "Rédigez un message court et clair pour tous les utilisateurs..."
        ),
    "Insira um título com pelo menos 3 caracteres." to (
        "Enter a title with at least 3 characters." to
            "Saisissez un titre d'au moins 3 caractères."
        ),
    "Insira uma mensagem com pelo menos 5 caracteres." to (
        "Enter a message with at least 5 characters." to
            "Saisissez un message d'au moins 5 caractères."
        ),
    "Enviar Comunicado" to ("Send Broadcast" to "Envoyer l'annonce"),
    "Ranking de Procuras" to ("Search Demand Ranking" to "Classement des recherches"),
    "Não foi possível atualizar as procuras." to (
        "Could not refresh search demands." to
            "Impossible d'actualiser les recherches."
        ),
    "Termos" to ("Terms" to "Termes"),
    "Buscas" to ("Searches" to "Recherches"),
    "Ainda não há procuras registadas para este filtro." to (
        "No search demands recorded for this filter yet." to
            "Aucune recherche enregistrée pour ce filtre."
        ),
    "%d buscas" to ("%d searches" to "%d recherches"),
    "Planos & Limites em Vigor" to ("Active Plans & Limits" to "Forfaits & Limites en vigueur"),
    "Limite diário (Básico / Verificada)" to ("Daily limit (Basic / Verified)" to "Limite quotidienne (Basique / Vérifié)"),
    "Plano Diário / Semanal / Mensal" to ("Daily / Weekly / Monthly Plan" to "Forfait Quotidien / Hebdo / Mensuel"),
    "Destaque (12h / 1d / 3d / 7d)" to ("Boost (12h / 1d / 3d / 7d)" to "Mise en avant (12h / 1j / 3j / 7j)"),
    "Carregamento mínimo / Bónus BI" to ("Minimum top-up / ID Bonus" to "Recharge min. / Bonus PI"),
    "Confirmar comunicado global" to ("Confirm global broadcast" to "Confirmer l'annonce globale"),
    "Esta mensagem será enviada para todas as contas registadas na Konexão." to (
        "This message will be sent to all registered Konexão accounts." to
            "Ce message sera envoyé à tous les comptes inscrits sur Konexão."
        ),
    "Comunicado enviado para todos os utilizadores!" to (
        "Broadcast sent to all users!" to
            "Annonce envoyée à tous les utilisateurs !"
        ),
    "Erro ao enviar comunicado." to ("Error sending broadcast." to "Erreur lors de l'envoi de l'annonce."),
    "Enviar" to ("Send" to "Envoyer"),
    "Províncias" to ("Provinces" to "Provinces"),
    "Já atualizei" to ("I've already updated" to "J'ai déjà mis à jour"),
    "Versão instalada: %s" to ("Installed version: %s" to "Version installée : %s"),
    "Ativos" to ("Active" to "Actifs"),
    "Inativos" to ("Inactive" to "Inactifs"),
    "Fechar" to ("Close" to "Fermer"),
    "Atualizada" to ("Up to date" to "À jour"),
    "Atualizar app" to ("Update app" to "Mettre à jour"),
    "Versão" to ("Version" to "Version"),
    "Recuperar com Código Master" to ("Recover with Master Code" to "Récupérer avec le code Master"),
    "Para comprar, publicar e conectar." to ("To buy, post, and connect." to "Pour acheter, publier et vous connecter."),
    "Para lojas e empresas." to ("For stores and companies." to "Pour boutiques et entreprises."),
    "%s tem no máximo %d dias." to ("%s has at most %d days." to "%s compte au maximum %d jours."),
    "Insira um dia válido entre 1 e 31." to ("Enter a valid day between 1 and 31." to "Entrez un jour valide entre 1 et 31."),
    "TIPO DE CONTA COMERCIAL" to ("COMMERCIAL ACCOUNT TYPE" to "TYPE DE COMPTE COMMERCIAL"),
    "Logo da Empresa (opcional)" to ("Company logo (optional)" to "Logo de l'entreprise (facultatif)"),
    "Foto da Loja (opcional)" to ("Store photo (optional)" to "Photo de la boutique (facultatif)"),
    "NOME DA LOJA" to ("STORE NAME" to "NOM DE LA BOUTIQUE"),
    "NOME / RAZÃO SOCIAL DA EMPRESA" to ("COMPANY NAME / LEGAL NAME" to "NOM / RAISON SOCIALE"),
    "Ex: Konexão Lda" to ("Ex: Konexão Ltd" to "Ex : Konexão SARL"),
    "Ex: Loja Kiala" to ("Ex: Kiala Store" to "Ex : Boutique Kiala"),
    "Verificar Loja" to ("Verify Store" to "Vérifier la boutique"),
    "Verificar Loja (opcional agora)" to ("Verify Store (optional now)" to "Vérifier la boutique (facultatif maintenant)"),
    "NIF (opcional)" to ("Tax ID (optional)" to "NIF (facultatif)"),
    "NIF DA EMPRESA" to ("COMPANY TAX ID" to "NIF DE L'ENTREPRISE"),
    "NIF público no perfil após verificação." to ("Tax ID shown publicly after verification." to "NIF affiché publiquement après vérification."),
    "Adicionar documento" to ("Add document" to "Ajouter un document"),
    "Documento extra" to ("Extra document" to "Document supplémentaire"),
    "Documentos Obrigatórios da Empresa" to ("Mandatory Company Documents" to "Documents obligatoires de l'entreprise"),
    "Em falta destes documentos, aconselha-se registar como Loja." to (
        "If any of these documents are missing, please register as a Store." to
            "Si certains documents manquent, veuillez vous inscrire en tant que Boutique."
        ),
    "NIF da Empresa" to ("Company Tax ID" to "NIF de l'entreprise"),
    "Certidão Comercial" to ("Commercial Certificate" to "Certificat commercial"),
    "Ficha de Matrícula" to ("Registration Record" to "Fiche d'immatriculation"),
    "Diário da República" to ("Official Gazette" to "Journal officiel"),
    "Estatuto" to ("Articles of Association" to "Statuts"),
    "Certificado de Admissibilidade" to ("Admissibility Certificate" to "Certificat d'admissibilité"),
    "Alvará Comercial" to ("Commercial License" to "Licence commerciale"),
    "Os documentos ficam guardados com segurança apenas para análise da IA e confirmação do Administrador." to (
        "Documents are stored securely only for AI review and Admin confirmation." to
            "Les documents sont conservés en sécurité uniquement pour l'analyse IA et la validation admin."
        ),
    "Conta Comercial • Loja" to ("Commercial Account • Store" to "Compte commercial • Boutique"),
    "Conta Comercial • Empresa" to ("Commercial Account • Company" to "Compte commercial • Entreprise"),
    "Loja • Alterar" to ("Store • Change" to "Boutique • Changer"),
    "Empresa • Alterar" to ("Company • Change" to "Entreprise • Changer"),
    "Insira o nome da loja." to ("Enter the store name." to "Entrez le nom de la boutique."),
    "Insira o nome da empresa." to ("Enter the company name." to "Entrez le nom de l'entreprise."),
    "Para Empresa, informe o NIF da empresa." to ("For Company accounts, enter the company Tax ID." to "Pour une entreprise, indiquez le NIF."),
    "Para Empresa, envie os 7 documentos obrigatórios (%d/7). Em falta destes documentos, registe-se como Loja." to (
        "For Company accounts, submit all 7 mandatory documents (%d/7). If missing, register as a Store." to
            "Pour une entreprise, fournissez les 7 documents obligatoires (%d/7). Sinon, inscrivez-vous en Boutique."
        ),
    "Dados extraídos pela IA" to ("AI-extracted data" to "Données extraites par l'IA"),
    "Documentos do Dossiê" to ("Dossier Documents" to "Documents du dossier"),
    "Toque num documento para ver os dados extraídos e a foto" to (
        "Tap a document to view extracted data and photo" to
            "Touchez un document pour voir les données extraites et la photo"
        ),
    "Tipo de documento" to ("Document type" to "Type de document"),
    "Número" to ("Number" to "Numéro"),
    "Entidade / Nome" to ("Entity / Name" to "Entité / Nom"),
    "Data de emissão" to ("Issue date" to "Date d'émission"),
    "Prazo de validade" to ("Expiry date" to "Date d'expiration"),
    "Resumo" to ("Summary" to "Résumé"),
    "VENCIDO" to ("EXPIRED" to "EXPIRÉ"),
    "Sem dados extraídos pela IA para este documento." to (
        "No AI-extracted data for this document." to
            "Aucune donnée extraite par l'IA pour ce document."
        ),
    "🚀 Atualizar" to ("🚀 Update" to "🚀 Mettre à jour"),
    "Versão instalada: %s • Nova: %s" to ("Installed: %s • New: %s" to "Installée : %s • Nouvelle : %s"),
    "Versão mínima (opcional — build)" to ("Minimum version (optional — build)" to "Version minimale (facultatif — build)"),
    "Automático: %s (build %d)" to ("Automatic: %s (build %d)" to "Automatique : %s (build %d)"),
    "Deixe em branco para usar automaticamente a última versão publicada." to (
        "Leave blank to automatically use the latest published version." to
            "Laissez vide pour utiliser automatiquement la dernière version publiée."
        ),
    "Ex: 54 (ou deixe vazio)" to ("Ex: 54 (or leave blank)" to "Ex : 54 (ou laissez vide)"),
    "Informe um número de build válido ou deixe em branco." to (
        "Enter a valid build number or leave blank." to
            "Saisissez un numéro de build valide ou laissez vide."
        ),
    "Estado atual: ATIVA • Mínimo exigido: %s (%s)." to (
        "Current status: ACTIVE • Minimum required: %s (%s)." to
            "État actuel : ACTIF • Minimum requis : %s (%s)."
        ),
    "✅ Tudo OK em %s! Tabelas públicas responderam HTTP 200 e %d tabela(s) privada(s) estão protegidas (HTTP 401/403)." to (
        "✅ Everything OK on %s! Public tables returned HTTP 200 and %d private table(s) are protected (HTTP 401/403)." to
            "✅ Tout est OK sur %s ! Les tables publiques ont répondu HTTP 200 et %d table(s) privée(s) sont protégées (HTTP 401/403)."
        ),
    "Download interno (GitHub Releases)" to ("In-app download (GitHub Releases)" to "Téléchargement intégré (GitHub Releases)"),
    "Ativo: utilizadores atualizam dentro do app via GitHub. O link bit.ly fica para primeira instalação e fallback." to (
        "Enabled: users update inside the app via GitHub. The bit.ly link remains for first installs and fallback." to
            "Activé : mise à jour dans l'app via GitHub. Le lien bit.ly reste pour la première installation et en secours."
        ),
    "Desativado (modo Play Store): o botão Atualizar abre apenas o link externo." to (
        "Disabled (Play Store mode): Update only opens the external link." to
            "Désactivé (mode Play Store) : Mettre à jour ouvre uniquement le lien externe."
        ),
    "Download interno ativado!" to ("In-app download enabled!" to "Téléchargement intégré activé !"),
    "Download interno desativado (modo externo / Play Store)." to (
        "In-app download disabled (external / Play Store mode)." to
            "Téléchargement intégré désactivé (mode externe / Play Store)."
        ),
    "Execute o SQL de atualização interna no Supabase primeiro." to (
        "Run the in-app update SQL in Supabase first." to
            "Exécutez d'abord le SQL de mise à jour interne dans Supabase."
        ),
    "Baixando atualização..." to ("Downloading update..." to "Téléchargement de la mise à jour..."),
    "Baixando: %d%%" to ("Downloading: %d%%" to "Téléchargement : %d%%"),
    "Atualização pronta para instalar!" to ("Update ready to install!" to "Mise à jour prête à installer !"),
    "Instalar Atualização" to ("Install Update" to "Installer la mise à jour"),
    "Abrir no navegador" to ("Open in browser" to "Ouvrir dans le navigateur"),
    "Nova Versão Disponível" to ("New Version Available" to "Nouvelle version disponible"),
    "Baixe a nova versão diretamente aqui com segurança." to (
        "Download the new version securely right here." to
            "Téléchargez la nouvelle version en toute sécurité ici."
        ),
    "Link direto da atualização inválido. Use o navegador." to (
        "Invalid direct update link. Use the browser." to
            "Lien direct invalide. Utilisez le navigateur."
        ),
    "A verificação de segurança do ficheiro falhou. Use o navegador para baixar." to (
        "File security check failed. Use the browser to download." to
            "La vérification de sécurité du fichier a échoué. Utilisez le navigateur."
        ),
    "Não foi possível baixar a atualização agora. Pode abrir no navegador." to (
        "Could not download the update right now. You can open it in the browser." to
            "Impossible de télécharger la mise à jour maintenant. Vous pouvez ouvrir dans le navigateur."
        ),
    "Ficheiro de atualização não encontrado. Baixe novamente." to (
        "Update file not found. Please download again." to
            "Fichier de mise à jour introuvable. Téléchargez à nouveau."
        ),
    "Permita instalar atualizações da Konexão e toque em Instalar novamente." to (
        "Allow installing Konexão updates and tap Install again." to
            "Autorisez l'installation des mises à jour Konexão puis touchez Installer à nouveau."
        ),
    "Não foi possível abrir o instalador. Use o link no navegador." to (
        "Could not open the installer. Use the link in the browser." to
            "Impossible d'ouvrir l'installateur. Utilisez le lien dans le navigateur."
        ),
    "Baixar e Atualizar" to ("Download & Update" to "Télécharger et mettre à jour"),
    "%s (build %d)" to ("%s (build %d)" to "%s (build %d)"),
    "Não registada" to ("Not registered" to "Non enregistrée"),
    "Última no servidor: %s • Este aparelho: %s (build %d)" to (
        "Latest on server: %s • This device: %s (build %d)" to
            "Dernière sur le serveur : %s • Cet appareil : %s (build %d)"
        ),
    "APK direto (GitHub): OK" to ("Direct APK (GitHub): OK" to "APK direct (GitHub) : OK"),
    "APK direto (GitHub): Ausente (usa bit.ly)" to (
        "Direct APK (GitHub): Missing (uses bit.ly)" to
            "APK direct (GitHub) : Absent (utilise bit.ly)"
        ),
    "Nota: o aviso não aparece neste aparelho porque já está na build %d (exigida: %d)." to (
        "Note: the prompt is hidden on this device because it is already on build %d (required: %d)." to
            "Note : l'alerte ne s'affiche pas sur cet appareil car il est déjà sur le build %d (requis : %d)."
        ),
)


