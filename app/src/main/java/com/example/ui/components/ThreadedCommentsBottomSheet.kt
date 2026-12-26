package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Reply
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AngolaGeography
import com.example.data.ProductCommentEntity
import com.example.data.ProductEntity
import com.example.data.SellerProfileEntity
import com.example.i18n.AppI18n
import com.example.i18n.LocalAppLanguage
import com.example.i18n.tr
import com.example.i18n.trBadge
import com.example.i18n.trFormat
import com.example.ui.GuestCommenterMemory
import com.example.util.DeviceLocationResolver
import com.example.util.FormatUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThreadedCommentsBottomSheet(
    product: ProductEntity,
    comments: List<ProductCommentEntity>,
    sellerProfile: SellerProfileEntity?,
    guestCommenter: GuestCommenterMemory,
    deviceProvince: String? = null,
    onDeviceProvinceResolved: (String) -> Unit = {},
    onRequestDeviceProvincePermission: () -> Unit = {},
    onDismiss: () -> Unit,
    onAddComment: (
        authorName: String,
        authorLocation: String,
        text: String,
        parentCommentId: String?,
        guestProvince: String?,
        guestMunicipality: String?,
        onResult: (Result<Unit>) -> Unit,
    ) -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var resolvedLocalProvince by remember(deviceProvince) { mutableStateOf(deviceProvince) }
    LaunchedEffect(Unit) {
        if (DeviceLocationResolver.hasLocationPermission(context)) {
            val resolved = DeviceLocationResolver.resolveAngolaProvince(context)
            if (!resolved.isNullOrBlank()) {
                resolvedLocalProvince = resolved
                onDeviceProvinceResolved(resolved)
            }
        } else if (deviceProvince.isNullOrBlank()) {
            onRequestDeviceProvincePermission()
        }
    }

    val effectiveCommentProvince = remember(
        resolvedLocalProvince,
        deviceProvince,
        sellerProfile?.originProvince,
        guestCommenter.province,
    ) {
        resolvedLocalProvince?.takeIf { it.isNotBlank() }
            ?: deviceProvince?.takeIf { it.isNotBlank() }
            ?: sellerProfile?.originProvince?.takeIf { it.isNotBlank() }
            ?: guestCommenter.province.takeIf { it.isNotBlank() }
            ?: "Luanda"
    }

    var commentAsAnonymous by remember { mutableStateOf(false) }
    var guestName by remember(guestCommenter.name) {
        mutableStateOf(
            guestCommenter.name.takeUnless { it.equals("Anónimo", ignoreCase = true) || it.equals("Anonimo", ignoreCase = true) }.orEmpty(),
        )
    }

    var newCommentText by remember { mutableStateOf("") }
    var replyingTo by remember { mutableStateOf<ProductCommentEntity?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    val hasUserCommented = product.userCommented
    val canSubmitNow = !hasUserCommented || replyingTo != null

    val topLevelComments = remember(comments) {
        comments.filter { it.parentCommentId == null }
    }
    val repliesByParent = remember(comments) {
        comments.filter { it.parentCommentId != null }.groupBy { it.parentCommentId!! }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier
                    .padding(vertical = 10.dp)
                    .size(width = 36.dp, height = 4.dp),
            ) {}
        },
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.50f)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .imePadding(),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = trFormat("Comentários (%d)", comments.size),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = product.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Outlined.Close, contentDescription = tr("Fechar comentários"))
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            // Comment List (Parent + Threaded Replies)
            if (topLevelComments.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = tr("Ainda não há comentários.\nPergunte sobre disponibilidade, entrega ou preço!"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(topLevelComments, key = { it.id }) { parent ->
                        val childReplies = repliesByParent[parent.id].orEmpty()
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            CommentBubbleCard(
                                commentId = parent.id,
                                authorName = parent.authorName,
                                authorLocation = parent.authorLocation,
                                text = parent.text,
                                createdAt = parent.createdAt,
                                roleBadge = if (parent.isSellerReply) "Vendedor" else null,
                                isHighlightedAuthor = parent.isSellerReply,
                                replyToLabel = null,
                                onReplyClick = {
                                    replyingTo = parent
                                    validationError = null
                                },
                            )
                            childReplies.forEach { reply ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(2.dp)
                                            .height(64.dp)
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                    )
                                    CommentBubbleCard(
                                        commentId = reply.id,
                                        authorName = reply.authorName,
                                        authorLocation = reply.authorLocation,
                                        text = reply.text,
                                        createdAt = reply.createdAt,
                                        roleBadge = if (reply.isSellerReply) "Vendedor" else null,
                                        isHighlightedAuthor = reply.isSellerReply,
                                        replyToLabel = trFormat("Resposta a %s", localizedCommentAuthor(parent.authorName)),
                                        onReplyClick = {
                                            replyingTo = reply
                                            validationError = null
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            if (hasUserCommented && replyingTo == null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .testTag("comment_already_posted_banner"),
                ) {
                    Text(
                        text = tr("✓ Já comentou neste anúncio. Toque em \"Responder\" em qualquer comentário para responder."),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }
            }

            // Guest identification choice if user is NOT logged in or registered
            if (sellerProfile == null && canSubmitNow) {
                GuestCommentIdentitySelector(
                    commentAsAnonymous = commentAsAnonymous,
                    guestName = guestName,
                    onSelectAnonymous = { anon ->
                        commentAsAnonymous = anon
                        validationError = null
                    },
                    onGuestNameChange = {
                        guestName = it
                        validationError = null
                    },
                )
                Spacer(modifier = Modifier.height(6.dp))
            }

            // Reply indicator banner
            replyingTo?.let { target ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = trFormat("A responder a %s", localizedCommentAuthor(target.authorName)),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = tr("Cancelar resposta"),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable { replyingTo = null },
                        )
                    }
                }
            }

            if (validationError != null) {
                Text(
                    text = validationError ?: "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .padding(bottom = 4.dp)
                        .testTag("comment_validation_error"),
                )
            }

            if (canSubmitNow) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp, top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = newCommentText,
                        onValueChange = {
                            newCommentText = it
                            validationError = null
                        },
                        placeholder = {
                            Text(
                                if (replyingTo != null) tr("Escrever resposta...")
                                else tr("Escrever comentário ou dúvida..."),
                            )
                        },
                        maxLines = 3,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("comment_input"),
                    )
                    IconButton(
                        enabled = !isSubmitting,
                        onClick = {
                            val text = newCommentText.trim()
                            if (text.isEmpty() || isSubmitting) return@IconButton

                            val targetParentId = replyingTo?.let { it.parentCommentId ?: it.id }

                            val handleResult: (Result<Unit>) -> Unit = { res ->
                                isSubmitting = false
                                res.onSuccess {
                                    newCommentText = ""
                                    replyingTo = null
                                    validationError = null
                                }.onFailure { err ->
                                    validationError = err.message?.let { AppI18n.translateDynamic(it) }
                                        ?: AppI18n.get("Não foi possível publicar o comentário.")
                                }
                            }

                            if (sellerProfile == null) {
                                val resolvedName = if (commentAsAnonymous) {
                                    "Anónimo"
                                } else {
                                    val cleanGuest = guestName.trim()
                                    if (cleanGuest.isEmpty()) {
                                        validationError = AppI18n.get("Digite o seu nome ou escolha comentar como anónimo.")
                                        return@IconButton
                                    }
                                    cleanGuest
                                }
                                isSubmitting = true
                                onAddComment(
                                    resolvedName,
                                    effectiveCommentProvince,
                                    text,
                                    targetParentId,
                                    effectiveCommentProvince,
                                    null,
                                    handleResult,
                                )
                            } else {
                                isSubmitting = true
                                onAddComment(
                                    sellerProfile.name,
                                    effectiveCommentProvince,
                                    text,
                                    targetParentId,
                                    effectiveCommentProvince,
                                    null,
                                    handleResult,
                                )
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .background(MaterialTheme.colorScheme.primary, CircleShape)
                            .testTag("send_comment_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Send,
                            contentDescription = tr("Enviar comentário"),
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GuestCommentIdentitySelector(
    commentAsAnonymous: Boolean,
    guestName: String,
    onSelectAnonymous: (Boolean) -> Unit,
    onGuestNameChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = tr("Como deseja comentar?"),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = !commentAsAnonymous,
                onClick = { onSelectAnonymous(false) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Person,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
                label = {
                    Text(
                        text = tr("Escrever nome"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("comment_mode_name"),
            )
            FilterChip(
                selected = commentAsAnonymous,
                onClick = { onSelectAnonymous(true) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.VisibilityOff,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
                label = {
                    Text(
                        text = tr("Anónimo"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("comment_mode_anonymous"),
            )
        }

        if (!commentAsAnonymous) {
            OutlinedTextField(
                value = guestName,
                onValueChange = onGuestNameChange,
                label = { Text(tr("O seu nome *")) },
                placeholder = { Text(tr("Ex: João Pedro")) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("comment_guest_name_input"),
            )
        } else {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("comment_anonymous_mode_info"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VisibilityOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = tr("Vai publicar este comentário como Anónimo"),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        }
    }
}

@Composable
internal fun localizedCommentAuthor(authorName: String): String {
    val clean = authorName.trim()
    return if (clean.isEmpty() || clean.equals("Anónimo", ignoreCase = true) || clean.equals("Anonimo", ignoreCase = true)) {
        tr("Anónimo")
    } else {
        authorName
    }
}

@Composable
fun CommentBubbleCard(
    commentId: String,
    authorName: String,
    authorLocation: String,
    text: String,
    createdAt: Long,
    roleBadge: String? = null,
    isHighlightedAuthor: Boolean = false,
    replyToLabel: String? = null,
    onReplyClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentLanguage = LocalAppLanguage.current
    val isAnonymous = remember(authorName) {
        val clean = authorName.trim()
        clean.isEmpty() || clean.equals("Anónimo", ignoreCase = true) || clean.equals("Anonimo", ignoreCase = true)
    }
    val displayAuthor = localizedCommentAuthor(authorName)
    val provinceLabel = remember(authorLocation) {
        AngolaGeography.extractProvinceLabel(authorLocation, fallback = "Luanda")
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isHighlightedAuthor) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        },
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (isHighlightedAuthor) {
                    Modifier.border(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                        RoundedCornerShape(12.dp),
                    )
                } else {
                    Modifier
                },
            ),
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            // Cabeçalho: Destaque de Autor/Anónimo à esquerda | Província (localização do dispositivo) + Horário na margem oposta
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(end = 8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = when {
                            isAnonymous -> MaterialTheme.colorScheme.secondaryContainer
                            isHighlightedAuthor -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.primaryContainer
                        },
                        border = if (isAnonymous) {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        } else {
                            null
                        },
                        modifier = Modifier.testTag("comment_author_badge_$commentId"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Icon(
                                imageVector = when {
                                    isAnonymous -> Icons.Outlined.VisibilityOff
                                    isHighlightedAuthor -> Icons.Filled.Verified
                                    else -> Icons.Outlined.Person
                                },
                                contentDescription = null,
                                tint = when {
                                    isAnonymous -> MaterialTheme.colorScheme.onSecondaryContainer
                                    isHighlightedAuthor -> MaterialTheme.colorScheme.onPrimary
                                    else -> MaterialTheme.colorScheme.onPrimaryContainer
                                },
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = displayAuthor,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.2.sp,
                                ),
                                color = when {
                                    isAnonymous -> MaterialTheme.colorScheme.onSecondaryContainer
                                    isHighlightedAuthor -> MaterialTheme.colorScheme.onPrimary
                                    else -> MaterialTheme.colorScheme.onPrimaryContainer
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    if (!roleBadge.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        ) {
                            Text(
                                text = trBadge(roleBadge),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                            )
                        }
                    }
                }

                // Margem oposta alinhada ao nome/anónimo: Província + Horário (só após comentário feito)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.testTag("comment_meta_$commentId"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(11.dp),
                    )
                    Text(
                        text = provinceLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                    if (createdAt > 0L) {
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        val formattedTime = remember(createdAt, currentLanguage) {
                            FormatUtils.formatTime(createdAt)
                        }
                        Text(
                            text = formattedTime,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.testTag("comment_time_$commentId"),
                        )
                    }
                }
            }

            if (!replyToLabel.isNullOrBlank()) {
                Text(
                    text = replyToLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            // Opção de resposta em todos os comentários
            Row(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onReplyClick)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag("comment_reply_button_$commentId"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Reply,
                    contentDescription = tr("Responder comentário"),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = tr("Responder"),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}
