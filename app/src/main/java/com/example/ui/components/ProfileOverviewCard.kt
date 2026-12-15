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
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.BiVerificationStatus
import com.example.data.ProductRepository
import com.example.data.SellerProfileEntity
import com.example.data.SellerProfileExtrasStore
import com.example.util.InputSanitizer
import java.io.File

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

    var showBiForm by remember { mutableStateOf(false) }
    var biNumberInput by remember(sellerProfile?.biNumber) { mutableStateOf(sellerProfile?.biNumber ?: "") }
    var biFrontUri by remember { mutableStateOf<Uri?>(null) }
    var biBackUri by remember { mutableStateOf<Uri?>(null) }
    var selfieUri by remember { mutableStateOf<Uri?>(null) }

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
        if (success && pair != null) {
            when (target) {
                "AVATAR" -> {
                    onUpdateBasicAvatar?.invoke(pair.second) { res ->
                        res.onSuccess {
                            Toast.makeText(context, "Foto de perfil atualizada!", Toast.LENGTH_SHORT).show()
                        }.onFailure { err ->
                            Toast.makeText(context, err.message ?: "Erro ao atualizar foto.", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                "BI_FRONT" -> biFrontUri = pair.second
                "BI_BACK" -> biBackUri = pair.second
                "SELFIE" -> selfieUri = pair.second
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
            Toast.makeText(context, "Permissão de câmara necessária.", Toast.LENGTH_SHORT).show()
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
                    Toast.makeText(context, "Foto de perfil atualizada!", Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    Toast.makeText(context, err.message ?: "Erro ao atualizar foto.", Toast.LENGTH_SHORT).show()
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
                            contentDescription = "Foto de perfil",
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
                                contentDescription = "Alterar foto",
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
                    text = sellerProfile?.name ?: "Conta não registada",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    textAlign = TextAlign.Center,
                )
                if (sellerProfile?.isVerifiedSeller() == true) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = "Conta Verificada",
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
                        text = currentBio.ifBlank { "Sem biografia definida." },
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
                            Text(if (currentBio.isBlank()) "Adicionar biografia" else "Editar biografia")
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
                    text = sellerProfile?.contact?.ifBlank { "Sem contacto" } ?: "Sem contacto",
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
                            "Estado civil: $currentMarital"
                        } else {
                            "Estado civil: Não preenchido (Definir)"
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
            when (biStatus) {
                BiVerificationStatus.VERIFIED -> {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFFE3F2FD),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Filled.Verified, contentDescription = null, tint = Color(0xFF1E88E5), modifier = Modifier.size(18.dp))
                            Text(
                                text = "Conta Verificada ✓",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF0D47A1),
                            )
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
                                text = "Verificação em análise",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color(0xFFE65100),
                            )
                        }
                    }
                }
                else -> {
                    if (sellerProfile != null) {
                        Button(
                            onClick = {
                                if (onSubmitBi != null) {
                                    showBiForm = !showBiForm
                                } else {
                                    onOpenVerifyAccount?.invoke()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("profile_overview_verify_bi_button"),
                        ) {
                            Icon(Icons.Outlined.Badge, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (onSubmitBi != null && showBiForm) "Fechar formulário BI"
                                else "Verificar Conta (+300 DT Bónus)",
                            )
                        }
                    }
                }
            }

            if (sellerProfile != null) {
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
                    Text("Editar Perfil")
                }
            }

            AnimatedVisibility(
                visible = onSubmitBi != null && showBiForm && biStatus != BiVerificationStatus.VERIFIED && biStatus != BiVerificationStatus.PENDING,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = "Envie o BI (frente e verso) e uma Selfie na câmara ao vivo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = biNumberInput,
                        onValueChange = { biNumberInput = it.uppercase() },
                        label = { Text("Número do Bilhete de Identidade") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { launchCameraFor("BI_FRONT") },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                        ) {
                            Text(if (biFrontUri == null) "BI Frente" else "Frente ✓")
                        }
                        OutlinedButton(
                            onClick = { launchCameraFor("BI_BACK") },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                        ) {
                            Text(if (biBackUri == null) "BI Verso" else "Verso ✓")
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(
                            onClick = { launchCameraFor("SELFIE") },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                        ) {
                            Text(if (selfieUri == null) "Selfie Câmara" else "Selfie ✓")
                        }
                        Button(
                            onClick = {
                                val f = biFrontUri
                                val b = biBackUri
                                val s = selfieUri
                                if (f == null || b == null || s == null) {
                                    Toast.makeText(context, "Adicione BI Frente, BI Verso e Selfie.", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                onSubmitBi?.invoke(biNumberInput, f, b, s) { result ->
                                    result.onSuccess {
                                        biFrontUri = null
                                        biBackUri = null
                                        selfieUri = null
                                        showBiForm = false
                                        Toast.makeText(context, "BI + Selfie enviados!", Toast.LENGTH_SHORT).show()
                                    }.onFailure { err ->
                                        Toast.makeText(context, err.message ?: "Erro ao enviar BI.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Text("Enviar BI")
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
            title = { Text("Editar Perfil Básico") },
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
                                    contentDescription = "Foto de perfil",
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
                                text = "Foto de Perfil",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            )
                            TextButton(
                                onClick = { showAvatarViewer = true },
                                enabled = !isSavingBasic && onUpdateBasicAvatar != null,
                                modifier = Modifier.testTag("basic_edit_photo_button"),
                            ) {
                                Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Alterar foto")
                            }
                        }
                    }

                    // Biografia
                    OutlinedTextField(
                        value = bioDraft,
                        onValueChange = { if (it.length <= InputSanitizer.MAX_BIO) bioDraft = it },
                        enabled = !isSavingBasic,
                        label = { Text("Biografia") },
                        placeholder = { Text("Conte um pouco sobre si ou sobre a sua atividade") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("basic_edit_bio_input"),
                    )

                    // Estado Civil
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Estado Civil",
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
                                    label = { Text(option) },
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
                                text = "Número e localização não podem ser editados aqui. Para alterar todos os dados (regra 30 dias), abra o cadeado no topo ou Menu > Perfil (Edição livre).",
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
                            Toast.makeText(context, "Perfil atualizado!", Toast.LENGTH_SHORT).show()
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
                                    Toast.makeText(context, err.message ?: "Erro ao guardar perfil.", Toast.LENGTH_SHORT).show()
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
                    Text(if (isSavingBasic) "A guardar..." else "Guardar")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isSavingBasic,
                    onClick = { showEditBasicDialog = false },
                ) {
                    Text("Cancelar")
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
            title = { Text("Acesso à Câmara") },
            text = { Text("Precisamos da câmara para tirar fotos.") },
            confirmButton = {
                Button(onClick = {
                    showCameraRationale = false
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }) {
                    Text("Permitir")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showCameraRationale = false
                    pendingCaptureTarget = null
                }) {
                    Text("Cancelar")
                }
            },
        )
    }
}
