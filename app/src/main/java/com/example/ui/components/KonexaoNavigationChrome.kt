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
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CircleNotifications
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
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.ManageSearch
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import com.example.data.BiVerificationStatus
import com.example.data.EmotionalCategory
import com.example.data.FeedType
import com.example.data.ProductEntity
import com.example.data.ProductRepository
import com.example.data.SellerProfileEntity
import com.example.data.SellerTier
import com.example.data.SocialFeedPostEntity
import com.example.i18n.AppI18n
import com.example.i18n.AppLanguage
import com.example.i18n.tr
import com.example.i18n.trBadge
import com.example.i18n.trFormat
import com.example.ui.theme.iosMono
import com.example.util.FormatUtils
import com.example.util.PublishAttachmentCodec
import com.example.util.SearchMatchingUtils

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
    currentLanguage: String = AppLanguage.PT,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    onAdminEasterEggTriggered: () -> Unit,
    onProfileClick: () -> Unit,
    onLoginClick: () -> Unit,
    onLanguageClick: () -> Unit = {},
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
                                        AppI18n.format("Faltam %d toque(s) para o Admin", 17 - tapCount),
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
                            contentDescription = tr("Logotipo konexão"),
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
                            border = BorderStroke(0.6.dp, statusColor.copy(alpha = 0.55f)),
                            modifier = Modifier.testTag("topbar_internet_status_subtitle"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Icon(
                                    imageVector = if (isOnline) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                                    contentDescription = if (isOnline) tr("Com internet") else tr("Sem internet"),
                                    tint = statusColor,
                                    modifier = Modifier.size(13.dp),
                                )
                                if (!isOnline && isBluetoothP2pActive) {
                                    Icon(
                                        imageVector = Icons.Outlined.BluetoothConnected,
                                        contentDescription = tr("Bluetooth P2P ativo"),
                                        tint = statusColor,
                                        modifier = Modifier
                                            .size(12.dp)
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
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(onClick = onProfileClick)
                                .padding(2.dp)
                                .testTag("topbar_center_avatar"),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .size(38.dp)
                                    .border(1.8.dp, MaterialTheme.colorScheme.primary, CircleShape),
                            ) {
                                if (avatarFile != null) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context).data(avatarFile).crossfade(false).build(),
                                        contentDescription = trFormat("Perfil de %s", sellerProfile.name),
                                        contentScale = ContentScale.Crop,
                                        alignment = Alignment.TopCenter,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = sellerProfile.name.firstOrNull()?.uppercaseChar()?.toString() ?: "K",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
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
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Person,
                                        contentDescription = tr("Entrar"),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Text(
                                        text = tr("Entrar"),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 1,
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(onClick = onLanguageClick)
                                    .testTag("topbar_language_button"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Language,
                                        contentDescription = tr("Alterar idioma"),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Text(
                                        text = AppLanguage.shortCode(currentLanguage),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                    )
                                }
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
                        .size(48.dp)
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
                                Icons.Filled.ChatBubble
                            } else {
                                Icons.Outlined.ChatBubbleOutline
                            },
                            contentDescription = tr("Conversas"),
                            tint = if (unreadChatsCount > 0) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(27.dp),
                        )
                    }
                }
                IconButton(
                    onClick = onNotificationsClick,
                    modifier = Modifier
                        .size(48.dp)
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
                                Icons.Filled.Notifications
                            } else {
                                Icons.Outlined.Notifications
                            },
                            contentDescription = tr("Notificações"),
                            tint = if (unreadNotificationsCount > 0) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(27.dp),
                        )
                    }
                }
            }
            IconButton(
                onClick = onToggleSearchOpen,
                modifier = Modifier
                    .size(48.dp)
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
                            hasActiveFilter -> Icons.Filled.Search
                            else -> Icons.Outlined.Search
                        },
                        contentDescription = if (isSearchOpen) tr("Fechar pesquisa") else tr("Pesquisar"),
                        tint = if (isSearchOpen || hasActiveFilter) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(27.dp),
                    )
                }
            }
        },
    )
}

