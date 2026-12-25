package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Reply
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.PopupProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.ChatConversationEntity
import com.example.data.ChatIdentityHelper
import com.example.data.ChatMessageEntity
import com.example.data.ConnectedPublicationMatcher
import com.example.data.ConnectionStatus
import com.example.data.MessageDeliveryStatus
import com.example.data.SellerProfileEntity
import com.example.data.UserConnectionEntity
import com.example.i18n.AppI18n
import com.example.i18n.LocalAppLanguage
import com.example.i18n.tr
import com.example.i18n.trBadge
import com.example.i18n.trDynamic
import com.example.i18n.trFormat
import com.example.ui.components.ChatAudioMessageBubble
import com.example.ui.components.ChatFileMessageBubble
import com.example.ui.components.MessageDeliveryStatusBadge
import com.example.ui.components.MessageSendingLinearTrack
import com.example.ui.components.RecordingBar
import com.example.util.ChatAttachment
import com.example.util.ChatAttachmentCodec
import com.example.util.ChatAudioRecorder
import com.example.util.ChatFileHelper
import com.example.util.ChatMediaCrypto
import com.example.util.FilebinUploadHelper
import com.example.util.FormatUtils
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class PendingChatAttachment(
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val uploadedUrl: String? = null,
    val encryptionKey: String = "",
    val localTempFile: File? = null,
)

private data class ResolvedPeerDisplay(
    val name: String,
    val phone: String,
    val avatar: String,
    val accountType: String,
    val badge: String,
)

private fun resolveSafePeerDisplay(
    conversation: ChatConversationEntity,
    sellerProfile: SellerProfileEntity?,
    messages: List<ChatMessageEntity> = emptyList(),
    connections: List<UserConnectionEntity> = emptyList(),
): ResolvedPeerDisplay {
    val myDeviceId = sellerProfile?.deviceId?.trim().orEmpty()
    val myPhone = sellerProfile?.contact?.trim().orEmpty()
    val myName = sellerProfile?.name?.trim().orEmpty()
    val myPhoneKey = ChatIdentityHelper.normalizePhoneKey(myPhone)

    fun isMe(otherId: String, otherPhone: String, otherName: String): Boolean {
        if (ChatIdentityHelper.isParticipantMe(myDeviceId, myPhone, myName, otherId, otherPhone, otherName)) {
            return true
        }
        val otherPhoneKey = ChatIdentityHelper.normalizePhoneKey(otherPhone)
        val phoneDiffers = myPhoneKey.length >= 6 && otherPhoneKey.length >= 6 && myPhoneKey != otherPhoneKey
        val idDiffers = myDeviceId.isNotBlank() && otherId.isNotBlank() && !otherId.equals(myDeviceId, ignoreCase = true)
        if (myName.isNotBlank() && otherName.trim().equals(myName, ignoreCase = true) && (!phoneDiffers || !idDiffers)) {
            return true
        }
        return false
    }

    fun normalizeIdKey(raw: String): String =
        raw.trim().lowercase().filter { it.isLetterOrDigit() || it == '_' }.take(24)

    fun findMatchingConnection(id: String, phone: String, name: String): UserConnectionEntity? {
        val cleanId = id.trim()
        val normId = normalizeIdKey(cleanId)
        val phoneKey = ChatIdentityHelper.normalizePhoneKey(phone)
        val cleanName = name.trim()
        return connections.firstOrNull { conn ->
            val connPeerId = ConnectedPublicationMatcher.extractPeerDeviceId(conn.id, myDeviceId).orEmpty()
            if (isMe(connPeerId, conn.peerPhone, conn.peerName)) return@firstOrNull false
            val connNormId = normalizeIdKey(connPeerId)
            (cleanId.isNotBlank() && connPeerId.isNotBlank() &&
                (connPeerId.equals(cleanId, ignoreCase = true) || (normId.isNotBlank() && connNormId == normId))) ||
                (phoneKey.length >= 6 && ChatIdentityHelper.normalizePhoneKey(conn.peerPhone) == phoneKey) ||
                (cleanName.isNotBlank() && !cleanName.equals("Contacto Konexão", ignoreCase = true) && conn.peerName.trim().equals(cleanName, ignoreCase = true))
        }
    }

    fun buildPeerDisplay(
        id: String,
        name: String,
        phone: String,
        avatar: String,
        accountType: String,
        badge: String,
    ): ResolvedPeerDisplay {
        val conn = findMatchingConnection(id, phone, name)
        val finalName = name.takeIf { it.isNotBlank() && it != "Contacto Konexão" }
            ?: conn?.peerName?.takeIf { it.isNotBlank() }
            ?: "Contacto Konexão"
        val finalPhone = phone.ifBlank { conn?.peerPhone.orEmpty() }
        val finalBadge = badge.ifBlank { conn?.peerBadge.orEmpty() }
        val finalAccountType = if (ChatIdentityHelper.isCommercialAccount(accountType, finalBadge)) {
            com.example.data.AccountType.STORE
        } else {
            accountType
        }
        return ResolvedPeerDisplay(
            name = finalName,
            phone = finalPhone,
            avatar = avatar,
            accountType = finalAccountType,
            badge = finalBadge,
        )
    }

    val peerLooksLikeMe = isMe(conversation.peerId, conversation.peerPhone, conversation.peerName)
    val initLooksLikeMe = isMe(conversation.initiatorId, conversation.initiatorPhone, conversation.initiatorName)

    // Se eu sou o criador da conversa (initiator == eu), mostrar o outro participante (peer)
    if (initLooksLikeMe && !peerLooksLikeMe && conversation.peerName.isNotBlank() && conversation.peerName != "Contacto Konexão") {
        return buildPeerDisplay(
            id = conversation.peerId,
            name = conversation.peerName,
            phone = conversation.peerPhone,
            avatar = conversation.peerAvatar,
            accountType = conversation.peerAccountType,
            badge = conversation.peerBadge,
        )
    }

    // Se eu sou o destinatário (peer == eu), mostrar o nome de quem criou a conversa (initiator)
    if (peerLooksLikeMe && !initLooksLikeMe && conversation.initiatorName.isNotBlank() && conversation.initiatorName != "Contacto Konexão") {
        return buildPeerDisplay(
            id = conversation.initiatorId,
            name = conversation.initiatorName,
            phone = conversation.initiatorPhone,
            avatar = "",
            accountType = conversation.initiatorAccountType,
            badge = conversation.initiatorBadge,
        )
    }

    if (!peerLooksLikeMe && conversation.peerName.isNotBlank() && conversation.peerName != "Contacto Konexão") {
        return buildPeerDisplay(
            id = conversation.peerId,
            name = conversation.peerName,
            phone = conversation.peerPhone,
            avatar = conversation.peerAvatar,
            accountType = conversation.peerAccountType,
            badge = conversation.peerBadge,
        )
    }

    if (!initLooksLikeMe && conversation.initiatorName.isNotBlank() && conversation.initiatorName != "Contacto Konexão") {
        return buildPeerDisplay(
            id = conversation.initiatorId,
            name = conversation.initiatorName,
            phone = conversation.initiatorPhone,
            avatar = "",
            accountType = conversation.initiatorAccountType,
            badge = conversation.initiatorBadge,
        )
    }

    val hint = ChatIdentityHelper.extractOtherParticipantHint(
        conversationId = conversation.id,
        myDeviceId = myDeviceId,
        myPhone = myPhone,
        myName = myName,
    )
    if (hint != null) {
        val matchedConn = connections.firstOrNull { conn ->
            val connPeerId = ConnectedPublicationMatcher.extractPeerDeviceId(conn.id, myDeviceId).orEmpty()
            !isMe(connPeerId, conn.peerPhone, conn.peerName) && hint.matchesConnection(conn, connPeerId)
        }
        if (matchedConn != null && matchedConn.peerName.isNotBlank()) {
            return buildPeerDisplay(
                id = ConnectedPublicationMatcher.extractPeerDeviceId(matchedConn.id, myDeviceId).orEmpty(),
                name = matchedConn.peerName,
                phone = matchedConn.peerPhone,
                avatar = "",
                accountType = conversation.peerAccountType,
                badge = matchedConn.peerBadge,
            )
        }
    }

    val otherMsg = messages.firstOrNull { msg ->
        !isMe(msg.senderId, "", msg.senderName) &&
            msg.senderName.isNotBlank() &&
            !msg.senderName.equals("Eu", ignoreCase = true)
    }
    if (otherMsg != null) {
        return buildPeerDisplay(
            id = otherMsg.senderId,
            name = otherMsg.senderName,
            phone = "",
            avatar = "",
            accountType = conversation.peerAccountType,
            badge = conversation.peerBadge,
        )
    }

    return ResolvedPeerDisplay(
        name = "Contacto Konexão",
        phone = if (peerLooksLikeMe) "" else conversation.peerPhone,
        avatar = if (peerLooksLikeMe) "" else conversation.peerAvatar,
        accountType = conversation.peerAccountType,
        badge = if (peerLooksLikeMe) "" else conversation.peerBadge,
    )
}

