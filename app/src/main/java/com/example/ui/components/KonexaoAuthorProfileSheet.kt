package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PersonRemove
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.BiVerificationStatus
import com.example.data.ConnectionStatus
import com.example.data.ProductRepository
import com.example.data.SellerProfileEntity
import com.example.i18n.tr
import com.example.i18n.trFormat
import com.example.ui.theme.iosTabular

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
    if (isSeed) return AuthorAccountTier.VERIFIED
    if (remoteProfile != null) {
        return when {
            remoteProfile.isCompanyAccount() && remoteProfile.isVerifiedSeller() -> AuthorAccountTier.COMPANY_VERIFIED
            remoteProfile.isCompanyAccount() -> AuthorAccountTier.COMPANY
            remoteProfile.isVerifiedSeller() -> AuthorAccountTier.VERIFIED
            else -> AuthorAccountTier.BASIC
        }
    }
    val hasCompanyBadge = badge.contains("Empresa", ignoreCase = true) ||
        badge.contains("Loja", ignoreCase = true)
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
    val maritalStatus: String = "",
    val sourceArea: String = "",
    val lookupDeviceId: String = "",
    val lookupContact: String = "",
    val postsCount: Int,
    val totalViews: Int,
    val totalReactions: Int = 0,
    val connectionsCount: Int = 0,
    val isConnected: Boolean = false,
    val connectionStatus: String? = if (isConnected) ConnectionStatus.ACCEPTED else null,
    val isOnline: Boolean = false,
    val isSeed: Boolean = false,
    val isSelf: Boolean = false,
    val onConnect: ((Boolean) -> Unit) -> Unit,
    val onAcceptIncoming: (() -> Unit)? = null,
    val onCancelRequest: (() -> Unit)? = null,
    val onDisconnect: (() -> Unit)? = null,
    val onUnfollowAgent: () -> Unit = {},
    val onStartChat: () -> Unit,
)

