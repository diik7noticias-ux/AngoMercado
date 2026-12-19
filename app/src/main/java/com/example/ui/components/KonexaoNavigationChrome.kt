package com.example.ui.components

import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CircleNotifications
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.ManageSearch
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.BluetoothConnected
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CircleNotifications
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Feedback
import androidx.compose.material.icons.outlined.FilterAltOff
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.ManageSearch
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.AccountType
import com.example.data.AngolaGeography
import com.example.data.EmotionalCategory
import com.example.data.FeedType
import com.example.data.ProductEntity
import com.example.data.ProductRepository
import com.example.data.SellerProfileEntity
import com.example.data.SocialFeedPostEntity
import com.example.util.FormatUtils
import com.example.util.PublishAttachmentCodec

/**
 * TopAppBar da tela inicial (Feed) da Konexão:
 * - Esquerda: Logotipo + "Konexão" (Acesso secreto exclusivo: 17 cliques abre Admin)
 * - Centro: Avatar do utilizador (abre Perfil) ou botão "Entrar" (abre Login/Cadastro)
 * - Direita: Conversas (apenas logado), Notificações (badge vermelho) e Lupa (pesquisa)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KonexaoTopBar(
    sellerProfile: SellerProfileEntity?,
    repository: ProductRepository,
    isSearchOpen: Boolean,
    hasActiveFilter: Boolean,
    unreadChatsCount: Int = 0,
    unreadNotificationsCount: Int = 0,
    isOnline: Boolean = true,
    isBluetoothP2pActive: Boolean = false,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    onAdminEasterEggTriggered: () -> Unit,
    onProfileClick: () -> Unit,
    onLoginClick: () -> Unit,
    onConversasClick: () -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    onToggleSearchOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isDark = isSystemInDarkTheme()
    var tapCount by remember { mutableIntStateOf(0) }
    var lastTapMs by remember { mutableLongStateOf(0L) }

    val avatarFile = remember(sellerProfile?.avatarPath) {
        sellerProfile?.avatarPath?.let { repository.resolveMediaFile(it) }?.takeIf { it.exists() }
    }

    val okGreen = if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D)
    val offlineRed = if (isDark) Color(0xFFF87171) else Color(0xFFDC2626)
    val statusColor = if (isOnline) okGreen else offlineRed
    val statusStripBg = if (isOnline) {
        if (isDark) Color(0xFF14532D).copy(alpha = 0.65f) else Color(0xFFDCFCE7)
    } else {
        if (isDark) Color(0xFF7F1D1D).copy(alpha = 0.70f) else Color(0xFFFEE2E2)
    }

    TopAppBar(
        modifier = modifier,
        expandedHeight = 56.dp,
        windowInsets = TopAppBarDefaults.windowInsets,
        scrollBehavior = scrollBehavior,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            scrolledContainerColor = MaterialTheme.colorScheme.surface,
        ),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                // Esquerda: Logotipo + "konexão" (com faixa fina verde/vermelha abaixo) e acesso secreto (17 toques -> Admin)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            val now = SystemClock.uptimeMillis()
                            tapCount = if (now - lastTapMs <= 2500L) tapCount + 1 else 1
                            lastTapMs = now
                            when {
                                tapCount >= 17 -> {
                                    tapCount = 0
                                    onAdminEasterEggTriggered()
                                }
                                tapCount >= 14 -> {
                                    Toast.makeText(
                                        context,
                                        "Faltam ${17 - tapCount} toque(s) para o Admin",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            }
                        }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                        .testTag("topbar_brand_logo"),
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF1C2574),
                        modifier = Modifier.size(36.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.konexao_logo_1796584253779),
                            contentDescription = "Logotipo konexão",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "konexão",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.4).sp,
                                lineHeight = 18.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = statusStripBg,
                            border = BorderStroke(0.5.dp, statusColor.copy(alpha = 0.5f)),
                            modifier = Modifier.testTag("topbar_internet_status_subtitle"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(statusColor),
                                )
                                Text(
                                    text = if (isOnline) "Com Internet" else "Sem Internet",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.5.sp,
                                        lineHeight = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = statusColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (!isOnline && isBluetoothP2pActive) {
                                    Icon(
                                        imageVector = Icons.Outlined.BluetoothConnected,
                                        contentDescription = "Bluetooth P2P ativo",
                                        tint = statusColor,
                                        modifier = Modifier
                                            .size(10.dp)
                                            .testTag("status_bar_p2p_icon"),
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                // Centro: Avatar (se autenticado) ou "Entrar"
                Box(
                    contentAlignment = Alignment.Center,
                ) {
                    if (sellerProfile != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onProfileClick)
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                                .testTag("topbar_center_avatar"),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .size(30.dp)
                                    .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape),
                            ) {
                                if (avatarFile != null) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context).data(avatarFile).crossfade(true).build(),
                                        contentDescription = "Perfil de ${sellerProfile.name}",
                                        contentScale = ContentScale.Crop,
                                        alignment = Alignment.TopCenter,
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
                                text = sellerProfile.name.substringBefore(" ").take(10),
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

                Spacer(modifier = Modifier.weight(1f))
            }
        },
        actions = {
            if (sellerProfile != null) {
                IconButton(
                    onClick = onConversasClick,
                    modifier = Modifier
                        .size(42.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("topbar_conversas_button"),
                ) {
                    BadgedBox(
                        badge = {
                            if (unreadChatsCount > 0) {
                                Badge(
                                    containerColor = Color(0xFFEF4444),
                                    contentColor = Color.White,
                                    modifier = Modifier.testTag("topbar_conversas_badge"),
                                ) {
                                    Text(
                                        text = if (unreadChatsCount > 99) "99+" else "$unreadChatsCount",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    )
                                }
                            }
                        },
                    ) {
                        Icon(
                            imageVector = if (unreadChatsCount > 0) {
                                Icons.Filled.Forum
                            } else {
                                Icons.Outlined.Forum
                            },
                            contentDescription = "Conversas",
                            tint = if (unreadChatsCount > 0) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
                IconButton(
                    onClick = onNotificationsClick,
                    modifier = Modifier
                        .size(42.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("topbar_notifications_button"),
                ) {
                    BadgedBox(
                        badge = {
                            if (unreadNotificationsCount > 0) {
                                Badge(
                                    containerColor = Color(0xFFEF4444),
                                    contentColor = Color.White,
                                    modifier = Modifier.testTag("topbar_notifications_badge"),
                                ) {
                                    Text(
                                        text = if (unreadNotificationsCount > 99) "99+" else "$unreadNotificationsCount",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    )
                                }
                            }
                        },
                    ) {
                        Icon(
                            imageVector = if (unreadNotificationsCount > 0) {
                                Icons.Filled.CircleNotifications
                            } else {
                                Icons.Outlined.CircleNotifications
                            },
                            contentDescription = "Notificações",
                            tint = if (unreadNotificationsCount > 0) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }
            IconButton(
                onClick = onToggleSearchOpen,
                modifier = Modifier
                    .size(42.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("topbar_search_toggle"),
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
                            hasActiveFilter -> Icons.Filled.ManageSearch
                            else -> Icons.Outlined.ManageSearch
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
        },
    )
}

private data class SearchPersonItem(
    val name: String,
    val location: String,
    val badge: String,
    val isStore: Boolean,
    val isCompany: Boolean = false,
    val isSponsored: Boolean = false,
    val originProvince: String = "",
    val originMunicipality: String = "",
)

@Composable
private fun rememberHighlightedText(
    text: String,
    query: String,
    highlightColor: Color = MaterialTheme.colorScheme.primary,
    highlightWeight: FontWeight = FontWeight.Bold,
): AnnotatedString {
    return remember(text, query, highlightColor, highlightWeight) {
        val cleanQ = query.trim()
        if (cleanQ.isBlank() || text.isBlank()) {
            AnnotatedString(text)
        } else {
            val builder = AnnotatedString.Builder()
            val lowerText = text.lowercase()
            val tokens = if (cleanQ.length == 1) {
                listOf(cleanQ.lowercase())
            } else {
                cleanQ.lowercase().split("\\s+".toRegex()).filter { it.isNotBlank() }
            }
            if (tokens.isEmpty()) {
                AnnotatedString(text)
            } else {
                val ranges = mutableListOf<IntRange>()
                tokens.forEach { token ->
                    var start = 0
                    while (start < lowerText.length) {
                        val idx = lowerText.indexOf(token, start)
                        if (idx == -1) break
                        ranges.add(idx until (idx + token.length))
                        start = idx + token.length
                    }
                }
                if (ranges.isEmpty()) {
                    AnnotatedString(text)
                } else {
                    ranges.sortBy { it.first }
                    val merged = mutableListOf<IntRange>()
                    for (r in ranges) {
                        if (merged.isEmpty()) {
                            merged.add(r)
                        } else {
                            val last = merged.last()
                            if (r.first <= last.last + 1) {
                                merged[merged.lastIndex] = last.first..maxOf(last.last, r.last)
                            } else {
                                merged.add(r)
                            }
                        }
                    }
                    var curr = 0
                    for (r in merged) {
                        if (r.first > curr) {
                            builder.append(text.substring(curr, r.first))
                        }
                        builder.pushStyle(SpanStyle(fontWeight = highlightWeight, color = highlightColor))
                        builder.append(text.substring(r.first, minOf(r.last + 1, text.length)))
                        builder.pop()
                        curr = r.last + 1
                    }
                    if (curr < text.length) {
                        builder.append(text.substring(curr))
                    }
                    builder.toAnnotatedString()
                }
            }
        }
    }
}

private fun extractSearchSnippet(
    rawText: String,
    query: String,
    maxChars: Int = 85,
): String {
    val text = PublishAttachmentCodec.friendlyPreviewText(rawText)
    if (text.length <= maxChars) return text
    val cleanQ = query.trim().lowercase()
    val tokens = if (cleanQ.length == 1) {
        listOf(cleanQ)
    } else {
        cleanQ.split("\\s+".toRegex()).filter { it.isNotBlank() }
    }
    if (tokens.isEmpty()) return text.take(maxChars).trimEnd() + "..."
    val lower = text.lowercase()
    val firstMatch = tokens.map { lower.indexOf(it) }.filter { it >= 0 }.minOrNull() ?: -1
    if (firstMatch < 0 || firstMatch <= 25) {
        return text.take(maxChars).trimEnd() + "..."
    }
    val start = (firstMatch - 20).coerceAtLeast(0)
    val end = (start + maxChars).coerceAtMost(text.length)
    val prefix = if (start > 0) "..." else ""
    val suffix = if (end < text.length) "..." else ""
    return prefix + text.substring(start, end).trim() + suffix
}

@Composable
private fun SearchPersonBadge(
    badge: String,
    isSponsored: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (isSponsored) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color(0xFFFEF3C7),
                border = BorderStroke(1.dp, Color(0xFFF59E0B)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = "Patrocinado",
                        tint = Color(0xFFD97706),
                        modifier = Modifier.size(11.dp),
                    )
                    Text(
                        text = "Patrocinado",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                        color = Color(0xFFB45309),
                    )
                }
            }
        }
        val (badgeBg, badgeText, badgeColor) = when {
            badge.contains("Empresa", ignoreCase = true) -> Triple(Color(0xFFEDE9FE), "Empresa", Color(0xFF4F46E5))
            badge.contains("Loja", ignoreCase = true) -> Triple(Color(0xFFFEF3C7), "Loja Oficial", Color(0xFFB45309))
            badge.contains("Verificad", ignoreCase = true) -> Triple(Color(0xFFDBEAFE), "Verificado", Color(0xFF2563EB))
            else -> Triple(MaterialTheme.colorScheme.surfaceVariant, "Básico", MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = badgeBg,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (badge.contains("Verificad", ignoreCase = true)) {
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = null,
                        tint = badgeColor,
                        modifier = Modifier.size(11.dp),
                    )
                } else if (badge.contains("Loja", ignoreCase = true)) {
                    Icon(
                        imageVector = Icons.Outlined.Storefront,
                        contentDescription = null,
                        tint = badgeColor,
                        modifier = Modifier.size(11.dp),
                    )
                }
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 10.sp),
                    color = badgeColor,
                )
            }
        }
    }
}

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
        val keyboardController = LocalSoftwareKeyboardController.current
        val focusRequester = remember { FocusRequester() }

        var executedQuery by remember { mutableStateOf("") }
        var hasExecutedSearch by remember { mutableStateOf(false) }
        var selectedCategoryTab by remember { mutableStateOf("TODOS") }

        LaunchedEffect(visible) {
            if (visible) {
                hasExecutedSearch = false
                executedQuery = ""
                selectedCategoryTab = "TODOS"
                delay(120L)
                focusRequester.requestFocus()
                keyboardController?.show()
            } else {
                hasExecutedSearch = false
                executedQuery = ""
                selectedCategoryTab = "TODOS"
            }
        }

        val runSearch = {
            val q = searchQuery.trim()
            executedQuery = q
            hasExecutedSearch = true
            selectedCategoryTab = "TODOS"
            onSubmitSearch()
            focusManager.clearFocus()
            keyboardController?.hide()
        }

        val resetOverlaySearchAndFilters = {
            executedQuery = ""
            hasExecutedSearch = false
            selectedCategoryTab = "TODOS"
            onClearSearch()
            onProvinceSelected("Todas")
            focusManager.clearFocus()
        }

        val hasAnyOverlayFilter = searchQuery.isNotBlank() ||
            executedQuery.isNotBlank() ||
            hasExecutedSearch ||
            selectedProvince != "Todas" ||
            selectedMunicipality != "Todos" ||
            selectedCategoryTab != "TODOS"

        val provinces = remember { listOf("Todas") + AngolaGeography.provinces }
        val municipalities = remember(selectedProvince) {
            if (selectedProvince == "Todas" || selectedProvince.isBlank()) {
                emptyList()
            } else {
                listOf("Todos") + AngolaGeography.getMunicipalities(selectedProvince)
            }
        }
        val cleanNeedle = executedQuery.trim().lowercase()

        val matchedProducts = remember(products, cleanNeedle, selectedProvince, selectedMunicipality, hasExecutedSearch) {
            if (!hasExecutedSearch) return@remember emptyList()
            val filtered = products.filter { item ->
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
            }

            // Priorização:
            // 0: Patrocinados (TOPO ABSOLUTO)
            // 1: Empresa
            // 2: Loja Oficial
            // 3: Verificado
            // 4: Básico
            filtered.sortedWith(
                compareBy(
                    { prod ->
                        when {
                            prod.isSponsorActive() -> 0
                            prod.sellerName.contains("Empresa", ignoreCase = true) -> 1
                            prod.isStoreAuthor() -> 2
                            prod.sellerVerified -> 3
                            else -> 4
                        }
                    },
                    { prod ->
                        // Proximidade geográfica (mesmo município primeiro, depois mesma província)
                        when {
                            selectedMunicipality != "Todos" && selectedMunicipality.isNotBlank() &&
                                (prod.originMunicipality.equals(selectedMunicipality, ignoreCase = true) || prod.targetMunicipality.equals(selectedMunicipality, ignoreCase = true)) -> 0
                            selectedProvince != "Todas" && selectedProvince.isNotBlank() &&
                                (prod.originProvince.equals(selectedProvince, ignoreCase = true) || prod.targetProvince.equals(selectedProvince, ignoreCase = true)) -> 1
                            else -> 2
                        }
                    },
                    { prod ->
                        val titleLower = prod.title.lowercase()
                        when {
                            titleLower == cleanNeedle -> 0
                            titleLower.startsWith(cleanNeedle) -> 1
                            titleLower.contains(cleanNeedle) -> 2
                            else -> 3
                        }
                    },
                    { -it.createdAt }
                )
            ).take(25)
        }

        val matchedPosts = remember(socialPosts, cleanNeedle, selectedProvince, selectedMunicipality, hasExecutedSearch) {
            if (!hasExecutedSearch) return@remember emptyList()
            val filtered = socialPosts.filter { post ->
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
            }

            // Priorização:
            // 0: Patrocinados (TOPO ABSOLUTO)
            // 1: Empresa
            // 2: Loja Oficial
            // 3: Verificado
            // 4: Básico
            filtered.sortedWith(
                compareBy(
                    { post ->
                        when {
                            post.isSponsorActive() -> 0
                            post.authorBadge.contains("Empresa", ignoreCase = true) -> 1
                            post.authorBadge.contains("Loja", ignoreCase = true) || post.isStoreAuthor() -> 2
                            post.authorBadge.contains("Verificad", ignoreCase = true) || post.isSeed -> 3
                            else -> 4
                        }
                    },
                    { post ->
                        when {
                            selectedMunicipality != "Todos" && selectedMunicipality.isNotBlank() &&
                                post.authorLocation.contains(selectedMunicipality, ignoreCase = true) -> 0
                            selectedProvince != "Todas" && selectedProvince.isNotBlank() &&
                                post.authorLocation.contains(selectedProvince, ignoreCase = true) -> 1
                            else -> 2
                        }
                    },
                    { post ->
                        val titleLower = post.title.lowercase()
                        when {
                            titleLower == cleanNeedle -> 0
                            titleLower.startsWith(cleanNeedle) -> 1
                            titleLower.contains(cleanNeedle) -> 2
                            else -> 3
                        }
                    },
                    { -it.createdAt }
                )
            ).take(25)
        }

        val matchedPeople = remember(products, socialPosts, cleanNeedle, selectedProvince, selectedMunicipality, hasExecutedSearch) {
            if (!hasExecutedSearch) return@remember emptyList()
            val map = linkedMapOf<String, SearchPersonItem>()

            products.forEach { prod ->
                val key = prod.sellerName.trim().lowercase()
                if (key.isNotBlank()) {
                    val isSponsor = prod.isSponsorActive()
                    val existing = map[key]
                    val isCompany = existing?.isCompany == true
                    val isStore = existing?.isStore == true || prod.isStoreAuthor()
                    val isSponsored = existing?.isSponsored == true || isSponsor
                    val badge = when {
                        isCompany -> "Empresa"
                        isStore -> "Loja Oficial"
                        prod.sellerVerified || existing?.badge == "Verificado" -> "Verificado"
                        else -> "Básico"
                    }
                    map[key] = SearchPersonItem(
                        name = prod.sellerName,
                        location = "${prod.originMunicipality}, ${prod.originProvince}",
                        badge = badge,
                        isStore = isStore,
                        isCompany = isCompany,
                        isSponsored = isSponsored,
                        originProvince = prod.originProvince,
                        originMunicipality = prod.originMunicipality,
                    )
                }
            }

            socialPosts.forEach { post ->
                val key = post.authorName.trim().lowercase()
                if (key.isNotBlank()) {
                    val isSponsor = post.isSponsorActive()
                    val isCompanyPost = post.authorBadge.contains("Empresa", ignoreCase = true)
                    val isStorePost = !isCompanyPost && (post.isStoreAuthor() || post.authorBadge.contains("Loja", ignoreCase = true))
                    val isVerifiedPost = !isCompanyPost && !isStorePost && (post.authorBadge.contains("Verificad", ignoreCase = true) || post.isSeed)

                    val existing = map[key]
                    val isCompany = existing?.isCompany == true || isCompanyPost
                    val isStore = existing?.isStore == true || isStorePost
                    val isSponsored = existing?.isSponsored == true || isSponsor

                    val badge = when {
                        isCompany -> "Empresa"
                        isStore -> "Loja Oficial"
                        isVerifiedPost || existing?.badge == "Verificado" -> "Verificado"
                        else -> existing?.badge ?: "Básico"
                    }
                    val loc = if (post.authorLocation.isNotBlank()) post.authorLocation else existing?.location ?: "Angola"
                    map[key] = SearchPersonItem(
                        name = post.authorName,
                        location = loc,
                        badge = badge,
                        isStore = isStore,
                        isCompany = isCompany,
                        isSponsored = isSponsored,
                        originProvince = existing?.originProvince ?: "",
                        originMunicipality = existing?.originMunicipality ?: "",
                    )
                }
            }

            val filtered = map.values.filter { person ->
                val matchesProv = selectedProvince == "Todas" ||
                    person.location.contains(selectedProvince, ignoreCase = true) ||
                    person.originProvince.contains(selectedProvince, ignoreCase = true)
                val matchesMun = selectedMunicipality == "Todos" ||
                    person.location.contains(selectedMunicipality, ignoreCase = true) ||
                    person.originMunicipality.contains(selectedMunicipality, ignoreCase = true)
                val matchesQuery = cleanNeedle.isEmpty() ||
                    person.name.lowercase().contains(cleanNeedle) ||
                    person.location.lowercase().contains(cleanNeedle) ||
                    person.badge.lowercase().contains(cleanNeedle)
                matchesProv && matchesMun && matchesQuery
            }

            // Priorização:
            // 0: Patrocinados (TOPO ABSOLUTO)
            // 1: Empresa
            // 2: Loja Oficial
            // 3: Verificado
            // 4: Básico
            filtered.sortedWith(
                compareBy(
                    { person ->
                        when {
                            person.isSponsored -> 0
                            person.badge.contains("Empresa", ignoreCase = true) || person.isCompany -> 1
                            person.badge.contains("Loja", ignoreCase = true) || person.isStore -> 2
                            person.badge.contains("Verificad", ignoreCase = true) -> 3
                            else -> 4
                        }
                    },
                    { person ->
                        when {
                            selectedMunicipality != "Todos" && selectedMunicipality.isNotBlank() &&
                                person.location.contains(selectedMunicipality, ignoreCase = true) -> 0
                            selectedProvince != "Todas" && selectedProvince.isNotBlank() &&
                                person.location.contains(selectedProvince, ignoreCase = true) -> 1
                            else -> 2
                        }
                    },
                    { person ->
                        val nameLower = person.name.lowercase()
                        when {
                            nameLower == cleanNeedle -> 0
                            nameLower.startsWith(cleanNeedle) -> 1
                            else -> 2
                        }
                    }
                )
            ).take(12)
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
                                    onValueChange = { newVal ->
                                        onSearchQueryChange(newVal)
                                        if (hasExecutedSearch && newVal.trim() != executedQuery) {
                                            hasExecutedSearch = false
                                        }
                                    },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(
                                        onSearch = { runSearch() },
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(focusRequester)
                                        .testTag("subtopbar_search_input"),
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        onClearSearch()
                                        executedQuery = ""
                                        hasExecutedSearch = false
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
                        onClick = { runSearch() },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(46.dp)
                            .testTag("search_submit_ok_button"),
                    ) {
                        Text("OK", fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Filtro em cascata: Limpar filtro (quando ativo) + Província -> Município
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (hasAnyOverlayFilter) {
                        item(key = "search_clear_filters_chip") {
                            FilterChip(
                                selected = true,
                                onClick = resetOverlaySearchAndFilters,
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.FilterAltOff,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp),
                                    )
                                },
                                label = {
                                    Text(
                                        text = "Limpar filtro",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.onErrorContainer,
                                ),
                                modifier = Modifier.testTag("search_overlay_clear_filters_chip"),
                            )
                        }
                    }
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

                if (!hasExecutedSearch) {
                    if (recentSearches.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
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
                                        executedQuery = recent.trim()
                                        hasExecutedSearch = true
                                        onSubmitSearch()
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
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

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                modifier = Modifier.size(64.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(32.dp),
                                    )
                                }
                            }
                            Text(
                                text = "O que procura na Konexão?",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "Digite o termo e clique em OK ou Enter no teclado para pesquisar.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                } else {
                    val totalMatches = matchedPeople.size + matchedProducts.size + matchedPosts.size
                    HorizontalDivider(
                        modifier = Modifier.padding(top = 4.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    )

                    // Abas de filtro rápido por vertical
                    if (totalMatches > 0) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            item {
                                FilterChip(
                                    selected = selectedCategoryTab == "TODOS",
                                    onClick = { selectedCategoryTab = "TODOS" },
                                    label = { Text("Tudo ($totalMatches)", style = MaterialTheme.typography.labelMedium) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    ),
                                    modifier = Modifier.testTag("search_tab_todos"),
                                )
                            }
                            if (matchedPeople.isNotEmpty()) {
                                item {
                                    FilterChip(
                                        selected = selectedCategoryTab == "PESSOAS",
                                        onClick = { selectedCategoryTab = "PESSOAS" },
                                        label = { Text("Pessoas & Lojas (${matchedPeople.size})", style = MaterialTheme.typography.labelMedium) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        ),
                                        modifier = Modifier.testTag("search_tab_pessoas"),
                                    )
                                }
                            }
                            if (matchedProducts.isNotEmpty()) {
                                item {
                                    FilterChip(
                                        selected = selectedCategoryTab == "MERCADO",
                                        onClick = { selectedCategoryTab = "MERCADO" },
                                        label = { Text("Mercado (${matchedProducts.size})", style = MaterialTheme.typography.labelMedium) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        ),
                                        modifier = Modifier.testTag("search_tab_mercado"),
                                    )
                                }
                            }
                            if (matchedPosts.isNotEmpty()) {
                                item {
                                    FilterChip(
                                        selected = selectedCategoryTab == "SOCIAL",
                                        onClick = { selectedCategoryTab = "SOCIAL" },
                                        label = { Text("Social & Notícias (${matchedPosts.size})", style = MaterialTheme.typography.labelMedium) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        ),
                                        modifier = Modifier.testTag("search_tab_social"),
                                    )
                                }
                            }
                        }
                    }

                    // Resultados unificados
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val showPeople = (selectedCategoryTab == "TODOS" || selectedCategoryTab == "PESSOAS") && matchedPeople.isNotEmpty()
                        val showProducts = (selectedCategoryTab == "TODOS" || selectedCategoryTab == "MERCADO") && matchedProducts.isNotEmpty()
                        val showPosts = (selectedCategoryTab == "TODOS" || selectedCategoryTab == "SOCIAL") && matchedPosts.isNotEmpty()

                        if (showPeople) {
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
                                        .border(
                                            width = if (person.isSponsored) 1.5.dp else 1.dp,
                                            color = if (person.isSponsored) Color(0xFFF59E0B) else MaterialTheme.colorScheme.outlineVariant,
                                            shape = RoundedCornerShape(12.dp),
                                        )
                                        .clickable {
                                            onSearchQueryChange(person.name)
                                            executedQuery = person.name.trim()
                                            hasExecutedSearch = true
                                            selectedCategoryTab = "TODOS"
                                            onSubmitSearch()
                                            focusManager.clearFocus()
                                            keyboardController?.hide()
                                        },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        val avatarBg = when {
                                            person.isSponsored -> Color(0xFFFEF3C7)
                                            person.badge.contains("Empresa", true) -> Color(0xFFEDE9FE)
                                            person.isStore -> Color(0xFFFEF3C7)
                                            person.badge.contains("Verificad", true) -> Color(0xFFDBEAFE)
                                            else -> MaterialTheme.colorScheme.primaryContainer
                                        }
                                        val avatarTextColor = when {
                                            person.isSponsored -> Color(0xFFB45309)
                                            person.badge.contains("Empresa", true) -> Color(0xFF4F46E5)
                                            person.isStore -> Color(0xFFB45309)
                                            person.badge.contains("Verificad", true) -> Color(0xFF2563EB)
                                            else -> MaterialTheme.colorScheme.onPrimaryContainer
                                        }
                                        Surface(
                                            shape = CircleShape,
                                            color = avatarBg,
                                            modifier = Modifier.size(40.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = person.name.firstOrNull()?.uppercaseChar()?.toString() ?: "K",
                                                    fontWeight = FontWeight.Bold,
                                                    color = avatarTextColor,
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Text(
                                                    text = rememberHighlightedText(person.name, executedQuery),
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false),
                                                )
                                                SearchPersonBadge(badge = person.badge, isSponsored = person.isSponsored)
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Text(
                                                    text = rememberHighlightedText(person.location, executedQuery),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                if (selectedMunicipality != "Todos" && selectedMunicipality.isNotBlank() &&
                                                    person.location.contains(selectedMunicipality, ignoreCase = true)
                                                ) {
                                                    Text(
                                                        text = "• No seu município",
                                                        style = MaterialTheme.typography.bodySmall.copy(
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = MaterialTheme.colorScheme.primary,
                                                        ),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (showProducts) {
                            item {
                                Text(
                                    text = "Mercado (${matchedProducts.size})",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFFB45309),
                                )
                            }
                            items(matchedProducts, key = { "prod_${it.id}" }) { product ->
                                val isSponsored = product.isSponsorActive()
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(
                                            width = if (isSponsored) 1.5.dp else 1.dp,
                                            color = if (isSponsored) Color(0xFFF59E0B) else MaterialTheme.colorScheme.outlineVariant,
                                            shape = RoundedCornerShape(12.dp),
                                        )
                                        .clickable {
                                            resetOverlaySearchAndFilters()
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
                                            modifier = Modifier.size(54.dp),
                                        ) {
                                            if (thumbFile != null && thumbFile.exists()) {
                                                AsyncImage(
                                                    model = ImageRequest.Builder(LocalContext.current).data(thumbFile).crossfade(true).build(),
                                                    contentDescription = product.title,
                                                    contentScale = ContentScale.Crop,
                                                    alignment = Alignment.TopCenter,
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            } else {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(Icons.Outlined.Storefront, contentDescription = null, modifier = Modifier.size(22.dp))
                                                }
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Text(
                                                    text = rememberHighlightedText(product.title, executedQuery),
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false),
                                                )
                                                if (isSponsored) {
                                                    Surface(
                                                        shape = RoundedCornerShape(4.dp),
                                                        color = Color(0xFFFEF3C7),
                                                        border = BorderStroke(1.dp, Color(0xFFF59E0B)),
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                        ) {
                                                            Icon(Icons.Filled.Bolt, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(10.dp))
                                                            Text(
                                                                text = "Patrocinado",
                                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                                                color = Color(0xFFB45309),
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            if (product.description.isNotBlank()) {
                                                val snippet = extractSearchSnippet(product.description, executedQuery)
                                                if (snippet.isNotBlank() && snippet.lowercase() != product.title.lowercase()) {
                                                    Text(
                                                        text = rememberHighlightedText(snippet, executedQuery),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Text(
                                                    text = FormatUtils.formatPrice(product.priceKwanza, product.priceOnRequest),
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFFB45309),
                                                    ),
                                                )
                                                Text(
                                                    text = "• ${product.sellerName}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                if (product.isStoreAuthor()) {
                                                    Surface(shape = RoundedCornerShape(4.dp), color = Color(0xFFFEF3C7)) {
                                                        Text(
                                                            text = "Loja Oficial",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                                            color = Color(0xFFB45309),
                                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                                        )
                                                    }
                                                } else if (product.sellerVerified) {
                                                    Icon(Icons.Filled.Verified, contentDescription = "Verificado", tint = Color(0xFF2563EB), modifier = Modifier.size(12.dp))
                                                }
                                                Text(
                                                    text = "• ${product.originMunicipality}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                if (selectedMunicipality != "Todos" && selectedMunicipality.isNotBlank() &&
                                                    (product.originMunicipality.equals(selectedMunicipality, ignoreCase = true) || product.targetMunicipality.equals(selectedMunicipality, ignoreCase = true))
                                                ) {
                                                    Text(
                                                        text = "• No seu município",
                                                        style = MaterialTheme.typography.bodySmall.copy(
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = MaterialTheme.colorScheme.primary,
                                                        ),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (showPosts) {
                            item {
                                Text(
                                    text = "Social & Notícias (${matchedPosts.size})",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                            items(matchedPosts, key = { "post_${it.id}" }) { post ->
                                val isSponsored = post.isSponsorActive()
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(
                                            width = if (isSponsored) 1.5.dp else 1.dp,
                                            color = if (isSponsored) Color(0xFFF59E0B) else MaterialTheme.colorScheme.outlineVariant,
                                            shape = RoundedCornerShape(12.dp),
                                        )
                                        .clickable {
                                            resetOverlaySearchAndFilters()
                                            onClose()
                                            onSocialPostClick(post)
                                        },
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = rememberHighlightedText(
                                                    post.title.ifBlank { PublishAttachmentCodec.friendlyPreviewText(post.description).take(60) },
                                                    executedQuery,
                                                ),
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false),
                                            )
                                            if (isSponsored) {
                                                Surface(
                                                    shape = RoundedCornerShape(4.dp),
                                                    color = Color(0xFFFEF3C7),
                                                    border = BorderStroke(1.dp, Color(0xFFF59E0B)),
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                    ) {
                                                        Icon(Icons.Filled.Bolt, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(10.dp))
                                                        Text(
                                                            text = "Patrocinado",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                                            color = Color(0xFFB45309),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        if (post.description.isNotBlank()) {
                                            val snippet = extractSearchSnippet(post.description, executedQuery)
                                            if (snippet.isNotBlank() && snippet.lowercase() != post.title.lowercase()) {
                                                Text(
                                                    text = rememberHighlightedText(snippet, executedQuery),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                        val cat = if (post.feedType == FeedType.MUNDO) {
                                            "Giro Global"
                                        } else {
                                            EmotionalCategory.labelOf(post.emotionalCategory)
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Text(
                                                text = rememberHighlightedText(post.authorName, executedQuery),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            if (post.authorBadge.isNotBlank()) {
                                                val badgeColor = when {
                                                    post.authorBadge.contains("Empresa", ignoreCase = true) -> Color(0xFF4F46E5)
                                                    post.authorBadge.contains("Loja", ignoreCase = true) -> Color(0xFFB45309)
                                                    post.authorBadge.contains("Verificad", ignoreCase = true) -> Color(0xFF2563EB)
                                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                                Text(
                                                    text = "• ${post.authorBadge}",
                                                    style = MaterialTheme.typography.bodySmall.copy(color = badgeColor, fontWeight = FontWeight.SemiBold),
                                                )
                                            }
                                            Text(
                                                text = "• $cat • ${post.authorLocation}",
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
                                    if (hasAnyOverlayFilter) {
                                        TextButton(
                                            onClick = resetOverlaySearchAndFilters,
                                            modifier = Modifier.testTag("search_empty_clear_filters_button"),
                                        ) {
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
    onOpenMyPosts: () -> Unit = { onSelectMenuSection("MY_ADS") },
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
                                    alignment = Alignment.TopCenter,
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
                icon = Icons.Outlined.Menu,
                label = "Menu Geral de Serviços",
                testTag = "drawer_hub",
                onClick = {
                    onCloseDrawer()
                    onSelectMenuSection("HUB")
                },
            )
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
                label = "Publicações",
                testTag = "drawer_my_ads",
                onClick = {
                    onCloseDrawer()
                    onOpenMyPosts()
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

