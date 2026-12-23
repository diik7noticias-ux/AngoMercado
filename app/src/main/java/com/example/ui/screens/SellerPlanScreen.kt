package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.AdminConfigEntity
import com.example.data.DtTransferCloudResult
import com.example.data.PaymentReceiptEntity
import com.example.data.ProductRepository
import com.example.data.ReferralStatsOutcome
import com.example.data.SellerProfileEntity
import com.example.data.WalletTransactionEntity
import com.example.i18n.tr
import com.example.ui.components.UnifiedWalletBody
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
    onOpenVerifyAccount: (() -> Unit)? = null,
    onLogoutSeller: (() -> Unit)? = null,
    onOpenAuth: (() -> Unit)? = null,
    biometricTxRequired: Boolean = false,
    modifier: Modifier = Modifier,
) {
    BackHandler(enabled = showBackButton, onBack = onBack)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = tr("Carteira DT"),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    )
                },
                navigationIcon = {
                    if (showBackButton) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("plan_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = tr("Voltar"),
                            )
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
                                text = tr("A Carteira DT requer conta Konexão"),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = tr("Entre ou crie a sua conta para ver saldo em DT, carregar comprovativos, transferir entre contas e acompanhar o extrato."),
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
                                    Text(tr("Entrar / Criar Conta"))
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
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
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
                    onOpenVerifyAccount = onOpenVerifyAccount,
                )

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}
