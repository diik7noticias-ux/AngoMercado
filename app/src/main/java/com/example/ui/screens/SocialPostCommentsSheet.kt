package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SellerProfileEntity
import com.example.data.SocialFeedCommentEntity
import com.example.data.SocialFeedPostEntity
import com.example.i18n.AppI18n
import com.example.i18n.tr
import com.example.i18n.trFormat
import com.example.ui.GuestCommenterMemory
import com.example.ui.components.CommentBubbleCard
import com.example.ui.components.localizedCommentAuthor
import com.example.ui.components.GuestCommentIdentitySelector
import com.example.util.DeviceLocationResolver
import com.example.util.PublishAttachmentCodec

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SocialPostCommentsSheet(
    post: SocialFeedPostEntity,
    comments: List<SocialFeedCommentEntity>,
    sellerProfile: SellerProfileEntity?,
    guestCommenter: GuestCommenterMemory = GuestCommenterMemory(),
    deviceProvince: String? = null,
    onDeviceProvinceResolved: (String) -> Unit = {},
    onRequestDeviceProvincePermission: () -> Unit = {},
    onDismiss: () -> Unit,
    onSendComment: (
        authorName: String,
        authorLocation: String,
        text: String,
        parentCommentId: String?,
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
    var commentText by remember { mutableStateOf("") }
    var replyingTo by remember { mutableStateOf<SocialFeedCommentEntity?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    val topLevelComments = remember(comments) {
        comments.filter { it.parentCommentId == null }
    }
    val repliesByParent = remember(comments) {
        comments.filter { it.parentCommentId != null }.groupBy { it.parentCommentId!! }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.50f)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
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
                    val headerPreview = remember(post.description, post.title) {
                        PublishAttachmentCodec.friendlyPreviewText(post.description).ifBlank { post.title }
                    }
                    if (headerPreview.isNotBlank()) {
                        Text(
                            text = headerPreview,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Outlined.Close, contentDescription = tr("Fechar comentários"))
                }
            }
            HorizontalDivider()

            if (topLevelComments.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = tr("Seja o primeiro a comentar nesta publicação."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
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
                                roleBadge = if (parent.isSeedReply) tr("Agente") else null,
                                isHighlightedAuthor = parent.isSeedReply,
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
                                        roleBadge = if (reply.isSeedReply) tr("Agente") else null,
                                        isHighlightedAuthor = reply.isSeedReply,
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

            HorizontalDivider()

            if (sellerProfile == null) {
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
            }

            replyingTo?.let { target ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth(),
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
                    modifier = Modifier.testTag("social_comment_validation_error"),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = commentText,
                    onValueChange = {
                        commentText = it
                        validationError = null
                    },
                    placeholder = {
                        Text(
                            if (replyingTo != null) tr("Escrever resposta...")
                            else tr("Escrever comentário..."),
                        )
                    },
                    maxLines = 3,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("social_comment_input"),
                )
                IconButton(
                    enabled = !isSubmitting,
                    onClick = {
                        val trimmed = commentText.trim()
                        if (trimmed.isEmpty() || isSubmitting) return@IconButton
                        val name = if (sellerProfile != null) {
                            sellerProfile.name.ifBlank { "Anónimo" }
                        } else if (commentAsAnonymous) {
                            "Anónimo"
                        } else {
                            val cleanGuest = guestName.trim()
                            if (cleanGuest.isEmpty()) {
                                validationError = AppI18n.get("Digite o seu nome ou escolha comentar como anónimo.")
                                return@IconButton
                            }
                            cleanGuest
                        }
                        val targetParentId = replyingTo?.let { it.parentCommentId ?: it.id }
                        isSubmitting = true
                        onSendComment(name, effectiveCommentProvince, trimmed, targetParentId) { res ->
                            isSubmitting = false
                            res.onSuccess {
                                commentText = ""
                                replyingTo = null
                                validationError = null
                            }.onFailure { err ->
                                validationError = err.message?.let { AppI18n.translateDynamic(it) }
                                    ?: AppI18n.get("Erro ao comentar.")
                            }
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                        .testTag("social_comment_send_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Send,
                        contentDescription = tr("Enviar comentário"),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
