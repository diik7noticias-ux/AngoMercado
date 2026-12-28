package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import com.example.data.FeedType
import com.example.data.FeedbackKind
import com.example.data.FeedbackReportEntity
import com.example.data.ProductEntity
import com.example.data.SocialFeedPostEntity
import com.example.i18n.AppI18n
import com.example.i18n.LocalAppLanguage
import com.example.i18n.tr
import com.example.i18n.trDynamic
import com.example.i18n.trFormat
import com.example.util.FormatUtils
import com.example.util.PublishAttachmentCodec

private enum class ReportStatusFilter { OPEN, RESOLVED, ALL }
private enum class ReportKindFilter { ALL, REPORT, SUGGESTION }
enum class AdminPublicationTypeFilter { ALL, OFFER, POST, NEWS }

sealed interface AdminModerationItem {
    val id: String
    val createdAt: Long
    val title: String
    val preview: String
    val authorName: String

    data class Offer(val product: ProductEntity) : AdminModerationItem {
        override val id: String get() = "offer_${product.id}"
        override val createdAt: Long get() = product.createdAt
        override val title: String get() = product.title
        override val preview: String get() = product.description
        override val authorName: String get() = product.sellerName
    }

    data class Social(val post: SocialFeedPostEntity) : AdminModerationItem {
        override val id: String get() = "social_${post.id}"
        override val createdAt: Long get() = post.createdAt
        override val title: String get() = post.title
        override val preview: String get() = post.description
        override val authorName: String get() = post.authorName
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminFeedbackReportsTab(
    reports: List<FeedbackReportEntity>,
    products: List<ProductEntity>,
    socialPosts: List<SocialFeedPostEntity>,
    canModerateContent: Boolean,
    onResolveReport: (String) -> Unit,
    onDeleteProduct: (ProductEntity) -> Unit,
    onDeleteSocialPost: (SocialFeedPostEntity) -> Unit,
    onOpenProduct: (String) -> Unit,
    onOpenSocialPost: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val currentLanguage = LocalAppLanguage.current

    var statusFilter by remember { mutableStateOf(ReportStatusFilter.OPEN) }
    var kindFilter by remember { mutableStateOf(ReportKindFilter.ALL) }
    var pendingDeleteTarget by remember { mutableStateOf<Pair<FeedbackReportEntity, AdminModerationItem>?>(null) }

    val productsById = remember(products) { products.associateBy { it.id } }
    val socialById = remember(socialPosts) { socialPosts.associateBy { it.id } }

    val openCount = remember(reports) { reports.count { it.status.equals("OPEN", ignoreCase = true) } }
    val resolvedCount = remember(reports) { reports.count { it.status.equals("RESOLVED", ignoreCase = true) } }
    val totalReportsCount = remember(reports) { reports.count { it.kind == FeedbackKind.REPORT } }
    val totalSuggestionsCount = remember(reports) { reports.count { it.kind == FeedbackKind.SUGGESTION } }

    val filteredReports = remember(reports, statusFilter, kindFilter) {
        reports
            .filter { item ->
                when (statusFilter) {
                    ReportStatusFilter.OPEN -> item.status.equals("OPEN", ignoreCase = true)
                    ReportStatusFilter.RESOLVED -> item.status.equals("RESOLVED", ignoreCase = true)
                    ReportStatusFilter.ALL -> true
                }
            }
            .filter { item ->
                when (kindFilter) {
                    ReportKindFilter.ALL -> true
                    ReportKindFilter.REPORT -> item.kind == FeedbackKind.REPORT
                    ReportKindFilter.SUGGESTION -> item.kind == FeedbackKind.SUGGESTION
                }
            }
            .sortedByDescending { it.createdAt }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("admin_reports_tab_list"),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AdminMiniStatPill(
                    label = tr("Abertas"),
                    value = "$openCount",
                    highlighted = openCount > 0,
                    modifier = Modifier.weight(1f),
                )
                AdminMiniStatPill(
                    label = tr("Resolvidas"),
                    value = "$resolvedCount",
                    highlighted = false,
                    modifier = Modifier.weight(1f),
                )
                AdminMiniStatPill(
                    label = tr("Denúncias"),
                    value = "$totalReportsCount",
                    highlighted = false,
                    modifier = Modifier.weight(1f),
                )
                AdminMiniStatPill(
                    label = tr("Sugestões"),
                    value = "$totalSuggestionsCount",
                    highlighted = false,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                FilterChip(
                    selected = statusFilter == ReportStatusFilter.OPEN,
                    onClick = { statusFilter = ReportStatusFilter.OPEN },
                    label = { Text(tr("Abertas")) },
                    modifier = Modifier.testTag("admin_reports_filter_open"),
                )
                FilterChip(
                    selected = statusFilter == ReportStatusFilter.RESOLVED,
                    onClick = { statusFilter = ReportStatusFilter.RESOLVED },
                    label = { Text(tr("Resolvidas")) },
                    modifier = Modifier.testTag("admin_reports_filter_resolved"),
                )
                FilterChip(
                    selected = statusFilter == ReportStatusFilter.ALL,
                    onClick = { statusFilter = ReportStatusFilter.ALL },
                    label = { Text(tr("Todas")) },
                    modifier = Modifier.testTag("admin_reports_filter_all"),
                )
            }
        }

        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                FilterChip(
                    selected = kindFilter == ReportKindFilter.ALL,
                    onClick = { kindFilter = ReportKindFilter.ALL },
                    label = { Text(tr("Todos")) },
                    modifier = Modifier.testTag("admin_reports_kind_all"),
                )
                FilterChip(
                    selected = kindFilter == ReportKindFilter.REPORT,
                    onClick = { kindFilter = ReportKindFilter.REPORT },
                    label = { Text(tr("Denúncias")) },
                    modifier = Modifier.testTag("admin_reports_kind_report"),
                )
                FilterChip(
                    selected = kindFilter == ReportKindFilter.SUGGESTION,
                    onClick = { kindFilter = ReportKindFilter.SUGGESTION },
                    label = { Text(tr("Sugestões")) },
                    modifier = Modifier.testTag("admin_reports_kind_suggestion"),
                )
            }
        }

