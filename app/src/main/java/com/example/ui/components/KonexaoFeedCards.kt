package com.example.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.EmotionalCategory
import com.example.data.FeedType
import com.example.data.ProductEntity
import com.example.data.ProductMediaType
import com.example.data.ProductRepository
import com.example.data.SellerProfileEntity
import com.example.data.SocialFeedPostEntity
import com.example.util.FormatUtils

enum class AuthorAccountTier {
    BASIC,
    VERIFIED,
    COMPANY,
    COMPANY_VERIFIED,
    EDITORIAL_AI,
}

fun inferAuthorAccountTier(
    badge: String,
    isVerified: Boolean,
    isSeed: Boolean = false,
    remoteProfile: SellerProfileEntity? = null,
): AuthorAccountTier {
    if (isSeed) return AuthorAccountTier.EDITORIAL_AI
    if (remoteProfile != null) {
        return when {
            remoteProfile.isCompanyAccount() && remoteProfile.isVerifiedSeller() -> AuthorAccountTier.COMPANY_VERIFIED
            remoteProfile.isCompanyAccount() -> AuthorAccountTier.COMPANY
            remoteProfile.isVerifiedSeller() -> AuthorAccountTier.VERIFIED
            else -> AuthorAccountTier.BASIC
        }
    }
    val hasCompanyBadge = badge.contains("Empresa", ignoreCase = true)
    val hasVerifiedBadge = isVerified || badge.contains("Verificad", ignoreCase = true)
    return when {
        hasCompanyBadge && hasVerifiedBadge -> AuthorAccountTier.COMPANY_VERIFIED
        hasCompanyBadge -> AuthorAccountTier.COMPANY
        hasVerifiedBadge -> AuthorAccountTier.VERIFIED
        else -> AuthorAccountTier.BASIC
    }
}

data class AuthorProfileSheetData(
    val name: String,
    val location: String,
    val badge: String,
    val avatarPath: String,
    val accountTier: AuthorAccountTier = AuthorAccountTier.BASIC,
    val isVerified: Boolean,
    val companyNif: String = "",
    val bio: String = "",
    val sourceArea: String = "",
    val lookupDeviceId: String = "",
    val lookupContact: String = "",
    val postsCount: Int,
    val totalViews: Int,
    val totalReactions: Int = 0,
    val connectionsCount: Int = 0,
    val isConnected: Boolean,
    val isSeed: Boolean = false,
    val isSelf: Boolean = false,
    val onConnect: ((Boolean) -> Unit) -> Unit,
    val onUnfollowAgent: () -> Unit = {},
    val onStartChat: () -> Unit,
)

/**
 * Mosaico de fotos uniforme (inspirado na estrutura clássica):
 * - 1 foto: largura total
 * - 2 fotos: 2 colunas iguais lado a lado
 * - 3 fotos: 1 foto grande à esquerda (~65%) + 2 empilhadas à direita (~35%)
 * - 4+ fotos: 1 foto grande à esquerda (~68%) + 3 empilhadas à direita (~32%)
 */
