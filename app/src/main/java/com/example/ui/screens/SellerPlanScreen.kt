package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import com.example.data.ProductRepository
import com.example.data.SellerPlanType
import com.example.data.SellerProfileEntity
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SellerPlanScreen(
    sellerProfile: SellerProfileEntity?,
    todayPublishCount: Int,
    repository: ProductRepository,
    onCreateTempCameraImageUri: () -> Pair<File, Uri>,
    onBack: () -> Unit,
    showBackButton: Boolean = true,
    onSubmitBi: (biNumber: String, frontUri: Uri, backUri: Uri, selfieUri: Uri, onResult: (Result<Unit>) -> Unit) -> Unit,
    onUpdateBasicAvatar: ((Uri, (Result<Unit>) -> Unit) -> Unit)? = null,
    onUpdateSellerBio: ((String, (Result<Unit>) -> Unit) -> Unit)? = null,
    onOpenMenu: (() -> Unit)? = null,
    onLogoutSeller: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    BackHandler(enabled = showBackButton, onBack = onBack)

    var showEditBioDialog by remember { mutableStateOf(false) }
    var bioDraft by remember(sellerProfile?.bio) { mutableStateOf(sellerProfile?.bio ?: "") }
    var showBiForm by remember { mutableStateOf(false) }

    var biNumberInput by remember { mutableStateOf(sellerProfile?.biNumber ?: "") }
    var biFrontUri by remember { mutableStateOf<Uri?>(null) }
    var biBackUri by remember { mutableStateOf<Uri?>(null) }
    var selfieUri by remember { mutableStateOf<Uri?>(null) }

    var pendingCaptureTarget by remember { mutableStateOf<String?>(null) }
    var activeCameraPair by remember { mutableStateOf<Pair<File, Uri>?>(null) }
    var showCameraRationale by remember { mutableStateOf(false) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val pair = activeCameraPair
        val target = pendingCaptureTarget
        if (success && pair != null) {
            when (target) {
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Meu Perfil") },
                navigationIcon = {
                    if (showBackButton) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("plan_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Voltar",
                            )
                        }
                    }
                },
                actions = {
                    if (sellerProfile != null && onLogoutSeller != null) {
                        TextButton(
                            onClick = {
                                onLogoutSeller.invoke()
                                onBack()
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("plan_logout_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Logout,
                                contentDescription = "Sair da conta",
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Sair")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                val isActive = sellerProfile?.isPlanActive() == true
                val remainingDays = sellerProfile?.remainingDays() ?: 0
                val biStatus = sellerProfile?.biStatus ?: BiVerificationStatus.NONE

                // 1. Centered Profile Card (Foto -> Nome -> Biografia -> Localização -> Contacto -> Verificação)
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // 1.1 Foto de perfil no centro
                        val avatarFile = remember(sellerProfile?.avatarPath) {
                            sellerProfile?.avatarPath?.let { repository.resolveMediaFile(it) }?.takeIf { it.exists() }
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(96.dp)
                                .clickable(enabled = sellerProfile != null && onUpdateBasicAvatar != null) {
                                    pickAvatarLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    )
                                }
                                .testTag("profile_avatar_button"),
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
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = sellerProfile?.name?.firstOrNull()?.uppercaseChar()?.toString() ?: "V",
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
                                            contentDescription = "Alterar foto de perfil",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                }
                            }
                        }

                        // 1.2 Nome por baixo da foto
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

                        // 1.3 Biografia / Descrição da conta com opção de editar para o usuário logado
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
                                    text = currentBio.ifBlank {
                                        "Sem biografia definida. Descreva o que vende ou a sua loja para ganhar mais confiança."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (currentBio.isBlank()) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    textAlign = TextAlign.Center,
                                )
                                if (sellerProfile != null && onUpdateSellerBio != null) {
                                    TextButton(
                                        onClick = {
                                            bioDraft = sellerProfile.bio
                                            showEditBioDialog = true
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("profile_edit_bio_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (currentBio.isBlank()) "Adicionar biografia" else "Editar biografia")
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                        // 1.4 Localização por baixo
                        val locationText = if (sellerProfile != null) {
                            val origin = "${sellerProfile.originMunicipality}, ${sellerProfile.originProvince}"
                            if (sellerProfile.targetProvince.isNotBlank() &&
                                (sellerProfile.targetProvince != sellerProfile.originProvince ||
                                    sellerProfile.targetMunicipality != sellerProfile.originMunicipality)
                            ) {
                                "$origin • Atua em ${sellerProfile.targetMunicipality}, ${sellerProfile.targetProvince}"
                            } else {
                                origin
                            }
                        } else {
                            "Angola"
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = "Localização",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = locationText,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                        }

                        // 1.5 Número de contacto por baixo da localização
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Phone,
                                contentDescription = "Número de contacto",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = sellerProfile?.contact?.ifBlank { "Sem contacto" } ?: "Sem contacto",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        if (!sellerProfile?.accountNumber.isNullOrBlank()) {
                            Text(
                                text = "Conta ${sellerProfile?.accountNumber} • ${sellerProfile?.tierLabel()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (!sellerProfile?.companyNif.isNullOrBlank()) {
                            Text(
                                text = "NIF: ${sellerProfile?.companyNif}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }

                        // 1.6 Estado da verificação por baixo do contacto + botão "Verificar a conta"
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
                                        Icon(
                                            imageVector = Icons.Filled.Verified,
                                            contentDescription = null,
                                            tint = Color(0xFF1E88E5),
                                            modifier = Modifier.size(18.dp),
                                        )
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
                                        Icon(
                                            imageVector = Icons.Outlined.Schedule,
                                            contentDescription = null,
                                            tint = Color(0xFFE65100),
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = "Verificação em análise (BI ${sellerProfile?.biNumber})",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = Color(0xFFE65100),
                                        )
                                    }
                                }
                            }
                            else -> {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                ) {
                                    Text(
                                        text = if (biStatus == BiVerificationStatus.REJECTED) {
                                            "Conta não verificada (tentativa anterior recusada)"
                                        } else {
                                            "Conta não verificada"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    )
                                }
                                if (biStatus == BiVerificationStatus.REJECTED && !sellerProfile?.biRejectionReason.isNullOrBlank()) {
                                    Text(
                                        text = "Motivo: ${sellerProfile?.biRejectionReason}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                                if (sellerProfile != null) {
                                    Button(
                                        onClick = { showBiForm = !showBiForm },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .testTag("profile_verify_account_button"),
                                    ) {
                                        Icon(Icons.Outlined.Badge, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(if (showBiForm) "Fechar formulário de verificação" else "Verificar a conta")
                                    }
                                }
                            }
                        }

                        // Expandable BI Verification Flow when user taps "Verificar a conta"
                        AnimatedVisibility(
                            visible = showBiForm && biStatus != BiVerificationStatus.VERIFIED && biStatus != BiVerificationStatus.PENDING,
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
                                    placeholder = { Text("Ex: 001234567LA041") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("plan_bi_number_input"),
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = { launchCameraFor("BI_FRONT") },
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("plan_pick_bi_front_button"),
                                    ) {
                                        Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (biFrontUri == null) "BI Frente" else "Frente ✓")
                                    }
                                    OutlinedButton(
                                        onClick = { launchCameraFor("BI_BACK") },
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("plan_pick_bi_back_button"),
                                    ) {
                                        Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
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
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("plan_selfie_button"),
                                    ) {
                                        Icon(Icons.Outlined.Face, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (selfieUri == null) "Selfie Câmara" else "Selfie ✓")
                                    }
                                    Button(
                                        onClick = {
                                            val f = biFrontUri
                                            val b = biBackUri
                                            val s = selfieUri
                                            if (f == null || b == null || s == null) {
                                                Toast.makeText(
                                                    context,
                                                    "Adicione BI Frente, BI Verso e tire a Selfie na hora.",
                                                    Toast.LENGTH_SHORT,
                                                ).show()
                                                return@Button
                                            }
                                            onSubmitBi(biNumberInput, f, b, s) { result ->
                                                result.onSuccess {
                                                    biFrontUri = null
                                                    biBackUri = null
                                                    selfieUri = null
                                                    showBiForm = false
                                                    Toast.makeText(context, "BI + Selfie enviados para análise!", Toast.LENGTH_SHORT).show()
                                                }.onFailure { err ->
                                                    Toast.makeText(context, err.message ?: "Erro ao enviar BI.", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("plan_submit_bi_button"),
                                    ) {
                                        Text("Enviar BI")
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Estado do Teste Grátis / Plano Atual e Publicações de Hoje (movido da margem superior da vitrine)
                val planLabel = when (sellerProfile?.planType) {
                    SellerPlanType.MONTHLY -> "Plano Mensal"
                    SellerPlanType.WEEKLY -> "Plano Semanal"
                    SellerPlanType.DAILY -> "Plano Diário"
                    else -> "Teste Grátis (7 dias)"
                }
                val dailyLimit = sellerProfile?.dailyPublishLimit() ?: ProductRepository.BASIC_DAILY_LIMIT

                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = if (isActive) {
                                MaterialTheme.colorScheme.tertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.errorContainer
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    tint = if (isActive) {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    },
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = planLabel,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isActive) {
                                            MaterialTheme.colorScheme.onTertiaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onErrorContainer
                                        },
                                    )
                                    Text(
                                        text = if (isActive) {
                                            "Ativo • faltam $remainingDays dia${if (remainingDays == 1) "" else "s"}"
                                        } else {
                                            "Expirado • Ative um plano na Carteira"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isActive) {
                                            MaterialTheme.colorScheme.onTertiaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onErrorContainer
                                        },
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Publicações de hoje (${sellerProfile?.tierLabel() ?: "Básico"})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "$todayPublishCount / $dailyLimit",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (todayPublishCount >= dailyLimit) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                )
                            }
                            LinearProgressIndicator(
                                progress = {
                                    (todayPublishCount.toFloat() / dailyLimit.toFloat()).coerceIn(0f, 1f)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                            )
                        }
                    }
                }

                // 3. Informações chamativas na parte inferior: Planos, Benefícios e Verificação da Conta
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), MaterialTheme.shapes.large),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.primary,
                                            MaterialTheme.colorScheme.secondary,
                                        ),
                                    ),
                                )
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.WorkspacePremium,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                )
                                Column {
                                    Text(
                                        text = "Destaque a sua Loja na Konexão",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                    Text(
                                        text = "Vantagens dos Planos de Vendedor e da Verificação",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            HighlightBenefitRow(
                                icon = Icons.Outlined.WorkspacePremium,
                                title = "Planos Diário (50 DT), Semanal (150 DT) & Mensal (450 DT)",
                                description = "Mantenha os seus anúncios ativos na vitrine sem interrupções, publique diariamente e ative tudo num instante usando o saldo da sua Carteira.",
                            )
                            HighlightBenefitRow(
                                icon = Icons.Outlined.Shield,
                                title = "Conta Verificada & Conta Empresa ✓",
                                description = "Ganhe o selo azul de confiança nos seus anúncios, aumente o limite de 3 para 5 publicações/dia (Verificado) ou até 10/dia (Conta Empresa com BI) e apareça com prioridade.",
                            )
                            HighlightBenefitRow(
                                icon = Icons.Outlined.CheckCircle,
                                title = "Mais visibilidade e vendas rápidas",
                                description = "Na Carteira também pode impulsionar produtos para o topo da vitrine e gerir o seu saldo em DT (1 DT = 1 Kz).",
                            )

                            if (sellerProfile != null && onOpenMenu != null) {
                                Button(
                                    onClick = onOpenMenu,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("plan_open_menu_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.AccountBalanceWallet,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Abrir Menu e Carteira", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showEditBioDialog && sellerProfile != null && onUpdateSellerBio != null) {
        AlertDialog(
            onDismissRequest = { showEditBioDialog = false },
            title = { Text("Editar Biografia") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Fale brevemente sobre a sua loja, horários de atendimento ou tipos de produtos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = bioDraft,
                        onValueChange = { if (it.length <= 180) bioDraft = it },
                        label = { Text("Biografia / Descrição") },
                        placeholder = { Text("Ex: Loja de eletrónicos originais em Luanda. Entregas rápidas.") },
                        minLines = 3,
                        maxLines = 5,
                        supportingText = { Text("${bioDraft.length}/180 caracteres") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_bio_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateSellerBio(bioDraft) { result ->
                            result.onSuccess {
                                showEditBioDialog = false
                                Toast.makeText(context, "Biografia atualizada!", Toast.LENGTH_SHORT).show()
                            }.onFailure { err ->
                                Toast.makeText(context, err.message ?: "Erro ao guardar biografia.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    modifier = Modifier.testTag("profile_save_bio_button"),
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditBioDialog = false }) {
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
            text = { Text("Precisamos da câmara para tirar a Selfie e as fotos do BI na hora.") },
            confirmButton = {
                Button(
                    onClick = {
                        showCameraRationale = false
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    },
                ) {
                    Text("Permitir Câmara")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showCameraRationale = false
                        pendingCaptureTarget = null
                    },
                ) {
                    Text("Cancelar")
                }
            },
        )
    }
}

@Composable
private fun HighlightBenefitRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
            modifier = Modifier.size(36.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