data class SearchPersonResult(
    val deviceId: String = "",
    val accountNumber: String = "",
    val name: String,
    val location: String,
    val bio: String = "",
    val contact: String = "",
    val avatarPath: String = "",
    val badge: String,
    val isStore: Boolean,
    val isCompany: Boolean = false,
    val isVerified: Boolean = false,
    val isSponsored: Boolean = false,
    val isSeed: Boolean = false,
    val originProvince: String = "",
    val originMunicipality: String = "",
    val connectionsCount: Int = 0,
    val maritalStatus: String = "",
    val companyNif: String = "",
)

@Composable
private fun rememberHighlightedText(
    text: String,
    query: String,
    highlightColor: Color = MaterialTheme.colorScheme.primary,
    highlightWeight: FontWeight = FontWeight.Bold,
): AnnotatedString {
    return remember(text, query, highlightColor, highlightWeight) {
        val merged = SearchMatchingUtils.findHighlightRanges(text, query)
        if (merged.isEmpty()) {
            AnnotatedString(text)
        } else {
            val builder = AnnotatedString.Builder()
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

private fun extractSearchSnippet(
    rawText: String,
    query: String,
    maxChars: Int = 85,
): String {
    val text = PublishAttachmentCodec.friendlyPreviewText(rawText)
    if (text.length <= maxChars) return text
    val firstMatch = SearchMatchingUtils.findHighlightRanges(text, query).firstOrNull()?.first ?: -1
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
                        contentDescription = tr("Patrocinado"),
                        tint = Color(0xFFD97706),
                        modifier = Modifier.size(11.dp),
                    )
                    Text(
                        text = tr("Patrocinado"),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                        color = Color(0xFFB45309),
                    )
                }
            }
        }
        val (badgeBg, badgeText, badgeColor) = when {
            badge.contains("Empresa", ignoreCase = true) -> Triple(MaterialTheme.colorScheme.primaryContainer, "Empresa", MaterialTheme.colorScheme.primary)
            badge.contains("Loja", ignoreCase = true) -> Triple(MaterialTheme.colorScheme.secondaryContainer, "Loja Oficial", MaterialTheme.colorScheme.secondary)
            badge.contains("Verificad", ignoreCase = true) -> Triple(MaterialTheme.colorScheme.tertiaryContainer, "Verificado", MaterialTheme.colorScheme.tertiary)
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
                    text = trBadge(badgeText),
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
    onPersonClick: (SearchPersonResult) -> Unit = {},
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
        var overlayProvince by remember { mutableStateOf("Todas") }
        var overlayMunicipality by remember { mutableStateOf("Todos") }
        var remoteSellers by remember { mutableStateOf<List<SellerProfileEntity>>(emptyList()) }
        var isSearchingRemoteUsers by remember { mutableStateOf(false) }
        var avatarRefreshNonce by remember { mutableIntStateOf(0) }

        LaunchedEffect(visible) {
            if (visible) {
                hasExecutedSearch = false
                executedQuery = ""
                selectedCategoryTab = "TODOS"
                overlayProvince = "Todas"
                overlayMunicipality = "Todos"
                delay(120L)
                focusRequester.requestFocus()
                keyboardController?.show()
            } else {
                hasExecutedSearch = false
                executedQuery = ""
                selectedCategoryTab = "TODOS"
                isSearchingRemoteUsers = false
            }
        }

        LaunchedEffect(visible) {
            if (visible) {
                val warm = runCatching { repository.searchPublicSellers("") }.getOrDefault(emptyList())
                if (warm.isNotEmpty()) {
                    remoteSellers = warm
                }
            }
        }

        LaunchedEffect(hasExecutedSearch, executedQuery) {
            if (hasExecutedSearch) {
                isSearchingRemoteUsers = true
                val fetched = runCatching { repository.searchPublicSellers(executedQuery) }.getOrDefault(emptyList())
                if (fetched.isNotEmpty()) {
                    remoteSellers = fetched
                }
                isSearchingRemoteUsers = false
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
            overlayProvince = "Todas"
            overlayMunicipality = "Todos"
            onClearSearch()
            focusManager.clearFocus()
        }

        val hasAnyOverlayFilter = searchQuery.isNotBlank() ||
            executedQuery.isNotBlank() ||
            hasExecutedSearch ||
            overlayProvince != "Todas" ||
            overlayMunicipality != "Todos" ||
            selectedCategoryTab != "TODOS"

        val provinces = remember { listOf("Todas") + AngolaGeography.provinces }
        val municipalities = remember(overlayProvince) {
            if (overlayProvince == "Todas" || overlayProvince.isBlank()) {
                emptyList()
            } else {
                listOf("Todos") + AngolaGeography.getMunicipalities(overlayProvince)
            }
        }
        val cleanNeedle = SearchMatchingUtils.normalizeForSearch(executedQuery)

        val matchedProducts = remember(products, cleanNeedle, overlayProvince, overlayMunicipality, hasExecutedSearch) {
            if (!hasExecutedSearch) return@remember emptyList()
            val filtered = products.filter { item ->
                if (item.isExpired()) return@filter false
                val matchesProv = overlayProvince == "Todas" ||
                    SearchMatchingUtils.matchesRegion(overlayProvince, item.originProvince, item.targetProvince)
                val matchesMun = overlayMunicipality == "Todos" ||
                    SearchMatchingUtils.matchesRegion(overlayMunicipality, item.originMunicipality, item.targetMunicipality)
                val matchesQuery = SearchMatchingUtils.matchesQueryTokens(
                    cleanNeedle,
                    item.title,
                    item.description,
                    item.sellerName,
                    item.category,
                    item.originProvince,
                    item.originMunicipality,
                )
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
                        when {
                            overlayMunicipality != "Todos" && overlayMunicipality.isNotBlank() &&
                                SearchMatchingUtils.matchesRegion(overlayMunicipality, prod.originMunicipality, prod.targetMunicipality) -> 0
                            overlayProvince != "Todas" && overlayProvince.isNotBlank() &&
                                SearchMatchingUtils.matchesRegion(overlayProvince, prod.originProvince, prod.targetProvince) -> 1
                            else -> 2
                        }
                    },
                    { prod ->
                        val titleNorm = SearchMatchingUtils.normalizeForSearch(prod.title)
                        when {
                            titleNorm == cleanNeedle -> 0
                            titleNorm.startsWith(cleanNeedle) -> 1
                            titleNorm.contains(cleanNeedle) -> 2
                            else -> 3
                        }
                    },
                    { -it.createdAt }
                )
            ).take(25)
        }

        val matchedPosts = remember(socialPosts, cleanNeedle, overlayProvince, overlayMunicipality, hasExecutedSearch) {
            if (!hasExecutedSearch) return@remember emptyList()
            val filtered = socialPosts.filter { post ->
                if (post.isExpired()) return@filter false
                val matchesProv = overlayProvince == "Todas" ||
                    SearchMatchingUtils.matchesRegion(overlayProvince, post.authorLocation)
                val matchesMun = overlayMunicipality == "Todos" ||
                    SearchMatchingUtils.matchesRegion(overlayMunicipality, post.authorLocation)
                val matchesQuery = SearchMatchingUtils.matchesQueryTokens(
                    cleanNeedle,
                    post.title,
                    post.description,
                    post.authorName,
                    post.authorLocation,
                    post.emotionalCategory,
                )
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
                            overlayMunicipality != "Todos" && overlayMunicipality.isNotBlank() &&
                                SearchMatchingUtils.matchesRegion(overlayMunicipality, post.authorLocation) -> 0
                            overlayProvince != "Todas" && overlayProvince.isNotBlank() &&
                                SearchMatchingUtils.matchesRegion(overlayProvince, post.authorLocation) -> 1
                            else -> 2
                        }
                    },
                    { post ->
                        val titleNorm = SearchMatchingUtils.normalizeForSearch(post.title)
                        when {
                            titleNorm == cleanNeedle -> 0
                            titleNorm.startsWith(cleanNeedle) -> 1
                            titleNorm.contains(cleanNeedle) -> 2
                            else -> 3
                        }
                    },
                    { -it.createdAt }
                )
            ).take(25)
        }

        val matchedPeople = remember(remoteSellers, products, socialPosts, cleanNeedle, overlayProvince, overlayMunicipality, hasExecutedSearch) {
            if (!hasExecutedSearch) return@remember emptyList()
            val map = linkedMapOf<String, SearchPersonResult>()
            val keyByNormName = hashMapOf<String, String>()

            fun upsertPerson(item: SearchPersonResult) {
                val normName = SearchMatchingUtils.normalizeForSearch(item.name)
                if (normName.isBlank()) return
                val devKey = item.deviceId.trim().takeIf { it.isNotBlank() }?.let { "id:$it" }
                val existingKey = when {
                    devKey != null && map.containsKey(devKey) -> devKey
                    devKey != null && keyByNormName[normName]?.startsWith("name:") == true -> keyByNormName[normName]
                    devKey == null && keyByNormName.containsKey(normName) -> keyByNormName[normName]
                    else -> null
                }
                val finalKey = devKey ?: existingKey ?: "name:$normName"
                val prev = existingKey?.let { map.remove(it) }
                if (prev == null) {
                    map[finalKey] = item
                    keyByNormName.putIfAbsent(normName, finalKey)
                } else {
                    val mergedCompany = prev.isCompany || item.isCompany
                    val mergedStore = prev.isStore || item.isStore
                    val mergedVerified = prev.isVerified || item.isVerified
                    val mergedSponsored = prev.isSponsored || item.isSponsored
                    val mergedBadge = when {
                        mergedCompany -> "Empresa"
                        mergedStore -> "Loja Oficial"
                        mergedVerified -> "Verificado"
                        else -> prev.badge.takeIf { it != "Básico" && it != "Membro" } ?: item.badge
                    }
                    map[finalKey] = SearchPersonResult(
                        deviceId = item.deviceId.ifBlank { prev.deviceId },
                        accountNumber = item.accountNumber.ifBlank { prev.accountNumber },
                        name = if (item.deviceId.isNotBlank()) item.name else prev.name,
                        location = prev.location.takeIf { it.isNotBlank() && it != "Angola" } ?: item.location,
                        bio = item.bio.ifBlank { prev.bio },
                        contact = item.contact.ifBlank { prev.contact },
                        avatarPath = item.avatarPath.ifBlank { prev.avatarPath },
                        badge = mergedBadge,
                        isStore = mergedStore,
                        isCompany = mergedCompany,
                        isVerified = mergedVerified,
                        isSponsored = mergedSponsored,
                        isSeed = prev.isSeed && item.isSeed,
                        originProvince = item.originProvince.ifBlank { prev.originProvince },
                        originMunicipality = item.originMunicipality.ifBlank { prev.originMunicipality },
                        connectionsCount = maxOf(prev.connectionsCount, item.connectionsCount),
                        maritalStatus = item.maritalStatus.ifBlank { prev.maritalStatus },
                        companyNif = item.companyNif.ifBlank { prev.companyNif },
                    )
                    keyByNormName[normName] = finalKey
                }
            }

            remoteSellers.forEach { seller ->
                if (seller.name.isNotBlank()) {
                    val isCompany = seller.isCompanyAccount() || seller.sellerTier == SellerTier.COMPANY
                    val isStore = seller.isStoreAccount()
                    val isVerified = seller.isVerifiedSeller()
                    val badge = when {
                        isCompany -> "Empresa"
                        isStore -> "Loja Oficial"
                        isVerified -> "Verificado"
                        else -> "Membro"
                    }
                    val loc = listOf(seller.originMunicipality, seller.originProvince)
                        .filter { it.isNotBlank() }
                        .distinct()
                        .joinToString(", ")
                        .ifBlank { "Angola" }
                    upsertPerson(
                        SearchPersonResult(
                            deviceId = seller.deviceId,
                            accountNumber = seller.accountNumber,
                            name = seller.name,
                            location = loc,
                            bio = seller.bio,
                            contact = seller.contact,
                            avatarPath = seller.avatarPath,
                            badge = badge,
                            isStore = isStore,
                            isCompany = isCompany,
                            isVerified = isVerified,
                            originProvince = seller.originProvince,
                            originMunicipality = seller.originMunicipality,
                            connectionsCount = seller.connectionsCount,
                            maritalStatus = seller.maritalStatus,
                            companyNif = seller.companyNif,
                        )
                    )
                }
            }

            products.forEach { prod ->
                if (prod.sellerName.isNotBlank()) {
                    val isStore = prod.isStoreAuthor()
                    val badge = when {
                        isStore -> "Loja Oficial"
                        prod.sellerVerified -> "Verificado"
                        else -> "Membro"
                    }
                    val loc = listOf(prod.originMunicipality, prod.originProvince)
                        .filter { it.isNotBlank() }
                        .distinct()
                        .joinToString(", ")
                        .ifBlank { "Angola" }
                    upsertPerson(
                        SearchPersonResult(
                            name = prod.sellerName,
                            location = loc,
                            contact = prod.sellerContact,
                            avatarPath = prod.sellerAvatarPath,
                            badge = badge,
                            isStore = isStore,
                            isVerified = prod.sellerVerified,
                            isSponsored = prod.isSponsorActive(),
                            originProvince = prod.originProvince,
                            originMunicipality = prod.originMunicipality,
                            connectionsCount = prod.authorConnectionsCount,
                        )
                    )
                }
            }

            socialPosts.forEach { post ->
                if (post.authorName.isNotBlank()) {
                    val isCompanyPost = post.authorBadge.contains("Empresa", ignoreCase = true)
                    val isStorePost = !isCompanyPost && (post.isStoreAuthor() || post.authorBadge.contains("Loja", ignoreCase = true))
                    val isVerifiedPost = post.authorBadge.contains("Verificad", ignoreCase = true) || post.isSeed
                    val badge = when {
                        isCompanyPost -> "Empresa"
                        isStorePost -> "Loja Oficial"
                        isVerifiedPost -> "Verificado"
                        else -> post.authorBadge.ifBlank { "Membro" }
                    }
                    upsertPerson(
                        SearchPersonResult(
                            deviceId = if (!post.isSeed) post.authorId else "",
                            name = post.authorName,
                            location = post.authorLocation.ifBlank { "Angola" },
                            avatarPath = post.authorAvatar,
                            badge = badge,
                            isStore = isStorePost,
                            isCompany = isCompanyPost,
                            isVerified = isVerifiedPost,
                            isSponsored = post.isSponsorActive(),
                            isSeed = post.isSeed,
                            connectionsCount = post.authorConnectionsCount,
                        )
                    )
                }
            }

            val filtered = map.values.filter { person ->
                val matchesProv = overlayProvince == "Todas" ||
                    SearchMatchingUtils.matchesRegion(overlayProvince, person.location, person.originProvince)
                val matchesMun = overlayMunicipality == "Todos" ||
                    SearchMatchingUtils.matchesRegion(overlayMunicipality, person.location, person.originMunicipality)
                val matchesQuery = SearchMatchingUtils.matchesQueryTokens(
                    cleanNeedle,
                    person.name,
                    person.accountNumber,
                    person.location,
                    person.badge,
                    person.bio,
                )
                matchesProv && matchesMun && matchesQuery
            }

            // Priorização:
            // 0: Patrocinados (TOPO ABSOLUTO)
            // 1: Empresa
            // 2: Loja Oficial
            // 3: Verificado
            // 4: Básico / Membro
            filtered.sortedWith(
                compareBy(
                    { person ->
                        when {
                            person.isSponsored -> 0
                            person.isCompany || person.badge.contains("Empresa", ignoreCase = true) -> 1
                            person.isStore || person.badge.contains("Loja", ignoreCase = true) -> 2
                            person.isVerified || person.badge.contains("Verificad", ignoreCase = true) -> 3
                            else -> 4
                        }
                    },
                    { person ->
                        when {
                            overlayMunicipality != "Todos" && overlayMunicipality.isNotBlank() &&
                                SearchMatchingUtils.matchesRegion(overlayMunicipality, person.location, person.originMunicipality) -> 0
                            overlayProvince != "Todas" && overlayProvince.isNotBlank() &&
                                SearchMatchingUtils.matchesRegion(overlayProvince, person.location, person.originProvince) -> 1
                            else -> 2
                        }
                    },
                    { person ->
                        val nameNorm = SearchMatchingUtils.normalizeForSearch(person.name)
                        when {
                            nameNorm == cleanNeedle -> 0
                            nameNorm.startsWith(cleanNeedle) -> 1
                            nameNorm.contains(cleanNeedle) -> 2
                            else -> 3
                        }
                    }
                )
            ).take(30)
        }

        LaunchedEffect(matchedPeople) {
            val missingPaths = matchedPeople
                .map { it.avatarPath.trim() }
                .filter { it.isNotBlank() }
                .distinct()
                .take(15)
            if (missingPaths.isNotEmpty()) {
                missingPaths.forEach { path ->
                    runCatching { repository.ensureSellerAvatarCached(path) }
                }
                avatarRefreshNonce += 1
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
                                contentDescription = tr("Pesquisar"),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = if (overlayProvince == "Todas") {
                                            tr("Pesquisar pessoas, lojas ou publicações...")
                                        } else {
                                            trFormat("Pesquisar em %s...", overlayProvince)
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
                                        contentDescription = tr("Limpar pesquisa"),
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
                                        text = tr("Limpar filtro"),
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
                        val selected = overlayProvince == province
                        FilterChip(
                            selected = selected,
                            onClick = {
                                overlayProvince = province
                                overlayMunicipality = "Todos"
                            },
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
                                    text = if (province == "Todas") tr("Todas (Angola)") else province,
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
                            val selected = overlayMunicipality == mun
                            FilterChip(
                                selected = selected,
                                onClick = { overlayMunicipality = mun },
                                label = {
                                    Text(
                                        text = if (mun == "Todos") tr("Todos os municípios") else mun,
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
                            text = tr("Pesquisas recentes"),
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
                                text = tr("O que procura na Konexão?"),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = tr("Digite o termo e clique em OK ou Enter no teclado para pesquisar."),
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
                                    label = { Text(trFormat("Tudo (%d)", totalMatches), style = MaterialTheme.typography.labelMedium) },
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
                                        label = { Text(trFormat("Pessoas & Lojas (%d)", matchedPeople.size), style = MaterialTheme.typography.labelMedium) },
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
                                        label = { Text(trFormat("Mercado (%d)", matchedProducts.size), style = MaterialTheme.typography.labelMedium) },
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
                                        label = { Text(trFormat("Social & Notícias (%d)", matchedPosts.size), style = MaterialTheme.typography.labelMedium) },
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

                        if (isSearchingRemoteUsers) {
                            item(key = "searching_remote_users_hint") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                    )
                                    Text(
                                        text = tr("A procurar utilizadores registados..."),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        if (showPeople) {
                            item {
                                Text(
                                    text = trFormat("Pessoas & Lojas (%d)", matchedPeople.size),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            items(
                                items = matchedPeople,
                                key = { person -> "person_${person.deviceId.ifBlank { person.name }}_${person.accountNumber}" },
                            ) { person ->
                                val avatarFile = remember(person.avatarPath, avatarRefreshNonce) {
                                    person.avatarPath.takeIf { it.isNotBlank() }?.let {
                                        repository.resolveMediaFile(it)?.takeIf { f -> f.exists() }
                                    }
                                }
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
                                            focusManager.clearFocus()
                                            keyboardController?.hide()
                                            onPersonClick(person)
                                        }
                                        .testTag("search_person_card_${person.deviceId.ifBlank { person.name }}"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        val avatarBg = when {
                                            person.isSponsored -> MaterialTheme.colorScheme.secondaryContainer
                                            person.badge.contains("Empresa", true) -> MaterialTheme.colorScheme.primaryContainer
                                            person.isStore -> MaterialTheme.colorScheme.secondaryContainer
                                            person.badge.contains("Verificad", true) -> MaterialTheme.colorScheme.tertiaryContainer
                                            else -> MaterialTheme.colorScheme.primaryContainer
                                        }
                                        val avatarTextColor = when {
                                            person.isSponsored -> MaterialTheme.colorScheme.onSecondaryContainer
                                            person.badge.contains("Empresa", true) -> MaterialTheme.colorScheme.primary
                                            person.isStore -> MaterialTheme.colorScheme.secondary
                                            person.badge.contains("Verificad", true) -> MaterialTheme.colorScheme.tertiary
                                            else -> MaterialTheme.colorScheme.onPrimaryContainer
                                        }
                                        Surface(
                                            shape = CircleShape,
                                            color = avatarBg,
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(CircleShape),
                                        ) {
                                            if (avatarFile != null) {
                                                AsyncImage(
                                                    model = ImageRequest.Builder(LocalContext.current)
                                                        .data(avatarFile)
                                                        .crossfade(true)
                                                        .build(),
                                                    contentDescription = trFormat("Foto de %s", person.name),
                                                    contentScale = ContentScale.Crop,
                                                    alignment = Alignment.TopCenter,
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            } else {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = person.name.firstOrNull()?.uppercaseChar()?.toString() ?: "K",
                                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                        color = avatarTextColor,
                                                    )
                                                }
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
                                            if (person.bio.isNotBlank()) {
                                                Text(
                                                    text = rememberHighlightedText(
                                                        extractSearchSnippet(person.bio, executedQuery, maxChars = 75),
                                                        executedQuery,
                                                    ),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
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
                                                if (person.accountNumber.isNotBlank()) {
                                                    Text(
                                                        text = "• ${person.accountNumber}",
                                                        style = MaterialTheme.typography.labelSmall.iosMono(),
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                    )
                                                }
                                                if (overlayMunicipality != "Todos" && overlayMunicipality.isNotBlank() &&
                                                    SearchMatchingUtils.matchesRegion(overlayMunicipality, person.location, person.originMunicipality)
                                                ) {
                                                    Text(
                                                        text = "• ${tr("No município")}",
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
                                    text = trFormat("Mercado (%d)", matchedProducts.size),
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
                                                                text = tr("Patrocinado"),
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
                                                            text = trBadge("Loja Oficial"),
                                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                                            color = Color(0xFFB45309),
                                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                                        )
                                                    }
                                                } else if (product.sellerVerified) {
                                                    Icon(Icons.Filled.Verified, contentDescription = tr("Verificado"), tint = Color(0xFF2563EB), modifier = Modifier.size(12.dp))
                                                }
                                                Text(
                                                    text = "• ${product.originMunicipality}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                if (overlayMunicipality != "Todos" && overlayMunicipality.isNotBlank() &&
                                                    SearchMatchingUtils.matchesRegion(overlayMunicipality, product.originMunicipality, product.targetMunicipality)
                                                ) {
                                                    Text(
                                                        text = "• ${tr("No seu município")}",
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
                                    text = trFormat("Social & Notícias (%d)", matchedPosts.size),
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
                                                            text = tr("Patrocinado"),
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
                                            tr("Giro Global")
                                        } else {
                                            tr(EmotionalCategory.labelOf(post.emotionalCategory))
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
                                                    post.authorBadge.contains("Empresa", ignoreCase = true) -> MaterialTheme.colorScheme.primary
                                                    post.authorBadge.contains("Loja", ignoreCase = true) -> MaterialTheme.colorScheme.secondary
                                                    post.authorBadge.contains("Verificad", ignoreCase = true) -> MaterialTheme.colorScheme.tertiary
                                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                                Text(
                                                    text = "• ${trBadge(post.authorBadge)}",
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

                        if (!isSearchingRemoteUsers && matchedPeople.isEmpty() && matchedProducts.isEmpty() && matchedPosts.isEmpty()) {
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
                                        text = tr("Sem resultados para esta pesquisa"),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    )
                                    Text(
                                        text = tr("Tente outro termo ou ajuste os filtros de Província e Município. Lojas locais serão notificadas se ninguém tiver este item!"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                    )
                                    if (overlayProvince != "Todas") {
                                        TextButton(
                                            onClick = {
                                                overlayProvince = "Todas"
                                                overlayMunicipality = "Todos"
                                            },
                                            modifier = Modifier.testTag("search_expand_all_angola_button"),
                                        ) {
                                            Text(tr("Pesquisar em toda Angola"))
                                        }
                                    }
                                    if (hasAnyOverlayFilter) {
                                        TextButton(
                                            onClick = resetOverlaySearchAndFilters,
                                            modifier = Modifier.testTag("search_empty_clear_filters_button"),
                                        ) {
                                            Text(tr("Limpar filtros"))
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
                                    contentDescription = tr("Avatar"),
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
                                text = sellerProfile?.name ?: tr("Visitante Konexão"),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val roleLabel = when {
                                sellerProfile == null -> tr("Modo Visitante")
                                isStore -> "${tr("Loja Oficial")} • ${sellerProfile.accountNumber}"
                                else -> "${tr("Membro")} • ${sellerProfile.accountNumber}"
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
                            text = "${tr("Saldo")}: ${FormatUtils.formatDt(sellerProfile.walletBalanceKz)} • ${sellerProfile.originProvince}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            DrawerNavItem(
                icon = Icons.Outlined.Menu,
                label = tr("Menu Geral de Serviços"),
                testTag = "drawer_hub",
                onClick = {
                    onCloseDrawer()
                    onSelectMenuSection("HUB")
                },
            )
            DrawerNavItem(
                icon = Icons.Outlined.Person,
                label = tr("Meu Perfil"),
                testTag = "drawer_profile",
                onClick = {
                    onCloseDrawer()
                    onSelectMenuSection("PROFILE")
                },
            )
            DrawerNavItem(
                icon = Icons.Outlined.Bolt,
                label = tr("Publicações"),
                testTag = "drawer_my_ads",
                onClick = {
                    onCloseDrawer()
                    onOpenMyPosts()
                },
            )
            if (isStore) {
                DrawerNavItem(
                    icon = Icons.Outlined.Analytics,
                    label = tr("Painel do Vendedor (B2B)"),
                    testTag = "drawer_b2b_panel",
                    onClick = {
                        onCloseDrawer()
                        onSelectMenuSection("MOST_SEARCHED")
                    },
                )
            }
            DrawerNavItem(
                icon = Icons.Outlined.Group,
                label = tr("Konexões"),
                testTag = "drawer_connections",
                onClick = {
                    onCloseDrawer()
                    onSelectMenuSection("CONNECTIONS")
                },
            )
            DrawerNavItem(
                icon = Icons.Outlined.BookmarkBorder,
                label = tr("Guardados & Estatísticas"),
                testTag = "drawer_saved",
                onClick = {
                    onCloseDrawer()
                    onSelectMenuSection("SAVED")
                },
            )
            DrawerNavItem(
                icon = Icons.Outlined.Feedback,
                label = tr("Sugestões & Denúncias"),
                testTag = "drawer_feedback",
                onClick = {
                    onCloseDrawer()
                    onSelectMenuSection("FEEDBACK")
                },
            )
            DrawerNavItem(
                icon = Icons.Outlined.Security,
                label = tr("Segurança, Biometria & Tema"),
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
                    label = tr("Sair da Conta"),
                    testTag = "drawer_logout",
                    onClick = {
                        onCloseDrawer()
                        onLogout()
                    },
                )
            } else {
                DrawerNavItem(
                    icon = Icons.AutoMirrored.Outlined.Login,
                    label = tr("Entrar / Criar Conta"),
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

