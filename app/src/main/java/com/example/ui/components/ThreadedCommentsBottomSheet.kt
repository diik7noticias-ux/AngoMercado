package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.ui.GuestCommenterMemory
import com.example.util.FormatUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThreadedCommentsBottomSheet(
    product: ProductEntity,
    comments: List<ProductCommentEntity>,
    sellerProfile: SellerProfileEntity?,
    guestCommenter: GuestCommenterMemory,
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)

    var guestName by remember(guestCommenter.name) { mutableStateOf(guestCommenter.name) }
    var guestProvince by remember(guestCommenter.province) { mutableStateOf(guestCommenter.province) }
    var guestMunicipality by remember(guestCommenter.municipality) { mutableStateOf(guestCommenter.municipality) }
    var provinceExpanded by remember { mutableStateOf(false) }
    var municipalityExpanded by remember { mutableStateOf(false) }

    var newCommentText by remember { mutableStateOf("") }
    var replyingTo by remember { mutableStateOf<ProductCommentEntity?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    val isSellerOwner = remember(sellerProfile, product) {
        sellerProfile != null && (
            (sellerProfile.contact.isNotBlank() && sellerProfile.contact == product.sellerContact) ||
                sellerProfile.name.equals(product.sellerName, ignoreCase = true)
            )
    }
    val hasUserCommented = product.userCommented
    val canSubmitNow = !hasUserCommented || (isSellerOwner && replyingTo != null)

    val municipalities = remember(guestProvince) {
        AngolaGeography.getMunicipalities(guestProvince)
    }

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
                        text = "Comentários (${comments.size})",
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
                    Icon(imageVector = Icons.Outlined.Close, contentDescription = "Fechar comentários")
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            // Comment List (Parent + Threaded Replies)
            if (topLevelComments.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Ainda não há comentários.\nPergunte sobre disponibilidade, entrega ou preço!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 140.dp, max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(topLevelComments, key = { it.id }) { parent ->
                        val childReplies = repliesByParent[parent.id].orEmpty()
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            CommentBubbleItem(
                                comment = parent,
                                isReply = false,
                                showReplyAction = isSellerOwner || !hasUserCommented,
                                onReplyClick = {
                                    replyingTo = parent
                                    validationError = null
                                },
                            )
                            childReplies.forEach { reply ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 18.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(2.dp)
                                            .height(54.dp)
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                    )
                                    CommentBubbleItem(
                                        comment = reply,
                                        isReply = true,
                                        showReplyAction = isSellerOwner || !hasUserCommented,
                                        onReplyClick = {
                                            replyingTo = parent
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

            if (hasUserCommented && !(isSellerOwner && replyingTo != null)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .testTag("comment_already_posted_banner"),
                ) {
                    Text(
                        text = if (isSellerOwner) {
                            "✓ Já deixou o seu comentário neste anúncio. Toque em \"Responder\" num comentário de cliente para responder."
                        } else {
                            "✓ Já comentou neste anúncio (limite de 1 comentário por utilizador)."
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }
            }

            // Guest identification fields if user is NOT a registered seller and can comment
            if (sellerProfile == null && canSubmitNow) {
                Text(
                    text = "Identificação rápida para o vendedor saber de onde escreve:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
                OutlinedTextField(
                    value = guestName,
                    onValueChange = {
                        guestName = it
                        validationError = null
                    },
                    label = { Text("O seu nome *") },
                    placeholder = { Text("Ex: João Pedro") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("comment_guest_name_input"),
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ExposedDropdownMenuBox(
                        expanded = provinceExpanded,
                        onExpandedChange = { provinceExpanded = it },
                        modifier = Modifier.weight(1f),
                    ) {
                        OutlinedTextField(
                            value = guestProvince,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Província") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = provinceExpanded) },
                            singleLine = true,
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth(),
                        )
                        ExposedDropdownMenu(
                            expanded = provinceExpanded,
                            onDismissRequest = { provinceExpanded = false },
                        ) {
                            AngolaGeography.provinces.forEach { prov ->
                                DropdownMenuItem(
                                    text = { Text(prov) },
                                    onClick = {
                                        guestProvince = prov
                                        guestMunicipality = AngolaGeography.getMunicipalities(prov).firstOrNull() ?: prov
                                        provinceExpanded = false
                                    },
                                )
                            }
                        }
                    }

                    ExposedDropdownMenuBox(
                        expanded = municipalityExpanded,
                        onExpandedChange = { municipalityExpanded = it },
                        modifier = Modifier.weight(1f),
                    ) {
                        OutlinedTextField(
                            value = guestMunicipality,
                            onValueChange = { guestMunicipality = it },
                            label = { Text("Município") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = municipalityExpanded) },
                            singleLine = true,
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryEditable)
                                .fillMaxWidth(),
                        )
                        ExposedDropdownMenu(
                            expanded = municipalityExpanded,
                            onDismissRequest = { municipalityExpanded = false },
                        ) {
                            municipalities.forEach { mun ->
                                DropdownMenuItem(
                                    text = { Text(mun) },
                                    onClick = {
                                        guestMunicipality = mun
                                        municipalityExpanded = false
                                    },
                                )
                            }
                        }
                    }
                }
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
                            text = "A responder a ${target.authorName}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Cancelar resposta",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier
                                .size(18.dp)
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

            // Message input + Send (only shown when allowed to comment or seller replying)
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
                                if (replyingTo != null) "Escrever resposta..."
                                else "Escrever comentário ou dúvida...",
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

                            val handleResult: (Result<Unit>) -> Unit = { res ->
                                isSubmitting = false
                                res.onSuccess {
                                    newCommentText = ""
                                    replyingTo = null
                                    validationError = null
                                }.onFailure { err ->
                                    validationError = err.message ?: "Só pode comentar uma vez neste anúncio."
                                }
                            }

                            if (sellerProfile == null) {
                                val cleanGuest = guestName.trim()
                                if (cleanGuest.isEmpty()) {
                                    validationError = "Digite o seu nome para o vendedor saber quem comentou."
                                    return@IconButton
                                }
                                val locStr = listOf(guestMunicipality.trim(), guestProvince.trim())
                                    .filter { it.isNotBlank() }
                                    .joinToString(", ")
                                isSubmitting = true
                                onAddComment(
                                    cleanGuest,
                                    locStr,
                                    text,
                                    replyingTo?.id,
                                    guestProvince,
                                    guestMunicipality,
                                    handleResult,
                                )
                            } else {
                                val locStr = "${sellerProfile.originMunicipality}, ${sellerProfile.originProvince}"
                                isSubmitting = true
                                onAddComment(
                                    sellerProfile.name,
                                    locStr,
                                    text,
                                    replyingTo?.id,
                                    null,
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
                            contentDescription = "Enviar comentário",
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
private fun CommentBubbleItem(
    comment: ProductCommentEntity,
    isReply: Boolean,
    showReplyAction: Boolean,
    onReplyClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (comment.isSellerReply) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        },
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (comment.isSellerReply) {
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = comment.authorName,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (comment.isSellerReply) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.primary,
                        ) {
                            Text(
                                text = "Vendedor",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    }
                }
                Text(
                    text = FormatUtils.formatDate(comment.createdAt),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (comment.authorLocation.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.padding(top = 2.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = comment.authorLocation,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = comment.text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            if (showReplyAction) {
                Row(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onReplyClick)
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                        .testTag("comment_reply_button_${comment.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Reply,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = if (isReply) "Responder na conversa" else "Responder",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}