@Composable
fun KonexaoPhotoMosaic(
    filenames: List<String>,
    repository: ProductRepository,
    contentDescription: String,
    isVideo: Boolean = false,
    thumbnailPath: String = "",
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    if (isVideo && filenames.isNotEmpty()) {
        val previewFile = when {
            thumbnailPath.isNotBlank() -> repository.resolveMediaFile(thumbnailPath)
            else -> repository.resolveMediaFile(filenames.first())
        }
        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .height(216.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.onBackground)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            if (previewFile != null && previewFile.exists()) {
                AsyncImage(
                    model = ImageRequest.Builder(context).data(previewFile).crossfade(true).build(),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.65f),
                modifier = Modifier.size(54.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.PlayCircle,
                        contentDescription = "Reproduzir vídeo",
                        tint = Color.White,
                        modifier = Modifier.size(36.dp),
                    )
                }
            }
        }
        return
    }

    if (filenames.isEmpty()) return

    val mosaicModifier = modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp)
        .clip(RoundedCornerShape(14.dp))

    when (filenames.size) {
        1 -> {
            MosaicTile(
                filename = filenames[0],
                repository = repository,
                contentDescription = contentDescription,
                onClick = onClick,
                modifier = mosaicModifier.height(216.dp),
            )
        }

        2 -> {
            Row(
                modifier = mosaicModifier.height(206.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                MosaicTile(
                    filename = filenames[0],
                    repository = repository,
                    contentDescription = contentDescription,
                    onClick = onClick,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
                MosaicTile(
                    filename = filenames[1],
                    repository = repository,
                    contentDescription = contentDescription,
                    onClick = onClick,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }
        }

        3 -> {
            Row(
                modifier = mosaicModifier.height(220.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                MosaicTile(
                    filename = filenames[0],
                    repository = repository,
                    contentDescription = contentDescription,
                    onClick = onClick,
                    modifier = Modifier
                        .weight(0.65f)
                        .fillMaxHeight(),
                )
                Column(
                    modifier = Modifier
                        .weight(0.35f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    MosaicTile(
                        filename = filenames[1],
                        repository = repository,
                        contentDescription = contentDescription,
                        onClick = onClick,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    )
                    MosaicTile(
                        filename = filenames[2],
                        repository = repository,
                        contentDescription = contentDescription,
                        onClick = onClick,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    )
                }
            }
        }

        else -> {
            val extraCount = filenames.size - 4
            Row(
                modifier = mosaicModifier.height(226.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                MosaicTile(
                    filename = filenames[0],
                    repository = repository,
                    contentDescription = contentDescription,
                    onClick = onClick,
                    modifier = Modifier
                        .weight(0.68f)
                        .fillMaxHeight(),
                )
                Column(
                    modifier = Modifier
                        .weight(0.32f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    MosaicTile(
                        filename = filenames[1],
                        repository = repository,
                        contentDescription = contentDescription,
                        onClick = onClick,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    )
                    MosaicTile(
                        filename = filenames[2],
                        repository = repository,
                        contentDescription = contentDescription,
                        onClick = onClick,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) {
                        MosaicTile(
                            filename = filenames[3],
                            repository = repository,
                            contentDescription = contentDescription,
                            onClick = onClick,
                            modifier = Modifier.fillMaxSize(),
                        )
                        if (extraCount > 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.5f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "+$extraCount",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MosaicTile(
    filename: String,
    repository: ProductRepository,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val file = remember(filename) {
        repository.resolveMediaFile(filename)?.takeIf { it.exists() }
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick),
    ) {
        if (file != null) {
            AsyncImage(
                model = ImageRequest.Builder(context).data(file).crossfade(true).build(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/**
 * Cartão do Mercado (base visual clássica + mosaico de fotos):
 * - Cabeçalho: Avatar + Nome (toque abre Perfil do Autor) | Categoria/Destaque | Localização + Alcances/Horas
 * - Mosaico de Fotos
 * - Preço em Kz + Negociável + Título + Descrição expansível
 * - Rodapé: 💬 | Contactar + Conversar | ❤️ 🔥 Guardar/Denunciar
 */
@Composable
fun ProductSocialCard(
    product: ProductEntity,
    repository: ProductRepository,
    isOwner: Boolean = false,
    isSaved: Boolean = false,
    onClick: () -> Unit,
    onAuthorClick: () -> Unit = onClick,
    onToggleLike: () -> Unit,
    onToggleFire: () -> Unit,
    onOpenComments: () -> Unit,
    onOpenContact: () -> Unit,
    onRenewProduct: () -> Unit,
    onToggleSave: () -> Unit = {},
    onReportProduct: () -> Unit = {},
) {
    val context = LocalContext.current
    val filenames = product.mediaFilenames()
    val isSponsored = product.isSponsorActive()
    val isExpired = product.isExpired()
    val remainingHours = product.remainingHours()
    val warmGoldBorder = Color(0xFFE0B47E)
    val sponsorAmber = Color(0xFFD97706)

    var isDescriptionExpanded by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSponsored) 3.dp else 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isSponsored) 1.6.dp else 1.2.dp,
                color = if (isSponsored) warmGoldBorder else warmGoldBorder.copy(alpha = 0.55f),
                shape = RoundedCornerShape(18.dp),
            )
            .clip(RoundedCornerShape(18.dp))
            .testTag("product_card_${product.id}"),
    ) {
        Column {
            // 1. Cabeçalho
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onAuthorClick)
                        .padding(vertical = 2.dp),
                ) {
                    val initial = product.sellerName.firstOrNull()?.uppercaseChar()?.toString() ?: "V"
                    val avatarFile = remember(product.sellerAvatarPath) {
                        repository.resolveMediaFile(product.sellerAvatarPath)?.takeIf { it.exists() }
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                    ) {
                        if (avatarFile != null) {
                            AsyncImage(
                                model = ImageRequest.Builder(context).data(avatarFile).crossfade(true).build(),
                                contentDescription = "Perfil de ${product.sellerName}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = initial,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = product.sellerName.ifBlank { "Vendedor Konexão" },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (product.sellerVerified) {
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = "Vendedor Verificado",
                                    tint = Color(0xFF1E88E5),
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }

                        // Conexões por baixo do nome
                        val connLabel = if (product.authorConnectionsCount == 1) {
                            "1 conexão"
                        } else {
                            "${product.authorConnectionsCount} conexões"
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Group,
                                contentDescription = "Conexões do anunciante",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = when {
                                    isOwner && isExpired -> "Expirado • $connLabel"
                                    isOwner -> "⏳ ${remainingHours}h • $connLabel"
                                    else -> connLabel
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isOwner && isExpired) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Canto Direito: Patrocínio / Tier em cima + Localização em baixo
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (isSponsored) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = sponsorAmber.copy(alpha = 0.16f),
                            ) {
                                Text(
                                    text = "🔥 Patrocinado",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                    ),
                                    color = sponsorAmber,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }

                        val tierLabel = if (product.sellerVerified) "Verificado ✓" else "Básico"
                        val tierBg = if (product.sellerVerified) {
                            Color(0xFF1E88E5).copy(alpha = 0.15f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                        }
                        val tierColor = if (product.sellerVerified) {
                            Color(0xFF1565C0)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = tierBg,
                        ) {
                            Text(
                                text = tierLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                ),
                                color = tierColor,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(11.dp),
                        )
                        Text(
                            text = "${product.originMunicipality}, ${product.originProvince}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // 2. Mosaico de Fotos / Vídeo
            KonexaoPhotoMosaic(
                filenames = filenames,
                repository = repository,
                contentDescription = product.title,
                isVideo = product.mediaTypeEnum() == ProductMediaType.VIDEO,
                thumbnailPath = product.thumbnailPath,
                onClick = onClick,
            )

            // 3. Preço, Título e Descrição
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = FormatUtils.formatPrice(product.priceKwanza, product.priceOnRequest),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = warmGoldBorder,
                    )
                    if (product.isNegotiable) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFF1F4E3D),
                        ) {
                            Text(
                                text = "Negociável",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color(0xFFD1FAE5),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                    if (product.isWantedRequest()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = "Procura",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }

                Text(
                    text = product.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 18.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.clickable(onClick = onClick),
                )

                if (product.description.isNotBlank()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
                            .clickable { isDescriptionExpanded = !isDescriptionExpanded }
                            .padding(vertical = 2.dp),
                    ) {
                        Text(
                            text = product.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = if (isDescriptionExpanded) Int.MAX_VALUE else 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (product.description.length > 75 || product.description.contains('\n')) {
                            Text(
                                text = if (isDescriptionExpanded) "Ver menos ▲" else "Ver mais ▼",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = warmGoldBorder,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                    }
                }

                if (isExpired && isOwner) {
                    OutlinedButton(
                        onClick = onRenewProduct,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Renovar anúncio por mais 48 horas")
                    }
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                thickness = 1.dp,
            )

            // 4. Rodapé: 👁 Alcances + 💬 (esq) | Contactar (centro) | ❤️ 🔥 + ⋮ Guardar/Denunciar (dir)
            var showMoreMenu by remember { mutableStateOf(false) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // Esquerda: Alcances desta publicação + Comentários
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .padding(start = 4.dp, end = 4.dp)
                            .testTag("product_views_${product.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Visibility,
                            contentDescription = "Alcances desta publicação",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = "${product.viewsCount}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }

                    Surface(
                        onClick = onOpenComments,
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Transparent,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("open_comments_button_${product.id}"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ChatBubbleOutline,
                                contentDescription = "Comentários",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "${product.commentsCount}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }

                // Centro: Apenas Contactar (Chat de texto só ao abrir perfil de utilizador conectado)
                Button(
                    onClick = onOpenContact,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFE8C4AE),
                        contentColor = Color(0xFF2B1B12),
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(34.dp)
                        .testTag("contact_button_${product.id}"),
                ) {
                    Icon(Icons.Outlined.Phone, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Contactar",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
                }

                // Direita: ❤️ + numeração | 🔥 + numeração | ⋮ (Guardar / Denunciar)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    Surface(
                        onClick = onToggleLike,
                        shape = RoundedCornerShape(999.dp),
                        color = if (product.userLiked) {
                            Color(0xFFE53935).copy(alpha = 0.12f)
                        } else {
                            Color.Transparent
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("like_button_${product.id}"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                        ) {
                            Icon(
                                imageVector = if (product.userLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "Curtir",
                                tint = if (product.userLiked) Color(0xFFE53935) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp),
                            )
                            Text(
                                text = "${product.likesCount}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (product.userLiked) Color(0xFFE53935) else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }

                    Surface(
                        onClick = onToggleFire,
                        shape = RoundedCornerShape(999.dp),
                        color = if (product.userFired) {
                            sponsorAmber.copy(alpha = 0.14f)
                        } else {
                            Color.Transparent
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("fire_button_${product.id}"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                        ) {
                            Icon(
                                imageVector = if (product.userFired) Icons.Filled.LocalFireDepartment else Icons.Outlined.LocalFireDepartment,
                                contentDescription = "Recomendar",
                                tint = if (product.userFired) sponsorAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp),
                            )
                            Text(
                                text = "${product.firesCount}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (product.userFired) sponsorAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }

                    Box {
                        IconButton(
                            onClick = { showMoreMenu = true },
                            modifier = Modifier.testTag("more_options_${product.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "Mais opções",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(if (isSaved) "Remover dos guardados" else "Guardar nos favoritos")
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                        contentDescription = null,
                                        tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    onToggleSave()
                                },
                                modifier = Modifier.testTag("save_product_${product.id}"),
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Denunciar",
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Flag,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    onReportProduct()
                                },
                                modifier = Modifier.testTag("report_product_${product.id}"),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Cartão unificado para Comunidade e Mundo (mesma estrutura limpa do cartão do Mercado + mosaico de fotos).
 * O botão Conectar e o Chat (desbloqueado após conexão) ficam no Perfil do Autor ao tocar no cabeçalho do autor.
 */
@Composable
fun UnifiedSocialCard(
    post: SocialFeedPostEntity,
    repository: ProductRepository,
    isSaved: Boolean = false,
    onAuthorClick: () -> Unit,
    onToggleLike: () -> Unit,
    onToggleDislike: () -> Unit = {},
    onOpenComments: () -> Unit,
    onToggleSave: () -> Unit,
    onReportPost: () -> Unit,
) {
    val context = LocalContext.current
    val filenames = post.mediaFilenames()
    val isMundo = post.feedType == FeedType.MUNDO
    val warmGoldBorder = Color(0xFFE0B47E)

    val categoryColor = when (post.emotionalCategory.lowercase()) {
        EmotionalCategory.HUMOR -> Color(0xFFD97706)
        EmotionalCategory.ALERTA -> Color(0xFFDC2626)
        EmotionalCategory.DEBATE -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.secondary
    }

    var isDescriptionExpanded by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.2.dp,
                color = if (isMundo) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                } else {
                    warmGoldBorder.copy(alpha = 0.5f)
                },
                shape = RoundedCornerShape(18.dp),
            )
            .clip(RoundedCornerShape(18.dp))
            .testTag("social_post_card_${post.id}"),
    ) {
        Column {
            // 1. Cabeçalho (Avatar + Autor + Subtítulo/Tag à esquerda | Localização + Alcances à direita)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onAuthorClick)
                        .padding(vertical = 2.dp),
                ) {
                    val avatarFile = remember(post.authorAvatar) {
                        repository.resolveMediaFile(post.authorAvatar)?.takeIf { it.exists() }
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                    ) {
                        if (avatarFile != null) {
                            AsyncImage(
                                model = ImageRequest.Builder(context).data(avatarFile).crossfade(true).build(),
                                contentDescription = "Perfil de ${post.authorName}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = post.authorName.firstOrNull()?.uppercaseChar()?.toString() ?: "A",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        val isVerifiedOrCompany = post.authorBadge.contains("Verificado", ignoreCase = true) ||
                            post.authorBadge.contains("Empresa", ignoreCase = true) ||
                            post.authorBadge.contains("Oficial", ignoreCase = true) ||
                            post.isSeed

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = post.authorName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (isVerifiedOrCompany) {
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = "Verificado",
                                    tint = Color(0xFF1E88E5),
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }

                        // Conexões por baixo do nome
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Icon(
                                imageVector = if (post.isSeed) Icons.Outlined.AutoAwesome else Icons.Outlined.Group,
                                contentDescription = if (post.isSeed) "Coluna Editorial" else "Conexões do autor",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = when {
                                    post.isSeed -> "Coluna Editorial"
                                    post.authorConnectionsCount == 1 -> "1 conexão"
                                    else -> "${post.authorConnectionsCount} conexões"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Canto Direito: Tipo de conta em cima + Localização em baixo
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    val tierLabel = when {
                        post.authorBadge.isNotBlank() -> post.authorBadge
                        else -> "Básico"
                    }
                    val isCompany = tierLabel.contains("Empresa", ignoreCase = true)
                    val isVerified = tierLabel.contains("Verificado", ignoreCase = true)

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = when {
                            isCompany -> MaterialTheme.colorScheme.primaryContainer
                            isVerified -> Color(0xFF1E88E5).copy(alpha = 0.15f)
                            post.authorBadge.isNotBlank() -> MaterialTheme.colorScheme.secondaryContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                        },
                    ) {
                        Text(
                            text = tierLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                            ),
                            color = when {
                                isCompany -> MaterialTheme.colorScheme.onPrimaryContainer
                                isVerified -> Color(0xFF1565C0)
                                post.authorBadge.isNotBlank() -> MaterialTheme.colorScheme.onSecondaryContainer
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(11.dp),
                        )
                        Text(
                            text = post.authorLocation.ifBlank { "Angola" },
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // 2. Mosaico de Fotos (se existirem)
            if (filenames.isNotEmpty()) {
                KonexaoPhotoMosaic(
                    filenames = filenames,
                    repository = repository,
                    contentDescription = post.title,
                    onClick = onAuthorClick,
                )
            }

            // 3. Título & Descrição expansível
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                if (!isMundo && post.emotionalCategory.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = categoryColor.copy(alpha = 0.15f),
                    ) {
                        Text(
                            text = EmotionalCategory.labelOf(post.emotionalCategory),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = categoryColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }

                if (post.title.isNotBlank()) {
                    Text(
                        text = post.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 17.sp),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
                        .clickable { isDescriptionExpanded = !isDescriptionExpanded },
                ) {
                    Text(
                        text = post.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (isDescriptionExpanded) Int.MAX_VALUE else 4,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (post.description.length > 160 || post.description.lines().size > 4) {
                        Text(
                            text = if (isDescriptionExpanded) "Ver menos ▲" else "Ver mais ▼",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            // 4. Rodapé: 👁 Alcances (esq) | Comentar (centro único) | ❤️ 👎 + ⋮ Guardar/Denunciar (dir)
            var showMoreMenu by remember { mutableStateOf(false) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .padding(start = 2.dp)
                        .testTag("social_views_${post.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Visibility,
                        contentDescription = "Alcances desta publicação",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "${post.viewsCount}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }

                OutlinedButton(
                    onClick = onOpenComments,
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(34.dp)
                        .testTag("social_comments_${post.id}"),
                ) {
                    Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (post.commentsCount > 0) "Comentar (${post.commentsCount})" else "Comentar",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    Surface(
                        onClick = onToggleLike,
                        shape = RoundedCornerShape(999.dp),
                        color = if (post.userLiked) {
                            Color(0xFFE53935).copy(alpha = 0.12f)
                        } else {
                            Color.Transparent
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("social_like_${post.id}"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                        ) {
                            Icon(
                                imageVector = if (post.userLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "Gostei",
                                tint = if (post.userLiked) Color(0xFFE53935) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp),
                            )
                            Text(
                                text = "${post.likesCount}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (post.userLiked) Color(0xFFE53935) else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }

                    val dislikeTint = Color(0xFFD97706)
                    Surface(
                        onClick = onToggleDislike,
                        shape = RoundedCornerShape(999.dp),
                        color = if (post.userDisliked) {
                            dislikeTint.copy(alpha = 0.14f)
                        } else {
                            Color.Transparent
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("social_dislike_${post.id}"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                        ) {
                            Icon(
                                imageVector = if (post.userDisliked) Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown,
                                contentDescription = "Não gostei",
                                tint = if (post.userDisliked) dislikeTint else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp),
                            )
                            Text(
                                text = "${post.dislikesCount}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (post.userDisliked) dislikeTint else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }

                    Box {
                        IconButton(
                            onClick = { showMoreMenu = true },
                            modifier = Modifier.testTag("social_more_${post.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "Mais opções",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(if (isSaved) "Remover dos guardados" else "Guardar nos favoritos")
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                        contentDescription = null,
                                        tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    onToggleSave()
                                },
                                modifier = Modifier.testTag("social_save_${post.id}"),
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Denunciar",
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Flag,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    onReportPost()
                                },
                                modifier = Modifier.testTag("social_report_${post.id}"),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Perfil do Autor aberto a partir do cartão de publicação (Mercado, Comunidade, Mundo ou Detalhe).
 * Organizado por tipo de conta (Básico, Verificado, Empresa) e com Chat disponível apenas para conectados.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthorProfileBottomSheet(
    author: AuthorProfileSheetData,
    repository: ProductRepository,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var remoteSeller by remember(author.name, author.lookupDeviceId, author.lookupContact) {
        mutableStateOf<SellerProfileEntity?>(null)
    }
    LaunchedEffect(author.name, author.lookupDeviceId, author.lookupContact, author.isSeed) {
        if (!author.isSeed && (author.lookupDeviceId.isNotBlank() || author.lookupContact.isNotBlank())) {
            remoteSeller = repository.fetchPublicAuthorProfile(
                deviceId = author.lookupDeviceId,
                contact = author.lookupContact,
            )
        }
    }

    var connectedState by remember(author.name, author.isConnected) {
        mutableStateOf(author.isConnected)
    }
    LaunchedEffect(author.isConnected) {
        connectedState = author.isConnected
    }

    val effectiveTier = remember(author, remoteSeller) {
        if (remoteSeller != null) {
            inferAuthorAccountTier(
                badge = author.badge,
                isVerified = author.isVerified,
                isSeed = author.isSeed,
                remoteProfile = remoteSeller,
            )
        } else {
            author.accountTier
        }
    }
    val effectiveVerified = author.isVerified ||
        remoteSeller?.isVerifiedSeller() == true ||
        effectiveTier == AuthorAccountTier.VERIFIED ||
        effectiveTier == AuthorAccountTier.COMPANY_VERIFIED
    val effectiveAvatarPath = remoteSeller?.avatarPath?.takeIf { it.isNotBlank() } ?: author.avatarPath
    val effectiveBio = remoteSeller?.bio?.takeIf { it.isNotBlank() } ?: author.bio
    val effectiveNif = remoteSeller?.companyNif?.takeIf { it.isNotBlank() } ?: author.companyNif

    val avatarFile = remember(effectiveAvatarPath) {
        repository.resolveMediaFile(effectiveAvatarPath)?.takeIf { it.exists() }
    }

    val verifiedBlue = Color(0xFF1E88E5)
    val companyGold = Color(0xFFD97706)
    val connectedGreen = Color(0xFF16A34A)

    val ringColor = when (effectiveTier) {
        AuthorAccountTier.COMPANY_VERIFIED,
        AuthorAccountTier.COMPANY,
        -> companyGold
        AuthorAccountTier.VERIFIED -> verifiedBlue
        AuthorAccountTier.EDITORIAL_AI -> MaterialTheme.colorScheme.secondary
        AuthorAccountTier.BASIC -> MaterialTheme.colorScheme.outlineVariant
    }

    val tierPillText = when (effectiveTier) {
        AuthorAccountTier.COMPANY_VERIFIED -> "Empresa Verificada"
        AuthorAccountTier.COMPANY -> "Conta Empresa"
        AuthorAccountTier.VERIFIED -> "Conta Verificada"
        AuthorAccountTier.EDITORIAL_AI -> author.badge.ifBlank { "Coluna Editorial" }
        AuthorAccountTier.BASIC -> "Utilizador Básico"
    }

    val tierPillBg = when (effectiveTier) {
        AuthorAccountTier.COMPANY_VERIFIED,
        AuthorAccountTier.COMPANY,
        -> companyGold.copy(alpha = 0.14f)
        AuthorAccountTier.VERIFIED -> verifiedBlue.copy(alpha = 0.14f)
        AuthorAccountTier.EDITORIAL_AI -> MaterialTheme.colorScheme.secondaryContainer
        AuthorAccountTier.BASIC -> MaterialTheme.colorScheme.surfaceVariant
    }

    val tierPillContentColor = when (effectiveTier) {
        AuthorAccountTier.COMPANY_VERIFIED,
        AuthorAccountTier.COMPANY,
        -> companyGold
        AuthorAccountTier.VERIFIED -> Color(0xFF1565C0)
        AuthorAccountTier.EDITORIAL_AI -> MaterialTheme.colorScheme.onSecondaryContainer
        AuthorAccountTier.BASIC -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 1. Cabeçalho do Visitado (Avatar com anel do nível + Selo)
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .border(
                        width = if (effectiveTier == AuthorAccountTier.BASIC) 1.5.dp else 2.5.dp,
                        color = ringColor,
                        shape = CircleShape,
                    ),
            ) {
                if (avatarFile != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(avatarFile).crossfade(true).build(),
                        contentDescription = author.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = author.name.firstOrNull()?.uppercaseChar()?.toString() ?: "K",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = author.name,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        textAlign = TextAlign.Center,
                    )
                    if (effectiveVerified) {
                        Icon(
                            imageVector = Icons.Filled.Verified,
                            contentDescription = "Verificado",
                            tint = verifiedBlue,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = tierPillBg,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Icon(
                                imageVector = when (effectiveTier) {
                                    AuthorAccountTier.COMPANY,
                                    AuthorAccountTier.COMPANY_VERIFIED,
                                    -> Icons.Outlined.Business
                                    AuthorAccountTier.VERIFIED -> Icons.Outlined.VerifiedUser
                                    else -> Icons.Outlined.Person
                                },
                                contentDescription = null,
                                tint = tierPillContentColor,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = tierPillText,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = tierPillContentColor,
                            )
                        }
                    }

                    if (author.sourceArea.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        ) {
                            Text(
                                text = author.sourceArea,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = author.location.ifBlank { "Angola" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // 2. Cartão de Informação Organizado por Tipo de Conta (Básico / Verificado / Empresa)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = when (effectiveTier) {
                    AuthorAccountTier.COMPANY_VERIFIED,
                    AuthorAccountTier.COMPANY,
                    -> companyGold.copy(alpha = 0.08f)
                    AuthorAccountTier.VERIFIED -> verifiedBlue.copy(alpha = 0.08f)
                    AuthorAccountTier.EDITORIAL_AI -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                    AuthorAccountTier.BASIC -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = ringColor.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(14.dp),
                    )
                    .testTag("author_sheet_tier_info"),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    when (effectiveTier) {
                        AuthorAccountTier.COMPANY_VERIFIED,
                        AuthorAccountTier.COMPANY,
                        -> {
                            Text(
                                text = if (effectiveTier == AuthorAccountTier.COMPANY_VERIFIED) {
                                    "Perfil Comercial Verificado"
                                } else {
                                    "Perfil Comercial (Empresa)"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = companyGold,
                            )
                            Text(
                                text = if (effectiveNif.isNotBlank()) {
                                    "NIF da Empresa: $effectiveNif"
                                } else if (effectiveTier == AuthorAccountTier.COMPANY_VERIFIED) {
                                    "Identidade comercial e NIF validados pela equipa Konexão."
                                } else {
                                    "Conta empresarial registada no ecossistema Konexão."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }

                        AuthorAccountTier.VERIFIED -> {
                            Text(
                                text = "Identidade Verificada",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF1565C0),
                            )
                            Text(
                                text = "Utilizador confirmado com Bilhete de Identidade e selfie.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }

                        AuthorAccountTier.EDITORIAL_AI -> {
                            Text(
                                text = "Coluna Editorial Automática",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Text(
                                text = "Publicações informativas diárias da Konexão. Reações e comentários abertos.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }

                        AuthorAccountTier.BASIC -> {
                            Text(
                                text = "Perfil Básico",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Conta padrão sem verificação documental (BI). Conecte-se para conversar.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    if (effectiveBio.isNotBlank()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Text(
                            text = effectiveBio,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // 3. Métricas de Atividade (Publicações, Conexões se humano, Alcances, Reações)
            val effectiveConnectionsCount = maxOf(author.connectionsCount, remoteSeller?.connectionsCount ?: 0)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "${author.postsCount}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        )
                        Text(
                            text = if (!author.isSeed) "Publ." else "Publicações",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
                if (!author.isSeed) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "$effectiveConnectionsCount",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            )
                            Text(
                                text = "Conexões",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "${author.totalViews}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        )
                        Text(
                            text = "Alcances",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "${author.totalReactions}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        )
                        Text(
                            text = "Reações",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }

            // 4. Secção de Conexão & Chat (Agentes: só notificações; Humanos: chat desbloqueado após conexão)
            when {
                author.isSeed -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Ao seguir este agente, recebe notificações sempre que publicar novidades (sem chat privado).",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }

                    if (!connectedState) {
                        Button(
                            onClick = {
                                author.onConnect { success ->
                                    if (success) connectedState = true
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("author_sheet_follow_agent_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Seguir Agente (Receber Notificações)",
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = connectedGreen.copy(alpha = 0.14f),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = connectedGreen,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = "Notificações Ativas",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = connectedGreen,
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                author.onUnfollowAgent()
                                connectedState = false
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("author_sheet_unfollow_agent_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsOff,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Deixar de Seguir Agente")
                        }
                    }
                }
                author.isSelf -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Este é o teu perfil público visto por outros utilizadores.",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }
                }

                !connectedState -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("author_sheet_chat_locked_hint"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "O chat em texto só fica disponível depois de se conectar com este perfil.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Button(
                        onClick = {
                            author.onConnect { success ->
                                if (success) connectedState = true
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("author_sheet_connect_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PersonAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (effectiveTier == AuthorAccountTier.COMPANY ||
                                effectiveTier == AuthorAccountTier.COMPANY_VERIFIED
                            ) {
                                "Conectar à Empresa"
                            } else {
                                "Conectar para Conversar"
                            },
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                else -> {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = connectedGreen.copy(alpha = 0.14f),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = connectedGreen,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = "Conectado em Konexões",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = connectedGreen,
                            )
                        }
                    }

                    Button(
                        onClick = {
                            onDismiss()
                            author.onStartChat()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("author_sheet_chat_button"),
                    ) {
                        Icon(Icons.Outlined.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (effectiveTier == AuthorAccountTier.COMPANY ||
                                effectiveTier == AuthorAccountTier.COMPANY_VERIFIED
                            ) {
                                "Conversar com a Empresa (Texto)"
                            } else {
                                "Conversar (Texto)"
                            },
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
