package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.AppRoutes
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private data class GlobeArcAction(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val selected: Boolean,
    val isPrimaryAction: Boolean = false,
    val isDestructiveAction: Boolean = false,
    val testTag: String,
    val onClick: () -> Unit,
)

/**
 * Globo fixo no canto inferior direito com Modifier.combinedClickable e resposta rápida:
 * - Toque curto (onClick): volta imediatamente para o Início ou atualiza o feed se já estiver no Início.
 * - Segurar (~200ms via onLongClick): expande rapidamente o menu em arco (esquerda e cima).
 *   * Notificações e Conversas ficam na margem superior (TopAppBar).
 *   * Logado: Carteira, Publicações, Publicar, Sair (última opção).
 *   * Deslogado: Menu, Publicar, Entrar.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun KonexaoGlobeSpeedDial(
    currentRoute: String?,
    isLoggedIn: Boolean,
    isCommercial: Boolean = false,
    isExpanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onGoHome: () -> Unit,
    onRefreshHome: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenMyPosts: () -> Unit,
    onOpenPublish: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenLogin: () -> Unit,
    onOpenAdmin: () -> Unit = {},
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(enabled = isExpanded) {
        onExpandedChange(false)
    }

    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val baseViewConfig = LocalViewConfiguration.current

    // Reduz o tempo de segurar (longPress) de ~400-500ms para 200ms apenas no botão Globo
    val snappyGlobeViewConfig = remember(baseViewConfig) {
        object : ViewConfiguration by baseViewConfig {
            override val longPressTimeoutMillis: Long = 200L
        }
    }

    val arcActions = if (!isLoggedIn) {
        emptyList()
    } else if (isCommercial) {
        listOf(
            GlobeArcAction(
                id = "menu",
                label = "Menu",
                icon = Icons.Outlined.Menu,
                selected = currentRoute == AppRoutes.ROUTE_MENU,
                testTag = "globe_menu_general",
                onClick = {
                    onExpandedChange(false)
                    onOpenMenu()
                },
            ),
            GlobeArcAction(
                id = "admin",
                label = "Vendas",
                icon = Icons.Outlined.Storefront,
                selected = currentRoute == AppRoutes.ROUTE_ADMIN,
                testTag = "globe_menu_admin",
                onClick = {
                    onExpandedChange(false)
                    onOpenAdmin()
                },
            ),
            GlobeArcAction(
                id = "wallet",
                label = "Carteira",
                icon = Icons.Outlined.AccountBalanceWallet,
                selected = currentRoute == AppRoutes.ROUTE_PLAN,
                testTag = "globe_menu_wallet",
                onClick = {
                    onExpandedChange(false)
                    onOpenWallet()
                },
            ),
            GlobeArcAction(
                id = "my_posts",
                label = "Publicações",
                icon = Icons.AutoMirrored.Outlined.FormatListBulleted,
                selected = currentRoute == AppRoutes.ROUTE_MY_POSTS,
                testTag = "globe_menu_my_posts",
                onClick = {
                    onExpandedChange(false)
                    onOpenMyPosts()
                },
            ),
            GlobeArcAction(
                id = "publish",
                label = "Publicar",
                icon = Icons.Filled.Add,
                selected = currentRoute == AppRoutes.ROUTE_PUBLISH,
                isPrimaryAction = true,
                testTag = "globe_menu_publish",
                onClick = {
                    onExpandedChange(false)
                    onOpenPublish()
                },
            ),
            GlobeArcAction(
                id = "logout",
                label = "Sair",
                icon = Icons.AutoMirrored.Outlined.Logout,
                selected = false,
                isDestructiveAction = true,
                testTag = "globe_menu_logout",
                onClick = {
                    onExpandedChange(false)
                    onLogout()
                },
            ),
        )
    } else {
        listOf(
            GlobeArcAction(
                id = "menu",
                label = "Menu",
                icon = Icons.Outlined.Menu,
                selected = currentRoute == AppRoutes.ROUTE_MENU,
                testTag = "globe_menu_general",
                onClick = {
                    onExpandedChange(false)
                    onOpenMenu()
                },
            ),
            GlobeArcAction(
                id = "wallet",
                label = "Carteira",
                icon = Icons.Outlined.AccountBalanceWallet,
                selected = currentRoute == AppRoutes.ROUTE_PLAN,
                testTag = "globe_menu_wallet",
                onClick = {
                    onExpandedChange(false)
                    onOpenWallet()
                },
            ),
            GlobeArcAction(
                id = "my_posts",
                label = "Publicações",
                icon = Icons.AutoMirrored.Outlined.FormatListBulleted,
                selected = currentRoute == AppRoutes.ROUTE_MY_POSTS,
                testTag = "globe_menu_my_posts",
                onClick = {
                    onExpandedChange(false)
                    onOpenMyPosts()
                },
            ),
            GlobeArcAction(
                id = "publish",
                label = "Publicar",
                icon = Icons.Filled.Add,
                selected = currentRoute == AppRoutes.ROUTE_PUBLISH,
                isPrimaryAction = true,
                testTag = "globe_menu_publish",
                onClick = {
                    onExpandedChange(false)
                    onOpenPublish()
                },
            ),
            GlobeArcAction(
                id = "logout",
                label = "Sair",
                icon = Icons.AutoMirrored.Outlined.Logout,
                selected = false,
                isDestructiveAction = true,
                testTag = "globe_menu_logout",
                onClick = {
                    onExpandedChange(false)
                    onLogout()
                },
            ),
        )
    }

    val itemProgressValues = arcActions.mapIndexed { index, _ ->
        val progress by animateFloatAsState(
            targetValue = if (isExpanded) 1f else 0f,
            animationSpec = spring(
                dampingRatio = 0.78f,
                stiffness = if (isExpanded) {
                    (820f - index * 45f).coerceAtLeast(520f)
                } else {
                    950f
                },
            ),
            label = "globe_arc_progress_$index",
        )
        progress
    }

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = isExpanded,
            enter = fadeIn(tween(90)),
            exit = fadeOut(tween(80)),
            modifier = Modifier.fillMaxSize(),
        ) {
            val scrimInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.62f))
                    .clickable(
                        interactionSource = scrimInteraction,
                        indication = null,
                        onClick = { onExpandedChange(false) },
                    )
                    .testTag("globe_speed_dial_scrim"),
            )
        }

        val radiusPx = with(density) { if (isLoggedIn) 190.dp.toPx() else 156.dp.toPx() }

        Layout(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(end = 16.dp, bottom = 16.dp),
            content = {
                arcActions.forEachIndexed { index, action ->
                    val progress = itemProgressValues[index]
                    if (progress > 0.02f) {
                        GlobeArcActionItem(
                            action = action,
                            modifier = Modifier.graphicsLayer {
                                val clamped = progress.coerceIn(0f, 1f)
                                alpha = clamped
                                val scale = 0.45f + 0.55f * clamped
                                scaleX = scale
                                scaleY = scale
                            },
                        )
                    } else {
                        Box(modifier = Modifier.size(0.dp))
                    }
                }

                CompositionLocalProvider(LocalViewConfiguration provides snappyGlobeViewConfig) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shadowElevation = 8.dp,
                        tonalElevation = 6.dp,
                        modifier = Modifier
                            .size(58.dp)
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .combinedClickable(
                                onClick = {
                                    if (isExpanded) {
                                        onExpandedChange(false)
                                    } else if (currentRoute != AppRoutes.ROUTE_HOME) {
                                        onGoHome()
                                    } else {
                                        onRefreshHome()
                                    }
                                },
                                onClickLabel = if (currentRoute == AppRoutes.ROUTE_HOME) {
                                    "Atualizar página inicial"
                                } else {
                                    "Voltar para o início"
                                },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onExpandedChange(!isExpanded)
                                },
                                onLongClickLabel = "Abrir menu rápido em arco",
                            )
                            .testTag("globe_fab_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            AnimatedContent(
                                targetState = isExpanded,
                                transitionSpec = {
                                    (fadeIn(tween(90)) + scaleIn(initialScale = 0.85f))
                                        .togetherWith(fadeOut(tween(70)) + scaleOut(targetScale = 0.85f))
                                },
                                label = "globe_fab_icon",
                            ) { expanded ->
                                Icon(
                                    imageVector = if (expanded) Icons.Default.Close else Icons.Default.Public,
                                    contentDescription = if (expanded) {
                                        "Fechar menu Konexão"
                                    } else {
                                        "Globo Konexão: toque para Início/Atualizar, segure para menu"
                                    },
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        }
                    }
                }
            },
        ) { measurables, constraints ->
            val looseConstraints = constraints.copy(minWidth = 0, minHeight = 0)
            val actionPlaceables = measurables.dropLast(1).map { it.measure(looseConstraints) }
            val fabPlaceable = measurables.last().measure(looseConstraints)

            val width = constraints.maxWidth
            val height = constraints.maxHeight
            val fabX = (width - fabPlaceable.width).coerceAtLeast(0)
            val fabY = (height - fabPlaceable.height).coerceAtLeast(0)
            val fabCenterX = fabX + fabPlaceable.width / 2f
            val fabCenterY = fabY + fabPlaceable.height / 2f

            val startAngleDeg = 8.0
            val endAngleDeg = 88.0
            val count = actionPlaceables.size

            layout(width, height) {
                actionPlaceables.forEachIndexed { index, placeable ->
                    val progress = itemProgressValues[index]
                    if (progress > 0.02f && placeable.width > 0 && placeable.height > 0) {
                        val fraction = if (count <= 1) 0.5 else index.toDouble() / (count - 1).toDouble()
                        val angleRad = (startAngleDeg + fraction * (endAngleDeg - startAngleDeg)) * (PI / 180.0)
                        val cx = fabCenterX - (radiusPx * progress * cos(angleRad)).toFloat()
                        val cy = fabCenterY - (radiusPx * progress * sin(angleRad)).toFloat()
                        val maxX = (width - placeable.width).coerceAtLeast(0)
                        val maxY = (height - placeable.height).coerceAtLeast(0)
                        val ix = (cx - placeable.width / 2f).roundToInt().coerceIn(0, maxX)
                        val iy = (cy - placeable.height / 2f).roundToInt().coerceIn(0, maxY)
                        placeable.placeRelative(ix, iy)
                    }
                }
                fabPlaceable.placeRelative(fabX, fabY)
            }
        }
    }
}

@Composable
private fun GlobeArcActionItem(
    action: GlobeArcAction,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = modifier,
    ) {
        Surface(
            shape = CircleShape,
            color = when {
                action.isDestructiveAction -> MaterialTheme.colorScheme.errorContainer
                action.isPrimaryAction -> MaterialTheme.colorScheme.secondary
                action.selected -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.surfaceContainerHigh
            },
            shadowElevation = 6.dp,
            modifier = Modifier
                .size(48.dp)
                .minimumInteractiveComponentSize()
                .then(
                    if (action.isPrimaryAction || action.selected) {
                        Modifier.border(
                            width = 1.5.dp,
                            color = Color.White.copy(alpha = 0.75f),
                            shape = CircleShape,
                        )
                    } else {
                        Modifier
                    },
                )
                .clip(CircleShape)
                .clickable(onClick = action.onClick)
                .testTag(action.testTag),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = action.icon,
                    contentDescription = action.label,
                    tint = when {
                        action.isDestructiveAction -> MaterialTheme.colorScheme.onErrorContainer
                        action.isPrimaryAction -> MaterialTheme.colorScheme.onSecondary
                        action.selected -> MaterialTheme.colorScheme.onPrimary
                        else -> MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(8.dp),
            color = when {
                action.isDestructiveAction -> MaterialTheme.colorScheme.errorContainer
                action.isPrimaryAction -> MaterialTheme.colorScheme.secondary
                action.selected -> MaterialTheme.colorScheme.primaryContainer
                else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
            },
            shadowElevation = 3.dp,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = action.onClick),
        ) {
            Text(
                text = action.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = when {
                    action.isDestructiveAction -> MaterialTheme.colorScheme.onErrorContainer
                    action.isPrimaryAction -> MaterialTheme.colorScheme.onSecondary
                    action.selected -> MaterialTheme.colorScheme.onPrimaryContainer
                    else -> MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            )
        }
    }
}
