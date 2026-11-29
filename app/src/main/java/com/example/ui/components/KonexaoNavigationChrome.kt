package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.AngolaGeography
import com.example.data.ProductRepository
import com.example.data.SellerProfileEntity
import com.example.ui.AppRoutes

/**
 * Barra Superior Limpa (5 espaços alinhados):
 * Mercado | Comunidade (Groups) | Mundo (Centro) | Conversas | 🔍 Lupa (Canto direito)
 *
 * Ao tocar na Lupa, abre um painel expansível com a barra de pesquisa e apenas o filtro de Província.
 */
@Composable
fun KonexaoTopChrome(
    currentRoute: String?,
    isSearchOpen: Boolean,
    onToggleSearchOpen: () -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onClearSearch: () -> Unit,
    selectedProvince: String,
    onProvinceSelected: (String) -> Unit,
    selectedMunicipality: String = "Todos",
    onMunicipalitySelected: (String) -> Unit = {},
    communityProvince: String = "Luanda",
    communityMunicipality: String = "Todos",
    onCommunityMunicipalitySelected: (String) -> Unit = {},
    onSelectRoute: (String) -> Unit,
    unreadChatsCount: Int,
    isLoggedIn: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val isComunidadeRoute = currentRoute == AppRoutes.ROUTE_COMUNIDADE
    val provinces = remember { listOf("Todas") + AngolaGeography.provinces }
    val effectiveProvinceForMun = if (isComunidadeRoute) communityProvince else selectedProvince
    val municipalities = remember(effectiveProvinceForMun) {
        if (effectiveProvinceForMun == "Todas" || effectiveProvinceForMun.isBlank()) {
            emptyList()
        } else {
            listOf("Todos") + AngolaGeography.getMunicipalities(effectiveProvinceForMun)
        }
    }
    val activeSelectedMunicipality = if (isComunidadeRoute) communityMunicipality else selectedMunicipality
    val onActiveMunicipalitySelected = if (isComunidadeRoute) onCommunityMunicipalitySelected else onMunicipalitySelected

    val showProvinceFilter = currentRoute in setOf(
        AppRoutes.ROUTE_VITRINE,
        AppRoutes.ROUTE_MUNDO,
    )
    val showMunicipalityFilter = currentRoute in setOf(
        AppRoutes.ROUTE_VITRINE,
        AppRoutes.ROUTE_COMUNIDADE,
    ) && municipalities.isNotEmpty()

    val searchPlaceholder = when (currentRoute) {
        AppRoutes.ROUTE_COMUNIDADE -> if (communityMunicipality == "Todos") {
            "Pesquisar em $communityProvince..."
        } else {
            "Pesquisar em $communityMunicipality ($communityProvince)..."
        }
        AppRoutes.ROUTE_MUNDO -> "Pesquisar no Mundo..."
        AppRoutes.ROUTE_CONVERSAS -> "Pesquisar nas Conversas..."
        else -> if (selectedProvince == "Todas") {
            "Pesquisar em todo o país..."
        } else {
            "Pesquisar em $selectedProvince..."
        }
    }

    val hasActiveFilter = searchQuery.isNotBlank() ||
        (showProvinceFilter && selectedProvince != "Todas") ||
        (isComunidadeRoute && communityMunicipality != "Todos")

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Linha principal do topo: Mercado | Comunidade | Mundo (centro) | Conversas | Lupa
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TopNavSlot(
                    label = "Mercado",
                    selected = currentRoute == AppRoutes.ROUTE_VITRINE,
                    selectedIcon = Icons.Filled.Storefront,
                    unselectedIcon = Icons.Outlined.Storefront,
                    badgeCount = 0,
                    onClick = { onSelectRoute(AppRoutes.ROUTE_VITRINE) },
                    testTag = "nav_mercado",
                    modifier = Modifier.weight(1f),
                )

                TopNavSlot(
                    label = "Comunidade",
                    selected = currentRoute == AppRoutes.ROUTE_COMUNIDADE,
                    selectedIcon = Icons.Filled.Groups,
                    unselectedIcon = Icons.Outlined.Groups,
                    badgeCount = 0,
                    onClick = { onSelectRoute(AppRoutes.ROUTE_COMUNIDADE) },
                    testTag = "nav_comunidade",
                    modifier = Modifier.weight(1f),
                )

                // Mundo no centro exato
                TopNavSlot(
                    label = "Mundo",
                    selected = currentRoute == AppRoutes.ROUTE_MUNDO,
                    selectedIcon = Icons.Filled.Public,
                    unselectedIcon = Icons.Outlined.Public,
                    badgeCount = 0,
                    onClick = { onSelectRoute(AppRoutes.ROUTE_MUNDO) },
                    testTag = "nav_mundo",
                    modifier = Modifier.weight(1f),
                )

                if (isLoggedIn) {
                    TopNavSlot(
                        label = "Conversas",
                        selected = currentRoute == AppRoutes.ROUTE_CONVERSAS,
                        selectedIcon = Icons.Filled.ChatBubble,
                        unselectedIcon = Icons.Outlined.ChatBubbleOutline,
                        badgeCount = unreadChatsCount,
                        onClick = { onSelectRoute(AppRoutes.ROUTE_CONVERSAS) },
                        testTag = "nav_conversas",
                        modifier = Modifier.weight(1f),
                    )
                }

                // Lupa no canto direito
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onToggleSearchOpen() }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("topbar_search_toggle"),
                    contentAlignment = Alignment.Center,
                ) {
                    BadgedBox(
                        badge = {
                            if (hasActiveFilter && !isSearchOpen) {
                                Badge(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(8.dp),
                                )
                            }
                        },
                    ) {
                        Icon(
                            imageVector = if (isSearchOpen) {
                                Icons.Outlined.Close
                            } else if (hasActiveFilter) {
                                Icons.Filled.Search
                            } else {
                                Icons.Outlined.Search
                            },
                            contentDescription = if (isSearchOpen) "Fechar pesquisa" else "Abrir pesquisa",
                            tint = if (isSearchOpen || hasActiveFilter) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(23.dp),
                        )
                    }
                }
            }

            // Painel expansível: Barra de pesquisa + Províncias (abre ao tocar na lupa)
            AnimatedVisibility(
                visible = isSearchOpen,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                    // Barra de Pesquisa
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .height(42.dp)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = "Pesquisar",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = searchPlaceholder,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = onSearchQueryChange,
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(
                                        onSearch = {
                                            onSubmitSearch()
                                            focusManager.clearFocus()
                                        },
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("subtopbar_search_input"),
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        onClearSearch()
                                        focusManager.clearFocus()
                                    },
                                    modifier = Modifier
                                        .size(28.dp)
                                        .testTag("subtopbar_clear_search"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Limpar pesquisa",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Apenas filtro de Província (sem tipo de produto/categorias)
                    if (showProvinceFilter) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(provinces) { province ->
                                val selected = selectedProvince == province
                                FilterChip(
                                    selected = selected,
                                    onClick = { onProvinceSelected(province) },
                                    leadingIcon = if (province != "Todas") {
                                        {
                                            Icon(
                                                imageVector = Icons.Outlined.LocationOn,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    } else null,
                                    label = {
                                        Text(
                                            text = if (province == "Todas") "Todas (Global)" else province,
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    ),
                                    modifier = Modifier.testTag("province_chip_$province"),
                                )
                            }
                        }
                    }

                    if (showMunicipalityFilter) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(municipalities) { mun ->
                                val selected = activeSelectedMunicipality == mun
                                FilterChip(
                                    selected = selected,
                                    onClick = { onActiveMunicipalitySelected(mun) },
                                    label = {
                                        Text(
                                            text = if (mun == "Todos") {
                                                if (isComunidadeRoute) "Toda $communityProvince" else "Todos os municípios"
                                            } else {
                                                mun
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    ),
                                    modifier = Modifier.testTag("municipality_chip_$mun"),
                                )
                            }
                        }
                    }
                }
            }

            // Resumo discreto quando pesquisa fechada mas existe filtro ativo
            if (!isSearchOpen && hasActiveFilter) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (isComunidadeRoute && communityMunicipality != "Todos") {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.clickable { onCommunityMunicipalitySelected("Todos") },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = "$communityMunicipality ($communityProvince) ×",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                        }
                    } else if (showProvinceFilter && selectedProvince != "Todas") {
                        val locLabel = if (showMunicipalityFilter && selectedMunicipality != "Todos") {
                            "$selectedMunicipality, $selectedProvince ×"
                        } else {
                            "$selectedProvince ×"
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.clickable {
                                if (showMunicipalityFilter && selectedMunicipality != "Todos") {
                                    onMunicipalitySelected("Todos")
                                } else {
                                    onProvinceSelected("Todas")
                                }
                            },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = locLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    }
                    if (searchQuery.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.clickable { onClearSearch() },
                        ) {
                            Text(
                                text = "\"${searchQuery.trim()}\" ×",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            // Barra colorida de localização da área atual (única, sem duplicação)
            if (!isSearchOpen && currentRoute in setOf(AppRoutes.ROUTE_VITRINE, AppRoutes.ROUTE_COMUNIDADE, AppRoutes.ROUTE_MUNDO)) {
                val areaDescription = when (currentRoute) {
                    AppRoutes.ROUTE_VITRINE -> "Nesse momento estás no mercado"
                    AppRoutes.ROUTE_COMUNIDADE -> "Nesse momento estás na comunidade"
                    AppRoutes.ROUTE_MUNDO -> "Nesse momento estás a navegar pelo mundo"
                    else -> ""
                }
                val areaIcon = when (currentRoute) {
                    AppRoutes.ROUTE_VITRINE -> Icons.Outlined.Storefront
                    AppRoutes.ROUTE_COMUNIDADE -> Icons.Outlined.Groups
                    AppRoutes.ROUTE_MUNDO -> Icons.Outlined.Public
                    else -> Icons.Outlined.Storefront
                }
                val areaColors = when (currentRoute) {
                    AppRoutes.ROUTE_VITRINE -> listOf(Color(0xFFB45309), Color(0xFFD97706))
                    AppRoutes.ROUTE_COMUNIDADE -> listOf(Color(0xFF0F766E), Color(0xFF0D9488))
                    AppRoutes.ROUTE_MUNDO -> listOf(Color(0xFF1D4ED8), Color(0xFF2563EB))
                    else -> listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(areaColors))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Icon(
                            imageVector = areaIcon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = areaDescription,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        }
    }
}

/**
 * Barra Inferior (5 espaços simétricos com o Avatar/Menu exatamente no centro):
 * Publicações (contextual) | Notificações (contextual) | [Avatar -> Menu] | Carteira | + Publicar
 */
@Composable
fun KonexaoBottomBar(
    currentRoute: String?,
    sellerProfile: SellerProfileEntity?,
    repository: ProductRepository,
    publicationsBadgeCount: Int,
    notificationsBadgeCount: Int,
    showContextCounts: Boolean,
    onOpenPublications: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenWallet: () -> Unit,
    onPublishClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val avatarFile = remember(sellerProfile?.avatarPath) {
        sellerProfile?.avatarPath?.let { repository.resolveMediaFile(it) }?.takeIf { it.exists() }
    }

    val pubLabel = when (currentRoute) {
        AppRoutes.ROUTE_MUNDO -> "Mundo"
        AppRoutes.ROUTE_COMUNIDADE -> "Posts"
        else -> "Publicações"
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp,
        shadowElevation = 10.dp,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // 1. Publicações (contextual ao separador aberto em cima)
                BottomBarSlot(
                    icon = Icons.Outlined.Description,
                    label = pubLabel,
                    badgeCount = if (showContextCounts) publicationsBadgeCount else 0,
                    badgeColor = MaterialTheme.colorScheme.primary,
                    onClick = onOpenPublications,
                    testTag = "bottom_nav_publications",
                    modifier = Modifier.weight(1f),
                )

                // 2. Notificações (notificações globais / alertas)
                BottomBarSlot(
                    icon = Icons.Outlined.Notifications,
                    label = "Notificações",
                    badgeCount = if (showContextCounts) notificationsBadgeCount else 0,
                    badgeColor = Color(0xFFEF4444),
                    onClick = onOpenNotifications,
                    testTag = "bottom_nav_notifications",
                    modifier = Modifier.weight(1f),
                )

                // 3. Centro: Avatar / Logo Konexão -> Abre o Menu em cartões
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onOpenMenu)
                        .testTag("nav_center_menu_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .border(
                                    width = 2.dp,
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.primary,
                                            MaterialTheme.colorScheme.secondary,
                                        ),
                                    ),
                                    shape = CircleShape,
                                ),
                        ) {
                            if (avatarFile != null) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context).data(avatarFile).crossfade(true).build(),
                                    contentDescription = "Abrir Menu de ${sellerProfile?.name ?: "Konexão"}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else if (sellerProfile != null) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = sellerProfile.name.firstOrNull()?.uppercaseChar()?.toString() ?: "K",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            } else {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.linearGradient(
                                                colors = listOf(
                                                    MaterialTheme.colorScheme.primary,
                                                    MaterialTheme.colorScheme.secondary,
                                                ),
                                            ),
                                        ),
                                ) {
                                    Text(
                                        text = "K",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                }
                            }
                        }
                        Text(
                            text = "Menu",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                        )
                    }
                }


                // 5. Publicar (+)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onPublishClick)
                        .padding(vertical = 2.dp)
                        .testTag("nav_publish"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        shadowElevation = 4.dp,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Publicar",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Text(
                        text = "Publicar",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun TopNavSlot(
    label: String,
    selected: Boolean,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    badgeCount: Int,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        BadgedBox(
            badge = {
                if (badgeCount > 0 && !selected) {
                    Badge(containerColor = Color(0xFFEF4444), contentColor = Color.White) {
                        Text(if (badgeCount > 9) "9+" else "$badgeCount", fontSize = 9.sp)
                    }
                }
            },
        ) {
            Icon(
                imageVector = if (selected) selectedIcon else unselectedIcon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(21.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
            ),
            color = tint,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun BottomBarSlot(
    icon: ImageVector,
    label: String,
    badgeCount: Int,
    badgeColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        BadgedBox(
            badge = {
                if (badgeCount > 0) {
                    Badge(containerColor = badgeColor, contentColor = Color.White) {
                        Text(if (badgeCount > 99) "99+" else "$badgeCount", fontSize = 9.sp)
                    }
                }
            },
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(21.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