        if (filteredReports.isEmpty()) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = tr("Sem denúncias ou sugestões para este filtro."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp),
                    )
                }
            }
        } else {
            items(filteredReports, key = { it.id }) { item ->
                val isReport = item.kind == FeedbackKind.REPORT
                val isResolved = item.status.equals("RESOLVED", ignoreCase = true)
                val targetItem: AdminModerationItem? = remember(item.targetId, productsById, socialById) {
                    val tid = item.targetId.trim()
                    if (tid.isBlank()) {
                        null
                    } else {
                        productsById[tid]?.let { AdminModerationItem.Offer(it) }
                            ?: socialById[tid]?.let { AdminModerationItem.Social(it) }
                    }
                }

                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
                        .testTag("admin_report_card_${item.id}"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isReport) {
                                        MaterialTheme.colorScheme.errorContainer
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer
                                    },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = if (isReport) Icons.Outlined.Flag else Icons.Outlined.Lightbulb,
                                            contentDescription = null,
                                            tint = if (isReport) {
                                                MaterialTheme.colorScheme.onErrorContainer
                                            } else {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            },
                                            modifier = Modifier.size(13.dp),
                                        )
                                        Text(
                                            text = if (isReport) tr("Denúncia") else tr("Sugestão"),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (isReport) {
                                                MaterialTheme.colorScheme.onErrorContainer
                                            } else {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            },
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isResolved) {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    },
                                ) {
                                    Text(
                                        text = if (isResolved) tr("Resolvida") else tr("Aberta"),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isResolved) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        },
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                            Text(
                                text = FormatUtils.formatRelativeTime(item.createdAt, currentLanguage),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        Text(
                            text = tr(item.reason),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (item.details.isNotBlank()) {
                            Text(
                                text = item.details,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (item.targetAuthor.isNotBlank() || item.targetId.isNotBlank()) {
                            val targetLabel = item.targetAuthor.ifBlank { item.targetId }
                            Text(
                                text = trFormat("Alvo: %s", targetLabel),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        val reporterDisplay = buildString {
                            append(item.reporterName.ifBlank { tr("Utilizador") })
                            if (item.reporterContact.isNotBlank()) {
                                append(" • ").append(item.reporterContact)
                            }
                        }
                        Text(
                            text = trFormat("Enviado por: %s", reporterDisplay),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (targetItem != null) {
                                OutlinedButton(
                                    onClick = {
                                        when (targetItem) {
                                            is AdminModerationItem.Offer -> onOpenProduct(targetItem.product.id)
                                            is AdminModerationItem.Social -> onOpenSocialPost(targetItem.post.id)
                                        }
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("admin_report_open_${item.id}"),
                                ) {
                                    Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(tr("Ver conteúdo"))
                                }
                                if (canModerateContent) {
                                    OutlinedButton(
                                        onClick = { pendingDeleteTarget = item to targetItem },
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = MaterialTheme.colorScheme.error,
                                        ),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("admin_report_delete_target_${item.id}"),
                                    ) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(tr("Eliminar publicação"))
                                    }
                                }
                            }
                            if (!isResolved) {
                                Button(
                                    onClick = {
                                        onResolveReport(item.id)
                                        Toast.makeText(
                                            context,
                                            if (isReport) {
                                                AppI18n.get("Denúncia marcada como resolvida.")
                                            } else {
                                                AppI18n.get("Registo marcado como resolvido.")
                                            },
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("admin_report_resolve_${item.id}"),
                                ) {
                                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(tr("Marcar resolvida"))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDeleteTarget?.let { (report, target) ->
        AlertDialog(
            onDismissRequest = { pendingDeleteTarget = null },
            title = { Text(tr("Eliminar esta publicação?")) },
            text = {
                Text(
                    target.title.ifBlank { trDynamic(PublishAttachmentCodec.friendlyPreviewText(target.preview)).take(80) },
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        when (target) {
                            is AdminModerationItem.Offer -> onDeleteProduct(target.product)
                            is AdminModerationItem.Social -> onDeleteSocialPost(target.post)
                        }
                        if (!report.status.equals("RESOLVED", ignoreCase = true)) {
                            onResolveReport(report.id)
                        }
                        pendingDeleteTarget = null
                        Toast.makeText(context, AppI18n.get("Publicação removida pelo admin."), Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("admin_report_confirm_delete"),
                ) {
                    Text(tr("Remover"))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteTarget = null }) {
                    Text(tr("Cancelar"))
                }
            },
        )
    }
}

@Composable
private fun AdminMiniStatPill(
    label: String,
    value: String,
    highlighted: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (highlighted) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        },
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = if (highlighted) {
                    MaterialTheme.colorScheme.onErrorContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlighted) {
                    MaterialTheme.colorScheme.onErrorContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.adminUnifiedPublicationsModerationItems(
    items: List<AdminModerationItem>,
    totalCount: Int,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    typeFilter: AdminPublicationTypeFilter,
    onTypeFilterChange: (AdminPublicationTypeFilter) -> Unit,
    currentLanguage: String,
    onOpenProduct: (String) -> Unit,
    onOpenSocialPost: (String) -> Unit,
    onRequestDelete: (AdminModerationItem) -> Unit,
) {
    item(key = "admin_mod_header") {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = trFormat("Moderação de Publicações (%d)", totalCount),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                singleLine = true,
                placeholder = { Text(tr("Pesquisar por título, autor ou tema...")) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Outlined.Close, contentDescription = tr("Limpar"))
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_mod_search_input"),
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                FilterChip(
                    selected = typeFilter == AdminPublicationTypeFilter.ALL,
                    onClick = { onTypeFilterChange(AdminPublicationTypeFilter.ALL) },
                    label = { Text(tr("Todas")) },
                    modifier = Modifier.testTag("admin_mod_filter_all"),
                )
                FilterChip(
                    selected = typeFilter == AdminPublicationTypeFilter.OFFER,
                    onClick = { onTypeFilterChange(AdminPublicationTypeFilter.OFFER) },
                    label = { Text(tr("Ofertas")) },
                    modifier = Modifier.testTag("admin_mod_filter_offer"),
                )
                FilterChip(
                    selected = typeFilter == AdminPublicationTypeFilter.POST,
                    onClick = { onTypeFilterChange(AdminPublicationTypeFilter.POST) },
                    label = { Text(tr("Publicações")) },
                    modifier = Modifier.testTag("admin_mod_filter_post"),
                )
                FilterChip(
                    selected = typeFilter == AdminPublicationTypeFilter.NEWS,
                    onClick = { onTypeFilterChange(AdminPublicationTypeFilter.NEWS) },
                    label = { Text(tr("Notícias")) },
                    modifier = Modifier.testTag("admin_mod_filter_news"),
                )
            }
        }
    }

    if (items.isEmpty()) {
        item(key = "admin_mod_empty") {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = tr("Nenhuma publicação encontrada."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp),
                )
            }
        }
    } else {
        items(items, key = { it.id }) { modItem ->
            val typeLabel = when (modItem) {
                is AdminModerationItem.Offer -> tr("Oferta")
                is AdminModerationItem.Social -> {
                    if (modItem.post.feedType == FeedType.MUNDO) tr("Notícia") else tr("Publicação")
                }
            }
            val friendlyPreview = trDynamic(PublishAttachmentCodec.friendlyPreviewText(modItem.preview))
            val displayTitle = modItem.title.ifBlank { friendlyPreview.take(55) }
            val metaLine = when (modItem) {
                is AdminModerationItem.Offer -> {
                    "${modItem.product.sellerName} • ${FormatUtils.formatPrice(modItem.product.priceKwanza, modItem.product.priceOnRequest, modItem.product.isNegotiable)}"
                }
                is AdminModerationItem.Social -> {
                    "${modItem.post.authorName} • ${FormatUtils.formatRelativeTime(modItem.post.createdAt, currentLanguage)}"
                }
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
                    .testTag("admin_mod_item_${modItem.id}"),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = typeLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                        Text(
                            text = displayTitle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = metaLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = {
                            when (modItem) {
                                is AdminModerationItem.Offer -> onOpenProduct(modItem.product.id)
                                is AdminModerationItem.Social -> onOpenSocialPost(modItem.post.id)
                            }
                        },
                        modifier = Modifier.testTag("admin_mod_open_${modItem.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.OpenInNew,
                            contentDescription = tr("Abrir"),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    IconButton(
                        onClick = { onRequestDelete(modItem) },
                        modifier = Modifier.testTag("admin_mod_delete_${modItem.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = tr("Remover"),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }
}
