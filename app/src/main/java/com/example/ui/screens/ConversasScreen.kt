package com.example.ui.screens

import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Reply
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ChatContextType
import com.example.data.ChatConversationEntity
import com.example.data.ChatMessageEntity
import com.example.data.SellerProfileEntity
import com.example.util.FormatUtils
import kotlinx.coroutines.flow.Flow

/**
 * Conversas: Chat estritamente baseado em texto (Mercado, Comunidade e Diretas).
 * Sem chamadas de voz/vídeo, sem gravação de áudio e sem envio de fotos/ficheiros.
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
    onEditMessage: (ChatMessageEntity, String, (Result<Unit>) -> Unit) -> Unit,
    onDeleteMessage: (ChatMessageEntity) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onBack: () -> Unit = {},
    searchQuery: String = "",
    modifier: Modifier = Modifier,
) {
    val activeConversation = remember(conversations, selectedConversationId) {
        selectedConversationId?.let { id -> conversations.firstOrNull { it.id == id } }
    }

    if (activeConversation != null) {
        val messages by onObserveMessages(activeConversation.id).collectAsStateWithLifecycle(initialValue = emptyList())
        LaunchedEffect(activeConversation.id) {
            onMarkRead(activeConversation.id)
        }
        BackHandler {
            onSelectConversation(null)
        }
        TextChatThreadPane(
            conversation = activeConversation,
            messages = messages,
            sellerProfile = sellerProfile,
            onBack = { onSelectConversation(null) },
            onSendMessage = { text, replyTo, cb -> onSendMessage(activeConversation, text, replyTo, cb) },
            onEditMessage = onEditMessage,
            onDeleteMessage = onDeleteMessage,
            modifier = modifier,
        )
        return
    }

    var filterTab by remember { mutableStateOf("ALL") }
    val filterOptions = listOf(
        "ALL" to "Todos",
        ChatContextType.MARKET to "Mercado",
        ChatContextType.COMMUNITY to "Comunidade",
        ChatContextType.DIRECT to "Diretas",
    )

    val filteredConversations = remember(conversations, filterTab, searchQuery) {
        val byTab = if (filterTab == "ALL") conversations
        else conversations.filter { it.contextType == filterTab }
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) byTab
        else byTab.filter {
            it.peerName.lowercase().contains(q) ||
                it.contextTitle.lowercase().contains(q) ||
                it.lastMessageText.lowercase().contains(q)
        }
    }

    BackHandler(onBack = onBack)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Conversas",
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
                            contentDescription = "Voltar",
                        )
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
                .padding(innerPadding),
        ) {

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(filterOptions) { (key, label) ->
                FilterChip(
                    selected = filterTab == key,
                    onClick = { filterTab = key },
                    label = { Text(label) },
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
                        text = "Nenhuma conversa em texto ainda",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "Toque em \"Conversar\" num produto do Mercado, Comunidade ou Mundo para iniciar uma conversa rápida em texto.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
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
                    ConversationCard(
                        conversation = conv,
                        onClick = { onSelectConversation(conv.id) },
                        onToggleFavorite = { onToggleFavorite(conv) },
                        onDelete = { onDeleteConversation(conv.id) },
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun ConversationCard(
    conversation: ChatConversationEntity,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit,
) {
    val contextLabel = when (conversation.contextType) {
        ChatContextType.MARKET -> "Mercado"
        ChatContextType.COMMUNITY -> "Comunidade"
        else -> "Direta"
    }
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
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(46.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = conversation.peerName.firstOrNull()?.uppercaseChar()?.toString() ?: "C",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = conversation.peerName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = contextLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                if (conversation.contextTitle.isNotBlank()) {
                    Text(
                        text = conversation.contextTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = conversation.lastMessageText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                if (conversation.unreadCount > 0) {
                    Badge(containerColor = MaterialTheme.colorScheme.primary) {
                        Text("${conversation.unreadCount}")
                    }
                }
                Row {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = if (conversation.isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                            contentDescription = "Fixar conversa",
                            tint = if (conversation.isFavorite) Color(0xFFD97706) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Apagar conversa",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp),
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
    onBack: () -> Unit,
    onSendMessage: (String, ChatMessageEntity?, (Result<Unit>) -> Unit) -> Unit,
    onEditMessage: (ChatMessageEntity, String, (Result<Unit>) -> Unit) -> Unit,
    onDeleteMessage: (ChatMessageEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var draftText by remember { mutableStateOf("") }
    var replyTarget by remember { mutableStateOf<ChatMessageEntity?>(null) }
    var editingMessage by remember { mutableStateOf<ChatMessageEntity?>(null) }
    val myName = sellerProfile?.name?.ifBlank { "Eu" } ?: "Eu"
    val myDeviceId = sellerProfile?.deviceId.orEmpty()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = conversation.peerName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (conversation.contextTitle.isNotBlank()) {
                            Text(
                                text = conversation.contextTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("chat_thread_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Voltar às conversas")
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
                    text = "Chat apenas por texto • Segurança Konexão",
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
                        text = "Envie a primeira mensagem de texto sobre \"${conversation.contextTitle.ifBlank { conversation.peerName }}\".",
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
                        val isMine = (myDeviceId.isNotBlank() && msg.senderId == myDeviceId) ||
                            msg.senderName.equals(myName, ignoreCase = true) ||
                            msg.senderName == "Eu"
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
                                        .widthIn(max = 290.dp)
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
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        if (msg.replyToText.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Text(
                                                    text = "${msg.replyToSender}: ${msg.replyToText}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.padding(6.dp),
                                                )
                                            }
                                        }
                                        Text(
                                            text = msg.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (isMine) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                        )
                                        Text(
                                            text = buildString {
                                                append(FormatUtils.formatDate(msg.createdAt))
                                                if (msg.isEdited) append(" • editado")
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                        )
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
                                    DropdownMenuItem(
                                        text = { Text("Responder") },
                                        leadingIcon = { Icon(Icons.AutoMirrored.Outlined.Reply, contentDescription = null) },
                                        onClick = {
                                            menuOpen = false
                                            replyTarget = msg
                                        },
                                    )
                                    if (isMine) {
                                        DropdownMenuItem(
                                            text = { Text("Editar") },
                                            leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                                            onClick = {
                                                menuOpen = false
                                                editingMessage = msg
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Apagar") },
                                            leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) },
                                            onClick = {
                                                menuOpen = false
                                                onDeleteMessage(msg)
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

            replyTarget?.let { reply ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "A responder a ${reply.senderName}: ${reply.text}",
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { replyTarget = null }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Outlined.Close, contentDescription = "Cancelar resposta", modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Strictly text-only composer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = draftText,
                    onValueChange = { draftText = it },
                    placeholder = { Text("Escreva a sua mensagem em texto...") },
                    maxLines = 4,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_text_input"),
                )
                FilledIconButton(
                    onClick = {
                        val trimmed = draftText.trim()
                        if (trimmed.isBlank()) return@FilledIconButton
                        val currentReply = replyTarget
                        draftText = ""
                        replyTarget = null
                        onSendMessage(trimmed, currentReply) { res ->
                            res.onFailure { err ->
                                Toast.makeText(context, err.message ?: "Erro ao enviar mensagem.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("chat_send_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Send,
                        contentDescription = "Enviar mensagem de texto",
                    )
                }
            }
        }
    }

    editingMessage?.let { msgToEdit ->
        var editedText by remember(msgToEdit.id) { mutableStateOf(msgToEdit.text) }
        AlertDialog(
            onDismissRequest = { editingMessage = null },
            title = { Text("Editar Mensagem") },
            text = {
                OutlinedTextField(
                    value = editedText,
                    onValueChange = { editedText = it },
                    label = { Text("Texto") },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onEditMessage(msgToEdit, editedText) { res ->
                            res.onSuccess { editingMessage = null }
                                .onFailure { err ->
                                    Toast.makeText(context, err.message ?: "Erro ao editar.", Toast.LENGTH_SHORT).show()
                                }
                        }
                    },
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingMessage = null }) {
                    Text("Cancelar")
                }
            },
        )
    }
}
