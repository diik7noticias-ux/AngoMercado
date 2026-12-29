package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.BiVerificationStatus
import com.example.data.DocumentVerificationType
import com.example.data.ProductRepository
import com.example.data.SellerProfileEntity
import com.example.data.SellerProfileExtrasStore
import com.example.data.SellerTier
import com.example.i18n.AppI18n
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.tr
import com.example.i18n.trBadge
import com.example.i18n.trFormat
import com.example.util.InputSanitizer
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import kotlinx.coroutines.launch

private val MARITAL_STATUS_OPTIONS = listOf("Solteiro", "Casado", "Namorando", "Procurando")

/**
 * Cartão de perfil unificado (mesmo design visual da Carteira), com:
 * - Foto de perfil (toque para ampliar ou trocar)
 * - Nome e selo de verificação
 * - Biografia
 * - Localização e Número (somente leitura na edição básica)
 * - Estado civil (com edição básica ou preenchimento quando em falta)
 * - Estado de verificação BI / formulário inline de verificação
 * - Ação "Editar Perfil" (edita apenas Foto, Biografia e Estado Civil; nome/número/localização exigem Edição Livre 30 dias)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileOverviewCard(
    sellerProfile: SellerProfileEntity?,
    repository: ProductRepository,
    onCreateTempCameraImageUri: () -> Pair<File, Uri>,
    onUpdateBasicAvatar: ((Uri, (Result<Unit>) -> Unit) -> Unit)? = null,
    onUpdateSellerBio: ((String, (Result<Unit>) -> Unit) -> Unit)? = null,
    onUpdateSellerMaritalStatus: ((String, (Result<Unit>) -> Unit) -> Unit)? = null,
    onSubmitBi: ((biNumber: String, frontUri: Uri, backUri: Uri, selfieUri: Uri, onResult: (Result<Unit>) -> Unit) -> Unit)? = null,
    onOpenVerifyAccount: (() -> Unit)? = null,
    expandBiFormSignal: Int = 0,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val currentLanguage = LocalAppLanguage.current

    var extrasRevision by remember { mutableIntStateOf(0) }
    val profileExtras = remember(sellerProfile?.deviceId, sellerProfile?.contact, sellerProfile?.maritalStatus, extrasRevision) {
        if (sellerProfile != null) SellerProfileExtrasStore.loadForSeller(context, sellerProfile)
        else com.example.data.SellerProfileExtras()
    }
    val effectiveMaritalStatus = profileExtras.maritalStatus.ifBlank { sellerProfile?.maritalStatus.orEmpty() }.trim()

    var showEditBasicDialog by remember { mutableStateOf(false) }
    var bioDraft by remember(sellerProfile?.bio) { mutableStateOf(sellerProfile?.bio ?: "") }
    var maritalDraft by remember(effectiveMaritalStatus) { mutableStateOf(effectiveMaritalStatus) }
    var isSavingBasic by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()

    var showBiForm by remember { mutableStateOf(false) }
    var selectedVerificationType by remember(sellerProfile?.sellerTier, sellerProfile?.accountType) {
        val initial = when {
            sellerProfile?.isCompanyAccount() == true -> DocumentVerificationType.COMPANY_DOCS
            sellerProfile?.isStoreAccount() == true -> DocumentVerificationType.STORE_NIF
            else -> DocumentVerificationType.BI_PERSONAL
        }
        mutableStateOf(initial)
    }
    var biNumberInput by remember(sellerProfile?.biNumber) { mutableStateOf(sellerProfile?.biNumber ?: "") }
    var nifInput by remember(sellerProfile?.companyNif) { mutableStateOf(sellerProfile?.companyNif ?: "") }
    val capturedDocUris = remember { mutableStateMapOf<String, Uri>() }
    var isSubmittingVerification by remember { mutableStateOf(false) }
    var showDeleteDocsConfirmDialog by remember { mutableStateOf(false) }
    var isDeletingDocs by remember { mutableStateOf(false) }

    var pendingCaptureTarget by remember { mutableStateOf<String?>(null) }
    var activeCameraPair by remember { mutableStateOf<Pair<File, Uri>?>(null) }
    var showCameraRationale by remember { mutableStateOf(false) }
    var showAvatarViewer by remember { mutableStateOf(false) }

    LaunchedEffect(expandBiFormSignal) {
        if (expandBiFormSignal > 0) {
            showBiForm = true
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val pair = activeCameraPair
        val target = pendingCaptureTarget
        if (success && pair != null && target != null) {
            when {
                target == "AVATAR" -> {
                    onUpdateBasicAvatar?.invoke(pair.second) { res ->
                        res.onSuccess {
                            Toast.makeText(context, AppI18n.get("Foto de perfil atualizada!"), Toast.LENGTH_SHORT).show()
                        }.onFailure { err ->
                            Toast.makeText(
                                context,
                                err.message?.let { AppI18n.translateDynamic(it) } ?: AppI18n.get("Erro ao atualizar foto."),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    }
                }
                target.startsWith("DOC:") -> {
                    val roleKey = target.removePrefix("DOC:")
                    capturedDocUris[roleKey] = pair.second
                }
            }
        }
        pendingCaptureTarget = null
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val target = pendingCaptureTarget
        if (granted && target != null) {
            val pair = onCreateTempCameraImageUri()
            activeCameraPair = pair
            takePictureLauncher.launch(pair.second)
        } else {
            pendingCaptureTarget = null
            Toast.makeText(context, AppI18n.get("Permissão de câmara necessária."), Toast.LENGTH_SHORT).show()
        }
    }

    fun launchCameraFor(target: String) {
        pendingCaptureTarget = target
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            val pair = onCreateTempCameraImageUri()
            activeCameraPair = pair
            takePictureLauncher.launch(pair.second)
        } else {
            showCameraRationale = true
        }
    }

    val pickAvatarLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onUpdateBasicAvatar?.invoke(uri) { res ->
                res.onSuccess {
                    Toast.makeText(context, AppI18n.get("Foto de perfil atualizada!"), Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    Toast.makeText(
                        context,
                        err.message?.let { AppI18n.translateDynamic(it) } ?: AppI18n.get("Erro ao atualizar foto."),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            }
        }
    }

    val avatarFile = remember(sellerProfile?.avatarPath) {
        sellerProfile?.avatarPath?.let { repository.resolveMediaFile(it) }?.takeIf { it.exists() }
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
            .testTag("profile_overview_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(96.dp)
                    .clickable(enabled = sellerProfile != null) {
                        showAvatarViewer = true
                    }
                    .testTag("profile_overview_avatar"),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .size(92.dp)
                        .clip(CircleShape)
                        .border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), CircleShape),
                ) {
                    if (avatarFile != null) {
                        AsyncImage(
                            model = ImageRequest.Builder(context).data(avatarFile).build(),
                            contentDescription = tr("Foto de perfil"),
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.TopCenter,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = sellerProfile?.name?.firstOrNull()?.uppercaseChar()?.toString() ?: "K",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }
                if (sellerProfile != null && onUpdateBasicAvatar != null) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(28.dp)
                            .align(Alignment.BottomEnd)
                            .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.CameraAlt,
                                contentDescription = tr("Alterar foto"),
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = sellerProfile?.name ?: tr("Conta não registada"),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    textAlign = TextAlign.Center,
                )
                if (sellerProfile?.isVerifiedSeller() == true) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = tr("Conta Verificada"),
                        tint = Color(0xFF1E88E5),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            val currentBio = sellerProfile?.bio?.trim().orEmpty()
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = currentBio.ifBlank { tr("Sem biografia definida.") },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (currentBio.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    if (sellerProfile != null && (onUpdateSellerBio != null || onUpdateBasicAvatar != null)) {
                        TextButton(
                            onClick = {
                                bioDraft = sellerProfile.bio
                                maritalDraft = effectiveMaritalStatus
                                showEditBasicDialog = true
                            },
                            modifier = Modifier.testTag("profile_overview_bio_edit_button"),
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (currentBio.isBlank()) tr("Adicionar biografia") else tr("Editar biografia"))
                        }
                    }
                }
            }

            val locationText = if (sellerProfile != null) {
                "${sellerProfile.originMunicipality}, ${sellerProfile.originProvince}"
            } else {
                "Angola"
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = locationText, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(Icons.Outlined.Phone, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = sellerProfile?.contact?.ifBlank { tr("Sem contacto") } ?: tr("Sem contacto"),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                )
            }

            // Estado Civil (mostra valor atual ou aviso clicável se ainda não foi preenchido)
            if (sellerProfile != null && sellerProfile.isPersonAccount()) {
                val currentMarital = effectiveMaritalStatus
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable {
                            bioDraft = sellerProfile.bio
                            maritalDraft = effectiveMaritalStatus
                            showEditBasicDialog = true
                        }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .testTag("profile_overview_marital_status_row"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FavoriteBorder,
                        contentDescription = null,
                        tint = if (currentMarital.isBlank()) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (currentMarital.isNotBlank()) {
                            trFormat("Estado civil: %s", tr(currentMarital))
                        } else {
                            tr("Estado civil: Não preenchido (Definir)")
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (currentMarital.isNotBlank()) FontWeight.Medium else FontWeight.SemiBold,
                        ),
                        color = if (currentMarital.isNotBlank()) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                    )
                }
            }

            val biStatus = sellerProfile?.biStatus ?: BiVerificationStatus.NONE
            val isDocumentExpired = sellerProfile != null &&
                biStatus == BiVerificationStatus.VERIFIED &&
                !sellerProfile.isDocumentValid()
            when (biStatus) {
                BiVerificationStatus.VERIFIED -> {
                    val naLabel = tr("N/D")
                    val formattedExpiry = remember(sellerProfile?.documentExpiresAt, currentLanguage, naLabel) {
                        val ts = sellerProfile?.documentExpiresAt ?: 0L
                        if (ts > 0L) {
                            SimpleDateFormat("dd/MM/yyyy", AppLanguage.localeFor(currentLanguage)).format(Date(ts))
                        } else {
                            naLabel
                        }
                    }
                    val remainingDays = sellerProfile?.documentRemainingDays() ?: 0
                    val roleBadge = trBadge(sellerProfile?.publicRoleBadge() ?: "Verificado")

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isDocumentExpired) Color(0xFFFFEBEE) else Color(0xFFE3F2FD),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = if (isDocumentExpired) Icons.Outlined.WarningAmber else Icons.Filled.Verified,
                                    contentDescription = null,
                                    tint = if (isDocumentExpired) Color(0xFFC62828) else Color(0xFF1E88E5),
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = if (isDocumentExpired) {
                                        trFormat("Validade expirada (%s)", roleBadge)
                                    } else {
                                        trFormat("Conta %s ✓", roleBadge)
                                    },
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (isDocumentExpired) Color(0xFFB71C1C) else Color(0xFF0D47A1),
                                )
                            }
                        }

                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = if (isDocumentExpired) {
                                        trFormat("Documento expirou em %s", formattedExpiry)
                                    } else {
                                        trFormat("Validade do documento: %s (%d dias)", formattedExpiry, remainingDays)
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isDocumentExpired) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                )
                                val hasStoredDocs = sellerProfile != null && (
                                    sellerProfile.biPhotoPath.isNotBlank() ||
                                        sellerProfile.biBackPhotoPath.isNotBlank() ||
                                        sellerProfile.selfiePhotoPath.isNotBlank()
                                    )
                                Text(
                                    text = if (hasStoredDocs) {
                                        tr("Documentos guardados com segurança para auditoria.")
                                    } else {
                                        tr("Ficheiros dos documentos apagados a seu pedido.")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }

                        if (isDocumentExpired) {
                            Button(
                                onClick = { showBiForm = !showBiForm },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("profile_overview_renew_docs_button"),
                            ) {
                                Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (showBiForm) tr("Fechar renovação") else tr("Renovar Documentos (Câmara)"))
                            }
                        } else if (sellerProfile?.resolvedUserType() != SellerTier.COMPANY) {
                            TextButton(
                                onClick = {
                                    selectedVerificationType = if (sellerProfile?.resolvedUserType() == SellerTier.STORE) {
                                        DocumentVerificationType.COMPANY_DOCS
                                    } else {
                                        DocumentVerificationType.STORE_NIF
                                    }
                                    showBiForm = !showBiForm
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("profile_overview_upgrade_tier_button"),
                            ) {
                                Text(
                                    if (showBiForm) tr("Fechar formulário")
                                    else tr("Alterar categoria para Loja ou Empresa"),
                                )
                            }
                        }
                    }
                }
                BiVerificationStatus.PENDING -> {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFFFFF3E0),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Outlined.Schedule, contentDescription = null, tint = Color(0xFFE65100), modifier = Modifier.size(18.dp))
                            Text(
                                text = tr("Verificação em análise"),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color(0xFFE65100),
                            )
                        }
                    }
                }
                else -> {
                    if (sellerProfile != null) {
                        Button(
                            onClick = { showBiForm = !showBiForm },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("profile_overview_verify_bi_button"),
                        ) {
                            Icon(Icons.Outlined.Badge, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (showBiForm) tr("Fechar verificação")
                                else tr("Verificar Conta (+300 DT Bónus)"),
                            )
                        }
                    }
                }
            }

            if (sellerProfile != null) {
                val hasStoredDocs = sellerProfile.biPhotoPath.isNotBlank() ||
                    sellerProfile.biBackPhotoPath.isNotBlank() ||
                    sellerProfile.selfiePhotoPath.isNotBlank()
                if (hasStoredDocs && biStatus != BiVerificationStatus.PENDING) {
                    TextButton(
                        enabled = !isDeletingDocs,
                        onClick = { showDeleteDocsConfirmDialog = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("profile_overview_delete_my_docs_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isDeletingDocs) tr("A apagar documentos...") else tr("Apagar os meus documentos"),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        bioDraft = sellerProfile.bio
                        maritalDraft = profileExtras.maritalStatus
                        showEditBasicDialog = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("profile_overview_edit_basic_button"),
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(tr("Editar Perfil"))
                }
            }

            val canOpenVerificationForm = sellerProfile != null &&
                biStatus != BiVerificationStatus.PENDING &&
                (biStatus != BiVerificationStatus.VERIFIED || isDocumentExpired || showBiForm)

            AnimatedVisibility(
                visible = canOpenVerificationForm && showBiForm,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                val isCompany = selectedVerificationType == DocumentVerificationType.COMPANY_DOCS
                val isStore = selectedVerificationType == DocumentVerificationType.STORE_NIF
                val isPersonal = selectedVerificationType == DocumentVerificationType.BI_PERSONAL
                val companyCapturedCount = com.example.data.MANDATORY_COMPANY_DOCUMENTS.count {
                    capturedDocUris.containsKey(it.roleKey)
                }
                val extraDocKeys = capturedDocUris.keys.filter { it.startsWith("extra_") }.sorted()

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Text(
                        text = tr("Escolha a designação da conta"),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilterChip(
                            selected = isPersonal,
                            onClick = {
                                if (!isSubmittingVerification) {
                                    selectedVerificationType = DocumentVerificationType.BI_PERSONAL
                                    capturedDocUris.clear()
                                }
                            },
                            enabled = !isSubmittingVerification,
                            label = { Text(tr("Verificado")) },
                            leadingIcon = { Icon(Icons.Outlined.Badge, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("verify_type_personal"),
                        )
                        FilterChip(
                            selected = isStore,
                            onClick = {
                                if (!isSubmittingVerification) {
                                    selectedVerificationType = DocumentVerificationType.STORE_NIF
                                    capturedDocUris.clear()
                                }
                            },
                            enabled = !isSubmittingVerification,
                            label = { Text(tr("Loja")) },
                            leadingIcon = { Icon(Icons.Outlined.Storefront, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("verify_type_store"),
                        )
                        FilterChip(
                            selected = isCompany,
                            onClick = {
                                if (!isSubmittingVerification) {
                                    selectedVerificationType = DocumentVerificationType.COMPANY_DOCS
                                    capturedDocUris.clear()
                                }
                            },
                            enabled = !isSubmittingVerification,
                            label = { Text(tr("Empresa")) },
                            leadingIcon = { Icon(Icons.Outlined.Business, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("verify_type_company"),
                        )
                    }

                    Text(
                        text = when (selectedVerificationType) {
                            DocumentVerificationType.STORE_NIF ->
                                tr("Loja: capture BI do proprietário (frente e verso) e selfie ao vivo diretamente com a câmara. O NIF é opcional.")
                            DocumentVerificationType.COMPANY_DOCS ->
                                trFormat(
                                    "Para Empresa, envie os 7 documentos obrigatórios (%d/7). Em falta destes documentos, registe-se como Loja.",
                                    companyCapturedCount,
                                )
                            else ->
                                tr("Verificado (pessoal): capture BI (frente e verso) e selfie ao vivo diretamente com a câmara.")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    if (isPersonal || isStore) {
                        OutlinedTextField(
                            value = biNumberInput,
                            onValueChange = { biNumberInput = it.uppercase() },
                            enabled = !isSubmittingVerification,
                            label = { Text(if (isStore) tr("Nº do BI do Proprietário") else tr("Número do Bilhete de Identidade")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("verify_bi_number_input"),
                        )
                    }

                    if (isStore || isCompany) {
                        OutlinedTextField(
                            value = nifInput,
                            onValueChange = { nifInput = it.filter { ch -> ch.isDigit() } },
                            enabled = !isSubmittingVerification,
                            label = { Text(if (isCompany) tr("NIF da Empresa") else tr("NIF (opcional)")) },
                            supportingText = {
                                Text(tr("NIF público no perfil após verificação."))
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("verify_nif_input"),
                        )
                    }

                    if (isPersonal || isStore) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            DocumentCameraCaptureButton(
                                label = tr("BI Frente"),
                                captured = capturedDocUris.containsKey("bi_front"),
                                enabled = !isSubmittingVerification,
                                onClick = { launchCameraFor("DOC:bi_front") },
                                modifier = Modifier.weight(1f).testTag("verify_cam_bi_front"),
                            )
                            DocumentCameraCaptureButton(
                                label = tr("BI Verso"),
                                captured = capturedDocUris.containsKey("bi_back"),
                                enabled = !isSubmittingVerification,
                                onClick = { launchCameraFor("DOC:bi_back") },
                                modifier = Modifier.weight(1f).testTag("verify_cam_bi_back"),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            DocumentCameraCaptureButton(
                                label = tr("Selfie Câmara"),
                                captured = capturedDocUris.containsKey("selfie"),
                                enabled = !isSubmittingVerification,
                                onClick = { launchCameraFor("DOC:selfie") },
                                modifier = Modifier.weight(1f).testTag("verify_cam_selfie"),
                            )
                            if (isStore) {
                                DocumentCameraCaptureButton(
                                    label = tr("NIF (opcional)"),
                                    captured = capturedDocUris.containsKey("nif_doc"),
                                    enabled = !isSubmittingVerification,
                                    onClick = { launchCameraFor("DOC:nif_doc") },
                                    modifier = Modifier.weight(1f).testTag("verify_cam_nif"),
                                )
                            }
                        }
                        if (isStore) {
                            if (extraDocKeys.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    extraDocKeys.forEachIndexed { idx, key ->
                                        DocumentCameraCaptureButton(
                                            label = "${tr("Documento extra")} ${idx + 1}",
                                            captured = true,
                                            enabled = !isSubmittingVerification,
                                            onClick = { launchCameraFor("DOC:$key") },
                                            modifier = Modifier.testTag("verify_cam_$key"),
                                        )
                                    }
                                }
                            }
                            if (extraDocKeys.size < 4) {
                                OutlinedButton(
                                    enabled = !isSubmittingVerification,
                                    onClick = {
                                        val nextIndex = extraDocKeys.size + 1
                                        launchCameraFor("DOC:extra_$nextIndex")
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("verify_store_add_extra_doc"),
                                ) {
                                    Text("+ ${tr("Adicionar documento")}")
                                }
                            }
                        }
                    } else {
                        com.example.data.MANDATORY_COMPANY_DOCUMENTS.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                pair.forEach { spec ->
                                    DocumentCameraCaptureButton(
                                        label = tr(spec.label),
                                        captured = capturedDocUris.containsKey(spec.roleKey),
                                        enabled = !isSubmittingVerification,
                                        onClick = { launchCameraFor("DOC:${spec.roleKey}") },
                                        modifier = Modifier.weight(1f).testTag("verify_cam_${spec.roleKey}"),
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                        if (extraDocKeys.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                extraDocKeys.forEachIndexed { idx, key ->
                                    DocumentCameraCaptureButton(
                                        label = "${tr("Documento extra")} ${idx + 1}",
                                        captured = true,
                                        enabled = !isSubmittingVerification,
                                        onClick = { launchCameraFor("DOC:$key") },
                                        modifier = Modifier.testTag("verify_cam_$key"),
                                    )
                                }
                            }
                        }
                        if (extraDocKeys.size < 5) {
                            OutlinedButton(
                                enabled = !isSubmittingVerification,
                                onClick = {
                                    val nextIndex = extraDocKeys.size + 1
                                    launchCameraFor("DOC:extra_$nextIndex")
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("verify_company_add_extra_doc"),
                            ) {
                                Text("+ ${tr("Adicionar documento")}")
                            }
                        }
                    }

                    Text(
                        text = tr("Por segurança, todos os documentos são capturados apenas via câmara. A IA faz a pré-análise e um Administrador confirma a aprovação final (os ficheiros permanecem guardados para auditoria)."),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Button(
                        enabled = !isSubmittingVerification,
                        onClick = {
                            val cleanBi = biNumberInput.trim()
                            val cleanNif = nifInput.filter { it.isDigit() }
                            val docsSnapshot = capturedDocUris.toMap()

                            when (selectedVerificationType) {
                                DocumentVerificationType.BI_PERSONAL -> {
                                    if (cleanBi.length < 6) {
                                        Toast.makeText(context, AppI18n.get("Informe um número de BI válido."), Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }
                                    if (!docsSnapshot.containsKey("bi_front") || !docsSnapshot.containsKey("bi_back") || !docsSnapshot.containsKey("selfie")) {
                                        Toast.makeText(context, AppI18n.get("Capture BI Frente, BI Verso e Selfie com a câmara."), Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }
                                }
                                DocumentVerificationType.STORE_NIF -> {
                                    if (cleanBi.length < 6) {
                                        Toast.makeText(context, AppI18n.get("Informe o nº do BI do proprietário."), Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }
                                    if (cleanNif.isNotBlank() && cleanNif.length < 8) {
                                        Toast.makeText(context, AppI18n.get("O NIF deve ter pelo menos 8 dígitos."), Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }
                                    if (!docsSnapshot.containsKey("bi_front") || !docsSnapshot.containsKey("bi_back") || !docsSnapshot.containsKey("selfie")) {
                                        Toast.makeText(context, AppI18n.get("Para Loja, capture BI (frente e verso) e Selfie do proprietário com a câmara."), Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }
                                }
                                DocumentVerificationType.COMPANY_DOCS -> {
                                    if (cleanNif.length < 8) {
                                        Toast.makeText(context, AppI18n.get("Para Empresa, informe o NIF da empresa."), Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }
                                    val presentMandatory = com.example.data.MANDATORY_COMPANY_DOC_KEYS.count { docsSnapshot.containsKey(it) }
                                    if (presentMandatory < com.example.data.MANDATORY_COMPANY_DOC_KEYS.size) {
                                        Toast.makeText(
                                            context,
                                            AppI18n.format(
                                                "Para Empresa, envie os 7 documentos obrigatórios (%d/7). Em falta destes documentos, registe-se como Loja.",
                                                presentMandatory,
                                            ),
                                            Toast.LENGTH_LONG,
                                        ).show()
                                        return@Button
                                    }
                                }
                            }

                            isSubmittingVerification = true
                            scope.launch {
                                val res = runCatching {
                                    repository.submitDocumentVerification(
                                        verificationType = selectedVerificationType,
                                        biNumber = cleanBi,
                                        companyNif = cleanNif,
                                        expectedName = sellerProfile?.name.orEmpty(),
                                        expectedBirthDate = profileExtras.birthDate,
                                        roleUris = docsSnapshot,
                                    )
                                }
                                isSubmittingVerification = false
                                res.onSuccess {
                                    capturedDocUris.clear()
                                    showBiForm = false
                                    Toast.makeText(
                                        context,
                                        AppI18n.get("Documentos enviados! A pré-análise foi feita e aguarda confirmação do Administrador."),
                                        Toast.LENGTH_LONG,
                                    ).show()
                                }.onFailure { err ->
                                    Toast.makeText(
                                        context,
                                        err.message?.let { AppI18n.translateDynamic(it) } ?: AppI18n.get("Erro ao enviar documentos."),
                                        Toast.LENGTH_LONG,
                                    ).show()
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("verify_submit_button"),
                    ) {
                        if (isSubmittingVerification) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(tr("A validar documentos..."))
                        } else {
                            Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(tr("Enviar para Verificação"))
                        }
                    }
                }
            }
        }
    }

    if (showAvatarViewer && sellerProfile != null) {
        AvatarViewerAndPickerDialog(
            displayName = sellerProfile.name,
            avatarFile = avatarFile,
            canEdit = onUpdateBasicAvatar != null,
            onPickGallery = {
                pickAvatarLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
            onTakeCameraPhoto = { launchCameraFor("AVATAR") },
            onDismiss = { showAvatarViewer = false },
        )
    }

    if (showEditBasicDialog && sellerProfile != null) {
        AlertDialog(
            onDismissRequest = { if (!isSavingBasic) showEditBasicDialog = false },
            title = { Text(tr("Editar Perfil Básico")) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Foto de Perfil
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), CircleShape)
                                .clickable(enabled = !isSavingBasic) { showAvatarViewer = true },
                        ) {
                            if (avatarFile != null) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context).data(avatarFile).build(),
                                    contentDescription = tr("Foto de perfil"),
                                    contentScale = ContentScale.Crop,
                                    alignment = Alignment.TopCenter,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = sellerProfile.name.firstOrNull()?.uppercaseChar()?.toString() ?: "K",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Foto de Perfil"),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            )
                            TextButton(
                                onClick = { showAvatarViewer = true },
                                enabled = !isSavingBasic && onUpdateBasicAvatar != null,
                                modifier = Modifier.testTag("basic_edit_photo_button"),
                            ) {
                                Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(tr("Alterar foto"))
                            }
                        }
                    }

                    // Biografia
                    OutlinedTextField(
                        value = bioDraft,
                        onValueChange = { if (it.length <= InputSanitizer.MAX_BIO) bioDraft = it },
                        enabled = !isSavingBasic,
                        label = { Text(tr("Biografia")) },
                        placeholder = { Text(tr("Conte um pouco sobre si ou sobre a sua atividade")) },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("basic_edit_bio_input"),
                    )

                    // Estado Civil
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = tr("Estado Civil"),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            MARITAL_STATUS_OPTIONS.forEach { option ->
                                val selected = maritalDraft == option
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        if (!isSavingBasic) {
                                            maritalDraft = if (selected) "" else option
                                        }
                                    },
                                    label = { Text(tr(option)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    ),
                                    modifier = Modifier.testTag("basic_edit_marital_${option.lowercase()}"),
                                )
                            }
                        }
                    }

                    // Nota explicando que nome, número e localização ficam apenas na Edição Livre
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = tr("Número e localização não podem ser editados aqui. Para alterar todos os dados (regra 30 dias), abra o cadeado no topo ou Menu > Perfil (Edição livre)."),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isSavingBasic,
                    onClick = {
                        val trimmedBio = bioDraft.trim()
                        val trimmedMarital = maritalDraft.trim()
                        val bioChanged = trimmedBio != sellerProfile.bio.trim()
                        val maritalChanged = trimmedMarital != effectiveMaritalStatus

                        fun persistExtrasAndClose() {
                            SellerProfileExtrasStore.saveForSeller(
                                context = context,
                                seller = sellerProfile,
                                extras = profileExtras.copy(maritalStatus = trimmedMarital),
                            )
                            extrasRevision++
                            isSavingBasic = false
                            showEditBasicDialog = false
                            Toast.makeText(context, AppI18n.get("Perfil atualizado!"), Toast.LENGTH_SHORT).show()
                        }

                        if (bioChanged && onUpdateSellerBio != null) {
                            isSavingBasic = true
                            onUpdateSellerBio(trimmedBio) { result ->
                                result.onSuccess {
                                    if (maritalChanged && onUpdateSellerMaritalStatus != null) {
                                        onUpdateSellerMaritalStatus(trimmedMarital) { persistExtrasAndClose() }
                                    } else {
                                        persistExtrasAndClose()
                                    }
                                }.onFailure { err ->
                                    isSavingBasic = false
                                    Toast.makeText(
                                        context,
                                        err.message?.let { AppI18n.translateDynamic(it) } ?: AppI18n.get("Erro ao guardar perfil."),
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            }
                        } else if (maritalChanged && onUpdateSellerMaritalStatus != null) {
                            isSavingBasic = true
                            onUpdateSellerMaritalStatus(trimmedMarital) {
                                persistExtrasAndClose()
                            }
                        } else {
                            persistExtrasAndClose()
                        }
                    },
                    modifier = Modifier.testTag("basic_edit_save_button"),
                ) {
                    Text(if (isSavingBasic) tr("A guardar...") else tr("Guardar"))
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isSavingBasic,
                    onClick = { showEditBasicDialog = false },
                ) {
                    Text(tr("Cancelar"))
                }
            },
        )
    }

    if (showCameraRationale) {
        AlertDialog(
            onDismissRequest = {
                showCameraRationale = false
                pendingCaptureTarget = null
            },
            title = { Text(tr("Acesso à Câmara")) },
            text = { Text(tr("Precisamos da câmara para tirar fotos.")) },
            confirmButton = {
                Button(onClick = {
                    showCameraRationale = false
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }) {
                    Text(tr("Permitir"))
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showCameraRationale = false
                    pendingCaptureTarget = null
                }) {
                    Text(tr("Cancelar"))
                }
            },
        )
    }

    if (showDeleteDocsConfirmDialog) {
        AlertDialog(
            onDismissRequest = { if (!isDeletingDocs) showDeleteDocsConfirmDialog = false },
            title = { Text(tr("Apagar os meus documentos")) },
            text = {
                Text(
                    tr("Esta ação apaga permanentemente as fotos dos seus documentos no servidor e neste dispositivo. O seu estado de verificação e a data de validade serão mantidos."),
                )
            },
            confirmButton = {
                Button(
                    enabled = !isDeletingDocs,
                    onClick = {
                        isDeletingDocs = true
                        scope.launch {
                            val res = repository.deleteMyVerificationDocuments()
                            isDeletingDocs = false
                            showDeleteDocsConfirmDialog = false
                            res.onSuccess {
                                Toast.makeText(context, AppI18n.get("Os seus documentos foram apagados com segurança."), Toast.LENGTH_SHORT).show()
                            }.onFailure { err ->
                                Toast.makeText(
                                    context,
                                    err.message?.let { AppI18n.translateDynamic(it) } ?: AppI18n.get("Erro ao apagar documentos."),
                                    Toast.LENGTH_LONG,
                                ).show()
                            }
                        }
                    },
                ) {
                    Text(if (isDeletingDocs) tr("A apagar...") else tr("Apagar"))
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isDeletingDocs,
                    onClick = { showDeleteDocsConfirmDialog = false },
                ) {
                    Text(tr("Cancelar"))
                }
            },
        )
    }
}

@Composable
private fun DocumentCameraCaptureButton(
    label: String,
    captured: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.minimumInteractiveComponentSize(),
    ) {
        Icon(
            imageVector = if (captured) Icons.Filled.CheckCircle else Icons.Outlined.CameraAlt,
            contentDescription = if (captured) trFormat("%s capturado", label) else trFormat("Capturar %s com câmara", label),
            tint = if (captured) Color(0xFF2E7D32) else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (captured) FontWeight.Bold else FontWeight.Medium,
        )
    }
}
