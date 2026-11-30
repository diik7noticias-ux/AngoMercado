package com.example.ui.components

import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Feedback
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.data.EmotionalCategory
import com.example.data.FeedType
import com.example.data.ProductEntity
import com.example.data.ProductRepository
import com.example.data.SellerProfileEntity
import com.example.data.SocialFeedPostEntity
import com.example.ui.AppRoutes
import com.example.util.FormatUtils

/**
 * Nova TopAppBar unificada da Konexão:
 * - Esquerda: Logotipo + "Konexão" (Easter Egg: 10 cliques abre Admin)
 * - Centro: Avatar do utilizador (abre Perfil) ou botão "Entrar" (abre Login/Cadastro)
 * - Direita: Lupa (abre pesquisa em ecrã inteiro) + Sino de Notificações (com badge)
 */
@Composable
fun KonexaoTopBar(
    sellerProfile: SellerProfileEntity?,
    repository: ProductRepository,
    isSearchOpen: Boolean,
    hasActiveFilter: Boolean,
    unreadNotificationsCount: Int,
    onAdminEasterEggTriggered: () -> Unit,
    onProfileClick: () -> Unit,
    onLoginClick: () -> Unit,
    onToggleSearchOpen: () -> Unit,
    onOpenNotifications: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var tapCount by remember { mutableIntStateOf(0) }
    var lastTapMs by remember { mutableLongStateOf(0L) }

    val avatarFile = remember(sellerProfile?.avatarPath) {
        sellerProfile?.avatarPath?.let { repository.resolveMediaFile(it) }?.takeIf { it.exists() }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                // Esquerda: Logotipo + "Konexão" com Easter Egg (10 toques -> Admin)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            val now = SystemClock.uptimeMillis()
                            tapCount = if (now - lastTapMs <= 2500L) tapCount + 1 else 1
                            lastTapMs = now
                            when {
                                tapCount >= 10 -> {
                                    tapCount = 0
                                    onAdminEasterEggTriggered()
                                }
                                tapCount >= 7 -> {
                                    Toast.makeText(
                                        context,
                                        "Faltam ${10 - tapCount} toque(s) para o Admin",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            }
                        }
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                        .testTag("topbar_brand_logo"),
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Transparent,
                        modifier = Modifier.size(32.dp),
                    ) {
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
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }
                    Text(
                        text = "Konexão",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.3).sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                }

                // Centro: Avatar (se autenticado) ou "Entrar"
                Box(
                    modifier = Modifier.align(Alignment.Center),
                ) {
                    if (sellerProfile != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onProfileClick)
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .testTag("topbar_center_avatar"),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .size(32.dp)
                                    .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape),
                            ) {
                                if (avatarFile != null) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context).data(avatarFile).crossfade(true).build(),
                                        contentDescription = "Perfil de ${sellerProfile.name}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = sellerProfile.name.firstOrNull()?.uppercaseChar()?.toString() ?: "K",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                    }
                                }
                            }
                            Text(
                                text = sellerProfile.name.substringBefore(" ").take(12),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onLoginClick)
                                .testTag("topbar_login_button"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Person,
                                    contentDescription = "Entrar",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "Entrar",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    }
                }

                // Direita: Lupa + Notificações
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.align(Alignment.CenterEnd),
                ) {
                    IconButton(
                        onClick = onToggleSearchOpen,
                        modifier = Modifier.testTag("topbar_search_toggle"),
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
                                imageVector = when {
                                    isSearchOpen -> Icons.Outlined.Close
                                    hasActiveFilter -> Icons.Filled.Search
                                    else -> Icons.Outlined.Search
                                },
                                contentDescription = if (isSearchOpen) "Fechar pesquisa" else "Pesquisar",
                                tint = if (isSearchOpen || hasActiveFilter) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }

                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("topbar_notifications_button"),
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadNotificationsCount > 0) {
                                    Badge(containerColor = Color(0xFFEF4444), contentColor = Color.White) {
                                        Text(
                                            text = if (unreadNotificationsCount > 99) "99+" else "$unreadNotificationsCount",
                                            fontSize = 9.sp,
                                        )
                                    }
                                }
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Notifications,
                                contentDescription = "Notificações",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        }
    }
}

private data class SearchPersonItem(
    val name: String,
    val location: String,
    val badge: String,
    val isStore: Boolean,
)

