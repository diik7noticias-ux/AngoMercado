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
import com.example.util.BiometricAuthHelper
import com.example.util.FormatUtils
import com.example.util.ShareHelper
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SellerPlanScreen(
    sellerProfile: SellerProfileEntity?,
    todayPublishCount: Int,
    repository: ProductRepository,
    adminConfig: AdminConfigEntity? = null,
    receipts: List<PaymentReceiptEntity> = emptyList(),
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
    biometricTxRequired: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    BackHandler(enabled = showBackButton, onBack = onBack)

    var isBalanceUnlocked by remember(biometricTxRequired) { mutableStateOf(!biometricTxRequired) }

    fun autenticarBiometria(
        title: String = "Autenticação Biométrica",
        subtitle: String = "Confirme a sua identidade para continuar",
        onSuccess: () -> Unit,
    ) {
        BiometricAuthHelper.autenticarBiometria(
            context = context,
            title = title,
            subtitle = subtitle,
            onSuccess = onSuccess,
            onError = { errMsg ->
                Toast.makeText(context, errMsg, Toast.LENGTH_LONG).show()
            },
        )
    }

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

    // Transfer State
    var recipientAccountInput by remember { mutableStateOf("") }
    var checkedRecipient by remember { mutableStateOf<SellerProfileEntity?>(null) }
    var recipientLookupMessage by remember { mutableStateOf<String?>(null) }
    var transferAmountInput by remember { mutableStateOf("") }
    var transferNoteInput by remember { mutableStateOf("") }
    var isLookingUpRecipient by remember { mutableStateOf(false) }
    var isTransferring by remember { mutableStateOf(false) }

    // Top-up Receipt State
    var receiptUri by remember { mutableStateOf<Uri?>(null) }
    var isSubmittingTopUp by remember { mutableStateOf(false) }

    val displayAccount = sellerProfile?.accountNumber?.ifBlank { sellerProfile.deviceId } ?: "AM-000000"
    val isVerified = sellerProfile?.isVerifiedSeller() == true

    var referralStats by remember(sellerProfile?.deviceId) {
        mutableStateOf(ReferralStatsOutcome(ok = false, referredBy = sellerProfile?.referredBy.orEmpty()))
    }

    LaunchedEffect(sellerProfile?.deviceId, onGetReferralStats) {
        if (onGetReferralStats != null && sellerProfile != null) {
            referralStats = onGetReferralStats()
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

    val pickReceiptLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            receiptUri = uri
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Carteira & Patrocínios (DT)") },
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
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                val isStoreAccount = sellerProfile?.isStoreAccount() == true
                val canTopUpAndTransfer = isVerified && isStoreAccount

                // 1. WALLET BALANCE & ACCOUNT CARD
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Saldo da Carteira (1 DT = 1 Kz)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                        )
                        if (!biometricTxRequired || isBalanceUnlocked) {
                            Text(
                                text = FormatUtils.formatDt(sellerProfile?.walletBalanceKz ?: 0L),
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "••••• DT",
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                OutlinedButton(
                                    onClick = {
                                        autenticarBiometria(
                                            title = "Ver Saldo da Carteira",
                                            subtitle = "Autentique-se para revelar o saldo em DT",
                                        ) {
                                            isBalanceUnlocked = true
                                        }
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("plan_unlock_balance_button"),
                                ) {
                                    Icon(Icons.Outlined.Fingerprint, contentDescription = "Desbloquear saldo", modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Ver Saldo")
                                }
                            }
                        }

                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Nº de Conta / Registo Pessoal",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = displayAccount,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        clipboardManager.setText(AnnotatedString(displayAccount))
                                        Toast.makeText(context, "Nº de conta copiado: $displayAccount", Toast.LENGTH_SHORT).show()
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("wallet_copy_account_button"),
                                ) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Copiar", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }

                        if (canTopUpAndTransfer) {
                            Text(
                                text = "Loja Oficial Verificada ✓ • Saldo disponível para Patrocínios e Transferências P2P.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f),
                            )
                        } else if (!isStoreAccount) {
                            Text(
                                text = "Conta Pessoa (Membro): pode ver o saldo, copiar o Nº de Conta, convidar amigos (+100 DT) e impulsionar publicações. Carregamentos por comprovativo e transferências P2P são exclusivos para Lojas ou Empresas verificadas.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f),
                            )
                        } else {
                            Text(
                                text = "Apenas Lojas/Empresas com BI verificado podem carregar a carteira com comprovativo ou transferir DT. Verifique o seu BI abaixo para desbloquear.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f),
                            )
                        }
                    }
                }

                // 2. TOP UP WALLET (Verified Store accounts only)
                if (canTopUpAndTransfer) {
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Outlined.AddCard, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = "Carregar Carteira (DT)",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                )
                            }

                            val expressVal = adminConfig?.paymentExpressPhone ?: "923 000 000"
                            val ibanVal = adminConfig?.paymentIban ?: "AO06 0000 0000 0000 0000 0000 0"
                            val beneficiaryVal = adminConfig?.paymentBeneficiary ?: "Konexão Administração"

                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = "Dados para Transferência Bancária / Express:",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    )
                                    Text(text = "Titular: $beneficiaryVal", style = MaterialTheme.typography.bodySmall)
                                    Text(text = "Nº Express: $expressVal", style = MaterialTheme.typography.bodySmall)
                                    Text(text = "IBAN: $ibanVal", style = MaterialTheme.typography.bodySmall)
                                }
                            }

                            if (receiptUri != null) {
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = "Comprovativo selecionado ✓",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        )
                                        TextButton(onClick = { receiptUri = null }) {
                                            Text("Remover")
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        pickReceiptLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize(),
                                ) {
                                    Text(if (receiptUri == null) "Escolher Comprovativo" else "Alterar Imagem")
                                }

                                Button(
                                    onClick = {
                                        val uri = receiptUri
                                        if (uri == null) {
                                            Toast.makeText(context, "Selecione a imagem do comprovativo.", Toast.LENGTH_SHORT).show()
                                            return@Button
                                        }
                                        if (onSubmitWalletTopUp == null) {
                                            Toast.makeText(context, "Função de carregamento indisponível.", Toast.LENGTH_SHORT).show()
                                            return@Button
                                        }
                                        isSubmittingTopUp = true
                                        onSubmitWalletTopUp(uri) { res ->
                                            isSubmittingTopUp = false
                                            res.onSuccess {
                                                receiptUri = null
                                                Toast.makeText(context, "Comprovativo enviado para análise!", Toast.LENGTH_LONG).show()
                                            }.onFailure { err ->
                                                Toast.makeText(context, err.message ?: "Erro ao enviar.", Toast.LENGTH_LONG).show()
                                            }
                                        }
                                    },
                                    enabled = receiptUri != null && !isSubmittingTopUp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize(),
                                ) {
                                    Text(if (isSubmittingTopUp) "A enviar..." else "Enviar para Análise")
                                }
                            }
                        }
                    }

                    // 3. TRANSFER DT P2P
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
                                Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = "Transferir DT para Outra Conta",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                            Text(
                                text = "Envie DT para qualquer vendedor usando o Nº de Conta pessoal.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedTextField(
                                    value = recipientAccountInput,
                                    onValueChange = {
                                        recipientAccountInput = it.uppercase().trim()
                                        checkedRecipient = null
                                        recipientLookupMessage = null
                                    },
                                    label = { Text("Nº Conta Destino") },
                                    placeholder = { Text("Ex: AM-123456") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("wallet_transfer_account_input"),
                                )
                                OutlinedButton(
                                    onClick = {
                                        val acct = recipientAccountInput.trim()
                                        if (acct.length < 4 || onFindRecipientByAccount == null) {
                                            Toast.makeText(context, "Informe o Nº de conta completo.", Toast.LENGTH_SHORT).show()
                                            return@OutlinedButton
                                        }
                                        isLookingUpRecipient = true
                                        onFindRecipientByAccount(acct) { res ->
                                            isLookingUpRecipient = false
                                            res.onSuccess { found ->
                                                checkedRecipient = found
                                                recipientLookupMessage = if (found != null) {
                                                    "Destinatário: ${found.name} (${if (found.isVerifiedSeller()) "Verificado ✓" else "Básico"})"
                                                } else {
                                                    "Nenhuma conta encontrada com o nº $acct."
                                                }
                                            }.onFailure { err ->
                                                checkedRecipient = null
                                                recipientLookupMessage = err.message ?: "Erro ao verificar conta."
                                            }
                                        }
                                    },
                                    enabled = !isLookingUpRecipient && !isTransferring,
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Text(if (isLookingUpRecipient) "..." else "Verificar")
                                }
                            }

                            if (!recipientLookupMessage.isNullOrBlank()) {
                                Text(
                                    text = recipientLookupMessage ?: "",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = if (checkedRecipient != null) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error,
                                )
                            }

                            OutlinedTextField(
                                value = transferAmountInput,
                                onValueChange = { raw -> transferAmountInput = raw.filter { it.isDigit() }.take(8) },
                                label = { Text("Valor em DT (mín. ${ProductRepository.MIN_TRANSFER_DT} DT)") },
                                placeholder = { Text("Ex: 100") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("wallet_transfer_amount_input"),
                            )

                            OutlinedTextField(
                                value = transferNoteInput,
                                onValueChange = { transferNoteInput = it.take(80) },
                                label = { Text("Motivo / Nota (opcional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )

                            Button(
                                onClick = {
                                    val amt = transferAmountInput.toLongOrNull() ?: 0L
                                    val acct = recipientAccountInput.trim().uppercase()
                                    if (acct.length < 4 || onTransferDt == null) {
                                        Toast.makeText(context, "Informe o Nº de conta de destino.", Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }
                                    if (amt < ProductRepository.MIN_TRANSFER_DT) {
                                        Toast.makeText(context, "O valor mínimo é ${ProductRepository.MIN_TRANSFER_DT} DT.", Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }
                                    val executeTransfer = {
                                        isTransferring = true
                                        onTransferDt(acct, amt, transferNoteInput.trim()) { res ->
                                            isTransferring = false
                                            res.onSuccess { result ->
                                                recipientAccountInput = ""
                                                checkedRecipient = null
                                                recipientLookupMessage = null
                                                transferAmountInput = ""
                                                transferNoteInput = ""
                                                Toast.makeText(
                                                    context,
                                                    "Enviou ${FormatUtils.formatDt(amt)} para ${result.recipientName.ifBlank { acct }}!",
                                                    Toast.LENGTH_LONG,
                                                ).show()
                                            }.onFailure { err ->
                                                Toast.makeText(context, err.message ?: "Erro ao transferir DT.", Toast.LENGTH_LONG).show()
                                            }
                                        }
                                    }
                                    if (biometricTxRequired) {
                                        autenticarBiometria(
                                            title = "Confirmar Transferência P2P",
                                            subtitle = "Autorize o envio de ${FormatUtils.formatDt(amt)} para $acct",
                                        ) {
                                            isBalanceUnlocked = true
                                            executeTransfer()
                                        }
                                    } else {
                                        executeTransfer()
                                    }
                                },
                                enabled = !isTransferring && (sellerProfile?.walletBalanceKz ?: 0L) >= ProductRepository.MIN_TRANSFER_DT,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("wallet_send_transfer_button"),
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (isTransferring) "A transferir..." else "Enviar DT")
                            }
                        }
                    }
                }

                // 4. INVITE FRIENDS & EARN DT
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
                            Icon(Icons.Outlined.CardGiftcard, contentDescription = null, tint = Color(0xFF2E7D32))
                            Text(
                                text = "Convidar Amigos (+100 DT)",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                        Text(
                            text = "Partilhe o seu código pessoal. Quando um amigo se registar com o seu código, você ganha +${ProductRepository.REFERRAL_BONUS_DT} DT na carteira!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = Color(0xFF2E7D32).copy(alpha = 0.10f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "Seu Código: $displayAccount",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF1B5E20),
                                )
                                Text(
                                    text = "${referralStats.totalInvites} amigo(s) convidado(s) • Total ganho: +${FormatUtils.formatDt(referralStats.totalBonusDt)}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = Color(0xFF2E7D32),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(displayAccount))
                                    Toast.makeText(context, "Código copiado: $displayAccount", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize(),
                            ) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Copiar Código")
                            }

                            Button(
                                onClick = {
                                    ShareHelper.shareInviteCode(context, sellerProfile?.name ?: "Utilizador", displayAccount)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize(),
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Convidar")
                            }
                        }
                    }
                }

                // 5. SPONSORSHIP & BOOSTING INFO CARD
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f), MaterialTheme.shapes.large),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Text(
                                text = "Patrocínio Universal de Publicações",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                        Text(
                            text = "A publicação é 100% gratuita e ilimitada para todos os utilizadores na Comunidade, no Mundo ou no Mercado. O saldo da carteira (DT) serve exclusivamente para patrocinar e destacar as suas publicações para o topo ou fazer transferências P2P entre contas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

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
