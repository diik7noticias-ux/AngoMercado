package com.example.ui.components

import com.example.util.SecurityUtils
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AddCard
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Storefront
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
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.AdminConfigEntity
import com.example.data.BiVerificationStatus
import com.example.data.DtTransferCloudResult
import com.example.data.FeedType
import com.example.data.PaymentReceiptEntity
import com.example.data.ProductEntity
import com.example.data.ProductRepository
import com.example.data.ReceiptStatus
import com.example.data.ReferralStatsOutcome
import com.example.data.SellerPlanType
import com.example.data.SellerProfileEntity
import com.example.data.SocialFeedPostEntity
import com.example.data.SponsorScope
import com.example.data.WalletTransactionEntity
import com.example.data.WalletTxType
import com.example.i18n.AppI18n
import com.example.i18n.LocalAppLanguage
import com.example.i18n.tr
import com.example.i18n.trDynamic
import com.example.i18n.trFormat
import com.example.ui.theme.LocalKonexaoThemeGradient
import com.example.ui.theme.iosMono
import com.example.ui.theme.iosTabular
import com.example.util.BiometricAuthHelper
import com.example.util.FormatUtils
import com.example.util.PublicationCountdownEngine
import com.example.util.PublishAttachmentCodec
import com.example.util.ShareHelper

