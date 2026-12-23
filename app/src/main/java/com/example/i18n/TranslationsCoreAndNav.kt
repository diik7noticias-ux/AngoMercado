package com.example.i18n

internal val translationsCoreAndNav: Map<String, Pair<String, String>> = mapOf(
    // Idioma / Seletor
    "Idioma" to ("Language" to "Langue"),
    "Idioma do Aplicativo" to ("App Language" to "Langue de l'application"),
    "Escolha o idioma de exibição em todo o aplicativo." to (
        "Choose the display language across the entire app." to
            "Choisissez la langue d'affichage dans toute l'application."
        ),
    "Padrão • Angola" to ("Default • Angola" to "Par défaut • Angola"),
    "International" to ("International" to "International"),
    "Alterar idioma" to ("Change language" to "Changer de langue"),
    "Idioma alterado para %s" to ("Language changed to %s" to "Langue changée en %s"),
    "Selecionado" to ("Selected" to "Sélectionné"),

    // Navegação / TopBar / Globo / Drawer
    "Konexão" to ("Konexão" to "Konexão"),
    "Um ponto de conexão" to ("One point of connection" to "Un point de connexion"),
    "Mercado" to ("Market" to "Marché"),
    "Vitrine" to ("Showcase" to "Vitrine"),
    "Comunidade" to ("Community" to "Communauté"),
    "Mundo" to ("World" to "Monde"),
    "Conversas" to ("Chats" to "Discussions"),
    "Publicar" to ("Publish" to "Publier"),
    "Menu" to ("Menu" to "Menu"),
    "Entrar" to ("Sign In" to "Connexion"),
    "Registar" to ("Register" to "S'inscrire"),
    "Temas" to ("Themes" to "Thèmes"),
    "Tema" to ("Theme" to "Thème"),
    "Fechar menu globo" to ("Close globe menu" to "Fermer le menu globe"),
    "Abrir menu globo Konexão" to ("Open Konexão globe menu" to "Ouvrir le menu globe Konexão"),
    "Abrir filtro de localização" to ("Open location filter" to "Ouvrir le filtre de localisation"),
    "Abrir pesquisa" to ("Open search" to "Ouvrir la recherche"),
    "Abrir notificações" to ("Open notifications" to "Ouvrir les notifications"),
    "Atualizar dados" to ("Refresh data" to "Actualiser les données"),
    "Atualizar" to ("Refresh" to "Actualiser"),
    "Visão Geral" to ("Overview" to "Aperçu"),
    "Negócios" to ("Business" to "Affaires"),
    "Procuras" to ("Requests" to "Recherches"),
    "Venda" to ("For Sale" to "Vente"),
    "Procura" to ("Wanted" to "Recherche"),
    "Todas" to ("All" to "Toutes"),
    "Todos" to ("All" to "Tous"),
    "Todas (Angola)" to ("All (Angola)" to "Toutes (Angola)"),
    "Todos os municípios" to ("All municipalities" to "Toutes les municipalités"),
    "Todo Angola" to ("All of Angola" to "Tout l'Angola"),
    "Angola" to ("Angola" to "Angola"),
    "Pesquisar no Konexão..." to ("Search on Konexão..." to "Rechercher sur Konexão..."),
    "Pesquisar produtos, procuras, categorias..." to (
        "Search products, requests, categories..." to
            "Rechercher produits, demandes, catégories..."
        ),
    "Pesquisar produtos, pessoas, serviços..." to (
        "Search products, people, services..." to
            "Rechercher produits, personnes, services..."
        ),
    "Limpar" to ("Clear" to "Effacer"),
    "Pesquisar" to ("Search" to "Rechercher"),
    "Pesquisas recentes" to ("Recent searches" to "Recherches récentes"),
    "Sugestões em alta" to ("Trending searches" to "Tendances"),
    "Nenhum resultado encontrado para \"%s\"." to (
        "No results found for \"%s\"." to
            "Aucun résultat trouvé pour « %s »."
        ),

    // Filtro Geográfico & Notificações
    "Filtrar por Localização" to ("Filter by Location" to "Filtrer par localisation"),
    "Província" to ("Province" to "Province"),
    "Município" to ("Municipality" to "Municipalité"),
    "Bairro" to ("Neighborhood" to "Quartier"),
    "País" to ("Country" to "Pays"),
    "Aplicar Filtro" to ("Apply Filter" to "Appliquer le filtre"),
    "Limpar Filtro" to ("Clear Filter" to "Effacer le filtre"),
    "Localização" to ("Location" to "Localisation"),
    "Notificações" to ("Notifications" to "Notifications"),
    "Marcar todas como lidas" to ("Mark all as read" to "Tout marquer comme lu"),
    "Apagar lidas" to ("Delete read" to "Supprimer les lues"),
    "Sem notificações" to ("No notifications" to "Aucune notification"),
    "Ainda não há notificações por aqui. Novas mensagens, conexões e alertas aparecem neste espaço." to (
        "There are no notifications here yet. New messages, connections and alerts appear here." to
            "Aucune notification pour le moment. Les nouveaux messages, connexions et alertes apparaîtront ici."
        ),
    "Notificação removida" to ("Notification removed" to "Notification supprimée"),
    "Notificações lidas removidas" to ("Read notifications removed" to "Notifications lues supprimées"),

    // Temas (KonexaoThemePickerDialog & Theme.kt)
    "Personalizar Aparência" to ("Customize Appearance" to "Personnaliser l'apparence"),
    "Tema Visual do Aplicativo" to ("App Visual Theme" to "Thème visuel de l'application"),
    "Escolha o modo e a paleta de cores da sua preferência." to (
        "Choose your preferred mode and color palette." to
            "Choisissez le mode et la palette de couleurs de votre choix."
        ),
    "Modo de Exibição" to ("Display Mode" to "Mode d'affichage"),
    "Automático (Sistema)" to ("Automatic (System)" to "Automatique (Système)"),
    "Claro" to ("Light" to "Clair"),
    "Escuro" to ("Dark" to "Sombre"),
    "Paleta de Cores" to ("Color Palette" to "Palette de couleurs"),
    "Azul Real & Ouro (Padrão)" to ("Royal Blue & Gold (Default)" to "Bleu Royal & Or (Par défaut)"),
    "Solar Konexão" to ("Konexão Solar" to "Solaire Konexão"),
    "Padrão oficial — Azul Real, Índigo e Âmbar Solar" to (
        "Official default — Royal Blue, Indigo and Solar Amber" to
            "Défaut officiel — Bleu Royal, Indigo et Ambre Solaire"
        ),
    "Ameixa & Ametista" to ("Plum & Amethyst" to "Prune & Améthyste"),
    "Elegante — Roxo Ameixa, Lilás e Acento Dourado" to (
        "Elegant — Plum Purple, Lilac and Gold Accent" to
            "Élégant — Prune, Lilas et Accent Doré"
        ),
    "Oceano & Esmeralda" to ("Ocean & Emerald" to "Océan & Émeraude"),
    "Fresco — Azul Oceano Profundo e Turquesa" to (
        "Fresh — Deep Ocean Blue and Turquoise" to
            "Frais — Bleu Océan Profond et Turquoise"
        ),
    "Noite & Âmbar" to ("Night & Amber" to "Nuit & Ambre"),
    "Sofisticado — Grafite Escuro e Âmbar Quente" to (
        "Sophisticated — Dark Graphite and Warm Amber" to
            "Sophistiqué — Graphite Sombre et Ambre Chaud"
        ),

    // Onboarding & Permissões & Fallback MainActivity
    "A preparar a konexão" to ("Preparing Konexão" to "Préparation de Konexão"),
    "Ocorreu um contratempo ao iniciar o aplicativo neste dispositivo.\n\nDetalhe: %s" to (
        "An issue occurred while starting the app on this device.\n\nDetails: %s" to
            "Un problème est survenu lors du démarrage de l'application sur cet appareil.\n\nDétail : %s"
        ),
    "Não foi possível preparar os dados locais neste dispositivo." to (
        "Could not prepare local data on this device." to
            "Impossible de préparer les données locales sur cet appareil."
        ),
    "Tentar Novamente" to ("Try Again" to "Réessayer"),
    "Bem-vindo ao Konexão" to ("Welcome to Konexão" to "Bienvenue sur Konexão"),
    "Permissões e Preferências" to ("Permissions & Preferences" to "Autorisations et préférences"),
    "Para tirar o máximo partido do Mercado, da Comunidade e das Mensagens em tempo real, configure os acessos abaixo." to (
        "To get the most out of Market, Community and real-time Chats, configure the permissions below." to
            "Pour profiter pleinement du Marché, de la Communauté et des Discussions en temps réel, configurez les accès ci-dessous."
        ),
    "Notificações em Tempo Real" to ("Real-Time Notifications" to "Notifications en temps réel"),
    "Receba alertas instantâneos de mensagens, pedidos de conexão e respostas." to (
        "Receive instant alerts for messages, connection requests and replies." to
            "Recevez des alertes instantanées pour les messages, demandes de connexion et réponses."
        ),
    "Câmara" to ("Camera" to "Caméra"),
    "Fotografe produtos, documentos ou selfies para verificação com nitidez." to (
        "Take crisp photos of products, documents or selfies for verification." to
            "Prenez des photos nettes de produits, documents ou selfies pour la vérification."
        ),
    "Microfone" to ("Microphone" to "Microphone"),
    "Envie mensagens de áudio diretamente nas suas conversas." to (
        "Send audio messages directly inside your conversations." to
            "Envoyez des messages vocaux directement dans vos discussions."
        ),
    "Concedido" to ("Granted" to "Accordé"),
    "Permitir" to ("Allow" to "Autoriser"),
    "Continuar" to ("Continue" to "Continuer"),
    "Pular por agora" to ("Skip for now" to "Ignorer pour le moment"),
    "Ativar Agora" to ("Enable Now" to "Activer maintenant"),
    "Concluir" to ("Finish" to "Terminer"),

    // Ações genéricas em todo o app
    "Cancelar" to ("Cancel" to "Annuler"),
    "Fechar" to ("Close" to "Fermer"),
    "Guardar" to ("Save" to "Enregistrer"),
    "Salvar" to ("Save" to "Enregistrer"),
    "Apagar" to ("Delete" to "Supprimer"),
    "Eliminar" to ("Delete" to "Supprimer"),
    "Remover" to ("Remove" to "Supprimer"),
    "Editar" to ("Edit" to "Modifier"),
    "Partilhar" to ("Share" to "Partager"),
    "Copiar" to ("Copy" to "Copier"),
    "Confirmar" to ("Confirm" to "Confirmer"),
    "Voltar" to ("Back" to "Retour"),
    "Avançar" to ("Next" to "Suivant"),
    "Sim" to ("Yes" to "Oui"),
    "Não" to ("No" to "Non"),
    "Ok" to ("OK" to "OK"),
    "OK" to ("OK" to "OK"),
    "Abrir" to ("Open" to "Ouvrir"),
    "Ver tudo" to ("See all" to "Tout voir"),
    "Ver mais ▼" to ("See more ▼" to "Voir plus ▼"),
    "Ver menos ▲" to ("See less ▲" to "Voir moins ▲"),
    "A carregar..." to ("Loading..." to "Chargement..."),
    "A guardar..." to ("Saving..." to "Enregistrement..."),
    "A enviar..." to ("Sending..." to "Envoi..."),
    "Falhou" to ("Failed" to "Échoué"),
    "Ativo" to ("Active" to "Actif"),
    "Inativo" to ("Inactive" to "Inactif"),
    "Expirado" to ("Expired" to "Expiré"),
    "Galeria" to ("Gallery" to "Galerie"),
    "Erro inesperado." to ("Unexpected error." to "Erreur inattendue."),
    "Mais opções" to ("More options" to "Plus d'options"),
    "Logotipo konexão" to ("Konexão logo" to "Logo Konexão"),
)
