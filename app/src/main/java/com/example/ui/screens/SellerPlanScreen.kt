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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.AddCard
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.AdminConfigEntity
import com.example.data.BiVerificationStatus
import com.example.data.PaymentReceiptEntity
import com.example.data.ProductRepository
import com.example.data.ReferralStatsOutcome
import com.example.data.SellerProfileEntity
import com.example.data.DtTransferCloudResult
import com.example.data.WalletTransactionEntity
import com.example.ui.components.UnifiedWalletBody
import com.example.util.FormatUtils
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SellerPlanScreen(
    sellerProfile: SellerProfileEntity?,
    todayPublishCount: Int,
    repository: ProductRepository,
    adminConfig: AdminConfigEntity? = null,
    receipts: List<PaymentReceiptEntity> = emptyList(),
    walletTransactions: List<WalletTransactionEntity> = emptyList(),
    onSyncReceipts: () -> Unit = {},
    onCreateTempCameraImageUri: () -> Pair<File, Uri>,
    onBack: () -> Unit,
    showBackButton: Boolean = true,
    onSubmitBi: (biNumber: String, frontUri: Uri, backUri: Uri, selfieUri: Uri, onResult: (Result<Unit>) -> Unit) -> Unit,
    onUpdateBasicAvatar: ((Uri, (Result<Unit>) -> Unit) -> Unit)? = null,
    onUpdateSellerBio: ((String, (Result<Unit>) -> Unit) -> Unit)? = null,
    onSubmitWalletTopUp: ((Uri, (Result<PaymentReceiptEntity>) -> Unit) -> Unit)? = null,
    onTransferDt: ((String, Long, String, (Result<DtTransferCloudResult>) -> Unit) -> Unit)? = null,
    onFindRecipientByAccount: ((String, (Result<SellerProfileEntity?>) -> Unit) -> Unit)? = null,
    onGetReferralStats: (suspend () -> ReferralStatsOutcome)? = null,
    onLogoutSeller: (() -> Unit)? = null,
    onOpenAuth: (() -> Unit)? = null,
    biometricTxRequired: Boolean = false,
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
    var showAvatarViewer by remember { mutableStateOf(false) }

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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("A Carteira") },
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
            if (sellerProfile == null) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Badge,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(44.dp),
                            )
                            Text(
                                text = "A Carteira DT requer conta Konexão",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "Entre ou crie a sua conta para ver saldo em DT, carregar comprovativos, transferir entre contas e verificar o BI.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f),
                                textAlign = TextAlign.Center,
                            )
                            if (onOpenAuth != null) {
                                Button(
                                    onClick = onOpenAuth,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("plan_guest_login_button"),
                                ) {
                                    Text("Entrar / Criar Conta")
                                }
                            }
                        }
                    }
                }
                return@Box
            }

            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                UnifiedWalletBody(
                    profile = sellerProfile,
                    adminConfig = adminConfig,
                    receipts = receipts,
                    walletTransactions = walletTransactions,
                    biometricTxRequired = biometricTxRequired,
                    onSyncReceipts = onSyncReceipts,
                    onOpenTopUp = null,
                    onSubmitWalletTopUp = onSubmitWalletTopUp,
                    onFindRecipientByAccount = onFindRecipientByAccount,
                    onTransferDt = onTransferDt,
                    onGetReferralStats = onGetReferralStats,
                    onRequestInlineBiForm = {
                        showBiForm = true
                        Toast.makeText(context, "Preencha o formulário do BI abaixo para verificar a conta.", Toast.LENGTH_SHORT).show()
                    },
                )

                // 6. PROFILE & BI VERIFICATION CARD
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
                        val avatarFile = remember(sellerProfile?.avatarPath) {
                            sellerProfile?.avatarPath?.let { repository.resolveMediaFile(it) }?.takeIf { it.exists() }
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(96.dp)
                                .clickable(enabled = sellerProfile != null) {
                                    showAvatarViewer = true
                                },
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
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                }
                            }

                            if (showAvatarViewer && sellerProfile != null) {
                                com.example.ui.components.AvatarViewerAndPickerDialog(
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
                                    contentDescription = null,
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
                                if (sellerProfile != null && onUpdateSellerBio != null) {
                                    TextButton(onClick = {
                                        bioDraft = sellerProfile.bio
                                        showEditBioDialog = true
                                    }) {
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
                            Text(text = sellerProfile?.contact?.ifBlank { "Sem contacto" } ?: "Sem contacto", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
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
                                        onClick = { showBiForm = !showBiForm },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize(),
                                    ) {
                                        Icon(Icons.Outlined.Badge, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(if (showBiForm) "Fechar formulário BI" else "Verificar BI (+300 DT Bónus)")
                                    }
                                }
                            }
                        }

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
                                            onSubmitBi(biNumberInput, f, b, s) { result ->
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
                    OutlinedTextField(
                        value = bioDraft,
                        onValueChange = { if (it.length <= 180) bioDraft = it },
                        label = { Text("Biografia") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateSellerBio(bioDraft) { result ->
                        result.onSuccess {
                            showEditBioDialog = false
                            Toast.makeText(context, "Biografia atualizada!", Toast.LENGTH_SHORT).show()
                        }.onFailure { err ->
                            Toast.makeText(context, err.message ?: "Erro.", Toast.LENGTH_SHORT).show()
                        }
                    }
                }) {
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
