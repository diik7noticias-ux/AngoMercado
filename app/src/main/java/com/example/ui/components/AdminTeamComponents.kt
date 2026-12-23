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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.AdminMemberEntity
import com.example.data.AdminRoles
import com.example.i18n.AppI18n
import com.example.i18n.LocalAppLanguage
import com.example.i18n.tr
import com.example.i18n.trDynamic
import com.example.i18n.trFormat

@Composable
fun AdminTeamTab(
    members: List<AdminMemberEntity>,
    onSaveMember: (
        email: String,
        displayName: String,
        password: String?,
        role: String,
        canReviewPayments: Boolean,
        canReviewBi: Boolean,
        canModerateProducts: Boolean,
        canManagePaymentInfo: Boolean,
        canManageAdmins: Boolean,
        isActive: Boolean,
        onResult: (Result<Unit>) -> Unit,
    ) -> Unit,
    onRemoveMember: (email: String, onResult: (Result<Unit>) -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val currentLanguage = LocalAppLanguage.current
    var showMemberDialog by remember { mutableStateOf(false) }
    var editingMember by remember { mutableStateOf<AdminMemberEntity?>(null) }
    var memberToDelete by remember { mutableStateOf<AdminMemberEntity?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Group,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = tr("Equipa Administrativa & Permissões"),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    Text(
                        text = tr("Adicione outros e-mails com cargos específicos (ex.: Gestor Financeiro só para comprovativos, Verificador só para BI ou Moderador de anúncios)."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = {
                            editingMember = null
                            showMemberDialog = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("admin_add_member_button"),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(tr("Adicionar Novo E-mail / Cargo"))
                    }
                }
            }
        }

        items(members, key = { it.email }) { member ->
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = if (member.isPrimary) 1.5.dp else 1.dp,
                        color = if (member.isPrimary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        shape = MaterialTheme.shapes.large,
                    ),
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
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = if (member.isPrimary) Icons.Outlined.VerifiedUser else Icons.Outlined.Security,
                                    contentDescription = null,
                                    tint = if (member.isPrimary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = member.displayName.ifBlank { member.email },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                            Text(
                                text = member.email,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = when {
                                !member.isActive -> MaterialTheme.colorScheme.errorContainer
                                member.isPrimary -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.secondaryContainer
                            },
                        ) {
                            Text(
                                text = if (!member.isActive) tr("Suspenso") else AppI18n.roleLabelDisplay(member.role, currentLanguage),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = when {
                                    !member.isActive -> MaterialTheme.colorScheme.error
                                    member.isPrimary -> MaterialTheme.colorScheme.onPrimaryContainer
                                    else -> MaterialTheme.colorScheme.onSecondaryContainer
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }

                    val localizedPerms = buildList {
                        if (member.canReviewPayments) add(tr("Pagamentos"))
                        if (member.canReviewBi) add(tr("Verificação BI"))
                        if (member.canModerateProducts) add(tr("Moderação"))
                        if (member.canManagePaymentInfo) add(tr("IBAN/Express"))
                        if (member.canManageAdmins) add(tr("Gerir Equipa"))
                    }.ifEmpty { listOf(tr("Apenas Leitura")) }.joinToString(" • ")

                    Text(
                        text = trFormat("Permissões: %s", localizedPerms),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    if (!member.isPrimary) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            TextButton(
                                onClick = {
                                    editingMember = member
                                    showMemberDialog = true
                                },
                                modifier = Modifier.testTag("admin_edit_member_${member.email}"),
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(tr("Editar Cargo"))
                            }
                            IconButton(
                                onClick = { memberToDelete = member },
                                modifier = Modifier.testTag("admin_remove_member_${member.email}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = tr("Remover membro"),
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showMemberDialog) {
        AdminMemberEditorDialog(
            existing = editingMember,
            onDismiss = { showMemberDialog = false },
            onSave = { email, name, pass, role, pPay, pBi, pMod, pCfg, pAdm, active, onErr ->
                onSaveMember(
                    email, name, pass, role, pPay, pBi, pMod, pCfg, pAdm, active,
                ) { res ->
                    res.onSuccess {
                        showMemberDialog = false
                        Toast.makeText(context, AppI18n.get("Membro e permissões guardados!"), Toast.LENGTH_SHORT).show()
                    }.onFailure { err ->
                        onErr(err.message?.let { AppI18n.translateDynamic(it) } ?: AppI18n.get("Não foi possível guardar membro."))
                    }
                }
            },
        )
    }

    memberToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { memberToDelete = null },
            title = { Text(tr("Remover Membro da Equipa")) },
            text = { Text(trFormat("Deseja revogar imediatamente o acesso de %s ao painel administrativo?", target.email)) },
            confirmButton = {
                Button(
                    onClick = {
                        onRemoveMember(target.email) { res ->
                            res.onSuccess {
                                Toast.makeText(context, AppI18n.get("Acesso removido."), Toast.LENGTH_SHORT).show()
                            }.onFailure { err ->
                                Toast.makeText(context, err.message?.let { AppI18n.translateDynamic(it) } ?: AppI18n.get("Erro ao remover."), Toast.LENGTH_SHORT).show()
                            }
                        }
                        memberToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text(tr("Remover"))
                }
            },
            dismissButton = {
                TextButton(onClick = { memberToDelete = null }) {
                    Text(tr("Cancelar"))
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminMemberEditorDialog(
    existing: AdminMemberEntity?,
    onDismiss: () -> Unit,
    onSave: (
        email: String,
        displayName: String,
        password: String?,
        role: String,
        canReviewPayments: Boolean,
        canReviewBi: Boolean,
        canModerateProducts: Boolean,
        canManagePaymentInfo: Boolean,
        canManageAdmins: Boolean,
        isActive: Boolean,
        onError: (String) -> Unit,
    ) -> Unit,
) {
    var email by remember(existing) { mutableStateOf(existing?.email ?: "") }
    var displayName by remember(existing) { mutableStateOf(existing?.displayName ?: "") }
    var password by remember(existing) { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var role by remember(existing) { mutableStateOf(existing?.role ?: AdminRoles.FINANCE) }
    var canReviewPayments by remember(existing) { mutableStateOf(existing?.canReviewPayments ?: true) }
    var canReviewBi by remember(existing) { mutableStateOf(existing?.canReviewBi ?: false) }
    var canModerateProducts by remember(existing) { mutableStateOf(existing?.canModerateProducts ?: false) }
    var canManagePaymentInfo by remember(existing) { mutableStateOf(existing?.canManagePaymentInfo ?: false) }
    var canManageAdmins by remember(existing) { mutableStateOf(existing?.canManageAdmins ?: false) }
    var isActive by remember(existing) { mutableStateOf(existing?.isActive ?: true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun applyPreset(selectedRole: String) {
        role = selectedRole
        when (selectedRole) {
            AdminRoles.SUPER_ADMIN -> {
                canReviewPayments = true
                canReviewBi = true
                canModerateProducts = true
                canManagePaymentInfo = true
                canManageAdmins = true
            }
            AdminRoles.FINANCE -> {
                canReviewPayments = true
                canReviewBi = false
                canModerateProducts = false
                canManagePaymentInfo = true
                canManageAdmins = false
            }
            AdminRoles.VERIFIER -> {
                canReviewPayments = false
                canReviewBi = true
                canModerateProducts = false
                canManagePaymentInfo = false
                canManageAdmins = false
            }
            AdminRoles.MODERATOR -> {
                canReviewPayments = false
                canReviewBi = false
                canModerateProducts = true
                canManagePaymentInfo = false
                canManageAdmins = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existing == null) tr("Novo Membro Admin") else tr("Editar Cargo & Permissões"),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        errorMsg = null
                    },
                    enabled = existing == null,
                    label = { Text(tr("E-mail do Membro")) },
                    placeholder = { Text(tr("ex: equipa@konexao.ao")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("member_email_input"),
                )

                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text(tr("Nome Completo")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        errorMsg = null
                    },
                    label = {
                        Text(
                            if (existing == null) tr("Senha de Acesso Inicial (mín. 4 caracteres)")
                            else tr("Nova Senha (deixe vazio para manter)"),
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (showPassword) tr("Ocultar senha") else tr("Mostrar senha"),
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("member_password_input"),
                )

                Text(
                    text = tr("Cargo / Função Predefinida"),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(
                        AdminRoles.FINANCE to tr("Gestor Financeiro"),
                        AdminRoles.VERIFIER to tr("Verificador BI"),
                        AdminRoles.MODERATOR to tr("Moderador"),
                        AdminRoles.SUPER_ADMIN to tr("Admin Completo"),
                        AdminRoles.CUSTOM to tr("Personalizado"),
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = role == key,
                            onClick = { applyPreset(key) },
                            label = { Text(label) },
                        )
                    }
                }

                HorizontalDivider()

                Text(
                    text = tr("Permissões Detalhadas"),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                )

                PermissionSwitchRow(tr("Aprovar / Rejeitar Comprovativos"), canReviewPayments) {
                    canReviewPayments = it
                    role = AdminRoles.CUSTOM
                }
                PermissionSwitchRow(tr("Verificar / Recusar BI + Selfie"), canReviewBi) {
                    canReviewBi = it
                    role = AdminRoles.CUSTOM
                }
                PermissionSwitchRow(tr("Moderar / Remover Produtos"), canModerateProducts) {
                    canModerateProducts = it
                    role = AdminRoles.CUSTOM
                }
                PermissionSwitchRow(tr("Alterar IBAN e Multicaixa Express"), canManagePaymentInfo) {
                    canManagePaymentInfo = it
                    role = AdminRoles.CUSTOM
                }
                PermissionSwitchRow(tr("Gerir Equipa e Cargos"), canManageAdmins) {
                    canManageAdmins = it
                    role = AdminRoles.CUSTOM
                }
                if (existing != null) {
                    HorizontalDivider()
                    PermissionSwitchRow(tr("Conta Ativa (pode entrar no painel)"), isActive) {
                        isActive = it
                    }
                }

                if (errorMsg != null) {
                    Text(
                        text = trDynamic(errorMsg ?: ""),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanEmail = email.trim()
                    val cleanPass = password.trim()
                    when {
                        !cleanEmail.contains("@") || cleanEmail.length < 5 -> {
                            errorMsg = AppI18n.get("Digite um e-mail válido.")
                        }
                        existing == null && cleanPass.length < 4 -> {
                            errorMsg = AppI18n.get("Defina uma senha inicial (mín. 4 caracteres) para este membro entrar.")
                        }
                        existing != null && cleanPass.isNotEmpty() && cleanPass.length < 4 -> {
                            errorMsg = AppI18n.get("A nova senha deve ter pelo menos 4 caracteres.")
                        }
                        else -> {
                            onSave(
                                cleanEmail,
                                displayName,
                                cleanPass.takeIf { it.isNotEmpty() },
                                role,
                                canReviewPayments,
                                canReviewBi,
                                canModerateProducts,
                                canManagePaymentInfo,
                                canManageAdmins,
                                isActive,
                            ) { err ->
                                errorMsg = err
                            }
                        }
                    }
                },
                modifier = Modifier.testTag("member_save_button"),
            ) {
                Text(tr("Guardar"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Cancelar"))
            }
        },
    )
}

@Composable
private fun PermissionSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
