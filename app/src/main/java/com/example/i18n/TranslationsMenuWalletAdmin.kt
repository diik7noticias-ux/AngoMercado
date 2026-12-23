package com.example.i18n

internal val translationsMenuWalletAdmin: Map<String, Pair<String, String>> = mapOf(
    // MenuScreen Hub & Secções Secundárias
    "Meu Perfil" to ("My Profile" to "Mon Profil"),
    "Dados pessoais, verificação BI e conta" to (
        "Personal details, ID verification and account" to
            "Données personnelles, vérification d'identité et compte"
        ),
    "Minha Conta & Segurança" to ("My Account & Security" to "Mon Compte & Sécurité"),
    "PIN, biometria e recuperação" to ("PIN, biometrics and recovery" to "PIN, biométrie et récupération"),
    "Minhas Publicações" to ("My Publications" to "Mes Publications"),
    "Gerir anúncios e posts ativos" to ("Manage active ads and posts" to "Gérer les annonces et publications actives"),
    "Carteira & Planos" to ("Wallet & Plans" to "Portefeuille & Forfaits"),
    "Saldo DT, carregamentos e planos" to (
        "DT balance, top-ups and plans" to
            "Solde DT, recharges et forfaits"
        ),
    "Carteira Digital" to ("Digital Wallet" to "Portefeuille numérique"),
    "Konexões" to ("Connections" to "Connexions"),
    "Amigos, pedidos e pessoas" to ("Friends, requests and people" to "Amis, demandes et personnes"),
    "Guardados" to ("Saved" to "Enregistrés"),
    "Publicações favoritas" to ("Saved publications" to "Publications enregistrées"),
    "Pesquisas & Procura" to ("Searches & Demand" to "Recherches & Demande"),
    "O que o mercado procura agora" to ("What the market is looking for now" to "Ce que le marché recherche maintenant"),
    "Configurações" to ("Settings" to "Paramètres"),
    "Notificações, privacidade e ajuda" to (
        "Notifications, privacy and help" to
            "Notifications, confidentialité et aide"
        ),
    "Bem-estar Digital" to ("Digital Wellbeing" to "Bien-être numérique"),
    "Tempo de uso e pausas saudáveis" to ("Usage time and healthy breaks" to "Temps d'utilisation et pauses saines"),
    "Painel Administrativo" to ("Admin Dashboard" to "Panneau d'administration"),
    "Gestão de comprovativos, BI e equipa" to (
        "Manage receipts, IDs and team" to
            "Gestion des reçus, pièces d'identité et équipe"
        ),
    "Ajuda & Sugestões" to ("Help & Feedback" to "Aide & Suggestions"),
    "Enviar sugestão ou reportar problema" to (
        "Send feedback or report an issue" to
            "Envoyer une suggestion ou signaler un problème"
        ),
    "Sugestão de Melhoria" to ("Improvement Suggestion" to "Suggestion d'amélioration"),
    "Enviar Sugestão" to ("Send Suggestion" to "Envoyer la suggestion"),
    "Sugestão enviada! Obrigado por contribuir." to (
        "Feedback sent! Thank you for contributing." to
            "Suggestion envoyée ! Merci pour votre contribution."
        ),
    "Sobre a Konexão" to ("About Konexão" to "À propos de Konexão"),
    "Pedidos Recebidos" to ("Received Requests" to "Demandes reçues"),
    "Pedidos Enviados" to ("Sent Requests" to "Demandes envoyées"),
    "Conectados" to ("Connected" to "Connectés"),
    "Bloqueados" to ("Blocked" to "Bloqués"),
    "Aceitar" to ("Accept" to "Accepter"),
    "Recusar" to ("Decline" to "Refuser"),
    "Bloquear" to ("Block" to "Bloquer"),
    "Desbloquear" to ("Unblock" to "Débloquer"),
    "Sem itens guardados" to ("No saved items" to "Aucun élément enregistré"),
    "Guarde publicações do Mercado, Comunidade ou Mundo para consultar mais tarde." to (
        "Save Market, Community or World posts to view them later." to
            "Enregistrez des publications du Marché, de la Communauté ou du Monde pour les consulter plus tard."
        ),
    "Nenhuma publicação criada ainda." to (
        "No publications created yet." to
            "Aucune publication créée pour le moment."
        ),
    "Ativos" to ("Active" to "Actifs"),
    "Expirados" to ("Expired" to "Expirés"),
    "Renovar (+48h)" to ("Renew (+48h)" to "Renouveler (+48h)"),
    "Patrocinado até %s" to ("Sponsored until %s" to "Sponsorisé jusqu'au %s"),
    "Tempo restante: %s" to ("Time remaining: %s" to "Temps restant : %s"),
    "Exigir biometria para transações" to (
        "Require biometrics for transactions" to
            "Exiger la biométrie pour les transactions"
        ),
    "Protege transferências de DT e patrocínios com impressão digital ou rosto." to (
        "Protects DT transfers and sponsorships with fingerprint or face." to
            "Protège les transferts de DT et sponsorings par empreinte ou visage."
        ),

    // Carteira & Planos (WalletComponents & SellerPlanScreen)
    "Saldo Disponível" to ("Available Balance" to "Solde disponible"),
    "Carregar DT" to ("Top Up DT" to "Recharger DT"),
    "Transferir DT" to ("Transfer DT" to "Transférer DT"),
    "Histórico de Movimentos" to ("Transaction History" to "Historique des opérations"),
    "Sem movimentos registados." to ("No transactions recorded." to "Aucune opération enregistrée."),
    "Número de Conta do Destinatário" to ("Recipient Account Number" to "N° de compte du destinataire"),
    "Valor em DT" to ("Amount in DT" to "Montant en DT"),
    "Enviar Transferência" to ("Send Transfer" to "Envoyer le transfert"),
    "Convidar Amigos (+100 DT)" to ("Invite Friends (+100 DT)" to "Inviter des amis (+100 DT)"),
    "O seu código de convite:" to ("Your invite code:" to "Votre code d'invitation :"),
    "Partilhar Convite" to ("Share Invite" to "Partager l'invitation"),
    "Enviar Comprovativo" to ("Submit Payment Receipt" to "Envoyer le justificatif"),
    "Coordenadas Bancárias Konexão" to ("Konexão Bank Details" to "Coordonnées bancaires Konexão"),
    "IBAN:" to ("IBAN:" to "IBAN :"),
    "Multicaixa Express:" to ("Multicaixa Express:" to "Multicaixa Express :"),
    "Beneficiário:" to ("Beneficiary:" to "Bénéficiaire :"),
    "Referência da Transação" to ("Transaction Reference" to "Référence de transaction"),
    "Plano Diário" to ("Daily Plan" to "Forfait journalier"),
    "Plano Semanal" to ("Weekly Plan" to "Forfait hebdomadaire"),
    "Plano Mensal" to ("Monthly Plan" to "Forfait mensuel"),
    "Teste Grátis (7 dias)" to ("Free Trial (7 days)" to "Essai gratuit (7 jours)"),
    "Comprovativos" to ("Receipts" to "Justificatifs"),
    "Confirmado" to ("Confirmed" to "Confirmé"),
    "Pendente" to ("Pending" to "En attente"),
    "Rejeitado" to ("Rejected" to "Rejeté"),

    // Admin Dashboard, Team, Stats, Devices & Seed Agents
    "Acesso Administrativo" to ("Admin Access" to "Accès administrateur"),
    "Entrar no Painel Admin" to ("Enter Admin Panel" to "Accéder au panneau admin"),
    "E-mail de administrador" to ("Admin email" to "E-mail administrateur"),
    "Senha de administrador" to ("Admin password" to "Mot de passe administrateur"),
    "Equipa" to ("Team" to "Équipe"),
    "Estatísticas" to ("Statistics" to "Statistiques"),
    "Dispositivos" to ("Devices" to "Appareils"),
    "Agentes IA" to ("AI Agents" to "Agents IA"),
    "Verificações BI" to ("ID Verifications" to "Vérifications PI"),
    "Moderação" to ("Moderation" to "Modération"),
    "Dashboard Financeiro & Carregamentos" to (
        "Financial & Top-Up Dashboard" to
            "Tableau financier & recharges"
        ),
    "Valor Total Entrado (Confirmados)" to ("Total Confirmed Amount" to "Montant total confirmé"),
    "Pendentes" to ("Pending" to "En attente"),
    "Confirmados" to ("Confirmed" to "Confirmés"),
    "Rejeitados" to ("Rejected" to "Rejetés"),
    "Volume de Comprovativos (Últimos 7 dias)" to (
        "Receipt Volume (Last 7 days)" to
            "Volume de justificatifs (7 derniers jours)"
        ),
    "Valor Confirmado por Dia (DT / Kz)" to (
        "Confirmed Amount per Day (DT / Kz)" to
            "Montant confirmé par jour (DT / Kz)"
        ),
    "Estatísticas Macro da Konexão" to ("Konexão Macro Statistics" to "Statistiques macro Konexão"),
    "Visão geral de utilizadores, publicações e alcance" to (
        "Overview of users, publications and reach" to
            "Aperçu des utilisateurs, publications et portée"
        ),
    "Atualizar estatísticas" to ("Refresh statistics" to "Actualiser les statistiques"),
    "Total de Utilizadores Registados" to ("Total Registered Users" to "Total d'utilisateurs inscrits"),
    "Total de Publicações" to ("Total Publications" to "Total des publications"),
    "Total de Views" to ("Total Views" to "Total des vues"),
    "Utilizadores por Província e Município" to (
        "Users by Province & Municipality" to
            "Utilisateurs par province et municipalité"
        ),
    "Device Analytics (Instalações)" to ("Device Analytics (Installations)" to "Analytique des appareils (Installations)"),
    "Monitorização de dispositivos e atividade em tempo real" to (
        "Real-time device and activity monitoring" to
            "Suivi des appareils et de l'activité en temps réel"
        ),
    "Atualizar dados de dispositivos" to ("Refresh device data" to "Actualiser les données appareils"),
    "Total de Instalações" to ("Total Installations" to "Total des installations"),
    "Registo geral" to ("Overall record" to "Registre général"),
    "Dispositivos Ativos" to ("Active Devices" to "Appareils actifs"),
    "Últimos 30 dias" to ("Last 30 days" to "30 derniers jours"),
    "Dispositivos Inativos" to ("Inactive Devices" to "Appareils inactifs"),
    "> 30 dias" to ("> 30 days" to "> 30 jours"),
    "Instalações por Província e Município" to (
        "Installations by Province & Municipality" to
            "Installations par province et municipalité"
        ),
    "Distribuição geográfica detalhada dos dispositivos" to (
        "Detailed geographic distribution of devices" to
            "Répartition géographique détaillée des appareils"
        ),
    "Nenhum dado de dispositivo registado na tabela device_analytics." to (
        "No device data recorded in device_analytics table." to
            "Aucune donnée d'appareil enregistrée dans la table device_analytics."
        ),

    // Admin Team & Seed Agents
    "Equipa Administrativa & Permissões" to ("Admin Team & Permissions" to "Équipe admin & permissions"),
    "Adicione outros e-mails com cargos específicos (ex.: Gestor Financeiro só para comprovativos, Verificador só para BI ou Moderador de anúncios)." to (
        "Add other emails with specific roles (e.g., Finance Manager for receipts only, Verifier for IDs only or Ad Moderator)." to
            "Ajoutez d'autres e-mails avec des rôles spécifiques (ex. : Gestionnaire financier, Vérificateur d'identité ou Modérateur)."
        ),
    "Adicionar Novo E-mail / Cargo" to ("Add New Email / Role" to "Ajouter un e-mail / rôle"),
    "Suspenso" to ("Suspended" to "Suspendu"),
    "Editar Cargo" to ("Edit Role" to "Modifier le rôle"),
    "Remover membro" to ("Remove member" to "Supprimer le membre"),
    "Membro e permissões guardados!" to ("Member and permissions saved!" to "Membre et permissions enregistrés !"),
    "Não foi possível guardar membro." to ("Could not save member." to "Impossible d'enregistrer le membre."),
    "Remover Membro da Equipa" to ("Remove Team Member" to "Retirer le membre de l'équipe"),
    "Deseja revogar imediatamente o acesso de %s ao painel administrativo?" to (
        "Do you want to immediately revoke %s's access to the admin panel?" to
            "Voulez-vous révoquer immédiatement l'accès de %s au panneau d'administration ?"
        ),
    "Acesso removido." to ("Access removed." to "Accès supprimé."),
    "Erro ao remover." to ("Error removing." to "Erreur lors de la suppression."),
    "Novo Membro Admin" to ("New Admin Member" to "Nouveau membre admin"),
    "Editar Cargo & Permissões" to ("Edit Role & Permissions" to "Modifier le rôle et les permissions"),
    "E-mail do Membro" to ("Member Email" to "E-mail du membre"),
    "Nome Completo" to ("Full Name" to "Nom complet"),
    "Senha de Acesso Inicial (mín. 4 caracteres)" to (
        "Initial Access Password (min. 4 chars)" to
            "Mot de passe initial (min. 4 caractères)"
        ),
    "Nova Senha (deixe vazio para manter)" to (
        "New Password (leave blank to keep)" to
            "Nouveau mot de passe (laisser vide pour conserver)"
        ),
    "Ocultar senha" to ("Hide password" to "Masquer le mot de passe"),
    "Mostrar senha" to ("Show password" to "Afficher le mot de passe"),
    "Cargo / Função Predefinida" to ("Preset Role / Function" to "Rôle / Fonction prédéfini(e)"),
    "Administrador Principal" to ("Primary Admin" to "Administrateur principal"),
    "Gestor Financeiro" to ("Finance Manager" to "Gestionnaire financier"),
    "Verificador BI" to ("ID Verifier" to "Vérificateur PI"),
    "Verificador de BI" to ("ID Verifier" to "Vérificateur PI"),
    "Moderador" to ("Moderator" to "Modérateur"),
    "Moderador de Vitrine" to ("Showcase Moderator" to "Modérateur de vitrine"),
    "Admin Completo" to ("Full Admin" to "Admin complet"),
    "Personalizado" to ("Custom" to "Personnalisé"),
    "Função Personalizada" to ("Custom Role" to "Fonction personnalisée"),
    "Permissões Detalhadas" to ("Detailed Permissions" to "Permissions détaillées"),
    "Aprovar / Rejeitar Comprovativos" to ("Approve / Reject Receipts" to "Approuver / Rejeter les justificatifs"),
    "Verificar / Recusar BI + Selfie" to ("Verify / Reject ID + Selfie" to "Vérifier / Refuser PI + Selfie"),
    "Moderar / Remover Produtos" to ("Moderate / Remove Products" to "Modérer / Supprimer des produits"),
    "Alterar IBAN e Multicaixa Express" to (
        "Edit IBAN & Multicaixa Express" to
            "Modifier IBAN & Multicaixa Express"
        ),
    "Gerir Equipa e Cargos" to ("Manage Team & Roles" to "Gérer l'équipe et les rôles"),
    "Conta Ativa (pode entrar no painel)" to (
        "Active Account (can access dashboard)" to
            "Compte actif (peut accéder au panneau)"
        ),
    "Digite um e-mail válido." to ("Enter a valid email." to "Saisissez un e-mail valide."),
    "Defina uma senha inicial (mín. 4 caracteres) para este membro entrar." to (
        "Set an initial password (min. 4 chars) for this member to sign in." to
            "Définissez un mot de passe initial (min. 4 caractères) pour ce membre."
        ),
    "A nova senha deve ter pelo menos 4 caracteres." to (
        "The new password must be at least 4 characters." to
            "Le nouveau mot de passe doit contenir au moins 4 caractères."
        ),
    "Agentes IA de Semente (3x/dia • 24h)" to ("Seed AI Agents (3x/day • 24h)" to "Agents IA d'amorçage (3x/jour • 24h)"),
    "Mistral, Groq, Gemini e OpenRouter via Supabase. Publicações às 08h, 13h e 19h (validade 24h)." to (
        "Mistral, Groq, Gemini & OpenRouter via Supabase. Posts at 08h, 13h & 19h (24h validity)." to
            "Mistral, Groq, Gemini & OpenRouter via Supabase. Publications à 08h, 13h & 19h (validité 24h)."
        ),
    "A testar..." to ("Testing..." to "Test en cours..."),
    "Testar 4 IAs" to ("Test 4 AIs" to "Tester les 4 IA"),
    "Publicar Turnos" to ("Publish Slots" to "Publier les créneaux"),
    "Agente Ativo" to ("Active Agent" to "Agent actif"),
    "Publicação Automática" to ("Auto Post" to "Publication auto"),
    "Resposta Automática" to ("Auto Reply" to "Réponse auto"),
    "Confiança mínima IA" to ("Min AI confidence" to "Confiance IA minimale"),
    "Gerar Publicação" to ("Generate Publication" to "Générer une publication"),
    "Tema ou assunto (opcional)" to ("Topic or subject (optional)" to "Sujet ou thème (facultatif)"),
    "Ex: Compras seguras no Kilamba" to ("E.g.: Safe shopping in Kilamba" to "Ex : Achats sûrs à Kilamba"),
    "Categoria:" to ("Category:" to "Catégorie :"),
    "A gerar..." to ("Generating..." to "Génération..."),
)
