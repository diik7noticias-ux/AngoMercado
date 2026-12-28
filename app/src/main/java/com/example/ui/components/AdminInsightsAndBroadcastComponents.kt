package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AdminAuditAction
import com.example.data.ProductRepository
import com.example.data.SearchDemandEntity
import com.example.i18n.AppI18n
import com.example.i18n.LocalAppLanguage
import com.example.i18n.tr
import com.example.i18n.trDynamic
import com.example.i18n.trFormat
import com.example.util.FormatUtils
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminInsightsAndBroadcastTab(
    demands: List<SearchDemandEntity>,
    isCloudConfigured: Boolean,
    canSendBroadcast: Boolean,
    onRefreshDemands: suspend () -> Result<List<SearchDemandEntity>>,
    onSendBroadcast: suspend (title: String, message: String, category: String) -> Result<Unit>,
    onRecordAudit: (actionType: String, targetLabel: String, details: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val currentLanguage = LocalAppLanguage.current
    val scope = rememberCoroutineScope()

    var selectedProvince by remember { mutableStateOf("Todas") }
    var isRefreshing by remember { mutableStateOf(false) }
    var refreshError by remember { mutableStateOf<String?>(null) }

    // Broadcast form state
    var broadcastTitle by remember { mutableStateOf("") }
    var broadcastMessage by remember { mutableStateOf("") }
    var broadcastCategory by remember { mutableStateOf("SYSTEM") }
    var broadcastError by remember { mutableStateOf<String?>(null) }
    var broadcastFieldError by remember { mutableStateOf<String?>(null) }
    var isSendingBroadcast by remember { mutableStateOf(false) }
    var showConfirmBroadcastDialog by remember { mutableStateOf(false) }

    val availableProvinces = remember(demands) {
        buildList {
            add("Todas")
            addAll(
                demands.map { it.province.trim() }
                    .filter { it.isNotBlank() && it != "Todas" }
                    .distinct()
                    .sorted(),
            )
        }
    }

    val filteredDemands = remember(demands, selectedProvince) {
        val base = if (selectedProvince == "Todas") {
            demands
        } else {
            demands.filter { it.province.equals(selectedProvince, ignoreCase = true) }
        }
        base.sortedWith(
            compareByDescending<SearchDemandEntity> { it.searchesCount }
                .thenByDescending { it.lastSearchedAt },
        )
    }

    val totalSearches = remember(filteredDemands) { filteredDemands.sumOf { it.searchesCount } }
    val maxSearchCount = remember(filteredDemands) { filteredDemands.maxOfOrNull { it.searchesCount }?.coerceAtLeast(1) ?: 1 }
    val uniqueProvincesCount = remember(demands) {
        demands.map { it.province.trim() }.filter { it.isNotBlank() && it != "Todas" }.distinct().size
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Comunicado Global Real (ALL_SELLERS)
        if (canSendBroadcast) {
            item(key = "broadcast_card") {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                Icons.Outlined.Campaign,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr("Comunicado Global"),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                )
                                Text(
                                    text = tr("Envia uma notificação em tempo real para todas as contas registadas."),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                                    text = tr("Ligação à nuvem necessária para enviar comunicados globais."),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            listOf(
                                "SYSTEM" to tr("Aviso do sistema"),
                                "PROMO" to tr("Novidade / Destaque"),
                                "DEMAND" to tr("Procura em alta"),
                            ).forEach { (cat, label) ->
                                FilterChip(
                                    selected = broadcastCategory == cat,
                                    onClick = { broadcastCategory = cat },
                                    label = { Text(label) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("admin_broadcast_cat_${cat.lowercase()}"),
                                )
                            }
                        }

                        OutlinedTextField(
                            value = broadcastTitle,
                            onValueChange = {
                                broadcastTitle = it.take(100)
                                broadcastError = null
                                broadcastFieldError = null
                            },
                            label = { Text(tr("Título do comunicado")) },
                            placeholder = { Text(tr("Ex: Nova funcionalidade disponível")) },
                            singleLine = true,
                            isError = broadcastFieldError == "TITLE",
                            supportingText = if (broadcastFieldError == "TITLE" && broadcastError != null) {
                                { Text(trDynamic(broadcastError ?: ""), color = MaterialTheme.colorScheme.error) }
                            } else {
                                null
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_broadcast_title_input"),
                        )

                        OutlinedTextField(
                            value = broadcastMessage,
                            onValueChange = {
                                broadcastMessage = it.take(500)
                                broadcastError = null
                                broadcastFieldError = null
                            },
                            label = { Text(tr("Mensagem")) },
                            placeholder = { Text(tr("Escreva um aviso curto e claro para todos os utilizadores...")) },
                            minLines = 2,
                            maxLines = 4,
                            isError = broadcastFieldError == "MESSAGE",
                            supportingText = if (broadcastFieldError == "MESSAGE" && broadcastError != null) {
                                { Text(trDynamic(broadcastError ?: ""), color = MaterialTheme.colorScheme.error) }
                            } else {
                                null
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_broadcast_message_input"),
                        )

                        if (broadcastFieldError == null && broadcastError != null) {
                            Text(
                                text = trDynamic(broadcastError ?: ""),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }

                        Button(
                            onClick = {
                                when {
                                    broadcastTitle.trim().length < 3 -> {
                                        broadcastFieldError = "TITLE"
                                        broadcastError = AppI18n.get("Insira um título com pelo menos 3 caracteres.")
                                    }
                                    broadcastMessage.trim().length < 5 -> {
                                        broadcastFieldError = "MESSAGE"
                                        broadcastError = AppI18n.get("Insira uma mensagem com pelo menos 5 caracteres.")
                                    }
                                    else -> {
                                        broadcastError = null
                                        broadcastFieldError = null
                                        showConfirmBroadcastDialog = true
                                    }
                                }
                            },
                            enabled = isCloudConfigured && !isSendingBroadcast,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("admin_broadcast_send_button"),
                        ) {
                            if (isSendingBroadcast) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(tr("A enviar..."))
                            } else {
                                Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(tr("Enviar Comunicado"))
                            }
                        }
                    }
                }
            }
        }

        // 2. Ranking de Procuras Reais (search_demands)
        item(key = "demands_header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        Icon(
                            Icons.Outlined.TrendingUp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = tr("Ranking de Procuras"),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    IconButton(
                        onClick = {
                            if (!isRefreshing) {
                                scope.launch {
                                    isRefreshing = true
                                    refreshError = null
                                    onRefreshDemands().onFailure { err ->
                                        refreshError = err.message ?: AppI18n.get("Não foi possível atualizar as procuras.")
                                    }
                                    isRefreshing = false
                                }
                            }
                        },
                        enabled = !isRefreshing && isCloudConfigured,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("admin_demands_refresh_button"),
                    ) {
                        if (isRefreshing) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Outlined.Refresh, contentDescription = tr("Atualizar"))
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    InsightStatPill(
                        label = tr("Termos"),
                        value = "${filteredDemands.size}",
                        modifier = Modifier.weight(1f),
                    )
                    InsightStatPill(
                        label = tr("Buscas"),
                        value = "$totalSearches",
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    InsightStatPill(
                        label = tr("Províncias"),
                        value = "$uniqueProvincesCount",
                        accent = Color(0xFF16A34A),
                        modifier = Modifier.weight(1f),
                    )
                }

                if (availableProvinces.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        availableProvinces.forEach { prov ->
                            FilterChip(
                                selected = selectedProvince == prov,
                                onClick = { selectedProvince = prov },
                                label = { Text(if (prov == "Todas") tr("Todas") else prov) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("admin_demands_prov_$prov"),
                            )
                        }
                    }
                }

                refreshError?.let { err ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = trDynamic(err),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }
            }
        }

        if (filteredDemands.isEmpty()) {
            item(key = "demands_empty") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        Icons.Outlined.Search,
                        contentDescription = null,
                        modifier = Modifier.size(36.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = tr("Ainda não há procuras registadas para este filtro."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            itemsIndexed(
                items = filteredDemands,
                key = { _, item -> item.termKey },
            ) { index, demand ->
                val ratio = (demand.searchesCount.toFloat() / maxSearchCount.toFloat()).coerceIn(0.05f, 1f)
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (index < 3) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.size(30.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${index + 1}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (index < 3) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Text(
                                text = demand.displayTerm.ifBlank { demand.termKey },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = trFormat("%d buscas", demand.searchesCount),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { ratio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp)),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val loc = listOf(demand.province, demand.municipality)
                                .filter { it.isNotBlank() && it != "Todas" && it != "Todos" }
                                .distinct()
                                .joinToString(" • ")
                                .ifBlank { tr("Todas") }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.LocationOn,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = loc,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = FormatUtils.formatRelativeTime(demand.lastSearchedAt, currentLanguage),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // 3. Regras & Preços Atuais (Leitura Real)
        item(key = "active_pricing_card") {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            Icons.Outlined.Payments,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = tr("Planos & Limites em Vigor"),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    HorizontalDivider()
                    PricingRuleRow(tr("Limite diário (Básico / Verificada)"), "${ProductRepository.BASIC_DAILY_LIMIT} / ${ProductRepository.VERIFIED_DAILY_LIMIT}")
                    PricingRuleRow(tr("Plano Diário / Semanal / Mensal"), "${ProductRepository.DAILY_PRICE_KZ} / ${ProductRepository.WEEKLY_PRICE_KZ} / ${ProductRepository.MONTHLY_PRICE_KZ} DT")
                    PricingRuleRow(tr("Destaque (12h / 1d / 3d / 7d)"), "${ProductRepository.SPONSOR_PRICE_12H_DT} / ${ProductRepository.SPONSOR_PRICE_1D_DT} / ${ProductRepository.SPONSOR_PRICE_3D_DT} / ${ProductRepository.SPONSOR_PRICE_7D_DT} DT")
                    PricingRuleRow(tr("Carregamento mínimo / Bónus BI"), "${ProductRepository.MIN_TOPUP_DT} DT / ${ProductRepository.VERIFIED_WELCOME_BONUS_DT} DT")
                }
            }
        }
    }

    if (showConfirmBroadcastDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmBroadcastDialog = false },
            title = { Text(tr("Confirmar comunicado global")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = tr("Esta mensagem será enviada para todas as contas registadas na Konexão."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = broadcastTitle.trim(),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = broadcastMessage.trim(),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val title = broadcastTitle.trim()
                        val message = broadcastMessage.trim()
                        val category = broadcastCategory
                        showConfirmBroadcastDialog = false
                        isSendingBroadcast = true
                        scope.launch {
                            onSendBroadcast(title, message, category)
                                .onSuccess {
                                    onRecordAudit(
                                        AdminAuditAction.SEND_BROADCAST,
                                        "ALL_SELLERS",
                                        "$title • $category",
                                    )
                                    broadcastTitle = ""
                                    broadcastMessage = ""
                                    broadcastError = null
                                    broadcastFieldError = null
                                    Toast.makeText(
                                        context,
                                        AppI18n.get("Comunicado enviado para todos os utilizadores!"),
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                                .onFailure { err ->
                                    broadcastError = err.message ?: AppI18n.get("Erro ao enviar comunicado.")
                                }
                            isSendingBroadcast = false
                        }
                    },
                    modifier = Modifier.testTag("admin_broadcast_confirm_send"),
                ) {
                    Text(tr("Enviar"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmBroadcastDialog = false }) {
                    Text(tr("Cancelar"))
                }
            },
        )
    }
}

@Composable
private fun InsightStatPill(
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

@Composable
private fun PricingRuleRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
