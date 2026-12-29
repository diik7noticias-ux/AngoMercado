package com.example.ui

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppContainer
import com.example.data.DtTransferCloudResult
import com.example.data.PaymentReceiptEntity
import com.example.data.ReferralStatsOutcome
import com.example.data.SellerPlanType
import com.example.data.SellerProfileEntity
import com.example.data.WalletTransactionEntity
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class CarteiraViewModel(application: Application) : AndroidViewModel(application) {

    private val container = AppContainer.getInstance(application)
    private val repository = container.productRepository

    val walletTransactionsState: StateFlow<List<WalletTransactionEntity>> = repository.walletTransactions
        .catch { emit(emptyList()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    val allReceiptsState: StateFlow<List<PaymentReceiptEntity>> = repository.allReceipts
        .catch { emit(emptyList()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    val biometricTxRequiredState: StateFlow<Boolean> = container.biometricTxRequired

    init {
        viewModelScope.launch {
            while (isActive) {
                val delayMs = if (container.realtimeManager.isConnected.value) 120_000L else 60_000L
                delay(delayMs)
                if (repository.isCloudConfigured) {
                    runCatching {
                        if (repository.getSellerProfile() != null) {
                            repository.syncSellerReceiptsAndWalletFromCloud()
                        }
                    }.onFailure { err ->
                        Log.w("CarteiraVM", "Falha ao sincronizar carteira: ${err.message}")
                    }
                }
            }
        }
    }

    fun syncSellerReceiptsNow() {
        if (!repository.isCloudConfigured) return
        viewModelScope.launch {
            runCatching {
                repository.syncSellerReceiptsAndWalletFromCloud()
            }.onFailure { err ->
                Log.w("CarteiraVM", "Falha no sync manual de comprovativos: ${err.message}")
            }
        }
    }

    fun submitBiVerification(
        biNumber: String,
        frontUri: Uri,
        backUri: Uri,
        selfieUri: Uri,
        onResult: (Result<Unit>) -> Unit,
    ) {
        viewModelScope.launch {
            val res = runCatching {
                repository.submitBiVerification(biNumber, frontUri, backUri, selfieUri)
                container.refreshStorageBytes()
            }
            onResult(res)
        }
    }

    fun submitDocumentVerification(
        verificationType: String,
        biNumber: String,
        companyNif: String = "",
        expectedName: String = "",
        expectedBirthDate: String = "",
        roleUris: Map<String, Uri>,
        onResult: (Result<SellerProfileEntity>) -> Unit,
    ) {
        viewModelScope.launch {
            val res = runCatching {
                val updated = repository.submitDocumentVerification(
                    verificationType = verificationType,
                    biNumber = biNumber,
                    companyNif = companyNif,
                    expectedName = expectedName,
                    expectedBirthDate = expectedBirthDate,
                    roleUris = roleUris,
                )
                container.refreshStorageBytes()
                updated
            }
            onResult(res)
        }
    }

    fun submitPaymentReceipt(
        planType: String,
        receiptUri: Uri,
        onResult: (Result<PaymentReceiptEntity>) -> Unit,
    ) {
        viewModelScope.launch {
            val res = runCatching {
                val created = repository.submitPaymentReceipt(planType, receiptUri)
                container.refreshStorageBytes()
                created
            }
            onResult(res)
        }
    }

    fun submitWalletTopUp(
        receiptUri: Uri,
        onResult: (Result<PaymentReceiptEntity>) -> Unit,
    ) {
        viewModelScope.launch {
            val res = runCatching {
                val created = repository.submitPaymentReceipt(
                    planType = SellerPlanType.WALLET_TOPUP,
                    receiptUri = receiptUri,
                )
                container.refreshStorageBytes()
                created
            }
            onResult(res)
        }
    }

    fun findRecipientByAccount(accountQuery: String, onResult: (Result<SellerProfileEntity?>) -> Unit) {
        viewModelScope.launch {
            val res = repository.findRecipientByAccount(accountQuery)
            onResult(res)
        }
    }

    fun transferDtToAccount(
        recipientAccount: String,
        amountDt: Long,
        note: String = "",
        onResult: (Result<DtTransferCloudResult>) -> Unit,
    ) {
        viewModelScope.launch {
            val res = runCatching {
                repository.transferDtToAccount(recipientAccount, amountDt, note)
            }
            onResult(res)
        }
    }

    fun purchasePlanWithWallet(planType: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val res = runCatching {
                repository.purchasePlanWithWallet(planType)
                Unit
            }
            onResult(res)
        }
    }

    fun sponsorProductWithWallet(
        productId: String,
        durationHours: Int = 24,
        onResult: (Result<Unit>) -> Unit,
    ) {
        viewModelScope.launch {
            val res = runCatching {
                repository.sponsorProductWithWallet(productId, durationHours)
                Unit
            }
            onResult(res)
        }
    }

    fun boostItemWithWallet(
        targetId: String,
        isProduct: Boolean,
        scope: String,
        days: Int,
        onResult: (Result<Unit>) -> Unit,
    ) {
        viewModelScope.launch {
            val res = runCatching {
                repository.boostItemWithWallet(targetId, isProduct, scope, days)
                Unit
            }
            onResult(res)
        }
    }

    suspend fun getReferralStats(): ReferralStatsOutcome =
        repository.getReferralStats()

    fun approvePaymentReceipt(receipt: PaymentReceiptEntity, confirmedAmountDtOverride: Long? = null) {
        viewModelScope.launch {
            repository.approvePaymentReceipt(receipt, confirmedAmountDtOverride)
        }
    }

    fun rejectPaymentReceipt(receipt: PaymentReceiptEntity, reason: String) {
        viewModelScope.launch {
            repository.rejectPaymentReceipt(receipt, reason)
        }
    }
}
