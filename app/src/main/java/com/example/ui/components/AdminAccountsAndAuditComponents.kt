package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.GppBad
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AdminAuditAction
import com.example.data.AdminAuditLogEntity
import com.example.data.BiVerificationStatus
import com.example.data.ProductEntity
import com.example.data.SellerProfileEntity
import com.example.data.SellerTier
import com.example.data.SocialFeedPostEntity
import com.example.i18n.AppI18n
import com.example.i18n.LocalAppLanguage
import com.example.i18n.tr
import com.example.i18n.trBadge
import com.example.i18n.trDynamic
import com.example.i18n.trFormat
import com.example.util.FormatUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class AdminAccountFilter { ALL, VERIFIED, BUSINESS, BASIC }

private enum class AdminAuditCategory { ALL, RECEIPTS, BI, MODERATION, TEAM, CONFIG }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminAccountsTab(
    products: List<ProductEntity>,
    socialPosts: List<SocialFeedPostEntity>,
    canReviewBi: Boolean,
    isCloudConfigured: Boolean,
    onSearchAccounts: suspend (String) -> Result<List<SellerProfileEntity>>,
    onRejectBi: (deviceId: String, reason: String, onResult: (Result<Unit>) -> Unit) -> Unit,
    onRecordAudit: (actionType: String, targetLabel: String, details: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(AdminAccountFilter.ALL) }
    var refreshTrigger by remember { mutableIntStateOf(0) }
    var accounts by remember { mutableStateOf<List<SellerProfileEntity>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var busyDeviceId by remember { mutableStateOf<String?>(null) }
    var accountPendingRevoke by remember { mutableStateOf<SellerProfileEntity?>(null) }

    LaunchedEffect(searchQuery, refreshTrigger) {
        if (searchQuery.isNotBlank()) delay(280L)
        isLoading = true
        errorMessage = null
        val result = onSearchAccounts(searchQuery.trim())
        result.onSuccess { list ->
            accounts = list.sortedWith(
                compareByDescending<SellerProfileEntity> { it.isVerifiedSeller() }
                    .thenByDescending { it.isStoreAccount() }
                    .thenBy { it.name.lowercase() },
            )
        }.onFailure { err ->
            errorMessage = err.message ?: AppI18n.get("Não foi possível carregar as contas.")
        }
        isLoading = false
    }

    val offersByName = remember(products) {
        products.groupingBy { it.sellerName.trim().lowercase() }.eachCount()
    }
    val postsByAuthorId = remember(socialPosts) {
        socialPosts.filter { it.authorId.isNotBlank() }.groupingBy { it.authorId.trim() }.eachCount()
    }
    val postsByName = remember(socialPosts) {
        socialPosts.filter { it.authorId.isBlank() }.groupingBy { it.authorName.trim().lowercase() }.eachCount()
    }

    val totalCount = accounts.size
    val verifiedCount = remember(accounts) { accounts.count { it.isVerifiedSeller() } }
    val businessCount = remember(accounts) { accounts.count { it.isStoreAccount() } }
    val basicCount = remember(accounts) {
        accounts.count { !it.isVerifiedSeller() && !it.isStoreAccount() }
    }

    val filteredAccounts = remember(accounts, activeFilter) {
        when (activeFilter) {
            AdminAccountFilter.ALL -> accounts
            AdminAccountFilter.VERIFIED -> accounts.filter { it.isVerifiedSeller() }
            AdminAccountFilter.BUSINESS -> accounts.filter { it.isStoreAccount() }
            AdminAccountFilter.BASIC -> accounts.filter { !it.isVerifiedSeller() && !it.isStoreAccount() }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "accounts_header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AdminDirectoryStatPill(
                        label = tr("Total"),
                        value = "$totalCount",
                        modifier = Modifier.weight(1f),
                    )
                    AdminDirectoryStatPill(
                        label = tr("Verificadas"),
                        value = "$verifiedCount",
                        accent = Color(0xFF16A34A),
                        modifier = Modifier.weight(1f),
                    )
                    AdminDirectoryStatPill(
                        label = tr("Lojas"),
                        value = "$businessCount",
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    AdminDirectoryStatPill(
                        label = tr("Básico"),
                        value = "$basicCount",
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.testTag("admin_accounts_clear_search"),
                                ) {
                                    Icon(Icons.Outlined.Close, contentDescription = tr("Limpar"))
                                }
                            }
                        },
                        placeholder = { Text(tr("Pesquisar por nome, contacto ou província...")) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_accounts_search_input"),
                    )
                    IconButton(
                        onClick = { refreshTrigger++ },
                        enabled = !isLoading,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("admin_accounts_refresh_button"),
                    ) {
                        Icon(
                            Icons.Outlined.Refresh,
                            contentDescription = tr("Atualizar"),
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf(
                        AdminAccountFilter.ALL to tr("Todas"),
                        AdminAccountFilter.VERIFIED to tr("Verificadas"),
                        AdminAccountFilter.BUSINESS to tr("Lojas / Empresas"),
                        AdminAccountFilter.BASIC to tr("Básico"),
                    ).forEach { (filter, label) ->
                        FilterChip(
                            selected = activeFilter == filter,
                            onClick = { activeFilter = filter },
                            label = { Text(label) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("admin_accounts_filter_${filter.name.lowercase()}"),
                        )
                    }
                }

                if (!isCloudConfigured) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = tr("Modo local: apenas o perfil deste dispositivo está disponível sem ligação à nuvem."),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                errorMessage?.let { err ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = trDynamic(err),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }
        }

        if (isLoading) {
            item(key = "accounts_loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 36.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
        } else if (filteredAccounts.isEmpty()) {
            item(key = "accounts_empty") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        Icons.Outlined.ManageAccounts,
                        contentDescription = null,
                        modifier = Modifier.size(40.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = tr("Nenhuma conta encontrada."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            items(
                items = filteredAccounts,
                key = { it.deviceId.ifBlank { "${it.name}_${it.contact}" } },
            ) { seller ->
                val normName = seller.name.trim().lowercase()
                val pubCount = (offersByName[normName] ?: 0) +
                    (if (seller.deviceId.isNotBlank()) postsByAuthorId[seller.deviceId.trim()] ?: 0 else 0) +
                    (postsByName[normName] ?: 0)

                AdminAccountDirectoryCard(
                    seller = seller,
                    publicationsCount = pubCount,
                    canReviewBi = canReviewBi,
                    isBusy = busyDeviceId == seller.deviceId,
                    onCopyId = { idToCopy ->
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(ClipData.newPlainText("device_id", idToCopy))
                        Toast.makeText(context, AppI18n.get("ID copiado!"), Toast.LENGTH_SHORT).show()
                    },
                    onRequestRevokeBi = { accountPendingRevoke = seller },
                )
            }
        }
    }

    accountPendingRevoke?.let { target ->
        val defaultReason = tr("Verificação revogada pela administração.")
        var reason by remember(target.deviceId) { mutableStateOf(defaultReason) }
        val isCurrentlyVerified = target.isVerifiedSeller()
        AlertDialog(
            onDismissRequest = { accountPendingRevoke = null },
            title = {
                Text(
                    if (isCurrentlyVerified) {
                        trFormat("Revogar verificação (%s)", target.name)
                    } else {
                        trFormat("Recusar Verificação (%s)", target.name)
                    },
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = tr("Indique o motivo que será registado e comunicado ao utilizador."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text(tr("Motivo para o utilizador")) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_accounts_revoke_reason_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = reason.trim().isNotBlank(),
                    onClick = {
                        val cleanReason = reason.trim()
                        val targetId = target.deviceId
                        val targetName = target.name
                        accountPendingRevoke = null
                        busyDeviceId = targetId
                        onRejectBi(targetId, cleanReason) { res ->
                            busyDeviceId = null
                            res.onSuccess {
                                onRecordAudit(
                                    AdminAuditAction.REJECT_BI,
                                    targetName,
                                    if (isCurrentlyVerified) "Revogação BI: $cleanReason" else cleanReason,
                                )
                                Toast.makeText(
                                    context,
                                    AppI18n.get("Verificação recusada."),
                                    Toast.LENGTH_SHORT,
                                ).show()
                                scope.launch { refreshTrigger++ }
                            }.onFailure { err ->
                                Toast.makeText(
                                    context,
                                    err.message?.let { AppI18n.translateDynamic(it) }
                                        ?: AppI18n.get("Erro ao recusar verificação."),
                                    Toast.LENGTH_LONG,
                                ).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("admin_accounts_confirm_revoke_button"),
                ) {
                    Text(if (isCurrentlyVerified) tr("Revogar BI") else tr("Rejeitar"))
                }
            },
            dismissButton = {
                TextButton(onClick = { accountPendingRevoke = null }) {
                    Text(tr("Cancelar"))
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminAccountDirectoryCard(
    seller: SellerProfileEntity,
    publicationsCount: Int,
    canReviewBi: Boolean,
    isBusy: Boolean,
    onCopyId: (String) -> Unit,
    onRequestRevokeBi: () -> Unit,
) {
    val tierLabel = when (seller.resolvedUserType()) {
        SellerTier.COMPANY -> trBadge("Empresa")
        SellerTier.STORE -> trBadge("Loja")
        SellerTier.VERIFIED -> trBadge("Verificada")
        else -> tr("Básico")
    }
    val statusLabel = when {
        seller.isVerifiedSeller() -> tr("Verificada")
        seller.biStatus == BiVerificationStatus.PENDING -> tr("BI pendente")
        seller.biStatus == BiVerificationStatus.REJECTED -> tr("BI recusado")
        else -> tr("Sem verificação")
    }
    val statusColor = when {
        seller.isVerifiedSeller() -> Color(0xFF16A34A)
        seller.biStatus == BiVerificationStatus.PENDING -> MaterialTheme.colorScheme.tertiary
        seller.biStatus == BiVerificationStatus.REJECTED -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val locationText = listOf(seller.originProvince, seller.originMunicipality)
        .filter { it.isNotBlank() }
        .distinct()
        .joinToString(" • ")
    val canActOnBi = canReviewBi &&
        seller.deviceId.isNotBlank() &&
        (seller.isVerifiedSeller() || seller.biStatus == BiVerificationStatus.PENDING)

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = if (seller.isStoreAccount()) Icons.Outlined.Storefront else Icons.Outlined.Verified,
                    contentDescription = null,
                    tint = if (seller.isVerifiedSeller()) Color(0xFF16A34A) else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = seller.name.ifBlank { tr("Membro Konexão") },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = statusColor.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        text = tierLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
                if (seller.accountNumber.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            Icons.Outlined.Badge,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = seller.accountNumber,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        Icons.Outlined.Article,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = trFormat("%d publicações", publicationsCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (locationText.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        Icons.Outlined.LocationOn,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = locationText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (seller.contact.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        Icons.Outlined.Phone,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = seller.contact,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (seller.deviceId.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    val shortId = if (seller.deviceId.length > 18) {
                        "${seller.deviceId.take(10)}...${seller.deviceId.takeLast(6)}"
                    } else {
                        seller.deviceId
                    }
                    Text(
                        text = trFormat("ID: %s", shortId),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = { onCopyId(seller.deviceId) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("admin_copy_account_id_${seller.deviceId}"),
                    ) {
                        Icon(
                            Icons.Outlined.ContentCopy,
                            contentDescription = tr("Copiar ID"),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            if (canActOnBi) {
                OutlinedButton(
                    enabled = !isBusy,
                    onClick = onRequestRevokeBi,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("admin_revoke_bi_button_${seller.deviceId}"),
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                    } else {
                        Icon(Icons.Outlined.GppBad, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(if (seller.isVerifiedSeller()) tr("Revogar BI") else tr("Recusar Verificação"))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminAuditLogTab(
    logs: List<AdminAuditLogEntity>,
    modifier: Modifier = Modifier,
) {
    val currentLanguage = LocalAppLanguage.current
    var searchQuery by remember { mutableStateOf("") }
    var activeCategory by remember { mutableStateOf(AdminAuditCategory.ALL) }

    val receiptsCount = remember(logs) {
        logs.count { it.actionType == AdminAuditAction.APPROVE_RECEIPT || it.actionType == AdminAuditAction.REJECT_RECEIPT }
    }
    val biCount = remember(logs) {
        logs.count { it.actionType == AdminAuditAction.APPROVE_BI || it.actionType == AdminAuditAction.REJECT_BI }
    }
    val modCount = remember(logs) {
        logs.count {
            it.actionType == AdminAuditAction.DELETE_OFFER ||
                it.actionType == AdminAuditAction.DELETE_POST ||
                it.actionType == AdminAuditAction.RESOLVE_REPORT
        }
    }

    val filteredLogs = remember(logs, searchQuery, activeCategory) {
        val q = searchQuery.trim().lowercase()
        logs
            .filter { entry ->
                when (activeCategory) {
                    AdminAuditCategory.ALL -> true
                    AdminAuditCategory.RECEIPTS -> entry.actionType == AdminAuditAction.APPROVE_RECEIPT ||
                        entry.actionType == AdminAuditAction.REJECT_RECEIPT
                    AdminAuditCategory.BI -> entry.actionType == AdminAuditAction.APPROVE_BI ||
                        entry.actionType == AdminAuditAction.REJECT_BI
                    AdminAuditCategory.MODERATION -> entry.actionType == AdminAuditAction.DELETE_OFFER ||
                        entry.actionType == AdminAuditAction.DELETE_POST ||
                        entry.actionType == AdminAuditAction.RESOLVE_REPORT
                    AdminAuditCategory.TEAM -> entry.actionType == AdminAuditAction.SAVE_ADMIN_MEMBER ||
                        entry.actionType == AdminAuditAction.REMOVE_ADMIN_MEMBER
                    AdminAuditCategory.CONFIG -> entry.actionType == AdminAuditAction.UPDATE_PAYMENT_INFO ||
                        entry.actionType == AdminAuditAction.TOGGLE_FORCE_UPDATE
                }
            }
            .filter { entry ->
                q.isBlank() ||
                    entry.actorEmail.lowercase().contains(q) ||
                    entry.targetLabel.lowercase().contains(q) ||
                    entry.details.lowercase().contains(q) ||
                    auditActionLabel(entry.actionType, currentLanguage).lowercase().contains(q)
            }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "audit_header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AdminDirectoryStatPill(
                        label = tr("Registos"),
                        value = "${logs.size}",
                        modifier = Modifier.weight(1f),
                    )
                    AdminDirectoryStatPill(
                        label = tr("Recibos"),
                        value = "$receiptsCount",
                        accent = Color(0xFF16A34A),
                        modifier = Modifier.weight(1f),
                    )
                    AdminDirectoryStatPill(
                        label = tr("BI"),
                        value = "$biCount",
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    AdminDirectoryStatPill(
                        label = tr("Moderação"),
                        value = "$modCount",
                        accent = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f),
                    )
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.testTag("admin_audit_clear_search"),
                            ) {
                                Icon(Icons.Outlined.Close, contentDescription = tr("Limpar"))
                            }
                        }
                    },
                    placeholder = { Text(tr("Pesquisar por administrador, alvo ou ação...")) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_audit_search_input"),
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf(
                        AdminAuditCategory.ALL to tr("Todas"),
                        AdminAuditCategory.RECEIPTS to tr("Recibos"),
                        AdminAuditCategory.BI to tr("BI"),
                        AdminAuditCategory.MODERATION to tr("Moderação"),
                        AdminAuditCategory.TEAM to tr("Equipa"),
                        AdminAuditCategory.CONFIG to tr("Configuração"),
                    ).forEach { (cat, label) ->
                        FilterChip(
                            selected = activeCategory == cat,
                            onClick = { activeCategory = cat },
                            label = { Text(label) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("admin_audit_filter_${cat.name.lowercase()}"),
                        )
                    }
                }
            }
        }

        if (filteredLogs.isEmpty()) {
            item(key = "audit_empty") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        Icons.Outlined.History,
                        contentDescription = null,
                        modifier = Modifier.size(40.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = tr("Sem ações registadas para este filtro."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            items(items = filteredLogs, key = { it.id }) { entry ->
                AdminAuditLogCard(
                    entry = entry,
                    currentLanguage = currentLanguage,
                )
            }
        }
    }
}

@Composable
private fun AdminAuditLogCard(
    entry: AdminAuditLogEntity,
    currentLanguage: String,
) {
    val accent = auditActionColor(entry.actionType)
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accent.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = auditActionLabel(entry.actionType, currentLanguage),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                Text(
                    text = FormatUtils.formatRelativeTime(entry.createdAt, currentLanguage),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (entry.targetLabel.isNotBlank()) {
                Text(
                    text = trFormat("Alvo: %s", entry.targetLabel),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (entry.details.isNotBlank()) {
                Text(
                    text = trDynamic(entry.details),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${entry.actorEmail} • ${AppI18n.roleLabelDisplay(entry.actorRole, currentLanguage)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = FormatUtils.formatDate(entry.createdAt, currentLanguage),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun AdminDirectoryStatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.onSurface,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun auditActionLabel(actionType: String, language: String = AppI18n.currentLanguage): String = when (actionType) {
    AdminAuditAction.APPROVE_RECEIPT -> AppI18n.get("Recibo aprovado", language)
    AdminAuditAction.REJECT_RECEIPT -> AppI18n.get("Recibo rejeitado", language)
    AdminAuditAction.APPROVE_BI -> AppI18n.get("BI aprovado", language)
    AdminAuditAction.REJECT_BI -> AppI18n.get("BI recusado", language)
    AdminAuditAction.DELETE_OFFER -> AppI18n.get("Oferta removida", language)
    AdminAuditAction.DELETE_POST -> AppI18n.get("Publicação removida", language)
    AdminAuditAction.RESOLVE_REPORT -> AppI18n.get("Denúncia resolvida", language)
    AdminAuditAction.UPDATE_PAYMENT_INFO -> AppI18n.get("Dados bancários atualizados", language)
    AdminAuditAction.SAVE_ADMIN_MEMBER -> AppI18n.get("Membro da equipa guardado", language)
    AdminAuditAction.REMOVE_ADMIN_MEMBER -> AppI18n.get("Membro da equipa removido", language)
    AdminAuditAction.TOGGLE_FORCE_UPDATE -> AppI18n.get("Atualização obrigatória", language)
    AdminAuditAction.SEND_BROADCAST -> AppI18n.get("Comunicado enviado", language)
    else -> actionType
}

@Composable
private fun auditActionColor(actionType: String): Color = when (actionType) {
    AdminAuditAction.APPROVE_RECEIPT, AdminAuditAction.APPROVE_BI, AdminAuditAction.RESOLVE_REPORT -> Color(0xFF16A34A)
    AdminAuditAction.REJECT_RECEIPT, AdminAuditAction.REJECT_BI, AdminAuditAction.DELETE_OFFER,
    AdminAuditAction.DELETE_POST, AdminAuditAction.REMOVE_ADMIN_MEMBER -> MaterialTheme.colorScheme.error
    AdminAuditAction.SAVE_ADMIN_MEMBER, AdminAuditAction.SEND_BROADCAST -> MaterialTheme.colorScheme.primary
    else -> MaterialTheme.colorScheme.tertiary
}
