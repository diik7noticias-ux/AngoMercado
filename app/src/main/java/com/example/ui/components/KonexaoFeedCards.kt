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
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import com.example.data.SocialFeedPostEntity
import com.example.util.FormatUtils

data class AuthorProfileSheetData(
    val name: String,
    val location: String,
    val badge: String,
    val avatarPath: String,
    val isVerified: Boolean,
    val postsCount: Int,
    val totalViews: Int,
    val isConnected: Boolean,
    val isSeed: Boolean = false,
    val onConnect: () -> Unit,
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
    onOpenTextChat: () -> Unit = {},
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

                        // Localização por baixo do nome
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = "${product.originMunicipality}, ${product.originProvince}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Canto Direito: Tipo de conta em cima (Básico/Verificado/Empresa) + Alcances em baixo
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    val tierLabel = when {
                        product.sellerVerified -> "Verificado"
                        isSponsored -> "🔥 Destaque"
                        else -> "Básico"
                    }
                    val tierBg = when {
                        product.sellerVerified -> Color(0xFF1E88E5).copy(alpha = 0.15f)
                        isSponsored -> sponsorAmber.copy(alpha = 0.15f)
                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                    }
                    val tierColor = when {
                        product.sellerVerified -> Color(0xFF1565C0)
                        isSponsored -> sponsorAmber
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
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

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Visibility,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = when {
                                isOwner && isExpired -> "Expirado"
                                isOwner -> "⏳ ${remainingHours}h • ${product.viewsCount} alc."
                                else -> "${product.viewsCount} alcances"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = if (isOwner && isExpired) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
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

            // 4. Rodapé: 💬 | Contactar + Conversar | ❤️ 🔥 Guardar Denunciar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // Esquerda: Comentários + Guardar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onOpenComments,
                        modifier = Modifier.testTag("open_comments_button_${product.id}"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ChatBubbleOutline,
                                contentDescription = "Comentários",
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (product.commentsCount > 0) {
                                Text(
                                    text = "${product.commentsCount}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onToggleSave,
                        modifier = Modifier.testTag("save_product_${product.id}"),
                    ) {
                        Icon(
                            imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = if (isSaved) "Remover dos guardados" else "Guardar produto",
                            tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                // Centro: Contactar (pill destaque) + Conversar (texto)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OutlinedButton(
                        onClick = onOpenTextChat,
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("chat_button_${product.id}"),
                    ) {
                        Icon(Icons.Outlined.Sms, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Chat", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                    }

                    Button(
                        onClick = onOpenContact,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFE8C4AE),
                            contentColor = Color(0xFF2B1B12),
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("contact_button_${product.id}"),
                    ) {
                        Icon(Icons.Outlined.Phone, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Contactar", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                }

                // Direita: ❤️ 🔥 + Denunciar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onToggleLike,
                        modifier = Modifier.testTag("like_button_${product.id}"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = if (product.userLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "Curtir",
                                tint = if (product.userLiked) Color(0xFFE53935) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp),
                            )
                            if (product.likesCount > 0) {
                                Text(
                                    text = "${product.likesCount}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (product.userLiked) Color(0xFFE53935) else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onToggleFire,
                        modifier = Modifier.testTag("fire_button_${product.id}"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = if (product.userFired) Icons.Filled.LocalFireDepartment else Icons.Outlined.LocalFireDepartment,
                                contentDescription = "Recomendar",
                                tint = if (product.userFired) sponsorAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp),
                            )
                            if (product.firesCount > 0) {
                                Text(
                                    text = "${product.firesCount}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (product.userFired) sponsorAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onReportProduct,
                        modifier = Modifier.testTag("report_product_${product.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Flag,
                            contentDescription = "Denunciar",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Cartão unificado para Comunidade e Mundo (mesma estrutura limpa do cartão do Mercado + mosaico de fotos).
 * O botão Conectar fica dentro do Perfil do Autor ao tocar no cabeçalho do autor.
 */
@Composable
fun UnifiedSocialCard(
    post: SocialFeedPostEntity,
    repository: ProductRepository,
    isSaved: Boolean = false,
    onAuthorClick: () -> Unit,
    onToggleLike: () -> Unit,
    onOpenComments: () -> Unit,
    onStartTextChat: () -> Unit,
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

                        // Localização por baixo do nome
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = post.authorLocation.ifBlank { "Angola" },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Canto Direito: Tipo de conta em cima (Básico/Verificado/Empresa/Badge) + Alcances em baixo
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
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Visibility,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = "${post.viewsCount} alcances",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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

            // 4. Rodapé: Guardar / Comentários | Conversar | Reações
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (!post.isSeed) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onOpenComments,
                            modifier = Modifier.testTag("social_comments_${post.id}"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ChatBubbleOutline,
                                    contentDescription = "Comentários",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                                if (post.commentsCount > 0) {
                                    Text(
                                        text = "${post.commentsCount}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = onToggleSave,
                            modifier = Modifier.testTag("social_save_${post.id}"),
                        ) {
                            Icon(
                                imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = if (isSaved) "Remover dos guardados" else "Guardar publicação",
                                tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onStartTextChat,
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("social_chat_${post.id}"),
                    ) {
                        Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Comentar", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                    }
                } else {
                    // Para agentes IA: apenas reações permitidas, sem comentários nem opção de chat
                    IconButton(
                        onClick = onToggleSave,
                        modifier = Modifier.testTag("social_save_${post.id}"),
                    ) {
                        Icon(
                            imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = if (isSaved) "Remover dos guardados" else "Guardar publicação",
                            tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleLike,
                        modifier = Modifier.testTag("social_like_${post.id}"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = if (post.userLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "Gostei",
                                tint = if (post.userLiked) Color(0xFFE53935) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp),
                            )
                            if (post.likesCount > 0) {
                                Text(
                                    text = "${post.likesCount}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (post.userLiked) Color(0xFFE53935) else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onToggleLike,
                        modifier = Modifier.testTag("social_dislike_${post.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ThumbDown,
                            contentDescription = "Não gostei",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    IconButton(
                        onClick = onReportPost,
                        modifier = Modifier.testTag("social_report_${post.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Flag,
                            contentDescription = "Denunciar",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Perfil rápido do autor ao tocar no avatar/nome:
 * concentra o botão "+ Conectar", visualizações totais e "Conversar (Texto)".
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
    val avatarFile = remember(author.avatarPath) {
        repository.resolveMediaFile(author.avatarPath)?.takeIf { it.exists() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape),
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
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = author.name,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    )
                    if (author.isVerified) {
                        Icon(
                            imageVector = Icons.Filled.Verified,
                            contentDescription = "Verificado",
                            tint = Color(0xFF1E88E5),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                if (author.badge.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = author.badge,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        )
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
                        text = author.location,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "${author.postsCount}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        )
                        Text(
                            text = "Publicações",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "${author.totalViews}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        )
                        Text(
                            text = "Visualizações",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (author.isSeed) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Coluna Editorial Automática • Apenas reações disponíveis",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = {
                            author.onConnect()
                            onDismiss()
                        },
                        enabled = !author.isConnected,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("author_sheet_connect_button"),
                    ) {
                        Icon(
                            imageVector = if (author.isConnected) Icons.Filled.Check else Icons.Outlined.PersonAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (author.isConnected) "Conectado" else "Conectar")
                    }

                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            author.onStartChat()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("author_sheet_chat_button"),
                    ) {
                        Icon(Icons.Outlined.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Conversar")
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
