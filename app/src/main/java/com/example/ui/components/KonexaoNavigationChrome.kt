package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import com.example.data.ProductRepository
import com.example.data.SellerProfileEntity
import com.example.ui.AppRoutes

/**
 * Top Chrome matching the Konexão structure:
 * - Navbar: Mercado | Comunidade | [Center Profile Avatar / Konexão Logo -> Menu] | Mundo | Conversas
 * - SubTopbar: Publicações | Contextual Search Bar | Notificações
 */
@Composable
fun KonexaoTopChrome(
    currentRoute: String?,
    sellerProfile: SellerProfileEntity?,
    repository: ProductRepository,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onClearSearch: () -> Unit,
    onSelectRoute: (String) -> Unit,
    onOpenMenu: () -> Unit,
    onOpenMyPosts: () -> Unit,
    onOpenNotifications: () -> Unit,
    unreadNotificationsCount: Int,
    unreadChatsCount: Int,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    val searchPlaceholder = when (currentRoute) {
        AppRoutes.ROUTE_COMUNIDADE -> "Comunidade..."
        AppRoutes.ROUTE_MUNDO -> "Mundo..."
        AppRoutes.ROUTE_CONVERSAS -> "Conversas..."
        else -> "Mercado..."
    }

    val avatarFile = remember(sellerProfile?.avatarPath) {
        sellerProfile?.avatarPath?.let { repository.resolveMediaFile(it) }?.takeIf { it.exists() }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 1. Top 5-slot Navbar: Mercado | Comunidade | [Avatar/Logo -> Menu] | Mundo | Conversas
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
                    selectedIcon = Icons.Filled.Forum,
                    unselectedIcon = Icons.Outlined.Forum,
                    badgeCount = 0,
                    onClick = { onSelectRoute(AppRoutes.ROUTE_COMUNIDADE) },
                    testTag = "nav_comunidade",
                    modifier = Modifier.weight(1f),
                )

                // Center Circular Avatar / Konexão Logo -> Opens Menu
                Box(
                    modifier = Modifier
                        .weight(0.95f)
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onOpenMenu)
                        .testTag("nav_center_menu_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .size(42.dp)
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
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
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
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                            }
                        }
                    }
                }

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

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

            // 2. SubTopbar: Publicações (left) | Search (center) | Notificações (right)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SubTopbarActionButton(
                    icon = Icons.Outlined.Description,
                    label = "Publicações",
                    badgeCount = 0,
                    onClick = onOpenMyPosts,
                    testTag = "subtopbar_my_posts",
                )

                // Compact Search Pill
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "Pesquisar",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = searchPlaceholder,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = onSearchQueryChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodySmall.copy(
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
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Limpar pesquisa",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable {
                                        onClearSearch()
                                        focusManager.clearFocus()
                                    }
                                    .testTag("subtopbar_clear_search"),
                            )
                        }
                    }
                }

                SubTopbarActionButton(
                    icon = Icons.Outlined.Notifications,
                    label = "Notificações",
                    badgeCount = unreadNotificationsCount,
                    onClick = onOpenNotifications,
                    testTag = "subtopbar_notifications",
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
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
private fun SubTopbarActionButton(
    icon: ImageVector,
    label: String,
    badgeCount: Int,
    onClick: () -> Unit,
    testTag: String,
) {
    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .widthIn(min = 52.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        BadgedBox(
            badge = {
                if (badgeCount > 0) {
                    Badge(containerColor = Color(0xFFEF4444), contentColor = Color.White) {
                        Text(if (badgeCount > 9) "9+" else "$badgeCount", fontSize = 9.sp)
                    }
                }
            },
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/**
 * Centered circular Indigo '+' Publish FAB matching BottomNav.tsx in the Konexão structure.
 */
@Composable
fun KonexaoBottomPlusButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FloatingActionButton(
        onClick = onClick,
        shape = CircleShape,
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 8.dp),
        modifier = modifier
            .size(56.dp)
            .testTag("nav_publish"),
    ) {
        Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = "Publicar",
            modifier = Modifier.size(28.dp),
        )
    }
}
