package com.example.ui.components

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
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
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockReset
import androidx.compose.material.icons.outlined.Login
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.AngolaGeography
import com.example.data.SellerProfileEntity
import com.example.data.SellerRecoverySqlOutcome
import com.example.data.SellerTier
import com.example.util.InputSanitizer
import java.io.File
import kotlinx.coroutines.launch

/**
 * Universal seller registration and authentication gate supporting:
 * 1. Choice screen: Login, Cadastrar, Recuperar Conta
 * 2. Login by WhatsApp number with PIN or Unique Access Code (master key)
 * 3. Cadastrar with presentation of Unique Access Code upon completion
 * 4. Recuperar Conta via Old Phone + Access Code -> New WhatsApp Number -> 4-digit code -> New PIN
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SellerRegistrationGate(
    onCreateTempCameraImageUri: () -> Pair<File, Uri>,
    onRegisterSeller: (
        tier: String,
        name: String,
        contact: String,
        province: String,
        municipality: String,
        securityPin: String,
        avatarUri: Uri?,
        biNumber: String,
        biFrontUri: Uri?,
        biBackUri: Uri?,
        selfieUri: Uri?,
        inviteCode: String,
        companyNif: String,
        onDone: (Result<SellerProfileEntity>) -> Unit,
    ) -> Unit,
    onVerifySellerRecovery: (suspend (String, String, String) -> Result<SellerRecoverySqlOutcome>)? = null,
    onSetSellerPin: ((String, String, (Result<SellerProfileEntity>) -> Unit) -> Unit)? = null,
    onLoginSeller: ((SellerProfileEntity) -> Unit)? = null,
    onCompleteAccountRecovery: (suspend (String, String, String, String) -> Result<SellerProfileEntity>)? = null,
    isPublishGate: Boolean = true,
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        SellerAuthFlowContent(
            onCreateTempCameraImageUri = onCreateTempCameraImageUri,
            onRegisterSeller = onRegisterSeller,
            onVerifySellerRecovery = onVerifySellerRecovery,
            onSetSellerPin = onSetSellerPin,
            onLoginSeller = onLoginSeller,
            onCompleteAccountRecovery = onCompleteAccountRecovery,
            isPublishGate = isPublishGate,
            onDismiss = onDismiss,
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
        )
    }
}

/**
 * Modal dialog for seller authentication triggered by top center Key icon.
 */