fun isAuthorPresentOnline(
    onlineAuthorKeys: Set<String>,
    authorDeviceId: String = "",
    authorName: String = "",
    authorContact: String = "",
    isSeed: Boolean = false,
    isSelf: Boolean = false,
    isLocalDeviceOnline: Boolean = false,
): Boolean {
    if (isSeed) return false
    if (isSelf) return isLocalDeviceOnline
    if (onlineAuthorKeys.isEmpty()) return false
    val cleanId = authorDeviceId.trim().lowercase()
    if (cleanId.isNotBlank() && cleanId in onlineAuthorKeys) return true
    val cleanName = authorName.trim().lowercase()
    if (cleanName.isNotBlank() && "name:$cleanName" in onlineAuthorKeys) return true
    val phoneDigits = authorContact.filter { it.isDigit() }
    if (phoneDigits.length >= 9 && "phone:${phoneDigits.takeLast(9)}" in onlineAuthorKeys) return true
    return false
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
    var showAvatarViewer by remember { mutableStateOf(false) }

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

    var currentConnectionStatus by remember(author.name, author.connectionStatus, author.isConnected) {
        mutableStateOf(author.connectionStatus ?: if (author.isConnected) ConnectionStatus.ACCEPTED else null)
    }
    LaunchedEffect(author.connectionStatus, author.isConnected) {
        currentConnectionStatus = author.connectionStatus ?: if (author.isConnected) ConnectionStatus.ACCEPTED else null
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
    val effectiveContact = remoteSeller?.contact?.takeIf { it.isNotBlank() } ?: author.lookupContact
    val effectiveLocation = remoteSeller?.let {
        listOf(it.originMunicipality, it.originProvince)
            .filter { p -> p.isNotBlank() }
            .joinToString(", ")
    }?.takeIf { it.isNotBlank() } ?: author.location
    val effectiveMaritalStatus = remoteSeller?.maritalStatus?.takeIf { it.isNotBlank() } ?: author.maritalStatus
    val effectiveNif = remoteSeller?.companyNif?.takeIf { it.isNotBlank() } ?: author.companyNif
    val isCompanyAuthor = effectiveTier == AuthorAccountTier.COMPANY ||
        effectiveTier == AuthorAccountTier.COMPANY_VERIFIED ||
        (remoteSeller?.isCompanyAccount() == true)
    val isCommercialAuthor = isCompanyAuthor || (remoteSeller?.isStoreAccount() == true)
    val canShowPublicNif = effectiveNif.isNotBlank() && (isCompanyAuthor || (isCommercialAuthor && effectiveVerified))
    val isPersonalAccount = !author.isSeed && !isCommercialAuthor

    val avatarFile = remember(effectiveAvatarPath) {
        repository.resolveMediaFile(effectiveAvatarPath)?.takeIf { it.exists() }
    }

    if (showAvatarViewer && effectiveAvatarPath.isNotBlank()) {
        FullScreenImageViewer(
            filenames = listOf(effectiveAvatarPath),
            initialIndex = 0,
            repository = repository,
            remoteFallbackPathPrefix = "avatars",
            onDismiss = { showAvatarViewer = false },
        )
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
        AuthorAccountTier.BASIC -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 1. Foto de perfil (com bolinha online na margem)
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clickable(enabled = avatarFile != null) {
                        if (avatarFile != null) showAvatarViewer = true
                    }
                    .testTag("author_sheet_avatar"),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .border(
                            width = 2.dp,
                            color = ringColor,
                            shape = CircleShape,
                        ),
                ) {
                    if (avatarFile != null) {
                        AsyncImage(
                            model = ImageRequest.Builder(context).data(avatarFile).crossfade(false).build(),
                            contentDescription = trFormat("Foto de perfil de %s", author.name),
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.TopCenter,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = author.name.firstOrNull()?.uppercaseChar()?.toString() ?: "K",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }
                if (author.isOnline) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .align(Alignment.BottomEnd)
                            .clip(CircleShape)
                            .background(Color(0xFF22C55E))
                            .border(2.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                            .testTag("author_sheet_online_dot"),
                    )
                }
            }

            // 2. Nome (+ selo verificado)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = author.name,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    textAlign = TextAlign.Center,
                )
                if (effectiveVerified) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = tr("Conta Verificada"),
                        tint = verifiedBlue,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // 3. Biografia
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("author_sheet_bio"),
            ) {
                Text(
                    text = effectiveBio.ifBlank { tr("Sem biografia definida.") },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (effectiveBio.isBlank()) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }

            // 4. Localização
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.testTag("author_sheet_location"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = effectiveLocation.ifBlank { "Angola" },
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                )
            }

            // 5. Contacto
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.testTag("author_sheet_contact"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Phone,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = effectiveContact.ifBlank { tr("Sem contacto") },
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                )
            }

            // 6. Estado Civil (apenas se for conta pessoal)
            if (isPersonalAccount) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.testTag("author_sheet_marital_status"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FavoriteBorder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${tr("Estado civil:")} ${if (effectiveMaritalStatus.isBlank()) tr("Não informado") else tr(effectiveMaritalStatus)}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    )
                }
            }

            // 7. Conta Verificada
            when {
                effectiveVerified -> {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFFE3F2FD),
                        modifier = Modifier.testTag("author_sheet_verified_badge"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = null,
                                tint = verifiedBlue,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = if (canShowPublicNif) {
                                    trFormat("Conta Verificada ✓ • NIF %s", effectiveNif)
                                } else {
                                    tr("Conta Verificada ✓")
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF0D47A1),
                            )
                        }
                    }
                }

                remoteSeller?.biStatus == BiVerificationStatus.PENDING -> {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFFFFF3E0),
                        modifier = Modifier.testTag("author_sheet_verified_badge"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = Color(0xFFE65100),
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = if (canShowPublicNif) {
                                    "${tr("Verificação em análise")} • NIF $effectiveNif"
                                } else {
                                    tr("Verificação em análise")
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color(0xFFE65100),
                            )
                        }
                    }
                }

                else -> {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.testTag("author_sheet_verified_badge"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Badge,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = if (canShowPublicNif) {
                                    trFormat("Conta não verificada • NIF %s", effectiveNif)
                                } else {
                                    tr("Conta não verificada")
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // 8. Métricas de Atividade (Publicações, Conexões, Alcances, Reações)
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
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold).iosTabular(),
                        )
                        Text(
                            text = tr("Publicações"),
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
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "$effectiveConnectionsCount",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold).iosTabular(),
                        )
                        Text(
                            text = tr("Conexões"),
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
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "${author.totalViews}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold).iosTabular(),
                        )
                        Text(
                            text = tr("Alcances"),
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
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold).iosTabular(),
                        )
                        Text(
                            text = tr("Reações"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }

            // 9. Acções: Conectar, Desconectar, Enviar Mensagem, Solicitação de Conexão Enviada
            when {
                author.isSelf -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = tr("Este é o teu perfil público visto por outros utilizadores."),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }
                }

                currentConnectionStatus == ConnectionStatus.ACCEPTED -> {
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
                                text = tr("Conectado em Konexões"),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = connectedGreen,
                            )
                        }
                    }

                    if (!author.isSeed) {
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
                                text = if (isCommercialAuthor) tr("Enviar mensagem à Empresa") else tr("Enviar mensagem"),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            if (author.isSeed) {
                                author.onUnfollowAgent()
                            } else {
                                author.onDisconnect?.invoke()
                            }
                            currentConnectionStatus = null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("author_sheet_disconnect_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PersonRemove,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(tr("Desconectar"))
                    }
                }

                currentConnectionStatus == ConnectionStatus.PENDING_OUTGOING -> {
                    if (!author.isSeed && isCommercialAuthor) {
                        Button(
                            onClick = {
                                onDismiss()
                                author.onStartChat()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("author_sheet_commercial_chat_button"),
                        ) {
                            Icon(Icons.Outlined.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(tr("Enviar mensagem à Empresa"), fontWeight = FontWeight.Bold)
                        }
                    }

                    OutlinedButton(
                        onClick = {},
                        enabled = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("author_sheet_pending_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(tr("Solicitação de conexão enviada"), fontWeight = FontWeight.Bold)
                    }

                    if (author.onCancelRequest != null) {
                        TextButton(
                            onClick = {
                                author.onCancelRequest.invoke()
                                currentConnectionStatus = null
                            },
                            modifier = Modifier.testTag("author_sheet_cancel_request_button"),
                        ) {
                            Text(tr("Cancelar pedido"))
                        }
                    }
                }

                currentConnectionStatus == ConnectionStatus.PENDING_INCOMING -> {
                    if (!author.isSeed && isCommercialAuthor) {
                        Button(
                            onClick = {
                                onDismiss()
                                author.onStartChat()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("author_sheet_commercial_chat_button"),
                        ) {
                            Icon(Icons.Outlined.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(tr("Enviar mensagem à Empresa"), fontWeight = FontWeight.Bold)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = trFormat("%s enviou-te uma solicitação de conexão.", author.name),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        )
                    }
                    Button(
                        onClick = {
                            author.onAcceptIncoming?.invoke()
                            currentConnectionStatus = ConnectionStatus.ACCEPTED
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("author_sheet_accept_button"),
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(tr("Aceitar Conexão"), fontWeight = FontWeight.Bold)
                    }
                }

                else -> {
                    if (!author.isSeed && isCommercialAuthor) {
                        Button(
                            onClick = {
                                onDismiss()
                                author.onStartChat()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("author_sheet_commercial_chat_button"),
                        ) {
                            Icon(Icons.Outlined.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(tr("Enviar mensagem à Empresa"), fontWeight = FontWeight.Bold)
                        }
                    }

                    if (isCommercialAuthor && !author.isSeed) {
                        OutlinedButton(
                            onClick = {
                                author.onConnect { success ->
                                    if (success) {
                                        currentConnectionStatus = ConnectionStatus.PENDING_OUTGOING
                                    }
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
                            Text(tr("Conectar"), fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            onClick = {
                                author.onConnect { success ->
                                    if (success) {
                                        currentConnectionStatus = ConnectionStatus.PENDING_OUTGOING
                                    }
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
                                text = tr("Conectar"),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
