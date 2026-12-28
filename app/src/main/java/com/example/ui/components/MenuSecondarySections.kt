package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.clickable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppThemePalette
import com.example.data.ChatIdentityHelper
import com.example.data.ConnectionStatus
import com.example.data.FeedbackKind
import com.example.data.FeedbackReportEntity
import com.example.data.ProductEntity
import com.example.data.SavedPostEntity
import com.example.data.SocialFeedPostEntity
import com.example.data.ThemeModePreference
import com.example.data.UserConnectionEntity
import com.example.i18n.AppI18n
import com.example.i18n.AppLanguage
import com.example.i18n.tr
import com.example.i18n.trBadge
import com.example.i18n.trFormat
import com.example.ui.theme.resolveKonexaoThemeSpec
import com.example.util.BiometricAuthHelper
import com.example.util.FormatUtils

@Composable
fun MenuConnectionsSection(
    connections: List<UserConnectionEntity>,
    maxHumanConnections: Int = 50,
    onAddConnection: (name: String, phone: String, location: String) -> Unit,
    onUpdateStatus: (UserConnectionEntity, String) -> Unit,
    onRemoveConnection: (String) -> Unit,
    onStartChat: (UserConnectionEntity) -> Unit,
) {
    var tab by remember { mutableStateOf("ACCEPTED") }
    var newPeerName by remember { mutableStateOf("") }
    var newPeerPhone by remember { mutableStateOf("") }
    val humanAcceptedCount = remember(connections) {
        connections.count { it.status == ConnectionStatus.ACCEPTED && !it.isEditorialAgentFollow() }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = tab == "ACCEPTED",
            onClick = { tab = "ACCEPTED" },
            label = { Text(trFormat("Conectados (%d)", connections.count { it.status == ConnectionStatus.ACCEPTED })) },
        )
        FilterChip(
            selected = tab == "PENDING",
            onClick = { tab = "PENDING" },
            label = {
                val pendingCount = connections.count {
                    it.status == ConnectionStatus.PENDING_INCOMING || it.status == ConnectionStatus.PENDING_OUTGOING
                }
                Text(trFormat("Pedidos (%d)", pendingCount))
            },
        )
        FilterChip(
            selected = tab == "BLOCKED",
            onClick = { tab = "BLOCKED" },
            label = { Text(tr("Bloqueios")) },
        )
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = tr("Adicionar Nova Konexão"),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    text = trFormat("%d / %d humanas", humanAcceptedCount, maxHumanConnections),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (humanAcceptedCount >= maxHumanConnections) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                )
            }
            OutlinedTextField(
                value = newPeerName,
                onValueChange = { newPeerName = it },
                label = { Text(tr("Nome do contacto")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = newPeerPhone,
                onValueChange = { newPeerPhone = it },
                label = { Text(tr("Telefone (opcional)")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    if (newPeerName.isNotBlank()) {
                        onAddConnection(newPeerName.trim(), newPeerPhone.trim(), "Angola")
                        newPeerName = ""
                        newPeerPhone = ""
                    }
                },
                enabled = newPeerName.isNotBlank(),
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
            ) {
                Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(tr("Conectar"))
            }
        }
    }

    val filtered = remember(connections, tab) {
        when (tab) {
            "PENDING" -> connections.filter { it.status == ConnectionStatus.PENDING_INCOMING || it.status == ConnectionStatus.PENDING_OUTGOING }
            "BLOCKED" -> connections.filter { it.status == ConnectionStatus.BLOCKED }
            else -> connections.filter { it.status == ConnectionStatus.ACCEPTED }
        }
    }

    if (filtered.isEmpty()) {
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(20.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Outlined.PeopleOutline, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(tr("Nenhuma pessoa nesta lista."), style = MaterialTheme.typography.bodyMedium)
            }
        }
    } else {
        filtered.forEach { conn ->
            val isCommercial = ChatIdentityHelper.isCommercialAccount("", conn.peerBadge)
            val roleBadge = conn.peerBadge.trim().ifBlank { if (isCommercial) "Comercial" else "Pessoa" }
            val canOpenDirectChat = conn.status == ConnectionStatus.ACCEPTED && !conn.isEditorialAgentFollow()
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
                    .clip(MaterialTheme.shapes.large)
                    .then(if (canOpenDirectChat) Modifier.clickable { onStartChat(conn) } else Modifier)
                    .testTag("connection_card_${conn.id}"),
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
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = conn.peerName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "K",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = conn.peerName,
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
                                        text = trBadge(roleBadge),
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
                        Text(
                            text = when {
                                conn.isEditorialAgentFollow() && conn.status == ConnectionStatus.PENDING_OUTGOING ->
                                    tr("Conexão enviada")
                                conn.isEditorialAgentFollow() ->
                                    tr("Notificações ativas (sem chat)")
                                conn.status == ConnectionStatus.PENDING_OUTGOING ->
                                    tr("Conexão enviada • A aguardar aceitação")
                                conn.status == ConnectionStatus.PENDING_INCOMING ->
                                    tr("Pedido de conexão recebido")
                                conn.status == ConnectionStatus.BLOCKED ->
                                    listOf(tr("Bloqueado"), conn.peerLocation, conn.peerPhone)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" • ")
                                else ->
                                    listOf(conn.peerLocation, conn.peerPhone)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" • ")
                                        .ifBlank { tr("Conexão Konexão") }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    when {
                        conn.status == ConnectionStatus.PENDING_OUTGOING -> {
                            TextButton(onClick = { onRemoveConnection(conn.id) }) {
                                Text(tr("Cancelar"))
                            }
                        }
                        conn.isEditorialAgentFollow() -> {
                            TextButton(onClick = { onRemoveConnection(conn.id) }) {
                                Text(tr("Deixar de seguir"))
                            }
                        }
                        conn.status == ConnectionStatus.PENDING_INCOMING -> {
                            TextButton(onClick = { onUpdateStatus(conn, ConnectionStatus.ACCEPTED) }) { Text(tr("Aceitar")) }
                            TextButton(onClick = { onRemoveConnection(conn.id) }) { Text(tr("Recusar")) }
                        }
                        conn.status == ConnectionStatus.BLOCKED -> {
                            OutlinedButton(onClick = { onUpdateStatus(conn, ConnectionStatus.ACCEPTED) }) { Text(tr("Desbloquear")) }
                        }
                        conn.status == ConnectionStatus.ACCEPTED -> {
                            Box {
                                var menuExpanded by remember { mutableStateOf(false) }
                                IconButton(
                                    onClick = { menuExpanded = true },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("connection_menu_${conn.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = tr("Opções da conexão"),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                DropdownMenu(
                                    expanded = menuExpanded,
                                    onDismissRequest = { menuExpanded = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(tr("Conversar")) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.Sms,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                            )
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            onStartChat(conn)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(tr("Bloquear")) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.Block,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error,
                                            )
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            onUpdateStatus(conn, ConnectionStatus.BLOCKED)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(tr("Desconectar")) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error,
                                            )
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            onRemoveConnection(conn.id)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MenuSavedAndStatsSection(
    savedPosts: List<SavedPostEntity>,
    marketProducts: List<ProductEntity>,
    comunidadePosts: List<SocialFeedPostEntity>,
    mundoPosts: List<SocialFeedPostEntity>,
    onRemoveSaved: (SavedPostEntity) -> Unit,
    onOpenProduct: (String) -> Unit,
    onOpenSocialPost: (String) -> Unit = {},
) {
    val totalMarketLikes = marketProducts.sumOf { it.likesCount }
    val totalSocialLikes = comunidadePosts.sumOf { it.likesCount } + mundoPosts.sumOf { it.likesCount }
    val totalComments = marketProducts.sumOf { it.commentsCount } +
        comunidadePosts.sumOf { it.commentsCount } +
        mundoPosts.sumOf { it.commentsCount }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.BarChart, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(tr("Estatísticas Globais Konexão"), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                StatChip(tr("Mercado"), "${marketProducts.size}")
                StatChip(tr("Comunidade"), "${comunidadePosts.size}")
                StatChip(tr("Mundo"), "${mundoPosts.size}")
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                StatChip(tr("Curtidas"), "${totalMarketLikes + totalSocialLikes}")
                StatChip(tr("Comentários"), "$totalComments")
                StatChip(tr("Guardados"), "${savedPosts.size}")
            }
        }
    }

    Text(
        text = trFormat("Publicações Guardadas (%d)", savedPosts.size),
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
    )

    if (savedPosts.isEmpty()) {
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(20.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Outlined.BookmarkBorder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(tr("Ainda não guardou nenhuma publicação."), style = MaterialTheme.typography.bodyMedium)
            }
        }
    } else {
        savedPosts.forEach { saved ->
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = when (saved.targetType) {
                                    "MERCADO" -> tr("Oferta")
                                    "MUNDO" -> tr("Notícia")
                                    "COMUNIDADE" -> tr("Publicação")
                                    else -> tr(saved.targetType)
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                        Text(saved.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        if (saved.subtitle.isNotBlank()) {
                            Text(saved.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            text = "${saved.authorName} • ${FormatUtils.formatRelativeTime(saved.savedAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (saved.targetType == "MERCADO") {
                        TextButton(onClick = { onOpenProduct(saved.targetId) }) { Text(tr("Ver")) }
                    } else {
                        TextButton(onClick = { onOpenSocialPost(saved.targetId) }) { Text(tr("Ver")) }
                    }
                    IconButton(onClick = { onRemoveSaved(saved) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = tr("Remover dos guardados"), tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatChip(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun MenuFeedbackReportSection(
    initialKind: String,
    items: List<FeedbackReportEntity>,
    onSubmit: (kind: String, reason: String, details: String, onDone: (Result<Unit>) -> Unit) -> Unit,
) {
    val context = LocalContext.current
    var kind by remember(initialKind) { mutableStateOf(initialKind) }
    var reason by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = kind == FeedbackKind.SUGGESTION,
            onClick = { kind = FeedbackKind.SUGGESTION },
            label = { Text(tr("Sugestão")) },
            leadingIcon = { Icon(Icons.Outlined.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp)) },
        )
        FilterChip(
            selected = kind == FeedbackKind.REPORT,
            onClick = { kind = FeedbackKind.REPORT },
            label = { Text(tr("Denúncia")) },
            leadingIcon = { Icon(Icons.Outlined.Flag, contentDescription = null, modifier = Modifier.size(16.dp)) },
        )
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = if (kind == FeedbackKind.SUGGESTION) tr("Enviar Sugestão à Equipa Konexão") else tr("Denunciar Conteúdo ou Utilizador"),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            )
            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it },
                label = { Text(if (kind == FeedbackKind.SUGGESTION) tr("Assunto da sugestão") else tr("Motivo da denúncia (ex: Burla, Spam)")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("feedback_reason_input"),
            )
            OutlinedTextField(
                value = details,
                onValueChange = { details = it },
                label = { Text(tr("Detalhes")) },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth().testTag("feedback_details_input"),
            )
            Button(
                onClick = {
                    submitting = true
                    onSubmit(kind, reason, details) { res ->
                        submitting = false
                        res.onSuccess {
                            reason = ""
                            details = ""
                            Toast.makeText(context, AppI18n.get("Registo enviado com sucesso!"), Toast.LENGTH_SHORT).show()
                        }.onFailure { err ->
                            val msg = err.message?.let { AppI18n.translateDynamic(it) } ?: AppI18n.get("Erro ao enviar.")
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                enabled = !submitting && reason.isNotBlank(),
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("feedback_submit_button"),
            ) {
                Text(if (kind == FeedbackKind.SUGGESTION) tr("Enviar Sugestão") else tr("Enviar Denúncia"))
            }
        }
    }

    if (items.isNotEmpty()) {
        Text(tr("Histórico recente"), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
        items.take(8).forEach { entry ->
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            text = if (entry.kind == FeedbackKind.SUGGESTION) tr("💡 Sugestão") else tr("🚩 Denúncia"),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = if (entry.status == "RESOLVED") tr("Resolvido ✓") else tr("Em análise"),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (entry.status == "RESOLVED") Color(0xFF10B981) else MaterialTheme.colorScheme.primary,
                        )
                    }
                    Text(entry.reason, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                    if (entry.details.isNotBlank()) {
                        Text(entry.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun MenuSettingsSection(
    themeMode: String,
    appColorTheme: String = AppThemePalette.SOLAR,
    currentLanguage: String = AppLanguage.PT,
    wellbeingDailyLimit: Int,
    wellbeingPauseMinutes: Int,
    isLoggedIn: Boolean = true,
    biometricTxRequired: Boolean = false,
    onToggleBiometricTx: (Boolean) -> Unit = {},
    onOpenBiometricSettings: () -> Unit = {},
    onSelectThemeMode: (String) -> Unit,
    onOpenThemePicker: () -> Unit = {},
    onOpenLanguage: () -> Unit = {},
    onSaveWellbeing: (dailyLimitMinutes: Int, pauseIntervalMinutes: Int) -> Unit,
    onOpenProfileSecurity: () -> Unit,
    onOpenProfileFreeEdit: (() -> Unit)? = null,
    onOpenAuth: () -> Unit = {},
    onOpenPrivacyPolicy: () -> Unit,
) {
    var limitSlider by remember(wellbeingDailyLimit) { mutableFloatStateOf(wellbeingDailyLimit.toFloat()) }
    var pauseSlider by remember(wellbeingPauseMinutes) { mutableFloatStateOf(wellbeingPauseMinutes.toFloat()) }
    val activeThemeSpec = remember(appColorTheme) { resolveKonexaoThemeSpec(appColorTheme) }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(tr("Idioma do Aplicativo"), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            Surface(
                onClick = onOpenLanguage,
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_open_language_picker"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Language,
                            contentDescription = tr("Idioma"),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${tr("Idioma")}: ${AppLanguage.nativeLabel(currentLanguage)}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = tr("Alterar entre Português, Inglês e Francês"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = tr("Alterar idioma"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(tr("Aparência da Aplicação"), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = themeMode == ThemeModePreference.LIGHT,
                    onClick = { onSelectThemeMode(ThemeModePreference.LIGHT) },
                    label = { Text(tr("Claro")) },
                    leadingIcon = { Icon(Icons.Outlined.LightMode, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("settings_theme_light"),
                )
                FilterChip(
                    selected = themeMode == ThemeModePreference.DARK,
                    onClick = { onSelectThemeMode(ThemeModePreference.DARK) },
                    label = { Text(tr("Escuro")) },
                    leadingIcon = { Icon(Icons.Outlined.DarkMode, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("settings_theme_dark"),
                )
                FilterChip(
                    selected = themeMode == ThemeModePreference.SYSTEM,
                    onClick = { onSelectThemeMode(ThemeModePreference.SYSTEM) },
                    label = { Text(tr("Sistema")) },
                    leadingIcon = { Icon(Icons.Outlined.BrightnessAuto, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("settings_theme_system"),
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Surface(
                onClick = onOpenThemePicker,
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_open_theme_picker"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(activeThemeSpec.gradientColors))
                            .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Palette,
                            contentDescription = trFormat("Paleta de cores %s", tr(activeThemeSpec.title)),
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${tr("Tema de Cores")}: ${tr(activeThemeSpec.title)}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = tr("Personalizar paleta e ver pré-visualização"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = tr("Abrir seletor de temas"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.SelfImprovement, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                Text(tr("Bem-Estar Digital"), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            }
            Text(trFormat("Limite diário recomendado: %d min", limitSlider.toInt()), style = MaterialTheme.typography.bodySmall)
            Slider(
                value = limitSlider,
                onValueChange = { limitSlider = it },
                valueRange = 15f..180f,
            )
            Text(trFormat("Lembrete de pausa a cada: %d min", pauseSlider.toInt()), style = MaterialTheme.typography.bodySmall)
            Slider(
                value = pauseSlider,
                onValueChange = { pauseSlider = it },
                valueRange = 5f..60f,
            )
            Button(
                onClick = { onSaveWellbeing(limitSlider.toInt(), pauseSlider.toInt()) },
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
            ) {
                Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(tr("Guardar Bem-Estar"))
            }
        }
    }

    if (isLoggedIn) {
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Outlined.Fingerprint, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text(
                                text = tr("Exigir biometria para transações"),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            )
                            Text(
                                text = if (biometricTxRequired) tr("Ativa para saldo e transferências P2P") else tr("Desativada"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Switch(
                        checked = biometricTxRequired,
                        onCheckedChange = onToggleBiometricTx,
                        modifier = Modifier.testTag("settings_biometric_quick_switch"),
                    )
                }
                OutlinedButton(
                    onClick = onOpenBiometricSettings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("settings_open_biometric_screen_button"),
                ) {
                    Icon(Icons.Outlined.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(tr("Configurar Segurança Biométrica"))
                }
            }
        }
    }

    if (isLoggedIn && onOpenProfileFreeEdit != null) {
        OutlinedButton(
            onClick = onOpenProfileFreeEdit,
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("settings_open_profile_free_edit_button"),
        ) {
            Icon(Icons.Outlined.Person, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(tr("Perfil • Edição Livre (Regra 30 dias)"))
        }
    }

    OutlinedButton(
        onClick = if (isLoggedIn) onOpenProfileSecurity else onOpenAuth,
        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
    ) {
        Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            if (isLoggedIn) {
                tr("Conta, PIN de Segurança & Verificação BI")
            } else {
                tr("Entrar / Criar Conta & Segurança")
            },
        )
    }

    OutlinedButton(
        onClick = onOpenPrivacyPolicy,
        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
    ) {
        Icon(Icons.Outlined.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(tr("Política de Privacidade Konexão"))
    }
}

@Composable
fun MenuBiometricSettingsSection(
    biometricTxRequired: Boolean,
    onToggleBiometricTx: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val availabilityText = remember(context, com.example.i18n.LocalAppLanguage.current) {
        BiometricAuthHelper.availabilityLabel(context)
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Fingerprint,
                            contentDescription = tr("Segurança Biométrica"),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("Segurança Biométrica da Carteira"),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = availabilityText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = tr("Exigir biometria para transações"),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = tr("Quando ativada, a impressão digital (ou bloqueio do aparelho) será solicitada para visualizar o saldo da Carteira DT e confirmar transferências P2P."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = biometricTxRequired,
                    onCheckedChange = onToggleBiometricTx,
                    modifier = Modifier.testTag("settings_biometric_switch"),
                )
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = tr("Os dados de sessão e identidade do dispositivo são encriptados localmente com Android Keystore (AES-256)."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }
    }
}

@Composable
fun MenuPrivacyPolicySection() {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(tr("Política de Privacidade — Konexão"), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            HorizontalDivider()
            Text(
                text = tr("1. Recolha Mínima de Dados: A Konexão guarda apenas os dados necessários para o funcionamento do Mercado, Comunidade, Mundo e Carteira DT (nome, telefone, localização e NIF opcional para Contas Empresa)."),
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                text = tr("2. Segurança e PIN: O PIN pessoal (6 a 8 dígitos) é protegido com encriptação forte no servidor e nunca é exibido em texto simples. A verificação de BI destina-se apenas à atribuição do selo de confiança e desbloqueio de limites."),
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                text = tr("3. Conversas de Texto: As mensagens em Conversas são estritamente baseadas em texto, sem chamadas de voz/vídeo ocultas nem partilha automática de ficheiros do dispositivo."),
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                text = tr("4. Controlo do Utilizador: Pode editar o seu perfil, gerir bloqueios em Konexões, ajustar lembretes de Bem-Estar e terminar sessão a qualquer momento."),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