@Composable
fun SellerAuthDialog(
    onDismissRequest: () -> Unit,
    onCreateTempCameraImageUri: () -> Pair<File, Uri>,
    onRegisterSeller: (
        tier: String,
        name: String,
        contact: String,
        province: String,
        municipality: String,
        securityPin: String,
        avatarUri: Uri?,
        biNumber: String,
        biFrontUri: Uri?,
        biBackUri: Uri?,
        selfieUri: Uri?,
        inviteCode: String,
        companyNif: String,
        onDone: (Result<SellerProfileEntity>) -> Unit,
    ) -> Unit,
    onVerifySellerRecovery: (suspend (String, String, String) -> Result<SellerRecoverySqlOutcome>)? = null,
    onSetSellerPin: ((String, String, (Result<SellerProfileEntity>) -> Unit) -> Unit)? = null,
    onLoginSeller: ((SellerProfileEntity) -> Unit)? = null,
    onCompleteAccountRecovery: (suspend (String, String, String, String) -> Result<SellerProfileEntity>)? = null,
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 560.dp)
                .padding(vertical = 24.dp),
            tonalElevation = 6.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Key,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Text(
                            text = "Acesso à Konexão",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    IconButton(onClick = onDismissRequest) {
                        Icon(Icons.Outlined.Close, contentDescription = "Fechar")
                    }
                }
                HorizontalDivider()

                SellerAuthFlowContent(
                    onCreateTempCameraImageUri = onCreateTempCameraImageUri,
                    onRegisterSeller = onRegisterSeller,
                    onVerifySellerRecovery = onVerifySellerRecovery,
                    onSetSellerPin = onSetSellerPin,
                    onLoginSeller = onLoginSeller,
                    onCompleteAccountRecovery = onCompleteAccountRecovery,
                    isPublishGate = false,
                    onDismiss = onDismissRequest,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SellerAuthFlowContent(
    onCreateTempCameraImageUri: () -> Pair<File, Uri>,
    onRegisterSeller: (
        tier: String,
        name: String,
        contact: String,
        province: String,
        municipality: String,
        securityPin: String,
        avatarUri: Uri?,
        biNumber: String,
        biFrontUri: Uri?,
        biBackUri: Uri?,
        selfieUri: Uri?,
        inviteCode: String,
        companyNif: String,
        onDone: (Result<SellerProfileEntity>) -> Unit,
    ) -> Unit,
    onVerifySellerRecovery: (suspend (String, String, String) -> Result<SellerRecoverySqlOutcome>)?,
    onSetSellerPin: ((String, String, (Result<SellerProfileEntity>) -> Unit) -> Unit)?,
    onLoginSeller: ((SellerProfileEntity) -> Unit)?,
    onCompleteAccountRecovery: (suspend (String, String, String, String) -> Result<SellerProfileEntity>)?,
    isPublishGate: Boolean,
    onDismiss: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Mode state: CHOICE, LOGIN, REGISTER_TIERS, REGISTER_FORM, REGISTER_PIN, REGISTER_SECURITY_PIN, REGISTER_SUCCESS_CODE, RECOVER, RECOVER_NEW_PHONE, RECOVER_WHATSAPP_PIN, RECOVER_NEW_PIN
    var mode by remember { mutableStateOf("CHOICE") }
    var selectedTier by remember { mutableStateOf(SellerTier.BASIC) }

    // Login mode: PIN or ACCESS_CODE
    var loginMode by remember { mutableStateOf("PIN") }

    // Form fields
    var name by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }
    var province by remember { mutableStateOf("Luanda") }
    var municipality by remember { mutableStateOf("Ingombota") }
    var inviteCode by remember { mutableStateOf("") }
    var companyNif by remember { mutableStateOf("") }
    var avatarUri by remember { mutableStateOf<Uri?>(null) }
    var biNumber by remember { mutableStateOf("") }
    var biFrontUri by remember { mutableStateOf<Uri?>(null) }
    var biBackUri by remember { mutableStateOf<Uri?>(null) }
    var selfieUri by remember { mutableStateOf<Uri?>(null) }

    // Auth & PIN states
    var phoneInput by remember { mutableStateOf("") }
    var enteredPin by remember { mutableStateOf("") }
    var expectedPin by remember { mutableStateOf("") }
    var loginPinInput by remember { mutableStateOf("") }
    var showLoginPin by remember { mutableStateOf(false) }
    var accessCodeInput by remember { mutableStateOf("") }
    var personalPin by remember { mutableStateOf("") }
    var confirmPersonalPin by remember { mutableStateOf("") }
    var showPersonalPin by remember { mutableStateOf(false) }

    // Registered Access Code to display upon registration success
    var registeredAccessCode by remember { mutableStateOf("") }
    var registeredSellerEntity by remember { mutableStateOf<SellerProfileEntity?>(null) }

    // Recovery states
    var recoveryOldPhone by remember { mutableStateOf("") }
    var recoveryAccessCode by remember { mutableStateOf("") }
    var recoveryNewPhone by remember { mutableStateOf("") }

    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    BackHandler(enabled = mode != "CHOICE" || onDismiss != null) {
        if (mode != "CHOICE") {
            errorMessage = null
            mode = "CHOICE"
        } else {
            onDismiss?.invoke()
        }
    }

    var provinceExpanded by remember { mutableStateOf(false) }
    var munExpanded by remember { mutableStateOf(false) }
    val municipalities = remember(province) { AngolaGeography.getMunicipalities(province) }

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
                "AVATAR" -> avatarUri = pair.second
                "BI_FRONT" -> biFrontUri = pair.second
                "BI_BACK" -> biBackUri = pair.second
                "SELFIE" -> selfieUri = pair.second
            }
            errorMessage = null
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
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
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
    ) { uri -> if (uri != null) avatarUri = uri }

    fun sendWhatsAppVerification(rawPhone: String, code: String): Boolean {
        val cleanDigits = rawPhone.filter { it.isDigit() }
        val angolaPhone = if (cleanDigits.startsWith("244")) cleanDigits else "244$cleanDigits"
        val message = "Konexão: O meu código de confirmação é $code"
        val whatsappUri = Uri.parse("https://api.whatsapp.com/send?phone=$angolaPhone&text=${Uri.encode(message)}")
        val intent = Intent(Intent.ACTION_VIEW, whatsappUri)
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 18.dp)
            .animateContentSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        when (mode) {
            // ==========================================
            // 1. CHOICE SCREEN
            // ==========================================
            "CHOICE" -> {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(52.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isPublishGate) Icons.Outlined.Storefront else Icons.Outlined.Key,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isPublishGate) "Para publicar precisa estar registado ou fazer login" else "Bem-vindo à Konexão",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Conecte-se em toda Angola com segurança.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f),
                            )
                        }
                    }
                }

                Text(
                    text = "Escolha uma opção para continuar:",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = {
                            errorMessage = null
                            loginPinInput = ""
                            accessCodeInput = ""
                            loginMode = "PIN"
                            mode = "LOGIN"
                        },
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("auth_choice_login_button"),
                    ) {
                        Icon(Icons.Outlined.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("1. Login", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }

                    Button(
                        onClick = {
                            errorMessage = null
                            inviteCode = ""
                            mode = "REGISTER_TIERS"
                        },
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("auth_choice_register_button"),
                    ) {
                        Icon(Icons.Outlined.Storefront, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("2. Cadastrar", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }

                    OutlinedButton(
                        onClick = {
                            errorMessage = null
                            recoveryOldPhone = ""
                            recoveryAccessCode = ""
                            recoveryNewPhone = ""
                            mode = "RECOVER"
                        },
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("auth_choice_recover_button"),
                    ) {
                        Icon(Icons.Outlined.LockReset, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("3. Recuperar Conta com Código de Acesso", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                    }

                    if (onDismiss != null) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize(),
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Voltar")
                        }
                    }
                }
            }

            // ==========================================
            // 2. LOGIN: PIN or Access Code
            // ==========================================
            "LOGIN" -> {
                AuthStepHeader(
                    title = "Entrar na Konexão",
                    subtitle = "Escolha o método de login:",
                    onBack = { mode = "CHOICE" },
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { loginMode = "PIN"; errorMessage = null },
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (loginMode == "PIN") MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        ),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Com PIN Pessoal")
                    }
                    OutlinedButton(
                        onClick = { loginMode = "ACCESS_CODE"; errorMessage = null },
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (loginMode == "ACCESS_CODE") MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        ),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Com Código de Acesso")
                    }
                }

                OutlinedTextField(
                    value = phoneInput,
                    onValueChange = {
                        phoneInput = InputSanitizer.sanitizePhone(it)
                        errorMessage = null
                    },
                    label = { Text("Número de WhatsApp / Telefone *") },
                    placeholder = { Text("Ex: 923 000 000") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_login_phone_input"),
                )

                if (loginMode == "PIN") {
                    OutlinedTextField(
                        value = loginPinInput,
                        onValueChange = {
                            loginPinInput = InputSanitizer.sanitizeDigits(it, InputSanitizer.MAX_SELLER_PIN)
                            errorMessage = null
                        },
                        label = { Text("PIN Pessoal (6 a 8 dígitos) *") },
                        placeholder = { Text("Digite o seu PIN") },
                        singleLine = true,
                        visualTransformation = if (showLoginPin) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showLoginPin = !showLoginPin }) {
                                Icon(
                                    imageVector = if (showLoginPin) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = null,
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_login_pin_input"),
                    )
                } else {
                    OutlinedTextField(
                        value = accessCodeInput,
                        onValueChange = {
                            accessCodeInput = InputSanitizer.clampInput(it, 40)
                            errorMessage = null
                        },
                        label = { Text("Código de Acesso Master *") },
                        placeholder = { Text("Ex: KNX-XXXX-XXXX") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_login_access_code_input"),
                    )
                }

                if (errorMessage != null) {
                    Text(text = errorMessage ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }

                Button(
                    onClick = {
                        val clean = phoneInput.filter { it.isDigit() }
                        if (clean.length < 9) {
                            errorMessage = "Insira um número de telefone válido com 9 dígitos."
                            return@Button
                        }
                        if (loginMode == "PIN" && !InputSanitizer.isValidSellerPin(loginPinInput)) {
                            errorMessage = "Insira o seu PIN pessoal de ${InputSanitizer.MIN_SELLER_PIN} a ${InputSanitizer.MAX_SELLER_PIN} dígitos."
                            return@Button
                        }
                        if (loginMode == "ACCESS_CODE" && accessCodeInput.trim().length < 4) {
                            errorMessage = "Insira o seu Código de Acesso."
                            return@Button
                        }
                        isLoading = true
                        errorMessage = null
                        scope.launch {
                            val pinParam = if (loginMode == "PIN") loginPinInput else accessCodeInput.trim()
                            val result = onVerifySellerRecovery?.invoke(phoneInput, pinParam, "")
                            val outcome = result?.getOrNull()
                            isLoading = false
                            if (outcome?.ok == true && outcome.seller != null) {
                                onLoginSeller?.invoke(outcome.seller)
                                Toast.makeText(context, "Sessão iniciada com sucesso!", Toast.LENGTH_LONG).show()
                                onDismiss?.invoke()
                            } else {
                                errorMessage = outcome?.error ?: result?.exceptionOrNull()?.message ?: "Dados incorretos."
                            }
                        }
                    },
                    enabled = !isLoading,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("auth_login_advance_button"),
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("A entrar...")
                    } else {
                        Text("Entrar na Conta", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TextButton(onClick = { mode = "CHOICE" }) { Text("Voltar") }
                    TextButton(onClick = { mode = "RECOVER" }) { Text("Perdeu o PIN ou WhatsApp?") }
                }
            }

            // ==========================================
            // 3. REGISTER TIERS
            // ==========================================
            "REGISTER_TIERS" -> {
                AuthStepHeader(
                    title = "Como queres usar a Konexão?",
                    subtitle = "Escolha o tipo de conta:",
                    onBack = { mode = "CHOICE" },
                )

                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TierChoiceCard(
                        title = "1. Pessoa",
                        quota = "Conta Pessoal • Grátis",
                        perks = "Publique na Comunidade, converse e faça conexões.",
                        isVerified = false,
                        isCompany = false,
                        selected = selectedTier == SellerTier.BASIC,
                        onClick = { selectedTier = SellerTier.BASIC; errorMessage = null; mode = "REGISTER_FORM" },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TierChoiceCard(
                        title = "2. Loja ou Empresa",
                        quota = "Conta Comercial • Loja Oficial",
                        perks = "Venda no Mercado, painel B2B, carteira e patrocínios.",
                        isVerified = true,
                        isCompany = true,
                        selected = selectedTier == SellerTier.COMPANY,
                        onClick = { selectedTier = SellerTier.COMPANY; errorMessage = null; mode = "REGISTER_FORM" },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                TextButton(onClick = { mode = "CHOICE" }, modifier = Modifier.fillMaxWidth()) { Text("Voltar") }
            }

            // ==========================================
            // 3.1 REGISTER FORM
            // ==========================================
            "REGISTER_FORM" -> {
                AuthStepHeader(
                    title = if (selectedTier == SellerTier.COMPANY) "Cadastro - Loja ou Empresa" else "Cadastro - Conta Pessoa",
                    subtitle = "Preencha os seus dados:",
                    onBack = { mode = "REGISTER_TIERS" },
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMessage = null },
                    label = { Text("Nome próprio ou da Loja *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = contact,
                    onValueChange = { contact = it; errorMessage = null },
                    label = { Text("Telefone / WhatsApp *") },
                    placeholder = { Text("Ex: 923 000 000") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExposedDropdownMenuBox(
                        expanded = provinceExpanded,
                        onExpandedChange = { provinceExpanded = it },
                        modifier = Modifier.weight(1f),
                    ) {
                        OutlinedTextField(
                            value = province,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Província") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = provinceExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                        )
                        ExposedDropdownMenu(expanded = provinceExpanded, onDismissRequest = { provinceExpanded = false }) {
                            AngolaGeography.provinces.forEach { prov ->
                                DropdownMenuItem(
                                    text = { Text(prov) },
                                    onClick = { province = prov; municipality = AngolaGeography.getMunicipalities(prov).firstOrNull() ?: prov; provinceExpanded = false },
                                )
                            }
                        }
                    }

                    ExposedDropdownMenuBox(
                        expanded = munExpanded,
                        onExpandedChange = { munExpanded = it },
                        modifier = Modifier.weight(1f),
                    ) {
                        OutlinedTextField(
                            value = municipality,
                            onValueChange = { municipality = it },
                            label = { Text("Município") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = munExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryEditable).fillMaxWidth(),
                        )
                        ExposedDropdownMenu(expanded = munExpanded, onDismissRequest = { munExpanded = false }) {
                            municipalities.forEach { mun ->
                                DropdownMenuItem(text = { Text(mun) }, onClick = { municipality = mun; munExpanded = false })
                            }
                        }
                    }
                }

                if (selectedTier == SellerTier.COMPANY) {
                    OutlinedTextField(
                        value = companyNif,
                        onValueChange = {
                            companyNif = InputSanitizer.clampInput(it, 30)
                            errorMessage = null
                        },
                        label = { Text("NIF da Empresa (Obrigatório p/ Empresa, Opcional p/ Loja)") },
                        placeholder = { Text("Ex: 5400000000 (10 dígitos)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Documento da Empresa (Certidão, Alvará ou NIF)",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                            Text(
                                text = "Para certificar como Empresa Oficial e dificultar fraudes, tire uma foto direta com a câmara do documento físico da empresa (PDFs não são permitidos). Se for Loja comercial, pode deixar em branco.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (biFrontUri != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CheckCircle,
                                            contentDescription = null,
                                            tint = Color(0xFF10B981),
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = "Foto direta capturada!",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val pair = onCreateTempCameraImageUri()
                                            activeCameraPair = pair
                                            pendingCaptureTarget = "BI_FRONT"
                                            takePictureLauncher.launch(pair.second)
                                        },
                                    ) {
                                        Text("Tirar Nova Foto")
                                    }
                                }
                            } else {
                                Button(
                                    onClick = {
                                        val pair = onCreateTempCameraImageUri()
                                        activeCameraPair = pair
                                        pendingCaptureTarget = "BI_FRONT"
                                        takePictureLauncher.launch(pair.second)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CameraAlt,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Tirar Foto Direta do Documento (Câmara)")
                                }
                            }
                        }
                    }
                }

                if (errorMessage != null) {
                    Text(text = errorMessage ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }

                Button(
                    onClick = {
                        val cleanContact = contact.filter { it.isDigit() }
                        if (name.trim().length < 2) {
                            errorMessage = if (selectedTier == SellerTier.COMPANY) "Insira o nome da loja ou empresa." else "Insira o seu nome."
                            return@Button
                        }
                        if (cleanContact.length < 9) {
                            errorMessage = "Insira um número de WhatsApp válido com 9 dígitos."
                            return@Button
                        }
                        if (selectedTier == SellerTier.COMPANY) {
                            val cleanNif = companyNif.filter { it.isDigit() }
                            if (cleanNif.isNotBlank() && cleanNif.length < 8) {
                                errorMessage = "O NIF deve ter pelo menos 8 a 10 dígitos."
                                return@Button
                            }
                            if (cleanNif.isNotBlank() && biFrontUri == null) {
                                errorMessage = "Para cadastrar como Empresa, tire uma foto direta do documento oficial com a câmara."
                                return@Button
                            }
                        }
                        errorMessage = null
                        val code = (1000..9999).random().toString()
                        val opened = sendWhatsAppVerification(cleanContact, code)
                        if (opened) {
                            expectedPin = code
                            enteredPin = ""
                            mode = "REGISTER_PIN"
                        } else {
                            errorMessage = "Não foi possível abrir o WhatsApp."
                        }
                    },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    Text("Avançar e Confirmar WhatsApp", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
            }

            // ==========================================
            // 3.2 REGISTER PIN (WhatsApp 4-digit verification)
            // ==========================================
            "REGISTER_PIN" -> {
                AuthStepHeader(
                    title = "Confirmar Código do WhatsApp",
                    subtitle = "Digite os 4 dígitos enviados para o WhatsApp de $contact:",
                    onBack = { mode = "REGISTER_FORM" },
                )

                OutlinedTextField(
                    value = enteredPin,
                    onValueChange = { enteredPin = InputSanitizer.sanitizeDigits(it, 4); errorMessage = null },
                    label = { Text("Código (4 dígitos) *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )

                if (errorMessage != null) {
                    Text(text = errorMessage ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }

                Button(
                    onClick = {
                        if (enteredPin.trim() == expectedPin && expectedPin.length == 4) {
                            errorMessage = null
                            personalPin = ""
                            confirmPersonalPin = ""
                            mode = "REGISTER_SECURITY_PIN"
                        } else {
                            errorMessage = "Código incorreto."
                        }
                    },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    Text("Verificar Código", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
            }

            // ==========================================
            // 3.3 REGISTER SECURITY PIN (Define 6-8 digit PIN & finish registration)
            // ==========================================
            "REGISTER_SECURITY_PIN" -> {
                AuthStepHeader(
                    title = "Definir PIN Pessoal",
                    subtitle = "Crie um PIN de 6 a 8 dígitos para acessar a sua conta:",
                    onBack = { mode = "REGISTER_PIN" },
                )

                OutlinedTextField(
                    value = personalPin,
                    onValueChange = { personalPin = InputSanitizer.sanitizeDigits(it, InputSanitizer.MAX_SELLER_PIN); errorMessage = null },
                    label = { Text("PIN Pessoal (6 a 8 dígitos) *") },
                    singleLine = true,
                    visualTransformation = if (showPersonalPin) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPersonalPin = !showPersonalPin }) {
                            Icon(imageVector = if (showPersonalPin) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, contentDescription = null)
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = confirmPersonalPin,
                    onValueChange = { confirmPersonalPin = InputSanitizer.sanitizeDigits(it, InputSanitizer.MAX_SELLER_PIN); errorMessage = null },
                    label = { Text("Confirmar PIN Pessoal *") },
                    singleLine = true,
                    visualTransformation = if (showPersonalPin) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth(),
                )

                if (errorMessage != null) {
                    Text(text = errorMessage ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }

                Button(
                    onClick = {
                        if (!InputSanitizer.isValidSellerPin(personalPin)) {
                            errorMessage = "O PIN deve ter entre ${InputSanitizer.MIN_SELLER_PIN} e ${InputSanitizer.MAX_SELLER_PIN} dígitos."
                            return@Button
                        }
                        if (personalPin != confirmPersonalPin) {
                            errorMessage = "Os PINs não coincidem."
                            return@Button
                        }
                        isLoading = true
                        errorMessage = null
                        scope.launch {
                            val cleanNifDigits = companyNif.filter { it.isDigit() }
                            val effectiveTier = when {
                                selectedTier == SellerTier.COMPANY && cleanNifDigits.length >= 8 && biFrontUri != null -> SellerTier.COMPANY
                                selectedTier == SellerTier.COMPANY -> SellerTier.STORE
                                else -> SellerTier.BASIC
                            }
                            onRegisterSeller(
                                effectiveTier,
                                name,
                                contact,
                                province,
                                municipality,
                                personalPin,
                                avatarUri,
                                biNumber,
                                biFrontUri,
                                biBackUri,
                                selfieUri,
                                inviteCode,
                                companyNif,
                            ) { res ->
                                isLoading = false
                                res.onSuccess { createdSeller ->
                                    registeredSellerEntity = createdSeller
                                    registeredAccessCode = createdSeller.accessCode
                                    mode = "REGISTER_SUCCESS_CODE"
                                }.onFailure { err ->
                                    errorMessage = err.message ?: "Erro ao registar."
                                }
                            }
                        }
                    },
                    enabled = !isLoading,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("A concluir registo...")
                    } else {
                        Text("Concluir Registo", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }

            // ==========================================
            // 3.4 REGISTER_SUCCESS_CODE: Display Unique Access Code
            // ==========================================
            "REGISTER_SUCCESS_CODE" -> {
                AuthStepHeader(
                    title = "Registo Concluído com Sucesso!",
                    subtitle = "O seu Código de Acesso Master foi gerado. Guarde-o num local seguro.",
                    onBack = {},
                )

                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(Icons.Outlined.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
                        Text(text = "O seu Código de Acesso Master:", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = registeredAccessCode,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "Guarde este código. Ele permite recuperar a sua conta caso perca o WhatsApp ou o PIN.",
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                        )
                        OutlinedButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Código de Acesso Konexão", registeredAccessCode))
                                Toast.makeText(context, "Código copiado para a área de transferência!", Toast.LENGTH_SHORT).show()
                            },
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copiar Código")
                        }
                    }
                }

                Button(
                    onClick = {
                        registeredSellerEntity?.let { onLoginSeller?.invoke(it) }
                        onDismiss?.invoke()
                    },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    Text("Entrar na Conta", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
            }

            // ==========================================
            // 4. RECOVER: Step 1 • Enter previous phone & Access Code
            // ==========================================
            "RECOVER" -> {
                AuthStepHeader(
                    title = "Recuperar Conta com Código de Acesso",
                    subtitle = "Insira o número de telefone anterior e o seu Código de Acesso Master:",
                    onBack = { mode = "CHOICE" },
                )

                OutlinedTextField(
                    value = phoneInput,
                    onValueChange = { phoneInput = InputSanitizer.sanitizePhone(it); errorMessage = null },
                    label = { Text("Número de Telefone Anterior *") },
                    placeholder = { Text("Ex: 923 000 000") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = recoveryAccessCode,
                    onValueChange = { recoveryAccessCode = InputSanitizer.clampInput(it, 40); errorMessage = null },
                    label = { Text("Código de Acesso Master *") },
                    placeholder = { Text("Ex: KNX-XXXX-XXXX") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (errorMessage != null) {
                    Text(text = errorMessage ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }

                Button(
                    onClick = {
                        val cleanOld = phoneInput.filter { it.isDigit() }
                        val cleanCode = recoveryAccessCode.trim()
                        if (cleanOld.length < 9) {
                            errorMessage = "Insira um número de telefone anterior válido com 9 dígitos."
                            return@Button
                        }
                        if (cleanCode.length < 4) {
                            errorMessage = "Insira o seu Código de Acesso."
                            return@Button
                        }
                        recoveryOldPhone = phoneInput
                        errorMessage = null
                        recoveryNewPhone = ""
                        mode = "RECOVER_NEW_PHONE"
                    },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    Text("Avançar para Novo Número", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }

                TextButton(onClick = { mode = "CHOICE" }, modifier = Modifier.fillMaxWidth()) { Text("Voltar") }
            }

            // ==========================================
            // 4.1 RECOVER_NEW_PHONE: Step 2 • Enter new WhatsApp number
            // ==========================================
            "RECOVER_NEW_PHONE" -> {
                AuthStepHeader(
                    title = "Novo Número de WhatsApp",
                    subtitle = "Insira o novo número de WhatsApp onde receberá o código de confirmação:",
                    onBack = { mode = "RECOVER" },
                )

                OutlinedTextField(
                    value = recoveryNewPhone,
                    onValueChange = { recoveryNewPhone = InputSanitizer.sanitizePhone(it); errorMessage = null },
                    label = { Text("Novo Número de WhatsApp *") },
                    placeholder = { Text("Ex: 933 000 000") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth(),
                )

                if (errorMessage != null) {
                    Text(text = errorMessage ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }

                Button(
                    onClick = {
                        val clean = recoveryNewPhone.filter { it.isDigit() }
                        if (clean.length < 9) {
                            errorMessage = "Insira um número de WhatsApp válido com 9 dígitos."
                            return@Button
                        }
                        isLoading = true
                        errorMessage = null
                        scope.launch {
                            val code = (1000..9999).random().toString()
                            val opened = sendWhatsAppVerification(clean, code)
                            isLoading = false
                            if (opened) {
                                expectedPin = code
                                enteredPin = ""
                                errorMessage = null
                                mode = "RECOVER_WHATSAPP_PIN"
                            } else {
                                errorMessage = "Não foi possível abrir o WhatsApp."
                            }
                        }
                    },
                    enabled = !isLoading,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("A enviar código...")
                    } else {
                        Text("Enviar Código para WhatsApp", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }

            // ==========================================
            // 4.2 RECOVER_WHATSAPP_PIN: Step 3 • Confirm 4-digit WhatsApp code
            // ==========================================
            "RECOVER_WHATSAPP_PIN" -> {
                AuthStepHeader(
                    title = "Confirmar Código do WhatsApp",
                    subtitle = "Digite os 4 dígitos enviados para $recoveryNewPhone:",
                    onBack = { mode = "RECOVER_NEW_PHONE" },
                )

                OutlinedTextField(
                    value = enteredPin,
                    onValueChange = { enteredPin = InputSanitizer.sanitizeDigits(it, 4); errorMessage = null },
                    label = { Text("Código (4 dígitos) *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )

                if (errorMessage != null) {
                    Text(text = errorMessage ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }

                Button(
                    onClick = {
                        if (enteredPin.trim() == expectedPin && expectedPin.length == 4) {
                            errorMessage = null
                            personalPin = ""
                            confirmPersonalPin = ""
                            mode = "RECOVER_NEW_PIN"
                        } else {
                            errorMessage = "Código incorreto."
                        }
                    },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    Text("Verificar e Definir Novo PIN", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
            }

            // ==========================================
            // 4.3 RECOVER_NEW_PIN: Step 4 • Set new Personal PIN & complete recovery
            // ==========================================
            "RECOVER_NEW_PIN" -> {
                AuthStepHeader(
                    title = "Definir Novo PIN Pessoal",
                    subtitle = "Crie o novo PIN pessoal (6 a 8 dígitos) para concluir a recuperação.",
                    onBack = { mode = "RECOVER_WHATSAPP_PIN" },
                )

                OutlinedTextField(
                    value = personalPin,
                    onValueChange = { personalPin = InputSanitizer.sanitizeDigits(it, InputSanitizer.MAX_SELLER_PIN); errorMessage = null },
                    label = { Text("Novo PIN Pessoal (6 a 8 dígitos) *") },
                    singleLine = true,
                    visualTransformation = if (showPersonalPin) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPersonalPin = !showPersonalPin }) {
                            Icon(imageVector = if (showPersonalPin) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, contentDescription = null)
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = confirmPersonalPin,
                    onValueChange = { confirmPersonalPin = InputSanitizer.sanitizeDigits(it, InputSanitizer.MAX_SELLER_PIN); errorMessage = null },
                    label = { Text("Confirmar Novo PIN *") },
                    singleLine = true,
                    visualTransformation = if (showPersonalPin) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth(),
                )

                if (errorMessage != null) {
                    Text(text = errorMessage ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }

                Button(
                    onClick = {
                        if (!InputSanitizer.isValidSellerPin(personalPin)) {
                            errorMessage = "O PIN deve ter entre ${InputSanitizer.MIN_SELLER_PIN} e ${InputSanitizer.MAX_SELLER_PIN} dígitos."
                            return@Button
                        }
                        if (personalPin != confirmPersonalPin) {
                            errorMessage = "Os PINs não coincidem."
                            return@Button
                        }
                        isLoading = true
                        errorMessage = null
                        scope.launch {
                            val recovery = onCompleteAccountRecovery
                            if (recovery != null) {
                                val res = recovery(recoveryOldPhone, recoveryAccessCode, recoveryNewPhone, personalPin)
                                isLoading = false
                                res.onSuccess { updatedSeller ->
                                    onLoginSeller?.invoke(updatedSeller)
                                    Toast.makeText(context, "Conta recuperada com sucesso!", Toast.LENGTH_LONG).show()
                                    onDismiss?.invoke()
                                }.onFailure { err ->
                                    errorMessage = err.message ?: "Falha na recuperação. Verifique os dados."
                                }
                            } else {
                                isLoading = false
                                errorMessage = "Serviço indisponível."
                            }
                        }
                    },
                    enabled = !isLoading,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("A concluir...")
                    } else {
                        Text("Concluir Recuperação e Entrar", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }

    if (showCameraRationale) {
        AlertDialog(
            onDismissRequest = { showCameraRationale = false; pendingCaptureTarget = null },
            title = { Text("Acesso à Câmara") },
            text = { Text("Precisamos da câmara para capturar a imagem.") },
            confirmButton = {
                Button(onClick = { showCameraRationale = false; cameraPermissionLauncher.launch(Manifest.permission.CAMERA) }) {
                    Text("Permitir")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCameraRationale = false; pendingCaptureTarget = null }) { Text("Cancelar") }
            },
        )
    }
}

@Composable
private fun AuthStepHeader(title: String, subtitle: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Voltar")
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun TierChoiceCard(
    title: String,
    quota: String,
    perks: String,
    isVerified: Boolean,
    isCompany: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = when {
        isCompany -> MaterialTheme.colorScheme.secondary
        isVerified -> Color(0xFF1E88E5)
        else -> MaterialTheme.colorScheme.primary
    }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (selected) accent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
        modifier = modifier
            .border(width = if (selected) 2.dp else 1.dp, color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant, shape = MaterialTheme.shapes.medium)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
                if (isVerified) {
                    Icon(Icons.Filled.Verified, contentDescription = null, tint = Color(0xFF1E88E5), modifier = Modifier.size(16.dp))
                } else if (isCompany) {
                    Icon(Icons.Outlined.Storefront, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                }
            }
            Text(text = quota, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = accent)
            Text(text = perks, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