@Composable
fun WalletPendingAnalysisBanner(
    pendingCount: Int,
    latestReceipt: PaymentReceiptEntity?,
    modifier: Modifier = Modifier,
) {
    val amber = Color(0xFFD98218)
    Surface(
        shape = MaterialTheme.shapes.large,
        color = amber.copy(alpha = 0.12f),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, amber.copy(alpha = 0.4f), MaterialTheme.shapes.large)
            .testTag("wallet_pending_analysis_banner"),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CircularProgressIndicator(strokeWidth = 2.5.dp, color = amber, modifier = Modifier.size(22.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (pendingCount == 1) tr("Comprovativo em análise") else trFormat("%d comprovativos em análise", pendingCount),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = amber,
                )
                val refDetail = latestReceipt?.transactionRef?.takeIf { it.isNotBlank() }?.let { trFormat("Op. %s • ", it) } ?: ""
                Text(
                    text = refDetail + tr("O saldo em DT será atualizado automaticamente após confirmação."),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
fun WalletTopUpSection(
    profile: SellerProfileEntity,
    adminConfig: AdminConfigEntity?,
    receipts: List<PaymentReceiptEntity>,
    onOpenVerifyAccount: () -> Unit,
    onSubmitWalletTopUp: ((Uri, (Result<PaymentReceiptEntity>) -> Unit) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val isVerified = profile.isVerifiedSeller()
    val isStore = profile.isStoreAccount()
    val canTopUpAndTransfer = isVerified && isStore

    val myWalletReceipts = remember(receipts, profile.deviceId) {
        receipts.filter {
            it.planType == SellerPlanType.WALLET_TOPUP &&
                (it.deviceId.isBlank() || it.deviceId == profile.deviceId)
        }
    }
    val pendingTopUpCount = remember(myWalletReceipts) {
        myWalletReceipts.count { it.status == ReceiptStatus.PENDING }
    }

    var receiptUri by remember { mutableStateOf<Uri?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    val pickReceiptLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri -> if (uri != null) receiptUri = uri }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (pendingTopUpCount > 0) {
            WalletPendingAnalysisBanner(
                pendingCount = pendingTopUpCount,
                latestReceipt = myWalletReceipts.firstOrNull { it.status == ReceiptStatus.PENDING },
            )
        }

        if (!canTopUpAndTransfer) {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = if (!isStore) tr("Carregamento exclusivo para Lojas") else tr("Verificação de BI necessária"),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    Text(
                        text = if (!isStore) {
                            trFormat(
                                "Contas Pessoa (Membro) não carregam via comprovativo bancário. Pode receber DT no seu Nº de Conta (%s) ou ganhar +%d DT convidando amigos.",
                                profile.accountNumber.ifBlank { profile.deviceId },
                                ProductRepository.REFERRAL_BONUS_DT,
                            )
                        } else if (profile.biStatus == BiVerificationStatus.PENDING) {
                            tr("O seu BI está em análise. Assim que for aprovado, o carregamento por comprovativo e transferências P2P ficarão disponíveis automaticamente.")
                        } else {
                            trFormat(
                                "Apenas Lojas/Empresas com BI verificado podem carregar a carteira por comprovativo bancário. Verifique o seu BI para desbloquear e ganhar +%d DT.",
                                ProductRepository.VERIFIED_WELCOME_BONUS_DT,
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (isStore && profile.biStatus != BiVerificationStatus.PENDING) {
                        Button(
                            onClick = onOpenVerifyAccount,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("topup_verify_bi_button"),
                        ) {
                            Icon(Icons.Outlined.Badge, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(tr("Verificar BI (+300 DT Bónus)"))
                        }
                    }
                }
            }
            return
        }

        val expressVal = adminConfig?.paymentExpressPhone ?: "923 000 000"
        val ibanVal = adminConfig?.paymentIban ?: "AO06 0000 0000 0000 0000 0000 0"
        val beneficiaryVal = adminConfig?.paymentBeneficiary ?: "Konexão Administração"

        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = trFormat("1. Dados para transferência (1 Kz = 1 DT • mín. %d DT)", ProductRepository.MIN_TOPUP_DT),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
                Text(trFormat("Titular: %s", beneficiaryVal), style = MaterialTheme.typography.bodySmall)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = trFormat("Express: %s", expressVal),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(expressVal))
                            Toast.makeText(context, AppI18n.get("Número Express copiado!"), Toast.LENGTH_SHORT).show()
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("topup_copy_express_button"),
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = tr("Copiar Express"), modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(tr("Copiar"), style = MaterialTheme.typography.labelMedium)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = trFormat("IBAN: %s", ibanVal),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(ibanVal))
                            Toast.makeText(context, AppI18n.get("IBAN copiado!"), Toast.LENGTH_SHORT).show()
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("topup_copy_iban_button"),
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = tr("Copiar IBAN"), modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(tr("Copiar"), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
                .clip(MaterialTheme.shapes.large)
                .clickable {
                    pickReceiptLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
                .testTag("topup_pick_receipt_card"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (receiptUri != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(receiptUri).crossfade(true).build(),
                        contentDescription = tr("Pré-visualização do comprovativo selecionado"),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .height(190.dp)
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = tr("Comprovativo selecionado ✓"),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF2E7D32),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = {
                                pickReceiptLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }) {
                                Text(tr("Alterar"))
                            }
                            TextButton(onClick = { receiptUri = null }) {
                                Text(tr("Remover"))
                            }
                        }
                    }
                } else {
                    Icon(
                        imageVector = Icons.Outlined.ReceiptLong,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp),
                    )
                    Text(
                        text = tr("2. Toque aqui para escolher a imagem do comprovativo"),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    )
                }
            }
        }

        Button(
            onClick = {
                val uri = receiptUri ?: return@Button
                if (onSubmitWalletTopUp == null) {
                    Toast.makeText(context, AppI18n.get("Função de carregamento indisponível."), Toast.LENGTH_SHORT).show()
                    return@Button
                }
                isSubmitting = true
                onSubmitWalletTopUp(uri) { res ->
                    isSubmitting = false
                    res.onSuccess {
                        receiptUri = null
                        Toast.makeText(context, AppI18n.get("Comprovativo enviado para análise!"), Toast.LENGTH_LONG).show()
                    }.onFailure { err ->
                        Toast.makeText(
                            context,
                            err.message?.let { AppI18n.translateDynamic(it) } ?: AppI18n.get("Erro ao enviar comprovativo."),
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                }
            },
            enabled = !isSubmitting && receiptUri != null && onSubmitWalletTopUp != null,
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("topup_submit_button"),
        ) {
            Text(if (isSubmitting) tr("A enviar...") else tr("Enviar Comprovativo"))
        }
    }
}

@Composable
fun UnifiedWalletBody(
    profile: SellerProfileEntity?,
    adminConfig: AdminConfigEntity?,
    receipts: List<PaymentReceiptEntity>,
    walletTransactions: List<WalletTransactionEntity>,
    biometricTxRequired: Boolean,
    onSyncReceipts: () -> Unit,
    onOpenTopUp: (() -> Unit)? = null,
    onSubmitWalletTopUp: ((Uri, (Result<PaymentReceiptEntity>) -> Unit) -> Unit)? = null,
    onFindRecipientByAccount: ((String, (Result<SellerProfileEntity?>) -> Unit) -> Unit)? = null,
    onTransferDt: ((String, Long, String, (Result<DtTransferCloudResult>) -> Unit) -> Unit)? = null,
    onGetReferralStats: (suspend () -> ReferralStatsOutcome)? = null,
    onOpenVerifyAccount: (() -> Unit)? = null,
    onRequestInlineBiForm: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val currentLanguage = LocalAppLanguage.current

    val isVerified = profile?.isVerifiedSeller() == true
    val isStore = profile?.isStoreAccount() == true
    val canTopUpAndTransfer = isVerified && isStore
    val canTransfer = isVerified
    val displayAccount = profile?.accountNumber?.ifBlank { profile.deviceId } ?: "AM-000000"
    val biStatus = profile?.biStatus ?: BiVerificationStatus.NONE

    var isBalanceUnlocked by remember(biometricTxRequired) { mutableStateOf(!biometricTxRequired) }
    var activeWalletPanel by remember { mutableStateOf<String?>(null) }
    var showAllTransactions by remember { mutableStateOf(false) }

    // Transfer state
    var recipientAccountInput by remember { mutableStateOf("") }
    var checkedRecipient by remember { mutableStateOf<SellerProfileEntity?>(null) }
    var recipientLookupMessage by remember { mutableStateOf<String?>(null) }
    var transferAmountInput by remember { mutableStateOf("") }
    var transferNoteInput by remember { mutableStateOf("") }
    var isLookingUpRecipient by remember { mutableStateOf(false) }
    var isTransferring by remember { mutableStateOf(false) }

    var referralStats by remember(profile?.deviceId) {
        mutableStateOf(ReferralStatsOutcome(ok = false, referredBy = profile?.referredBy.orEmpty()))
    }

    LaunchedEffect(profile?.deviceId) {
        if (profile != null) {
            onSyncReceipts()
            if (onGetReferralStats != null) {
                referralStats = onGetReferralStats()
            }
        }
    }

    fun autenticarBiometria(
        title: String = AppI18n.get("Autenticação Biométrica"),
        subtitle: String = AppI18n.get("Confirme a sua identidade para continuar"),
        onSuccess: () -> Unit,
    ) {
        BiometricAuthHelper.autenticarBiometria(
            context = context,
            title = title,
            subtitle = subtitle,
            onSuccess = onSuccess,
            onError = { errMsg ->
                Toast.makeText(context, AppI18n.translateDynamic(errMsg), Toast.LENGTH_LONG).show()
            },
        )
    }

    val myWalletReceipts = remember(receipts, profile?.deviceId) {
        val devId = profile?.deviceId.orEmpty()
        receipts.filter {
            it.planType == SellerPlanType.WALLET_TOPUP &&
                (it.deviceId.isBlank() || it.deviceId == devId)
        }
    }
    val pendingTopUpCount = remember(myWalletReceipts) {
        myWalletReceipts.count { it.status == ReceiptStatus.PENDING }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (pendingTopUpCount > 0) {
            WalletPendingAnalysisBanner(
                pendingCount = pendingTopUpCount,
                latestReceipt = myWalletReceipts.firstOrNull { it.status == ReceiptStatus.PENDING },
            )
        }

        // 1. CARTÃO PRINCIPAL — SALDO & Nº DE CONTA (Degradê do tema ativo)
        val walletGradient = Brush.linearGradient(
            colors = LocalKonexaoThemeGradient.current,
        )
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(walletGradient),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = tr("Saldo disponível"),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                        color = Color.White.copy(alpha = 0.88f),
                    )
                    val (statusLabel, statusBg, statusTint) = when {
                        canTopUpAndTransfer -> Triple(tr("Verificada ✓"), Color.White.copy(alpha = 0.22f), Color.White)
                        !isStore -> Triple(tr("Membro"), Color.White.copy(alpha = 0.22f), Color.White)
                        biStatus == BiVerificationStatus.PENDING -> Triple(tr("BI em análise"), Color(0xFFFFF3CD), Color(0xFF7A4D00))
                        else -> Triple(tr("Por verificar"), Color.White.copy(alpha = 0.20f), Color.White)
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = statusBg,
                    ) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = statusTint,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

                if (!biometricTxRequired || isBalanceUnlocked) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = FormatUtils.formatDt(profile?.walletBalanceKz ?: 0L),
                            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold).iosTabular(),
                            color = Color.White,
                            modifier = Modifier.testTag("wallet_balance_value"),
                        )
                        Text(
                            text = tr("Equivalência: 1 DT = 1 Kz"),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.80f),
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "••••• DT",
                            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold).iosTabular(),
                            color = Color.White,
                        )
                        Surface(
                            onClick = {
                                autenticarBiometria(
                                    title = AppI18n.get("Ver Saldo da Carteira"),
                                    subtitle = AppI18n.get("Autentique-se para revelar o saldo em DT"),
                                ) {
                                    isBalanceUnlocked = true
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.22f),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("wallet_unlock_balance_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Fingerprint,
                                    contentDescription = tr("Desbloquear saldo com biometria"),
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = tr("Mostrar"),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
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
                                text = tr("Nº da Conta"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = displayAccount,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold).iosMono(),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(displayAccount))
                                Toast.makeText(context, AppI18n.format("Nº de conta copiado: %s", displayAccount), Toast.LENGTH_SHORT).show()
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("wallet_copy_account_button"),
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = tr("Copiar Nº de Conta"), modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(tr("Copiar"), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // 2. AÇÕES RÁPIDAS
        if (profile != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (canTopUpAndTransfer) {
                    WalletQuickActionTile(
                        icon = Icons.Outlined.AddCard,
                        label = tr("Carregar"),
                        isActive = activeWalletPanel == "TOPUP" && onOpenTopUp == null,
                        testTag = "wallet_open_topup_button",
                        onClick = {
                            if (onOpenTopUp != null) {
                                onOpenTopUp()
                            } else {
                                activeWalletPanel = if (activeWalletPanel == "TOPUP") null else "TOPUP"
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                } else if (biStatus != BiVerificationStatus.PENDING &&
                    (onRequestInlineBiForm != null || onOpenVerifyAccount != null)
                ) {
                    WalletQuickActionTile(
                        icon = Icons.Outlined.Badge,
                        label = tr("Verificar"),
                        isActive = false,
                        testTag = "wallet_verify_for_bonus_button",
                        onClick = {
                            onRequestInlineBiForm?.invoke() ?: onOpenVerifyAccount?.invoke()
                        },
                        modifier = Modifier.weight(1f),
                    )
                }

                WalletQuickActionTile(
                    icon = Icons.AutoMirrored.Outlined.Send,
                    label = tr("Transferir"),
                    isActive = activeWalletPanel == "TRANSFER",
                    testTag = "wallet_quick_transfer_button",
                    onClick = {
                        if (canTransfer) {
                            activeWalletPanel = if (activeWalletPanel == "TRANSFER") null else "TRANSFER"
                        } else if (biStatus == BiVerificationStatus.PENDING) {
                            Toast.makeText(
                                context,
                                AppI18n.get("Os seus documentos estão em análise. A transferência ficará ativa após a aprovação."),
                                Toast.LENGTH_LONG,
                            ).show()
                        } else {
                            onRequestInlineBiForm?.invoke() ?: onOpenVerifyAccount?.invoke()
                            Toast.makeText(
                                context,
                                AppI18n.get("Verifique a sua conta (BI e Selfie com a câmara) para ativar as transferências de DT."),
                                Toast.LENGTH_LONG,
                            ).show()
                        }
                    },
                    modifier = Modifier.weight(1f),
                )

                WalletQuickActionTile(
                    icon = Icons.Outlined.CardGiftcard,
                    label = tr("Convidar"),
                    isActive = activeWalletPanel == "INVITE",
                    testTag = "wallet_quick_invite_button",
                    onClick = {
                        activeWalletPanel = if (activeWalletPanel == "INVITE") null else "INVITE"
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Mensagem contextual discreta para contas que não podem carregar/transferir ainda
        if (profile != null && !canTopUpAndTransfer) {
            val infoText = when {
                canTransfer && !isStore -> trFormat(
                    "Conta verificada: já pode transferir e receber DT no Nº %s, e ganhar +%d DT por convite. Carregamentos por comprovativo são exclusivos de Loja e Empresa verificadas.",
                    displayAccount,
                    ProductRepository.REFERRAL_BONUS_DT,
                )
                biStatus == BiVerificationStatus.PENDING -> tr("A verificação dos documentos está em análise. Transferências e benefícios serão ativados após aprovação.")
                else -> trFormat(
                    "Verifique a sua conta com a câmara para desbloquear transferências de DT e +%d DT de bónus.",
                    ProductRepository.VERIFIED_WELCOME_BONUS_DT,
                )
            }
            val infoColor = if (isStore && biStatus == BiVerificationStatus.PENDING) {
                Color(0xFFE65100)
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
            val infoBg = if (isStore && biStatus == BiVerificationStatus.PENDING) {
                Color(0xFFFFF3E0)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = infoBg,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = if (biStatus == BiVerificationStatus.PENDING) Icons.Outlined.Schedule else Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = infoColor,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = infoText,
                        style = MaterialTheme.typography.bodySmall,
                        color = infoColor,
                    )
                }
            }
        }

        // 3. PAINEL EXPANSÍVEL — CARREGAMENTO
        if (canTopUpAndTransfer && profile != null && onOpenTopUp == null) {
            AnimatedVisibility(
                visible = activeWalletPanel == "TOPUP",
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                WalletTopUpSection(
                    profile = profile,
                    adminConfig = adminConfig,
                    receipts = receipts,
                    onOpenVerifyAccount = { onRequestInlineBiForm?.invoke() ?: onOpenVerifyAccount?.invoke() },
                    onSubmitWalletTopUp = onSubmitWalletTopUp,
                )
            }
        }

        // 4. PAINEL EXPANSÍVEL — TRANSFERÊNCIA P2P
        if (canTransfer && profile != null) {
            AnimatedVisibility(
                visible = activeWalletPanel == "TRANSFER",
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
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
                                text = tr("Transferir DT"),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                        Text(
                            text = tr("Envie DT para qualquer conta usando o Nº de Conta pessoal."),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        val isDeviceSecure = remember { SecurityUtils.isDeviceSecure() }
                        if (!isDeviceSecure) {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("device_not_secure_warning"),
                            ) {
                                Text(
                                    text = tr("⚠️ Dispositivo com Root detetado. As transferências de DT estão desativadas por motivos de segurança."),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }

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
                                label = { Text(tr("Nº Conta Destino")) },
                                placeholder = { Text(tr("Ex: AM-123456")) },
                                singleLine = true,
                                enabled = isDeviceSecure,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("wallet_transfer_account_input"),
                            )
                            OutlinedButton(
                                onClick = {
                                    val acct = recipientAccountInput.trim()
                                    if (acct.length < 4 || onFindRecipientByAccount == null) {
                                        Toast.makeText(context, AppI18n.get("Informe o Nº de conta completo."), Toast.LENGTH_SHORT).show()
                                        return@OutlinedButton
                                    }
                                    isLookingUpRecipient = true
                                    onFindRecipientByAccount(acct) { res ->
                                        isLookingUpRecipient = false
                                        res.onSuccess { found ->
                                            checkedRecipient = found
                                            recipientLookupMessage = if (found != null) {
                                                AppI18n.format(
                                                    "Destinatário: %s (%s)",
                                                    found.name,
                                                    if (found.isVerifiedSeller()) AppI18n.get("Verificado ✓") else AppI18n.get("Membro"),
                                                )
                                            } else {
                                                AppI18n.format("Nenhuma conta encontrada com o nº %s.", acct)
                                            }
                                        }.onFailure { err ->
                                            checkedRecipient = null
                                            recipientLookupMessage = err.message?.let { AppI18n.translateDynamic(it) }
                                                ?: AppI18n.get("Erro ao verificar conta.")
                                        }
                                    }
                                },
                                enabled = isDeviceSecure && !isLookingUpRecipient && !isTransferring,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("wallet_verify_recipient_button"),
                            ) {
                                Text(if (isLookingUpRecipient) "..." else tr("Verificar"))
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
                            label = { Text(trFormat("Valor em DT (mín. %d DT)", ProductRepository.MIN_TRANSFER_DT)) },
                            placeholder = { Text(tr("Ex: 100")) },
                            singleLine = true,
                            enabled = isDeviceSecure,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wallet_transfer_amount_input"),
                        )

                        OutlinedTextField(
                            value = transferNoteInput,
                            onValueChange = { transferNoteInput = it.take(80) },
                            label = { Text(tr("Motivo / Nota (opcional)")) },
                            singleLine = true,
                            enabled = isDeviceSecure,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wallet_transfer_note_input"),
                        )

                        Button(
                            onClick = {
                                if (!isDeviceSecure) {
                                    Toast.makeText(
                                        context,
                                        AppI18n.get("Transferências desativadas em dispositivos com Root."),
                                        Toast.LENGTH_LONG,
                                    ).show()
                                    return@Button
                                }
                                val amt = transferAmountInput.toLongOrNull() ?: 0L
                                val acct = recipientAccountInput.trim().uppercase()
                                if (acct.length < 4 || onTransferDt == null) {
                                    Toast.makeText(context, AppI18n.get("Informe o Nº de conta de destino."), Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                if (amt < ProductRepository.MIN_TRANSFER_DT) {
                                    Toast.makeText(
                                        context,
                                        AppI18n.format("O valor mínimo é %d DT.", ProductRepository.MIN_TRANSFER_DT),
                                        Toast.LENGTH_SHORT,
                                    ).show()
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
                                            activeWalletPanel = null
                                            Toast.makeText(
                                                context,
                                                AppI18n.format("Enviou %s para %s!", FormatUtils.formatDt(amt), result.recipientName.ifBlank { acct }),
                                                Toast.LENGTH_LONG,
                                            ).show()
                                        }.onFailure { err ->
                                            Toast.makeText(
                                                context,
                                                err.message?.let { AppI18n.translateDynamic(it) } ?: AppI18n.get("Erro ao transferir DT."),
                                                Toast.LENGTH_LONG,
                                            ).show()
                                        }
                                    }
                                }
                                if (biometricTxRequired) {
                                    autenticarBiometria(
                                        title = AppI18n.get("Confirmar Transferência P2P"),
                                        subtitle = AppI18n.format("Autorize o envio de %s para %s", FormatUtils.formatDt(amt), acct),
                                    ) {
                                        isBalanceUnlocked = true
                                        executeTransfer()
                                    }
                                } else {
                                    executeTransfer()
                                }
                            },
                            enabled = isDeviceSecure && !isTransferring && profile.walletBalanceKz >= ProductRepository.MIN_TRANSFER_DT,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("wallet_send_transfer_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isTransferring) tr("A transferir...") else tr("Confirmar Transferência"))
                        }
                    }
                }
            }
        }

        // 5. PAINEL EXPANSÍVEL — CONVIDAR AMIGOS (+100 DT)
        if (profile != null) {
            AnimatedVisibility(
                visible = activeWalletPanel == "INVITE",
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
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
                                text = trFormat("Convidar Amigos (+%d DT)", ProductRepository.REFERRAL_BONUS_DT),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                        Text(
                            text = trFormat(
                                "Partilhe o seu código. Quando um amigo criar conta com ele, ganha +%d DT!",
                                ProductRepository.REFERRAL_BONUS_DT,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF2E7D32).copy(alpha = 0.10f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = trFormat("Código: %s", displayAccount),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF1B5E20),
                                )
                                Text(
                                    text = trFormat(
                                        "%d convidado(s) • Ganho: +%s",
                                        referralStats.totalInvites,
                                        FormatUtils.formatDt(referralStats.totalBonusDt),
                                    ),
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
                                    Toast.makeText(context, AppI18n.format("Código copiado: %s", displayAccount), Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("wallet_copy_invite_button"),
                            ) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(tr("Copiar"))
                            }
                            Button(
                                onClick = {
                                    ShareHelper.shareInviteCode(context, profile.name, displayAccount)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("wallet_share_invite_button"),
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(tr("Partilhar"))
                            }
                        }
                    }
                }
            }
        }

        // 6. EXTRATO DE MOVIMENTOS
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                .testTag("wallet_transactions_card"),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Outlined.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = tr("Movimentos"),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    if (walletTransactions.size > 5) {
                        TextButton(
                            onClick = { showAllTransactions = !showAllTransactions },
                            modifier = Modifier.testTag("wallet_toggle_transactions_button"),
                        ) {
                            Text(if (showAllTransactions) tr("Menos") else trFormat("Ver todos (%d)", walletTransactions.size))
                            Icon(
                                imageVector = if (showAllTransactions) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }

                if (walletTransactions.isEmpty()) {
                    Text(
                        text = tr("Sem movimentos registados ainda."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    val visibleTxs = if (showAllTransactions) walletTransactions else walletTransactions.take(5)
                    visibleTxs.forEachIndexed { idx, tx ->
                        val isCredit = tx.amountKz >= 0L
                        val amountColor = if (isCredit) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error
                        val txIcon = when (tx.type) {
                            WalletTxType.SPONSOR_AD -> Icons.Outlined.LocalFireDepartment
                            WalletTxType.BONUS, WalletTxType.REFERRAL_BONUS -> Icons.Outlined.CardGiftcard
                            WalletTxType.TOPUP, WalletTxType.TRANSFER_IN -> Icons.Outlined.ArrowDownward
                            else -> Icons.Outlined.ArrowUpward
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = amountColor.copy(alpha = 0.12f),
                                modifier = Modifier.size(36.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = txIcon,
                                        contentDescription = null,
                                        tint = amountColor,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = trDynamic(tx.description),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = FormatUtils.formatDate(tx.createdAt, currentLanguage),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (tx.syncStatus != "SYNCED") {
                                        Text(
                                            text = if (tx.syncStatus == "FAILED") tr("• Falhou") else tr("• Pendente"),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (tx.syncStatus == "FAILED") MaterialTheme.colorScheme.error else Color(0xFFD98218),
                                        )
                                    }
                                }
                            }
                            Text(
                                text = (if (isCredit) "+" else "-") + FormatUtils.formatDt(kotlin.math.abs(tx.amountKz)),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold).iosTabular(),
                                color = amountColor,
                            )
                        }
                        if (idx < visibleTxs.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }
                    }
                }
            }
        }

        // 7. NOTA COMPACTA SOBRE PATROCÍNIOS
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.LocalFireDepartment,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = trFormat(
                        "Publicar é gratuito e ilimitado. Use DT para impulsionar publicações desde %d DT (Local) ou %d DT (Nacional).",
                        ProductRepository.SPONSOR_PRICE_12H_DT,
                        ProductRepository.SPONSOR_PRICE_1D_DT,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun WalletQuickActionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    isActive: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor = if (isActive) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surface
    }
    val fgColor = if (isActive) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.primary
    }
    val borderColor = if (isActive) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        modifier = modifier
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = fgColor,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (isActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private data class BoostDialogTarget(
    val id: String,
    val title: String,
    val isProduct: Boolean,
)

private sealed interface UnifiedBoostEntry {
    val createdAt: Long

    data class ProductEntry(val product: ProductEntity) : UnifiedBoostEntry {
        override val createdAt: Long get() = product.createdAt
    }

    data class SocialEntry(val post: SocialFeedPostEntity) : UnifiedBoostEntry {
        override val createdAt: Long get() = post.createdAt
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UnifiedMyAdsSection(
    myProducts: List<ProductEntity>,
    comunidadePosts: List<SocialFeedPostEntity>,
    mundoPosts: List<SocialFeedPostEntity>,
    initialTab: String,
    walletBalanceKz: Long,
    isStoreAccount: Boolean,
    isVerifiedAccount: Boolean,
    onProductClick: (String) -> Unit,
    onRenewProduct: (ProductEntity) -> Unit,
    onRenewSocialPost: (SocialFeedPostEntity) -> Unit = {},
    onBoostItemWithWallet: (targetId: String, isProduct: Boolean, scope: String, days: Int, onResult: (Result<Unit>) -> Unit) -> Unit,
    onGoToWalletOrTopUp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val currentLanguage = LocalAppLanguage.current
    val now = System.currentTimeMillis()
    val socialPosts = remember(comunidadePosts, mundoPosts) {
        (comunidadePosts + mundoPosts).distinctBy { it.id }.sortedByDescending { it.createdAt }
    }
    val unifiedItems = remember(myProducts, socialPosts) {
        buildList {
            myProducts.forEach { prod -> add(UnifiedBoostEntry.ProductEntry(prod)) }
            socialPosts.forEach { post -> add(UnifiedBoostEntry.SocialEntry(post)) }
        }.sortedByDescending { it.createdAt }
    }

    var boostTarget by remember { mutableStateOf<BoostDialogTarget?>(null) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (unifiedItems.isEmpty()) {
            EmptyMyAdsCard(tr("Ainda não tem publicações."))
        } else {
            unifiedItems.forEach { entry ->
                when (entry) {
                    is UnifiedBoostEntry.ProductEntry -> {
                        val prod = entry.product
                        val expired = prod.isExpired(now)
                        val sponsored = prod.isSponsorActive(now)
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
                                .clip(MaterialTheme.shapes.large)
                                .clickable { onProductClick(prod.id) },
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
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Storefront,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = prod.title,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (sponsored) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                        ) {
                                            Text(
                                                text = tr("🔥 Patrocinado"),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            )
                                        }
                                    } else if (expired) {
                                        val graceLeftMs = (prod.expiresAt + PublicationCountdownEngine.OWNER_REPUBLISH_GRACE_AFTER_EXPIRY_MS - now).coerceAtLeast(0L)
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = MaterialTheme.colorScheme.errorContainer,
                                        ) {
                                            Text(
                                                text = trFormat("Expirado • %s", PublicationCountdownEngine.formatDuration(graceLeftMs)),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onErrorContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "${tr("Oferta")} • ${FormatUtils.formatPrice(prod.priceKwanza, prod.priceOnRequest)} • ${prod.originMunicipality}, ${prod.originProvince}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (!sponsored && !expired) {
                                        Button(
                                            onClick = {
                                                boostTarget = BoostDialogTarget(
                                                    id = prod.id,
                                                    title = prod.title,
                                                    isProduct = true,
                                                )
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .minimumInteractiveComponentSize()
                                                .testTag("my_ad_boost_${prod.id}"),
                                        ) {
                                            Icon(Icons.Outlined.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(tr("Impulsionar"))
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onRenewProduct(prod)
                                            Toast.makeText(
                                                context,
                                                if (expired) AppI18n.get("Anúncio republicado por mais 48h!") else AppI18n.get("Anúncio renovado!"),
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("my_ad_renew_${prod.id}"),
                                    ) {
                                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (expired) tr("Republicar") else tr("Renovar"))
                                    }
                                }
                            }
                        }
                    }

                    is UnifiedBoostEntry.SocialEntry -> {
                        val post = entry.post
                        val expired = post.isExpired(now)
                        val sponsored = post.isSponsorActive(now)
                        val friendlyDesc = trDynamic(PublishAttachmentCodec.friendlyPreviewText(post.description))
                        val displayTitle = post.title.ifBlank { friendlyDesc.take(45) }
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
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = displayTitle,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (sponsored) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                        ) {
                                            Text(
                                                text = tr("🔥 Impulsionado"),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            )
                                        }
                                    } else if (expired) {
                                        val graceLeftMs = (post.expiresAt + PublicationCountdownEngine.OWNER_REPUBLISH_GRACE_AFTER_EXPIRY_MS - now).coerceAtLeast(0L)
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = MaterialTheme.colorScheme.errorContainer,
                                        ) {
                                            Text(
                                                text = trFormat("Expirado • %s", PublicationCountdownEngine.formatDuration(graceLeftMs)),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onErrorContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = friendlyDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${if (post.feedType == FeedType.MUNDO) tr("Notícia") else tr("Publicação")} • ${FormatUtils.formatRelativeTime(post.createdAt, currentLanguage)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (expired) {
                                        OutlinedButton(
                                            onClick = {
                                                onRenewSocialPost(post)
                                                Toast.makeText(context, AppI18n.get("Publicação republicada por mais 48h!"), Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("my_social_renew_${post.id}"),
                                        ) {
                                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(tr("Republicar"))
                                        }
                                    } else if (!sponsored) {
                                        Button(
                                            onClick = {
                                                boostTarget = BoostDialogTarget(
                                                    id = post.id,
                                                    title = displayTitle,
                                                    isProduct = false,
                                                )
                                            },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("my_social_boost_${post.id}"),
                                        ) {
                                            Icon(Icons.Outlined.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(tr("Impulsionar"))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    boostTarget?.let { target ->
        var selectedScope by remember(target.id) { mutableStateOf(SponsorScope.LOCAL) }
        var selectedDays by remember(target.id) { mutableIntStateOf(1) }
        var isBoosting by remember(target.id) { mutableStateOf(false) }

        val cost = ProductRepository.boostCostForScopeAndDays(selectedScope, selectedDays)
        val hasEnough = walletBalanceKz >= cost

        AlertDialog(
            onDismissRequest = { if (!isBoosting) boostTarget = null },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.LocalFireDepartment,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                )
            },
            title = { Text(tr("Impulsionar Publicação")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = target.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(tr("Alcance:"), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = selectedScope == SponsorScope.LOCAL,
                            onClick = { selectedScope = SponsorScope.LOCAL },
                            label = { Text(tr("Local (desde 50 DT)")) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
                        )
                        FilterChip(
                            selected = selectedScope == SponsorScope.NATIONAL,
                            onClick = { selectedScope = SponsorScope.NATIONAL },
                            label = { Text(tr("Todo Angola (desde 100 DT)")) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
                        )
                    }
                    Text(tr("Duração:"), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1, 3, 7).forEach { days ->
                            val dCost = ProductRepository.boostCostForScopeAndDays(selectedScope, days)
                            FilterChip(
                                selected = selectedDays == days,
                                onClick = { selectedDays = days },
                                label = { Text(trFormat("%dd • %s", days, FormatUtils.formatDt(dCost))) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                ),
                            )
                        }
                    }
                    HorizontalDivider()
                    Text(
                        text = trFormat("Saldo atual: %s • Custo: %s", FormatUtils.formatDt(walletBalanceKz), FormatUtils.formatDt(cost)),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = if (hasEnough) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    )
                    if (!hasEnough) {
                        Text(
                            text = when {
                                !isStoreAccount -> tr("Saldo insuficiente. Receba DT no seu Nº de Conta ou convide amigos (+100 DT).")
                                !isVerifiedAccount -> tr("Saldo insuficiente. Verifique o BI da sua loja para receber +300 DT e carregar.")
                                else -> tr("Saldo insuficiente. Carregue a sua carteira para impulsionar.")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
            confirmButton = {
                if (hasEnough) {
                    Button(
                        onClick = {
                            isBoosting = true
                            onBoostItemWithWallet(target.id, target.isProduct, selectedScope, selectedDays) { res ->
                                isBoosting = false
                                res.onSuccess {
                                    boostTarget = null
                                    Toast.makeText(context, AppI18n.get("Publicação impulsionada!"), Toast.LENGTH_SHORT).show()
                                }.onFailure { err ->
                                    Toast.makeText(
                                        context,
                                        err.message?.let { AppI18n.translateDynamic(it) } ?: AppI18n.get("Erro ao impulsionar."),
                                        Toast.LENGTH_LONG,
                                    ).show()
                                }
                            }
                        },
                        enabled = !isBoosting,
                    ) {
                        Text(if (isBoosting) tr("A aplicar...") else trFormat("Confirmar (-%s)", FormatUtils.formatDt(cost)))
                    }
                } else {
                    Button(
                        onClick = {
                            boostTarget = null
                            onGoToWalletOrTopUp()
                        },
                    ) {
                        Text(
                            when {
                                !isStoreAccount -> tr("Abrir Carteira")
                                !isVerifiedAccount -> tr("Verificar BI / Carteira")
                                else -> tr("Carregar a Carteira")
                            },
                        )
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { if (!isBoosting) boostTarget = null },
                    enabled = !isBoosting,
                ) {
                    Text(tr("Cancelar"))
                }
            },
        )
    }
}

@Composable
private fun EmptyMyAdsCard(message: String) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.AccountBalanceWallet,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(28.dp),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
