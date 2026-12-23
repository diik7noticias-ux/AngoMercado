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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import com.example.data.EmotionalCategory
import com.example.data.FeedType
import com.example.data.GeneratedAgentPost
import com.example.data.SeedAgentConfigEntity
import com.example.i18n.AppI18n
import com.example.i18n.tr
import com.example.i18n.trCategory
import com.example.i18n.trFormat
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SeedAgentsAdminTab(
    agents: List<SeedAgentConfigEntity>,
    onUpdateAgent: (SeedAgentConfigEntity) -> Unit,
    onTriggerAgentPost: (agentId: String, topic: String, category: String, onResult: (Result<GeneratedAgentPost>) -> Unit) -> Unit,
    aiModelTestResults: List<com.example.data.AiModelTestResult> = emptyList(),
    isTestingAiModels: Boolean = false,
    onRunAiModelsTest: () -> Unit = {},
    onPublishDueSlots: (onResult: (Result<Int>) -> Unit) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var agentToGenerate by remember { mutableStateOf<SeedAgentConfigEntity?>(null) }
    var isPublishingBatch by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Psychology,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(28.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Agentes IA de Semente (3x/dia • 24h)"),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                text = tr("Mistral, Groq, Gemini e OpenRouter via Supabase. Publicações às 08h, 13h e 19h (validade 24h)."),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        androidx.compose.material3.OutlinedButton(
                            onClick = onRunAiModelsTest,
                            enabled = !isTestingAiModels,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("test_supabase_ai_models_button"),
                        ) {
                            Text(
                                text = if (isTestingAiModels) tr("A testar...") else tr("Testar 4 IAs"),
                                maxLines = 1,
                            )
                        }
                        Button(
                            onClick = {
                                if (!isPublishingBatch) {
                                    isPublishingBatch = true
                                    onPublishDueSlots { res ->
                                        isPublishingBatch = false
                                        res.onSuccess { count ->
                                            val msg = if (count > 0) {
                                                AppI18n.format("%d publicações dos agentes geradas via Supabase!", count)
                                            } else {
                                                AppI18n.get("Todos os 7 agentes já têm os turnos atuais publicados!")
                                            }
                                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                        }.onFailure { err ->
                                            Toast.makeText(
                                                context,
                                                err.message?.let { AppI18n.translateDynamic(it) } ?: AppI18n.get("Erro ao publicar turnos via Supabase."),
                                                Toast.LENGTH_LONG,
                                            ).show()
                                        }
                                    }
                                }
                            },
                            enabled = !isPublishingBatch,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("publish_due_slots_button"),
                        ) {
                            Text(
                                text = if (isPublishingBatch) tr("A publicar...") else tr("Publicar Turnos"),
                                maxLines = 1,
                            )
                        }
                    }

                    if (aiModelTestResults.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            aiModelTestResults.forEach { res ->
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = if (res.isOnline) {
                                        androidx.compose.ui.graphics.Color(0xFF2E7D32).copy(alpha = 0.14f)
                                    } else {
                                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Text(
                                            text = "${if (res.isOnline) "✅" else "⚠️"} ${res.displayName} (${res.latencyMs}ms)",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = res.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        items(agents, key = { it.id }) { agent ->
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
                    .testTag("seed_agent_card_${agent.id}"),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = agent.fullName,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                            Text(
                                text = "${tr(agent.badge)} • ${trFormat("Feed %s", tr(agent.feedScope))}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = trFormat("%d posts • %d resp.", agent.postsCount, agent.repliesCount),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Text(
                        text = agent.biography,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                    AgentToggleRow(
                        label = tr("Agente Ativo"),
                        checked = agent.isActive,
                        onCheckedChange = { onUpdateAgent(agent.copy(isActive = it)) },
                    )
                    AgentToggleRow(
                        label = tr("Publicação Automática"),
                        checked = agent.autoPostEnabled,
                        onCheckedChange = { onUpdateAgent(agent.copy(autoPostEnabled = it)) },
                    )
                    AgentToggleRow(
                        label = tr("Resposta Automática"),
                        checked = agent.autoReplyEnabled,
                        onCheckedChange = { onUpdateAgent(agent.copy(autoReplyEnabled = it)) },
                    )

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = tr("Confiança mínima IA"),
                                style = MaterialTheme.typography.labelMedium,
                            )
                            Text(
                                text = "${(agent.confidenceThreshold * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Slider(
                            value = agent.confidenceThreshold.coerceIn(0.50f, 0.95f),
                            onValueChange = { next ->
                                onUpdateAgent(agent.copy(confidenceThreshold = next))
                            },
                            valueRange = 0.50f..0.95f,
                        )
                    }

                    Button(
                        onClick = { agentToGenerate = agent },
                        enabled = agent.isActive,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("trigger_agent_${agent.id}"),
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(tr("Gerar Publicação"))
                    }
                }
            }
        }
    }

    agentToGenerate?.let { agent ->
        var topic by remember(agent.id) { mutableStateOf("") }
        var category by remember(agent.id) {
            mutableStateOf(agent.defaultCategory.ifBlank { EmotionalCategory.DEBATE })
        }
        var isGenerating by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!isGenerating) agentToGenerate = null },
            title = { Text(trFormat("Gerar Post • %s", agent.fullName)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it },
                        label = { Text(tr("Tema ou assunto (opcional)")) },
                        placeholder = { Text(tr("Ex: Compras seguras no Kilamba")) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (agent.feedScope != FeedType.MUNDO) {
                        Text(
                            text = tr("Categoria:"),
                            style = MaterialTheme.typography.labelMedium,
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                EmotionalCategory.HUMOR,
                                EmotionalCategory.DEBATE,
                                EmotionalCategory.ALERTA,
                            ).forEach { key ->
                                FilterChip(
                                    selected = category == key,
                                    onClick = { category = key },
                                    label = { Text(trCategory(key)) },
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isGenerating,
                    onClick = {
                        isGenerating = true
                        onTriggerAgentPost(agent.id, topic, category) { res ->
                            isGenerating = false
                            res.onSuccess { generated ->
                                Toast.makeText(
                                    context,
                                    AppI18n.format("\"%s\" publicado em %s!", generated.title, AppI18n.get(generated.feedType)),
                                    Toast.LENGTH_SHORT,
                                ).show()
                                agentToGenerate = null
                            }.onFailure { err ->
                                Toast.makeText(
                                    context,
                                    err.message?.let { AppI18n.translateDynamic(it) } ?: AppI18n.get("Erro ao gerar publicação."),
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        }
                    },
                ) {
                    Text(if (isGenerating) tr("A gerar...") else tr("Publicar Agora"))
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isGenerating,
                    onClick = { agentToGenerate = null },
                ) {
                    Text(tr("Cancelar"))
                }
            },
        )
    }
}

@Composable
private fun AgentToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}