/**
 * Conversas: Chat Konexão com texto, mensagens de voz AAC e envio universal de ficheiros via Filebin.net.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversasScreen(
    conversations: List<ChatConversationEntity>,
    selectedConversationId: String?,
    sellerProfile: SellerProfileEntity?,
    onSelectConversation: (String?) -> Unit,
    onObserveMessages: (String) -> Flow<List<ChatMessageEntity>>,
    onMarkRead: (String) -> Unit,
    onToggleFavorite: (ChatConversationEntity) -> Unit,
    onSendMessage: (ChatConversationEntity, String, ChatMessageEntity?, (Result<Unit>) -> Unit) -> Unit,
    onSendMessagesBatch: (ChatConversationEntity, List<String>, ChatMessageEntity?, (Result<Unit>) -> Unit) -> Unit = { conv, texts, reply, cb ->
        texts.forEachIndexed { idx, txt ->
            onSendMessage(conv, txt, if (idx == 0) reply else null, if (idx == texts.lastIndex) cb else { _ -> })
        }
    },
    onEditMessage: (ChatMessageEntity, String, (Result<Unit>) -> Unit) -> Unit,
    onDeleteMessage: (ChatMessageEntity) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onRetryMessage: (ChatMessageEntity, (Result<Unit>) -> Unit) -> Unit = { _, cb -> cb(Result.success(Unit)) },
    isOnline: Boolean = true,
    connections: List<UserConnectionEntity> = emptyList(),
    onStartDirectChat: (UserConnectionEntity) -> Unit = {},
    onResolveMediaFile: (String) -> File? = { null },
    onBack: () -> Unit = {},
    searchQuery: String = "",
    modifier: Modifier = Modifier,
) {
    val activeConversation = remember(conversations, selectedConversationId) {
        selectedConversationId?.let { id -> conversations.firstOrNull { it.id == id } }
    }

    if (activeConversation != null) {
        val messages by onObserveMessages(activeConversation.id).collectAsStateWithLifecycle(initialValue = emptyList())
        LaunchedEffect(activeConversation.id, messages.size) {
            onMarkRead(activeConversation.id)
        }
        BackHandler {
            onSelectConversation(null)
        }
        TextChatThreadPane(
            conversation = activeConversation,
            messages = messages,
            sellerProfile = sellerProfile,
            connections = connections,
            isOnline = isOnline,
            onResolveMediaFile = onResolveMediaFile,
            onBack = { onSelectConversation(null) },
            onSendMessage = { text, replyTo, cb -> onSendMessage(activeConversation, text, replyTo, cb) },
            onSendMessagesBatch = { texts, replyTo, cb -> onSendMessagesBatch(activeConversation, texts, replyTo, cb) },
            onRetryMessage = onRetryMessage,
            onEditMessage = onEditMessage,
            onDeleteMessage = onDeleteMessage,
            modifier = modifier,
        )
        return
    }

    var filterTab by remember { mutableStateOf("ALL") }
    var showNewChatDialog by remember { mutableStateOf(false) }
    var conversationPendingDelete by remember { mutableStateOf<ChatConversationEntity?>(null) }
    val filterOptions = listOf(
        "ALL" to tr("Todas"),
        "UNREAD" to tr("Não lidas"),
        "FAVORITES" to tr("Favoritas"),
        "COMMERCIAL" to tr("Comerciais"),
    )

    val uniqueConversations = remember(conversations, sellerProfile, connections) {
        val seen = linkedMapOf<String, ChatConversationEntity>()
        conversations
            .sortedWith(
                compareByDescending<ChatConversationEntity> { it.lastMessageAt }
                    .thenByDescending { it.id.startsWith("chat_v2_id_") && it.id.contains("__id_") },
            )
            .forEach { conv ->
                val resolved = resolveSafePeerDisplay(conv, sellerProfile, emptyList(), connections)
                val phoneKey = ChatIdentityHelper.normalizePhoneKey(resolved.phone)
                val nameKey = resolved.name.trim().lowercase().takeIf { it.isNotBlank() && it != "contacto konexão" }.orEmpty()
                val dedupKey = when {
                    phoneKey.length >= 6 -> "ph_$phoneKey"
                    nameKey.isNotBlank() -> "nm_$nameKey"
                    else -> "id_${conv.id}"
                }
                val existing = seen[dedupKey]
                if (existing == null) {
                    seen[dedupKey] = conv
                } else {
                    val existingCanId = existing.id.startsWith("chat_v2_id_") && existing.id.contains("__id_")
                    val curCanId = conv.id.startsWith("chat_v2_id_") && conv.id.contains("__id_")
                    val mergedUnread = existing.unreadCount + conv.unreadCount
                    val preferred = if (curCanId && !existingCanId) {
                        conv.copy(
                            unreadCount = mergedUnread,
                            isFavorite = existing.isFavorite || conv.isFavorite,
                            lastMessageAt = maxOf(existing.lastMessageAt, conv.lastMessageAt),
                            lastMessageText = if (existing.lastMessageAt > conv.lastMessageAt && existing.lastMessageText.isNotBlank()) {
                                existing.lastMessageText
                            } else {
                                conv.lastMessageText
                            },
                        )
                    } else {
                        existing.copy(
                            unreadCount = mergedUnread,
                            isFavorite = existing.isFavorite || conv.isFavorite,
                        )
                    }
                    seen[dedupKey] = preferred
                }
            }
        seen.values.toList()
    }

    val filterCounts = remember(uniqueConversations) {
        mapOf(
            "ALL" to uniqueConversations.size,
            "UNREAD" to uniqueConversations.count { it.unreadCount > 0 },
            "FAVORITES" to uniqueConversations.count { it.isFavorite },
            "COMMERCIAL" to uniqueConversations.count { it.isCommercialPeer() },
        )
    }

    val filteredConversations = remember(uniqueConversations, filterTab, searchQuery, sellerProfile, connections) {
        val byTab = when (filterTab) {
            "UNREAD" -> uniqueConversations.filter { it.unreadCount > 0 }
            "FAVORITES" -> uniqueConversations.filter { it.isFavorite }
            "COMMERCIAL" -> uniqueConversations.filter { it.isCommercialPeer() }
            else -> uniqueConversations
        }
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) byTab
        else byTab.filter { conv ->
            val resolved = resolveSafePeerDisplay(conv, sellerProfile, emptyList(), connections)
            resolved.name.lowercase().contains(q) ||
                resolved.badge.lowercase().contains(q) ||
                conv.contextTitle.lowercase().contains(q) ||
                ChatAttachmentCodec.friendlyPreviewText(conv.lastMessageText).lowercase().contains(q)
        }
    }

    BackHandler(onBack = onBack)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = tr("Conversas"),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("conversas_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = tr("Voltar"),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showNewChatDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("conversas_new_chat_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.AddComment,
                    contentDescription = tr("Nova conversa"),
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(filterOptions) { (key, label) ->
                val count = filterCounts[key] ?: 0
                val isSelected = filterTab == key
                val isUnreadAlert = key == "UNREAD" && count > 0
                FilterChip(
                    selected = isSelected,
                    onClick = { filterTab = key },
                    label = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(label)
                            if (count > 0 || key == "ALL") {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = when {
                                        isUnreadAlert -> Color(0xFFEF4444)
                                        isSelected -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    modifier = Modifier.testTag("conversas_filter_badge_$key"),
                                ) {
                                    Text(
                                        text = if (count > 99) "99+" else "$count",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = when {
                                            isUnreadAlert -> Color.White
                                            isSelected -> MaterialTheme.colorScheme.onPrimary
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                    )
                                }
                            }
                        }
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                    modifier = Modifier.testTag("conversas_filter_$key"),
                )
            }
        }

        if (filteredConversations.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.widthIn(max = 360.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(64.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Sms,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(32.dp),
                            )
                        }
                    }
                    Text(
                        text = tr("Nenhuma conversa ainda"),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = tr("Toque em \"Conversar\" num anúncio de Negócios, num perfil comercial ou inicie com uma das suas Conexões."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Button(
                        onClick = { showNewChatDialog = true },
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("conversas_empty_new_chat_button"),
                    ) {
                        Icon(Icons.Outlined.AddComment, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(tr("Nova conversa"))
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                items(filteredConversations, key = { it.id }) { conv ->
                    val safePeer = remember(conv, sellerProfile, connections) {
                        resolveSafePeerDisplay(
                            conversation = conv,
                            sellerProfile = sellerProfile,
                            connections = connections,
                        )
                    }
                    ConversationCard(
                        conversation = conv,
                        safePeer = safePeer,
                        onResolveMediaFile = onResolveMediaFile,
                        onClick = { onSelectConversation(conv.id) },
                        onToggleFavorite = { onToggleFavorite(conv) },
                        onDelete = { conversationPendingDelete = conv },
                    )
                }
            }
        }
        }
    }

    conversationPendingDelete?.let { convToDelete ->
        val rawPeerName = remember(convToDelete, sellerProfile, connections) {
            resolveSafePeerDisplay(
                conversation = convToDelete,
                sellerProfile = sellerProfile,
                connections = connections,
            ).name
        }
        val peerName = if (rawPeerName == "Contacto Konexão") tr("Contacto Konexão") else rawPeerName
        AlertDialog(
            onDismissRequest = { conversationPendingDelete = null },
            title = { Text(tr("Eliminar conversa?")) },
            text = {
                Text(trFormat("Tem a certeza que deseja eliminar a conversa com \"%s\" e todas as mensagens associadas?", peerName))
            },
            confirmButton = {
                Button(
                    onClick = {
                        val id = convToDelete.id
                        conversationPendingDelete = null
                        onDeleteConversation(id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_delete_conversation_button"),
                ) {
                    Text(tr("Eliminar"))
                }
            },
            dismissButton = {
                TextButton(onClick = { conversationPendingDelete = null }) {
                    Text(tr("Cancelar"))
                }
            },
        )
    }

    if (showNewChatDialog) {
        NewConversationConnectionsDialog(
            connections = connections,
            onDismiss = { showNewChatDialog = false },
            onSelectConnection = { conn ->
                showNewChatDialog = false
                onStartDirectChat(conn)
            },
        )
    }
}

@Composable
private fun NewConversationConnectionsDialog(
    connections: List<UserConnectionEntity>,
    onDismiss: () -> Unit,
    onSelectConnection: (UserConnectionEntity) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val humanConnections = remember(connections, query) {
        val accepted = connections.filter {
            it.status == ConnectionStatus.ACCEPTED && !it.isEditorialAgentFollow()
        }
        val q = query.trim().lowercase()
        if (q.isBlank()) accepted
        else accepted.filter {
            it.peerName.lowercase().contains(q) ||
                it.peerLocation.lowercase().contains(q) ||
                it.peerBadge.lowercase().contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = tr("Nova conversa"),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(tr("Pesquisar conexão...")) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_chat_search_input"),
                )
                if (humanConnections.isEmpty()) {
                    Text(
                        text = if (query.isBlank()) {
                            tr("Ainda não tem Conexões aceites. Conecte-se com utilizadores na Comunidade ou fale diretamente com contas Comerciais.")
                        } else {
                            trFormat("Nenhuma conexão encontrada para \"%s\".", query)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.height(260.dp),
                    ) {
                        items(humanConnections, key = { it.id }) { conn ->
                            val isCommercial = ChatIdentityHelper.isCommercialAccount("", conn.peerBadge)
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.medium)
                                    .clickable { onSelectConnection(conn) }
                                    .testTag("new_chat_connection_${conn.id}"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(38.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = conn.peerName.firstOrNull()?.uppercaseChar()?.toString() ?: "K",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = conn.peerName,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (conn.peerLocation.isNotBlank()) {
                                            Text(
                                                text = conn.peerLocation,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (isCommercial) {
                                            MaterialTheme.colorScheme.tertiaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        },
                                    ) {
                                        Text(
                                            text = if (isCommercial) tr("Comercial") else tr("Pessoa"),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = if (isCommercial) {
                                                MaterialTheme.colorScheme.onTertiaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSecondaryContainer
                                            },
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Fechar"))
            }
        },
    )
}

@Composable
private fun ChatPeerAvatar(
    peerName: String,
    peerAvatar: String,
    resolveMediaFile: (String) -> File?,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val trimmed = peerAvatar.trim()
    val localFile = remember(trimmed) {
        if (trimmed.isBlank() || trimmed.startsWith("http", ignoreCase = true)) {
            null
        } else {
            resolveMediaFile(trimmed)?.takeIf { it.exists() }
        }
    }
    val imageModel: Any? = when {
        localFile != null -> localFile
        trimmed.startsWith("http", ignoreCase = true) -> trimmed
        else -> null
    }
    val initial = peerName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "K"

    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
    ) {
        if (imageModel != null) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(imageModel)
                    .crossfade(true)
                    .build(),
                contentDescription = trFormat("Foto de perfil de %s", peerName),
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = initial,
                    style = if (size >= 44.dp) {
                        MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    } else {
                        MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    },
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

@Composable
private fun ConversationCard(
    conversation: ChatConversationEntity,
    safePeer: ResolvedPeerDisplay,
    onResolveMediaFile: (String) -> File?,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit,
) {
    val currentLanguage = LocalAppLanguage.current
    val isCommercial = conversation.isCommercialPeer() ||
        ChatIdentityHelper.isCommercialAccount(safePeer.accountType, safePeer.badge)
    val rawRoleBadge = ChatIdentityHelper.resolveBadgeLabel(
        rawBadge = safePeer.badge,
        accountType = safePeer.accountType,
    ).ifBlank {
        if (isCommercial) "Comercial" else ""
    }
    val roleBadge = trBadge(rawRoleBadge)
    val topicTitle = conversation.contextTitle
        .takeIf { it.isNotBlank() && !it.equals("Konexão Direta", ignoreCase = true) }
        .orEmpty()
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick)
            .testTag("conversation_card_${conversation.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ChatPeerAvatar(
                peerName = safePeer.name,
                peerAvatar = safePeer.avatar,
                resolveMediaFile = onResolveMediaFile,
                size = 46.dp,
            )

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = trDynamic(safePeer.name),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (roleBadge.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isCommercial) {
                                MaterialTheme.colorScheme.tertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            },
                        ) {
                            Text(
                                text = roleBadge,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = if (isCommercial) {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                },
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                if (topicTitle.isNotBlank()) {
                    Text(
                        text = trFormat("Sobre: %s", trDynamic(topicTitle)),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val previewText = remember(conversation.lastMessageText, currentLanguage) {
                    AppI18n.translateDynamic(
                        ChatAttachmentCodec.friendlyPreviewText(conversation.lastMessageText),
                        currentLanguage,
                    )
                }
                Text(
                    text = previewText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (conversation.lastMessageAt > 0L) {
                    val relTime = remember(conversation.lastMessageAt, currentLanguage) {
                        FormatUtils.formatRelativeTime(conversation.lastMessageAt)
                    }
                    Text(
                        text = relTime,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = if (conversation.unreadCount > 0) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                    )
                }
                if (conversation.unreadCount > 0) {
                    Badge(containerColor = MaterialTheme.colorScheme.primary) {
                        Text("${conversation.unreadCount}")
                    }
                }
                Box {
                    var menuExpanded by remember { mutableStateOf(false) }
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("conversation_menu_button_${conversation.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = tr("Opções da conversa"),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text(if (conversation.isFavorite) tr("Remover dos favoritos") else tr("Favoritar")) },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (conversation.isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                    contentDescription = null,
                                    tint = if (conversation.isFavorite) Color(0xFFD97706) else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onToggleFavorite()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(tr("Eliminar")) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TextChatThreadPane(
    conversation: ChatConversationEntity,
    messages: List<ChatMessageEntity>,
    sellerProfile: SellerProfileEntity?,
    connections: List<UserConnectionEntity>,
    isOnline: Boolean,
    onResolveMediaFile: (String) -> File?,
    onBack: () -> Unit,
    onSendMessage: (String, ChatMessageEntity?, (Result<Unit>) -> Unit) -> Unit,
    onSendMessagesBatch: (List<String>, ChatMessageEntity?, (Result<Unit>) -> Unit) -> Unit,
    onRetryMessage: (ChatMessageEntity, (Result<Unit>) -> Unit) -> Unit,
    onEditMessage: (ChatMessageEntity, String, (Result<Unit>) -> Unit) -> Unit,
    onDeleteMessage: (ChatMessageEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val currentLanguage = LocalAppLanguage.current
    val coroutineScope = rememberCoroutineScope()
    var draftText by remember { mutableStateOf("") }
    var replyTarget by remember { mutableStateOf<ChatMessageEntity?>(null) }
    var editingMessage by remember { mutableStateOf<ChatMessageEntity?>(null) }
    var messagePendingDelete by remember { mutableStateOf<ChatMessageEntity?>(null) }
    val myName = sellerProfile?.name?.ifBlank { "Eu" } ?: "Eu"
    val myDeviceId = sellerProfile?.deviceId.orEmpty()
    val safePeer = remember(conversation, sellerProfile, messages, connections) {
        resolveSafePeerDisplay(
            conversation = conversation,
            sellerProfile = sellerProfile,
            messages = messages,
            connections = connections,
        )
    }

    // Gravação de áudio AAC
    val audioRecorder = remember { ChatAudioRecorder(context) }
    DisposableEffect(Unit) {
        onDispose { audioRecorder.release() }
    }
    var isRecording by remember { mutableStateOf(false) }
    var isRecordingPaused by remember { mutableStateOf(false) }
    var recordingElapsedSec by remember { mutableStateOf(0) }

    LaunchedEffect(isRecording, isRecordingPaused) {
        while (isRecording && !isRecordingPaused) {
            delay(1000L)
            recordingElapsedSec += 1
        }
    }

    // Estado de anexo (upload imediato ao selecionar + link pronto para envio instantâneo com texto)
    var pendingAttachment by remember { mutableStateOf<PendingChatAttachment?>(null) }
    var uploadAttemptId by remember { mutableStateOf(0) }
    var isUploading by remember { mutableStateOf(false) }
    var uploadProgress by remember { mutableStateOf(0f) }
    var uploadingLabel by remember { mutableStateOf("") }

    DisposableEffect(Unit) {
        onDispose { runCatching { pendingAttachment?.localTempFile?.delete() } }
    }

    // Estado de download via OkHttpClient
    var downloadingMessageId by remember { mutableStateOf<String?>(null) }

    // Player de áudio inline com MediaPlayer
    val mediaPlayerRef = remember { mutableStateOf<MediaPlayer?>(null) }
    var playingMessageId by remember { mutableStateOf<String?>(null) }
    var isAudioPlaying by remember { mutableStateOf(false) }
    var isAudioBuffering by remember { mutableStateOf(false) }
    var audioPositionMs by remember { mutableStateOf(0) }
    var audioDurationMs by remember { mutableStateOf(0) }

    fun stopAudioPlayback() {
        runCatching {
            mediaPlayerRef.value?.stop()
            mediaPlayerRef.value?.reset()
            mediaPlayerRef.value?.release()
        }
        mediaPlayerRef.value = null
        playingMessageId = null
        isAudioPlaying = false
        isAudioBuffering = false
        audioPositionMs = 0
        audioDurationMs = 0
    }

    DisposableEffect(Unit) {
        onDispose { stopAudioPlayback() }
    }

    LaunchedEffect(playingMessageId, isAudioPlaying) {
        while (playingMessageId != null && isAudioPlaying) {
            mediaPlayerRef.value?.let { mp ->
                runCatching {
                    audioPositionMs = mp.currentPosition
                    if (mp.duration > 0) audioDurationMs = mp.duration
                }
            }
            delay(250L)
        }
    }

    fun toggleAudioPlayback(messageId: String, audio: ChatAttachment.Audio) {
        if (playingMessageId == messageId) {
            val mp = mediaPlayerRef.value
            if (isAudioBuffering || mp == null) {
                stopAudioPlayback()
                return
            }
            if (isAudioPlaying) {
                runCatching { mp.pause() }
                isAudioPlaying = false
            } else {
                runCatching { mp.start() }
                isAudioPlaying = true
            }
            return
        }

        stopAudioPlayback()
        playingMessageId = messageId
        isAudioBuffering = true
        audioPositionMs = 0
        audioDurationMs = audio.durationSec * 1000

        fun startPreparedPlayerFromLocalPath(localPath: String) {
            try {
                val mp = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .build(),
                    )
                    setDataSource(localPath)
                    setOnPreparedListener { prepared ->
                        isAudioBuffering = false
                        if (prepared.duration > 0) audioDurationMs = prepared.duration
                        prepared.start()
                        isAudioPlaying = true
                    }
                    setOnCompletionListener {
                        stopAudioPlayback()
                    }
                    setOnErrorListener { _, _, _ ->
                        stopAudioPlayback()
                        Toast.makeText(context, AppI18n.get("Não foi possível reproduzir o áudio."), Toast.LENGTH_SHORT).show()
                        true
                    }
                    prepareAsync()
                }
                mediaPlayerRef.value = mp
            } catch (e: Exception) {
                stopAudioPlayback()
                Toast.makeText(
                    context,
                    AppI18n.get("Não foi possível reproduzir o áudio."),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }

        val trimmedUrl = audio.url.trim()
        val isHttpAudio = trimmedUrl.startsWith("http://", ignoreCase = true) ||
            trimmedUrl.startsWith("https://", ignoreCase = true)
        if (!isHttpAudio) {
            try {
                val mp = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .build(),
                    )
                    setDataSource(context, Uri.parse(trimmedUrl))
                    setOnPreparedListener { prepared ->
                        isAudioBuffering = false
                        if (prepared.duration > 0) audioDurationMs = prepared.duration
                        prepared.start()
                        isAudioPlaying = true
                    }
                    setOnCompletionListener {
                        stopAudioPlayback()
                    }
                    setOnErrorListener { _, _, _ ->
                        stopAudioPlayback()
                        Toast.makeText(context, AppI18n.get("Não foi possível reproduzir o áudio."), Toast.LENGTH_SHORT).show()
                        true
                    }
                    prepareAsync()
                }
                mediaPlayerRef.value = mp
            } catch (e: Exception) {
                stopAudioPlayback()
                Toast.makeText(
                    context,
                    AppI18n.get("Não foi possível reproduzir o áudio."),
                    Toast.LENGTH_SHORT,
                ).show()
            }
            return
        }

        val audioCacheDir = File(context.cacheDir, "chat_audio_cache").apply { mkdirs() }
        val ext = audio.fileName.substringAfterLast('.', "m4a").ifBlank { "m4a" }
        val cachedAudioFile = File(audioCacheDir, "audio_${trimmedUrl.hashCode().toUInt()}.$ext")
        if (cachedAudioFile.exists() &&
            cachedAudioFile.length() > 0L &&
            !FilebinUploadHelper.isHtmlInterstitialFile(cachedAudioFile, audio.fileName.ifBlank { "audio.m4a" })
        ) {
            startPreparedPlayerFromLocalPath(cachedAudioFile.absolutePath)
            return
        }

        coroutineScope.launch {
            val audioKey = audio.encryptionKey.trim()
            val expectedName = audio.fileName.ifBlank { "audio.m4a" }
            val downloadResult = withContext(Dispatchers.IO) {
                if (audioKey.isBlank()) {
                    FilebinUploadHelper.downloadFileWithRetry(
                        url = trimmedUrl,
                        destFile = cachedAudioFile,
                        expectedFileName = expectedName,
                        expectedMimeType = "audio/mp4",
                    )
                } else if (!ChatMediaCrypto.isValidKey(audioKey)) {
                    Result.failure(SecurityException(AppI18n.get("Não foi possível verificar a integridade do ficheiro.")))
                } else {
                    val encTemp = File(audioCacheDir, "audio_${trimmedUrl.hashCode().toUInt()}.enc.part")
                    val plainTemp = File(audioCacheDir, "audio_${trimmedUrl.hashCode().toUInt()}.plain.part")
                    val dlRes = FilebinUploadHelper.downloadFileWithRetry(
                        url = trimmedUrl,
                        destFile = encTemp,
                        expectedFileName = "data.bin",
                        expectedMimeType = "application/octet-stream",
                        skipContentInspection = true,
                    )
                    if (dlRes.isFailure) {
                        runCatching { encTemp.delete() }
                        return@withContext dlRes
                    }
                    val decRes = ChatMediaCrypto.decryptFile(encTemp, plainTemp, audioKey)
                    runCatching { encTemp.delete() }
                    if (decRes.isFailure) {
                        runCatching { plainTemp.delete() }
                        return@withContext Result.failure(
                            SecurityException(AppI18n.get("Não foi possível verificar a integridade do ficheiro.")),
                        )
                    }
                    val validationError = FilebinUploadHelper.validatePlaintextFile(plainTemp, expectedName, "audio/mp4")
                    if (validationError != null) {
                        runCatching { plainTemp.delete() }
                        return@withContext Result.failure(SecurityException(validationError))
                    }
                    if (cachedAudioFile.exists()) runCatching { cachedAudioFile.delete() }
                    if (!plainTemp.renameTo(cachedAudioFile)) {
                        plainTemp.copyTo(cachedAudioFile, overwrite = true)
                        plainTemp.delete()
                    }
                    Result.success(cachedAudioFile)
                }
            }
            if (playingMessageId != messageId) return@launch
            downloadResult.onSuccess { localFile ->
                startPreparedPlayerFromLocalPath(localFile.absolutePath)
            }.onFailure {
                stopAudioPlayback()
                Toast.makeText(context, AppI18n.get("Não foi possível reproduzir o áudio."), Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun beginAudioRecording() {
        if (isUploading) return
        stopAudioPlayback()
        if (audioRecorder.start()) {
            recordingElapsedSec = 0
            isRecordingPaused = false
            isRecording = true
        } else {
            Toast.makeText(context, AppI18n.get("Não foi possível iniciar a gravação de áudio."), Toast.LENGTH_SHORT).show()
        }
    }

    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            beginAudioRecording()
        } else {
            Toast.makeText(context, AppI18n.get("Permissão de microfone necessária para gravar áudio."), Toast.LENGTH_SHORT).show()
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val (displayName, mimeType) = ChatFileHelper.resolvePickedFileDetails(context, uri)
        if (FilebinUploadHelper.isDangerousFile(displayName, mimeType)) {
            Toast.makeText(
                context,
                AppI18n.get("Por segurança, ficheiros .exe, .apk e .bat são bloqueados."),
                Toast.LENGTH_LONG,
            ).show()
            return@rememberLauncherForActivityResult
        }

        val picked = ChatFileHelper.copyUriToTempFile(context, uri, displayName, mimeType)
        if (picked == null) {
            Toast.makeText(context, AppI18n.get("Não foi possível ler o ficheiro selecionado."), Toast.LENGTH_SHORT).show()
            return@rememberLauncherForActivityResult
        }
        val plaintextValidationError = FilebinUploadHelper.validatePlaintextFile(
            file = picked.file,
            expectedFileName = picked.displayName,
            expectedMimeType = picked.mimeType,
        )
        if (plaintextValidationError != null) {
            runCatching { picked.file.delete() }
            Toast.makeText(
                context,
                plaintextValidationError,
                Toast.LENGTH_LONG,
            ).show()
            return@rememberLauncherForActivityResult
        }

        runCatching { pendingAttachment?.localTempFile?.delete() }
        val fileSize = picked.file.length()
        uploadAttemptId += 1
        val currentAttempt = uploadAttemptId
        pendingAttachment = PendingChatAttachment(
            displayName = picked.displayName,
            mimeType = picked.mimeType,
            sizeBytes = fileSize,
            uploadedUrl = null,
            localTempFile = picked.file,
        )
        isUploading = true
        uploadProgress = 0f
        uploadingLabel = AppI18n.get("A carregar para o servidor Konexão...")

        coroutineScope.launch {
            val encResult = withContext(Dispatchers.IO) {
                ChatFileHelper.encryptChatFileToTemp(context, picked.file).also {
                    runCatching { picked.file.delete() }
                }
            }
            if (uploadAttemptId != currentAttempt) {
                encResult.getOrNull()?.first?.let { runCatching { it.delete() } }
                return@launch
            }
            val (encryptedFile, encryptionKey) = encResult.getOrElse {
                isUploading = false
                uploadProgress = 0f
                uploadingLabel = ""
                pendingAttachment = null
                Toast.makeText(
                    context,
                    AppI18n.get("Não foi possível concluir a operação agora. Tente novamente dentro de instantes."),
                    Toast.LENGTH_LONG,
                ).show()
                return@launch
            }
            pendingAttachment = pendingAttachment?.copy(localTempFile = encryptedFile)

            FilebinUploadHelper.uploadToFilebin(
                file = encryptedFile,
                mimeType = "application/octet-stream",
                skipContentInspection = true,
                onProgress = { progress ->
                    if (uploadAttemptId == currentAttempt) {
                        uploadProgress = progress
                    }
                },
                onSuccess = { finalUrl ->
                    runCatching { encryptedFile.delete() }
                    if (uploadAttemptId != currentAttempt) return@uploadToFilebin
                    isUploading = false
                    uploadProgress = 0f
                    uploadingLabel = ""
                    pendingAttachment = PendingChatAttachment(
                        displayName = picked.displayName,
                        mimeType = picked.mimeType,
                        sizeBytes = fileSize,
                        uploadedUrl = finalUrl,
                        encryptionKey = encryptionKey,
                        localTempFile = null,
                    )
                },
                onError = { errMsg ->
                    runCatching { encryptedFile.delete() }
                    if (uploadAttemptId != currentAttempt) return@uploadToFilebin
                    isUploading = false
                    uploadProgress = 0f
                    uploadingLabel = ""
                    pendingAttachment = null
                    Toast.makeText(context, AppI18n.translateDynamic(errMsg), Toast.LENGTH_LONG).show()
                },
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    val rawPeerRoleLabel = ChatIdentityHelper.resolveBadgeLabel(
                        rawBadge = safePeer.badge,
                        accountType = safePeer.accountType,
                    ).ifBlank {
                        if (conversation.isCommercialPeer() ||
                            ChatIdentityHelper.isCommercialAccount(safePeer.accountType, safePeer.badge)
                        ) {
                            "Comercial"
                        } else {
                            "Conta Pessoal"
                        }
                    }
                    val peerRoleLabel = trBadge(rawPeerRoleLabel)
                    val phonePart = safePeer.phone.trim()
                    val topicPart = conversation.contextTitle
                        .takeIf { it.isNotBlank() && !it.equals("Konexão Direta", ignoreCase = true) }
                        ?.let { trDynamic(it) }
                    val subtitleText = buildList {
                        if (phonePart.isNotBlank()) add(phonePart)
                        add(peerRoleLabel)
                        if (phonePart.isBlank() && topicPart != null) add(topicPart)
                    }.joinToString(" • ")

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ChatPeerAvatar(
                            peerName = safePeer.name,
                            peerAvatar = safePeer.avatar,
                            resolveMediaFile = onResolveMediaFile,
                            size = 38.dp,
                            modifier = Modifier.testTag("chat_thread_peer_avatar"),
                        )
                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            Text(
                                text = trDynamic(safePeer.name),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("chat_thread_peer_name"),
                            )
                            Text(
                                text = subtitleText,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (phonePart.isNotBlank()) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("chat_thread_peer_subtitle"),
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("chat_thread_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = tr("Voltar às conversas"))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
        ) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = tr("Chat Konexão • Texto, Áudio AAC e Ficheiros"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 6.dp, horizontal = 12.dp),
                )
            }

            if (messages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = trFormat(
                            "Envie a primeira mensagem, áudio ou ficheiro sobre \"%s\".",
                            trDynamic(conversation.contextTitle.ifBlank { safePeer.name }),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    items(messages, key = { it.id }) { msg ->
                        val cleanMyId = myDeviceId.trim()
                        val cleanSenderId = msg.senderId.trim()
                        val isMine = when {
                            cleanMyId.isNotBlank() && cleanSenderId.isNotBlank() ->
                                cleanSenderId.equals(cleanMyId, ignoreCase = true)
                            else ->
                                msg.senderName.trim().equals(myName.trim(), ignoreCase = true) ||
                                    msg.senderName.trim() == "Eu"
                        }
                        val attachment = remember(msg.text) { ChatAttachmentCodec.decode(msg.text) }
                        var menuOpen by remember { mutableStateOf(false) }
                        var lastMenuDismissMs by remember { mutableStateOf(0L) }
                        BackHandler(enabled = menuOpen) {
                            menuOpen = false
                            lastMenuDismissMs = SystemClock.uptimeMillis()
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
                        ) {
                            Box {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isMine) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    modifier = Modifier
                                        .widthIn(min = if (attachment != null) 220.dp else 0.dp, max = 300.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            val now = SystemClock.uptimeMillis()
                                            if (menuOpen) {
                                                menuOpen = false
                                                lastMenuDismissMs = now
                                            } else if (now - lastMenuDismissMs > 250L) {
                                                menuOpen = true
                                            }
                                        }
                                        .testTag("chat_message_${msg.id}"),
                                ) {
                                    Box {
                                        Column(
                                            modifier = Modifier.padding(
                                                start = 12.dp,
                                                end = 12.dp,
                                                top = 8.dp,
                                                bottom = if (isMine && msg.deliveryStatus == MessageDeliveryStatus.SENDING) 10.dp else 8.dp,
                                            ),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                        if (msg.replyToText.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Text(
                                                    text = "${msg.replyToSender}: ${ChatAttachmentCodec.friendlyPreviewText(msg.replyToText)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.padding(6.dp),
                                                )
                                            }
                                        }
                                        when (attachment) {
                                            is ChatAttachment.Audio -> {
                                                ChatAudioMessageBubble(
                                                    messageId = msg.id,
                                                    audio = attachment,
                                                    isMine = isMine,
                                                    isActiveMessage = playingMessageId == msg.id,
                                                    isPlaying = isAudioPlaying,
                                                    isBuffering = isAudioBuffering,
                                                    currentPositionMs = audioPositionMs,
                                                    durationMs = audioDurationMs,
                                                    onTogglePlay = { toggleAudioPlayback(msg.id, attachment) },
                                                )
                                            }
                                            is ChatAttachment.FileItem -> {
                                                ChatFileMessageBubble(
                                                    messageId = msg.id,
                                                    fileItem = attachment,
                                                    isMine = isMine,
                                                    isDownloading = downloadingMessageId == msg.id,
                                                    onDownloadAndOpen = {
                                                        downloadingMessageId = msg.id
                                                        ChatFileHelper.downloadAndOpenFile(
                                                            context = context,
                                                            url = attachment.url,
                                                            filename = attachment.fileName,
                                                            mimeType = attachment.mimeType,
                                                            encryptionKey = attachment.encryptionKey,
                                                        ) { downloading, feedback ->
                                                            if (!downloading && downloadingMessageId == msg.id) {
                                                                downloadingMessageId = null
                                                            }
                                                            if (!feedback.isNullOrBlank()) {
                                                                Toast.makeText(context, feedback, Toast.LENGTH_SHORT).show()
                                                            }
                                                        }
                                                    },
                                                )
                                            }
                                            null -> {
                                                Text(
                                                    text = msg.text,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = if (isMine) {
                                                        MaterialTheme.colorScheme.onPrimaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                )
                                            }
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            val formattedMsgDate = remember(msg.createdAt, msg.isEdited, currentLanguage) {
                                                buildString {
                                                    append(FormatUtils.formatDate(msg.createdAt))
                                                    if (msg.isEdited) append(" • ${AppI18n.get("editado")}")
                                                }
                                            }
                                            Text(
                                                text = formattedMsgDate,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                            )
                                            if (isMine) {
                                                MessageDeliveryStatusBadge(
                                                    deliveryStatus = msg.deliveryStatus,
                                                    messageId = msg.id,
                                                    isOnline = isOnline,
                                                )
                                            }
                                        }
                                        if (isMine && msg.deliveryStatus == MessageDeliveryStatus.FAILED) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clickable {
                                                        onRetryMessage(msg) { res ->
                                                            res.onFailure { err ->
                                                                Toast.makeText(
                                                                    context,
                                                                    err.message?.let { AppI18n.translateDynamic(it) }
                                                                        ?: AppI18n.get("Erro ao reenviar mensagem."),
                                                                    Toast.LENGTH_SHORT,
                                                                ).show()
                                                            }
                                                        }
                                                    }
                                                    .testTag("chat_retry_message_${msg.id}"),
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Refresh,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                                        modifier = Modifier.size(12.dp),
                                                    )
                                                    Text(
                                                        text = tr("Falha ao enviar • Tocar para reenviar"),
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                        ),
                                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (isMine) {
                                        Box(
                                            modifier = Modifier.matchParentSize(),
                                            contentAlignment = Alignment.BottomStart,
                                        ) {
                                            MessageSendingLinearTrack(
                                                visible = msg.deliveryStatus == MessageDeliveryStatus.SENDING,
                                                isOnline = isOnline,
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        }
                                    }
                                }
                                }

                                DropdownMenu(
                                    expanded = menuOpen,
                                    onDismissRequest = {
                                        menuOpen = false
                                        lastMenuDismissMs = SystemClock.uptimeMillis()
                                    },
                                    properties = PopupProperties(
                                        focusable = true,
                                        dismissOnBackPress = true,
                                        dismissOnClickOutside = true,
                                    ),
                                ) {
                                    if (isMine && msg.deliveryStatus == MessageDeliveryStatus.FAILED) {
                                        DropdownMenuItem(
                                            text = { Text(tr("Tentar reenviar")) },
                                            leadingIcon = { Icon(Icons.Outlined.Refresh, contentDescription = null) },
                                            onClick = {
                                                menuOpen = false
                                                onRetryMessage(msg) { res ->
                                                    res.onFailure { err ->
                                                        Toast.makeText(
                                                            context,
                                                            err.message?.let { AppI18n.translateDynamic(it) }
                                                                ?: AppI18n.get("Erro ao reenviar mensagem."),
                                                            Toast.LENGTH_SHORT,
                                                        ).show()
                                                    }
                                                }
                                            },
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text(tr("Responder")) },
                                        leadingIcon = { Icon(Icons.AutoMirrored.Outlined.Reply, contentDescription = null) },
                                        onClick = {
                                            menuOpen = false
                                            replyTarget = msg
                                        },
                                    )
                                    if (isMine && attachment == null) {
                                        DropdownMenuItem(
                                            text = { Text(tr("Editar")) },
                                            leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                                            onClick = {
                                                menuOpen = false
                                                editingMessage = msg
                                            },
                                        )
                                    }
                                    if (isMine) {
                                        DropdownMenuItem(
                                            text = { Text(tr("Apagar")) },
                                            leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) },
                                            onClick = {
                                                menuOpen = false
                                                messagePendingDelete = msg
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider()

            if (isUploading) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .testTag("chat_upload_progress_banner"),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = uploadingLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${(uploadProgress * 100).toInt().coerceIn(0, 100)}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        if (pendingAttachment != null) {
                                IconButton(
                                    onClick = {
                                        uploadAttemptId += 1
                                        runCatching { pendingAttachment?.localTempFile?.delete() }
                                        pendingAttachment = null
                                        isUploading = false
                                        uploadProgress = 0f
                                        uploadingLabel = ""
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("chat_cancel_upload_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = tr("Cancelar carregamento"),
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                        LinearProgressIndicator(
                            progress = { uploadProgress.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(999.dp)),
                        )
                    }
                }

                replyTarget?.let { reply ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        val replyPreview = remember(reply.text, currentLanguage) {
                            ChatAttachmentCodec.friendlyPreviewText(reply.text)
                        }
                        Text(
                            text = trFormat("A responder a %s: %s", reply.senderName, replyPreview),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = { replyTarget = null },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(Icons.Outlined.Close, contentDescription = tr("Cancelar resposta"), modifier = Modifier.size(16.dp))
                        }
                    }
                }

                if (isRecording) {
                    RecordingBar(
                        elapsedSeconds = recordingElapsedSec,
                        isPaused = isRecordingPaused,
                        onCancel = {
                            audioRecorder.cancel()
                            isRecording = false
                            isRecordingPaused = false
                            recordingElapsedSec = 0
                        },
                        onTogglePause = {
                            if (isRecordingPaused) {
                                if (audioRecorder.resume()) isRecordingPaused = false
                            } else {
                                if (audioRecorder.pause()) isRecordingPaused = true
                            }
                        },
                        onConfirm = {
                            val recordedFile = audioRecorder.stop()
                            val duration = recordingElapsedSec.coerceAtLeast(1)
                            isRecording = false
                            isRecordingPaused = false
                            recordingElapsedSec = 0
                            if (recordedFile == null) {
                                Toast.makeText(context, AppI18n.get("Gravação demasiado curta ou inválida."), Toast.LENGTH_SHORT).show()
                            } else {
                                val audioSize = recordedFile.length()
                                val audioName = recordedFile.name
                                isUploading = true
                                uploadProgress = 0f
                                uploadingLabel = AppI18n.get("A carregar áudio para o servidor Konexão...")
                                coroutineScope.launch {
                                    val encResult = withContext(Dispatchers.IO) {
                                        ChatFileHelper.encryptChatFileToTemp(context, recordedFile).also {
                                            runCatching { recordedFile.delete() }
                                        }
                                    }
                                    val (encryptedAudio, audioKey) = encResult.getOrElse {
                                        isUploading = false
                                        uploadProgress = 0f
                                        uploadingLabel = ""
                                        Toast.makeText(
                                            context,
                                            AppI18n.get("Não foi possível concluir a operação agora. Tente novamente dentro de instantes."),
                                            Toast.LENGTH_LONG,
                                        ).show()
                                        return@launch
                                    }
                                    FilebinUploadHelper.uploadToFilebin(
                                        file = encryptedAudio,
                                        mimeType = "application/octet-stream",
                                        skipContentInspection = true,
                                        onProgress = { progress -> uploadProgress = progress },
                                        onSuccess = { finalUrl ->
                                            runCatching { encryptedAudio.delete() }
                                            isUploading = false
                                            uploadProgress = 0f
                                            uploadingLabel = ""
                                            val encoded = ChatAttachmentCodec.encodeAudio(
                                                url = finalUrl,
                                                durationSec = duration,
                                                sizeBytes = audioSize,
                                                fileName = audioName,
                                                encryptionKey = audioKey,
                                            )
                                            val currentReply = replyTarget
                                            replyTarget = null
                                            onSendMessage(encoded, currentReply) { res ->
                                                res.onFailure { err ->
                                                    Toast.makeText(
                                                        context,
                                                        err.message?.let { AppI18n.translateDynamic(it) }
                                                            ?: AppI18n.get("Erro ao enviar áudio."),
                                                        Toast.LENGTH_SHORT,
                                                    ).show()
                                                }
                                            }
                                        },
                                        onError = { errMsg ->
                                            runCatching { encryptedAudio.delete() }
                                            isUploading = false
                                            uploadProgress = 0f
                                            uploadingLabel = ""
                                            Toast.makeText(context, AppI18n.translateDynamic(errMsg), Toast.LENGTH_LONG).show()
                                        },
                                    )
                                }
                            }
                        },
                    )
            } else {
                val uploadedAttachment = pendingAttachment?.takeIf { !it.uploadedUrl.isNullOrBlank() }
                if (uploadedAttachment != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f))
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .testTag("chat_pending_attachment_preview"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = tr("Anexo carregado"),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${uploadedAttachment.displayName} (${ChatAttachmentCodec.formatFileSize(uploadedAttachment.sizeBytes)})",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = tr("Anexo carregado e pronto para envio simultâneo"),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                            )
                        }
                        IconButton(
                            onClick = {
                                uploadAttemptId += 1
                                runCatching { uploadedAttachment.localTempFile?.delete() }
                                pendingAttachment = null
                            },
                            enabled = !isUploading,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("chat_cancel_attachment_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = tr("Remover anexo"),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconButton(
                        onClick = { filePickerLauncher.launch(arrayOf("*/*")) },
                        enabled = !isUploading,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("chat_attach_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AttachFile,
                            contentDescription = tr("Anexar ficheiro"),
                        )
                    }

                    OutlinedTextField(
                        value = draftText,
                        onValueChange = { draftText = it },
                        placeholder = {
                            Text(
                                if (isUploading) tr("A carregar ficheiro...") else tr("Escreva uma mensagem..."),
                            )
                        },
                        enabled = !isUploading,
                        maxLines = 4,
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_text_input"),
                    )

                    val hasReadyAttachment = uploadedAttachment != null
                    if (draftText.isNotBlank() || hasReadyAttachment) {
                        FilledIconButton(
                            onClick = {
                                val attachmentToSend = pendingAttachment?.takeIf { !it.uploadedUrl.isNullOrBlank() }
                                val trimmed = draftText.trim()
                                if (attachmentToSend == null && trimmed.isBlank()) return@FilledIconButton

                                val payloads = buildList {
                                    if (attachmentToSend != null) {
                                        add(
                                            ChatAttachmentCodec.encodeFile(
                                                url = attachmentToSend.uploadedUrl!!,
                                                fileName = attachmentToSend.displayName,
                                                mimeType = attachmentToSend.mimeType,
                                                sizeBytes = attachmentToSend.sizeBytes,
                                                encryptionKey = attachmentToSend.encryptionKey,
                                            ),
                                        )
                                    }
                                    if (trimmed.isNotBlank()) {
                                        add(trimmed)
                                    }
                                }
                                val currentReply = replyTarget
                                draftText = ""
                                pendingAttachment = null
                                replyTarget = null

                                onSendMessagesBatch(payloads, currentReply) { res ->
                                    res.onFailure { err ->
                                        Toast.makeText(
                                            context,
                                            err.message?.let { AppI18n.translateDynamic(it) }
                                                ?: AppI18n.get("Erro ao enviar mensagem."),
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    }
                                }
                            },
                            enabled = !isUploading,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("chat_send_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Send,
                                contentDescription = tr("Enviar mensagem"),
                            )
                        }
                    } else {
                        FilledIconButton(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO,
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    beginAudioRecording()
                                } else {
                                    recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            enabled = !isUploading,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("chat_mic_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Mic,
                                contentDescription = tr("Gravar áudio AAC"),
                            )
                        }
                    }
                }
            }
        }
    }

    editingMessage?.let { msgToEdit ->
        var editedText by remember(msgToEdit.id) { mutableStateOf(msgToEdit.text) }
        AlertDialog(
            onDismissRequest = { editingMessage = null },
            title = { Text(tr("Editar Mensagem")) },
            text = {
                OutlinedTextField(
                    value = editedText,
                    onValueChange = { editedText = it },
                    label = { Text(tr("Texto")) },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onEditMessage(msgToEdit, editedText) { res ->
                            res.onSuccess { editingMessage = null }
                                .onFailure { err ->
                                    Toast.makeText(
                                        context,
                                        err.message?.let { AppI18n.translateDynamic(it) }
                                            ?: AppI18n.get("Erro ao editar."),
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                        }
                    },
                ) {
                    Text(tr("Guardar"))
                }
            },
            dismissButton = {
                TextButton(onClick = { editingMessage = null }) {
                    Text(tr("Cancelar"))
                }
            },
        )
    }

    messagePendingDelete?.let { msgToDelete ->
        val preview = remember(msgToDelete.text, currentLanguage) {
            ChatAttachmentCodec.friendlyPreviewText(msgToDelete.text).take(80)
        }
        AlertDialog(
            onDismissRequest = { messagePendingDelete = null },
            title = { Text(tr("Eliminar mensagem?")) },
            text = {
                Text(
                    if (preview.isNotBlank()) {
                        trFormat("Tem a certeza que deseja eliminar \"%s\"?", preview)
                    } else {
                        tr("Tem a certeza que deseja eliminar esta mensagem?")
                    },
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        messagePendingDelete = null
                        if (playingMessageId == msgToDelete.id) stopAudioPlayback()
                        onDeleteMessage(msgToDelete)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_delete_message_button"),
                ) {
                    Text(tr("Eliminar"))
                }
            },
            dismissButton = {
                TextButton(onClick = { messagePendingDelete = null }) {
                    Text(tr("Cancelar"))
                }
            },
        )
    }
}