/**
 * Pesquisa em ecrã inteiro abaixo da TopAppBar.
 * Mantém a barra de pesquisa existente + filtros em cascata (Província -> Município)
 * e mostra resultados unificados em Pessoas & Lojas, Mercado e Social & Notícias.
 */
@Composable
fun KonexaoFullscreenSearchOverlay(
    visible: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onClearSearch: () -> Unit,
    selectedProvince: String,
    onProvinceSelected: (String) -> Unit,
    selectedMunicipality: String,
    onMunicipalitySelected: (String) -> Unit,
    recentSearches: List<String>,
    products: List<ProductEntity>,
    socialPosts: List<SocialFeedPostEntity>,
    repository: ProductRepository,
    onProductClick: (String) -> Unit,
    onSocialPostClick: (SocialFeedPostEntity) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(enabled = visible, onBack = onClose)

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        val focusManager = LocalFocusManager.current
        val provinces = remember { listOf("Todas") + AngolaGeography.provinces }
        val municipalities = remember(selectedProvince) {
            if (selectedProvince == "Todas" || selectedProvince.isBlank()) {
                emptyList()
            } else {
                listOf("Todos") + AngolaGeography.getMunicipalities(selectedProvince)
            }
        }
        val cleanNeedle = searchQuery.trim().lowercase()

        val matchedProducts = remember(products, cleanNeedle, selectedProvince, selectedMunicipality) {
            products.filter { item ->
                if (item.isExpired()) return@filter false
                val matchesProv = selectedProvince == "Todas" ||
                    item.originProvince.equals(selectedProvince, ignoreCase = true) ||
                    item.targetProvince.equals(selectedProvince, ignoreCase = true)
                val matchesMun = selectedMunicipality == "Todos" ||
                    item.originMunicipality.equals(selectedMunicipality, ignoreCase = true) ||
                    item.targetMunicipality.equals(selectedMunicipality, ignoreCase = true)
                val matchesQuery = cleanNeedle.isEmpty() ||
                    item.title.lowercase().contains(cleanNeedle) ||
                    item.description.lowercase().contains(cleanNeedle) ||
                    item.sellerName.lowercase().contains(cleanNeedle) ||
                    item.category.lowercase().contains(cleanNeedle) ||
                    item.originProvince.lowercase().contains(cleanNeedle) ||
                    item.originMunicipality.lowercase().contains(cleanNeedle)
                matchesProv && matchesMun && matchesQuery
            }.take(20)
        }

        val matchedPosts = remember(socialPosts, cleanNeedle, selectedProvince, selectedMunicipality) {
            socialPosts.filter { post ->
                if (post.isExpired()) return@filter false
                val matchesProv = selectedProvince == "Todas" ||
                    post.authorLocation.contains(selectedProvince, ignoreCase = true)
                val matchesMun = selectedMunicipality == "Todos" ||
                    post.authorLocation.contains(selectedMunicipality, ignoreCase = true)
                val matchesQuery = cleanNeedle.isEmpty() ||
                    post.title.lowercase().contains(cleanNeedle) ||
                    post.description.lowercase().contains(cleanNeedle) ||
                    post.authorName.lowercase().contains(cleanNeedle) ||
                    post.authorLocation.lowercase().contains(cleanNeedle) ||
                    post.emotionalCategory.lowercase().contains(cleanNeedle)
                matchesProv && matchesMun && matchesQuery
            }.take(20)
        }

        val matchedPeople = remember(matchedProducts, matchedPosts, cleanNeedle) {
            val map = linkedMapOf<String, SearchPersonItem>()
            matchedProducts.forEach { prod ->
                val key = prod.sellerName.trim().lowercase()
                if (key.isNotBlank() && key !in map) {
                    map[key] = SearchPersonItem(
                        name = prod.sellerName,
                        location = "${prod.originMunicipality}, ${prod.originProvince}",
                        badge = if (prod.isStoreAuthor()) "Loja Oficial" else "Membro",
                        isStore = prod.isStoreAuthor(),
                    )
                }
            }
            matchedPosts.forEach { post ->
                val key = post.authorName.trim().lowercase()
                if (key.isNotBlank() && key !in map) {
                    val store = !post.isSeed && (post.isStoreAuthor() || post.authorBadge.contains("Loja", ignoreCase = true))
                    map[key] = SearchPersonItem(
                        name = post.authorName,
                        location = post.authorLocation.ifBlank { "Angola" },
                        badge = if (post.isSeed && post.authorBadge.isNotBlank()) post.authorBadge else if (store) "Loja Oficial" else "Membro",
                        isStore = store,
                    )
                }
            }
            val list = map.values.toList()
            if (cleanNeedle.isNotEmpty()) {
                list.filter { it.name.lowercase().contains(cleanNeedle) || it.location.lowercase().contains(cleanNeedle) }.take(8)
            } else {
                list.take(6)
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .fillMaxSize()
                .testTag("fullscreen_search_overlay"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 10.dp),
            ) {
                // Barra de pesquisa + botão OK
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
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
                                        text = if (selectedProvince == "Todas") {
                                            "Pesquisar em toda a Konexão..."
                                        } else {
                                            "Pesquisar em $selectedProvince..."
                                        },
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

                    Button(
                        onClick = {
                            onSubmitSearch()
                            focusManager.clearFocus()
                        },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(46.dp)
                            .testTag("search_submit_ok_button"),
                    ) {
                        Text("OK", fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Filtro em cascata: Província -> Município (preservado)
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
                                    text = if (province == "Todas") "Todas (Angola)" else province,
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

                if (municipalities.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(municipalities) { mun ->
                            val selected = selectedMunicipality == mun
                            FilterChip(
                                selected = selected,
                                onClick = { onMunicipalitySelected(mun) },
                                label = {
                                    Text(
                                        text = if (mun == "Todos") "Todos os municípios" else mun,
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

                if (recentSearches.isNotEmpty() && cleanNeedle.isEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Pesquisas recentes",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(recentSearches) { recent ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    onSearchQueryChange(recent)
                                    onSubmitSearch()
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.History,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                    )
                                },
                                label = { Text(recent, style = MaterialTheme.typography.labelMedium) },
                            )
                        }
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(top = 6.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                )

                // Resultados unificados
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (matchedPeople.isNotEmpty()) {
                        item {
                            Text(
                                text = "Pessoas & Lojas (${matchedPeople.size})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        items(matchedPeople, key = { "person_${it.name}" }) { person ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                                    .clickable {
                                        onSearchQueryChange(person.name)
                                        onSubmitSearch()
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (person.isStore) Color(0xFFD97706).copy(alpha = 0.16f) else MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(38.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = person.name.firstOrNull()?.uppercaseChar()?.toString() ?: "K",
                                                fontWeight = FontWeight.Bold,
                                                color = if (person.isStore) Color(0xFFB45309) else MaterialTheme.colorScheme.onPrimaryContainer,
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = person.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${person.badge} • ${person.location}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (matchedProducts.isNotEmpty()) {
                        item {
                            Text(
                                text = "Mercado (${matchedProducts.size})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFFB45309),
                            )
                        }
                        items(matchedProducts, key = { "prod_${it.id}" }) { product ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                                    .clickable {
                                        onClose()
                                        onProductClick(product.id)
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    val thumb = product.mediaFilenames().firstOrNull()
                                    val thumbFile = remember(thumb) { thumb?.let { repository.resolveMediaFile(it) } }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.size(48.dp),
                                    ) {
                                        if (thumbFile != null && thumbFile.exists()) {
                                            AsyncImage(
                                                model = ImageRequest.Builder(LocalContext.current).data(thumbFile).crossfade(true).build(),
                                                contentDescription = product.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        } else {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Outlined.Storefront, contentDescription = null, modifier = Modifier.size(20.dp))
                                            }
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = product.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${FormatUtils.formatPrice(product.priceKwanza, product.priceOnRequest)} • ${product.originMunicipality}, ${product.originProvince}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (matchedPosts.isNotEmpty()) {
                        item {
                            Text(
                                text = "Social & Notícias (${matchedPosts.size})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                        items(matchedPosts, key = { "post_${it.id}" }) { post ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                                    .clickable { onSocialPostClick(post) },
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Text(
                                        text = post.title.ifBlank { post.description.take(60) },
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val cat = if (post.feedType == FeedType.MUNDO) {
                                        "Giro Global"
                                    } else {
                                        EmotionalCategory.labelOf(post.emotionalCategory)
                                    }
                                    Text(
                                        text = "${post.authorName} • $cat • ${post.authorLocation}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    if (matchedPeople.isEmpty() && matchedProducts.isEmpty() && matchedPosts.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(36.dp),
                                )
                                Text(
                                    text = "Sem resultados para esta pesquisa",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                )
                                Text(
                                    text = "Tente outro termo ou ajuste os filtros de Província e Município. Lojas locais serão notificadas se ninguém tiver este item!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (cleanNeedle.isNotEmpty() || selectedProvince != "Todas") {
                                    TextButton(onClick = {
                                        onClearSearch()
                                        onProvinceSelected("Todas")
                                    }) {
                                        Text("Limpar filtros")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Nova Barra Inferior:
 * - Utilizador autenticado (5 botões): Carteira | Menu (abre Drawer) | Início | Conversas | + Publicar
 * - Visitante (2 botões): Início | + Publicar (sem Menu, Carteira ou Conversas)
 */
@Composable
fun KonexaoBottomBar(
    currentRoute: String?,
    isLoggedIn: Boolean,
    unreadChatsCount: Int,
    onOpenWallet: () -> Unit,
    onOpenMenuDrawer: () -> Unit,
    onOpenHome: () -> Unit,
    onOpenConversas: () -> Unit,
    onPublishClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
                horizontalArrangement = if (isLoggedIn) Arrangement.SpaceBetween else Arrangement.SpaceEvenly,
            ) {
                if (isLoggedIn) {
                    // 1. Carteira
                    BottomBarSlot(
                        icon = Icons.Outlined.AccountBalanceWallet,
                        label = "Carteira",
                        selected = currentRoute == AppRoutes.ROUTE_PLAN,
                        badgeCount = 0,
                        badgeColor = MaterialTheme.colorScheme.primary,
                        onClick = onOpenWallet,
                        testTag = "bottom_nav_wallet",
                        modifier = Modifier.weight(1f),
                    )

                    // 2. Menu (abre ModalNavigationDrawer)
                    BottomBarSlot(
                        icon = Icons.Outlined.Menu,
                        label = "Menu",
                        selected = currentRoute == AppRoutes.ROUTE_MENU,
                        badgeCount = 0,
                        badgeColor = MaterialTheme.colorScheme.primary,
                        onClick = onOpenMenuDrawer,
                        testTag = "bottom_nav_menu",
                        modifier = Modifier.weight(1f),
                    )
                }

                // 3. Centro destacado: Início
                val isHomeSelected = currentRoute == AppRoutes.ROUTE_HOME
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenHome)
                        .padding(vertical = 2.dp)
                        .testTag("bottom_nav_home"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isHomeSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                        shadowElevation = if (isHomeSelected) 4.dp else 1.dp,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isHomeSelected) Icons.Filled.Home else Icons.Outlined.Home,
                                contentDescription = "Início",
                                tint = if (isHomeSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }
                    Text(
                        text = "Início",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = if (isHomeSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                    )
                }

                if (isLoggedIn) {
                    // 4. Conversas
                    BottomBarSlot(
                        icon = if (currentRoute == AppRoutes.ROUTE_CONVERSAS) Icons.Filled.ChatBubble else Icons.Outlined.ChatBubbleOutline,
                        label = "Conversas",
                        selected = currentRoute == AppRoutes.ROUTE_CONVERSAS,
                        badgeCount = unreadChatsCount,
                        badgeColor = Color(0xFFEF4444),
                        onClick = onOpenConversas,
                        testTag = "bottom_nav_conversas",
                        modifier = Modifier.weight(1f),
                    )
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
                        color = MaterialTheme.colorScheme.secondary,
                        shadowElevation = 4.dp,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Publicar",
                                tint = MaterialTheme.colorScheme.onSecondary,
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
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

/**
 * Drawer lateral (ModalNavigationDrawer) com acesso a Perfil, Meus Anúncios & Impulsionar,
 * Painel B2B (exclusivo para Loja ou Empresa), Konexões, Guardados, Sugestões, Segurança e Admin.
 */
@Composable
fun KonexaoDrawerContent(
    sellerProfile: SellerProfileEntity?,
    repository: ProductRepository,
    onSelectMenuSection: (String) -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenAuth: () -> Unit,
    onLogout: () -> Unit,
    onCloseDrawer: () -> Unit,
) {
    val context = LocalContext.current
    val isStore = sellerProfile?.isStoreAccount() == true
    val avatarFile = remember(sellerProfile?.avatarPath) {
        sellerProfile?.avatarPath?.let { repository.resolveMediaFile(it) }?.takeIf { it.exists() }
    }

    ModalDrawerSheet(
        modifier = Modifier.widthIn(max = 310.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 18.dp),
        ) {
            // Drawer Header
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp),
                        ) {
                            if (avatarFile != null) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context).data(avatarFile).crossfade(true).build(),
                                    contentDescription = "Avatar",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = sellerProfile?.name?.firstOrNull()?.uppercaseChar()?.toString() ?: "K",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = sellerProfile?.name ?: "Visitante Konexão",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val roleLabel = when {
                                sellerProfile == null -> "Modo Visitante"
                                isStore -> "Loja Oficial • ${sellerProfile.accountNumber}"
                                else -> "Membro • ${sellerProfile.accountNumber}"
                            }
                            Text(
                                text = roleLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (sellerProfile != null) {
                        Text(
                            text = "Saldo: ${FormatUtils.formatDt(sellerProfile.walletBalanceKz)} • ${sellerProfile.originProvince}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            DrawerNavItem(
                icon = Icons.Outlined.Person,
                label = "Meu Perfil",
                testTag = "drawer_profile",
                onClick = {
                    onCloseDrawer()
                    onSelectMenuSection("PROFILE")
                },
            )
            DrawerNavItem(
                icon = Icons.Outlined.Bolt,
                label = "Meus Anúncios & Impulsionar",
                testTag = "drawer_my_ads",
                onClick = {
                    onCloseDrawer()
                    onSelectMenuSection("MY_ADS")
                },
            )
            if (isStore) {
                DrawerNavItem(
                    icon = Icons.Outlined.Analytics,
                    label = "Painel do Vendedor (B2B)",
                    testTag = "drawer_b2b_panel",
                    onClick = {
                        onCloseDrawer()
                        onSelectMenuSection("MOST_SEARCHED")
                    },
                )
            }
            DrawerNavItem(
                icon = Icons.Outlined.Group,
                label = "Konexões",
                testTag = "drawer_connections",
                onClick = {
                    onCloseDrawer()
                    onSelectMenuSection("CONNECTIONS")
                },
            )
            DrawerNavItem(
                icon = Icons.Outlined.BookmarkBorder,
                label = "Guardados & Estatísticas",
                testTag = "drawer_saved",
                onClick = {
                    onCloseDrawer()
                    onSelectMenuSection("SAVED")
                },
            )
            DrawerNavItem(
                icon = Icons.Outlined.Feedback,
                label = "Sugestões & Denúncias",
                testTag = "drawer_feedback",
                onClick = {
                    onCloseDrawer()
                    onSelectMenuSection("FEEDBACK")
                },
            )
            DrawerNavItem(
                icon = Icons.Outlined.Security,
                label = "Segurança, Biometria & Tema",
                testTag = "drawer_settings",
                onClick = {
                    onCloseDrawer()
                    onSelectMenuSection("SETTINGS")
                },
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp, horizontal = 14.dp))

            DrawerNavItem(
                icon = Icons.Outlined.AdminPanelSettings,
                label = "Painel Admin",
                testTag = "drawer_admin",
                onClick = {
                    onCloseDrawer()
                    onOpenAdmin()
                },
            )

            if (sellerProfile != null) {
                DrawerNavItem(
                    icon = Icons.AutoMirrored.Outlined.Logout,
                    label = "Sair da Conta",
                    testTag = "drawer_logout",
                    onClick = {
                        onCloseDrawer()
                        onLogout()
                    },
                )
            } else {
                DrawerNavItem(
                    icon = Icons.AutoMirrored.Outlined.Login,
                    label = "Entrar / Criar Conta",
                    testTag = "drawer_login",
                    onClick = {
                        onCloseDrawer()
                        onOpenAuth()
                    },
                )
            }
        }
    }
}

@Composable
private fun DrawerNavItem(
    icon: ImageVector,
    label: String,
    testTag: String,
    onClick: () -> Unit,
) {
    NavigationDrawerItem(
        icon = { Icon(imageVector = icon, contentDescription = label) },
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        selected = false,
        onClick = onClick,
        colors = NavigationDrawerItemDefaults.colors(),
        modifier = Modifier
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .testTag(testTag),
    )
}

@Composable
private fun BottomBarSlot(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    badgeCount: Int,
    badgeColor: Color,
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
                tint = tint,
                modifier = Modifier.size(21.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            ),
            color = tint,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
