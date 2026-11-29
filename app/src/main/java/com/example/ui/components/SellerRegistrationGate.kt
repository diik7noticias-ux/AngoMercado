package com.example.ui.components

import android.Manifest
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
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Face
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
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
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
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.AngolaGeography
import com.example.data.ProductRepository
import com.example.data.SellerProfileEntity
import com.example.data.SellerRecoverySqlOutcome
import com.example.data.SellerTier
import com.example.util.InputSanitizer
import java.io.File
import kotlinx.coroutines.launch

/**
 * Universal seller registration and authentication gate.
 * Supports:
 * 1. Choice screen: Login, Cadastrar, Recuperar Conta
 * 2. Login by WhatsApp number with DB check + 4-digit WhatsApp code verification
 * 3. Cadastrar with 2 tiers: Vendedor Básico vs Vendedor Verificado
 *    - Basic form: Name, Phone, Province, Municipality, optional avatar
 *    - Verified form: Name, Phone, Province, Municipality, BI Number, BI Front (camera only), BI Back (camera only), Selfie (camera only)
 *    - WhatsApp 4-digit code verification as the final step
 * 4. Recuperar Conta with WhatsApp verification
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
        onDone: (Result<Unit>) -> Unit,
    ) -> Unit,
    onVerifySellerRecovery: (suspend (String, String, String) -> Result<com.example.data.SellerRecoverySqlOutcome>)? = null,
    onSetSellerPin: ((String, String, (Result<SellerProfileEntity>) -> Unit) -> Unit)? = null,
    onLoginSeller: ((SellerProfileEntity) -> Unit)? = null,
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
            isPublishGate = isPublishGate,
            onDismiss = onDismiss,
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
        )
    }
}

/**
 * Modal dialog for seller authentication triggered by the top center Key icon.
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
        onDone: (Result<Unit>) -> Unit,
    ) -> Unit,
    onVerifySellerRecovery: (suspend (String, String, String) -> Result<com.example.data.SellerRecoverySqlOutcome>)? = null,
    onSetSellerPin: ((String, String, (Result<SellerProfileEntity>) -> Unit) -> Unit)? = null,
    onLoginSeller: ((SellerProfileEntity) -> Unit)? = null,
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
                // Header with close button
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
                            text = "Acesso de Vendedor",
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
        onDone: (Result<Unit>) -> Unit,
    ) -> Unit,
    onVerifySellerRecovery: (suspend (String, String, String) -> Result<com.example.data.SellerRecoverySqlOutcome>)?,
    onSetSellerPin: ((String, String, (Result<SellerProfileEntity>) -> Unit) -> Unit)?,
    onLoginSeller: ((SellerProfileEntity) -> Unit)?,
    isPublishGate: Boolean,
    onDismiss: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Mode state: CHOICE, LOGIN, REGISTER_TIERS, REGISTER_FORM, REGISTER_PIN, REGISTER_SECURITY_PIN, RECOVER, LEGACY_SET_PIN
    var mode by remember { mutableStateOf("CHOICE") }
    var selectedTier by remember { mutableStateOf(SellerTier.BASIC) }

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

    // Auth, WhatsApp 4-digit confirmation & Personal 6-8 digit PIN states
    var phoneInput by remember { mutableStateOf("") }
    var enteredPin by remember { mutableStateOf("") }
    var expectedPin by remember { mutableStateOf("") }
    var loginPinInput by remember { mutableStateOf("") }
    var showLoginPin by remember { mutableStateOf(false) }
    var personalPin by remember { mutableStateOf("") }
    var confirmPersonalPin by remember { mutableStateOf("") }
    var showPersonalPin by remember { mutableStateOf(false) }
    var legacyAccountInput by remember { mutableStateOf("") }
    var requiresLegacyAccountInput by remember { mutableStateOf(false) }
    var targetFoundSeller by remember { mutableStateOf<SellerProfileEntity?>(null) }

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

    // Camera capture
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
            Toast.makeText(
                context,
                "Permissão de câmara necessária para capturar a imagem na hora.",
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    fun launchCameraFor(target: String) {
        pendingCaptureTarget = target
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA,
        ) == PackageManager.PERMISSION_GRANTED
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
            // 1. INITIAL CHOICE: Login / Cadastrar / Recuperar Conta
            // ==========================================
            "CHOICE" -> {
                // Welcoming Banner
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                    ),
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
                                text = if (isPublishGate) {
                                    "Para publicar precisa estar cadastrado ou fazer login"
                                } else {
                                    "Área do Vendedor"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Comece a vender com 7 dias grátis em toda Angola ou entre na sua conta.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f),
                            )
                        }
                    }
                }

                Text(
                    text = "Escolha uma opção para continuar:",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground,
                )

                // 3 Options: 1. Login, 2. Cadastrar, 3. Recuperar conta
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = {
                            errorMessage = null
                            loginPinInput = ""
                            legacyAccountInput = ""
                            requiresLegacyAccountInput = false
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
                            loginPinInput = ""
                            legacyAccountInput = ""
                            requiresLegacyAccountInput = false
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
                        Text("3. Recuperar conta", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                    }

                    if (onDismiss != null) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("auth_choice_back_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Voltar", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                        }
                    }
                }
            }

            // ==========================================
            // 2. LOGIN: Phone + Personal PIN (Works on any device)
            // ==========================================
            "LOGIN" -> {
                AuthStepHeader(
                    title = "Login de Vendedor",
                    subtitle = "Entre na sua conta a partir de qualquer dispositivo com o seu telefone e PIN pessoal:",
                    onBack = { mode = "CHOICE" },
                )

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

                OutlinedTextField(
                    value = loginPinInput,
                    onValueChange = {
                        loginPinInput = InputSanitizer.sanitizeDigits(it, InputSanitizer.MAX_SELLER_PIN)
                        errorMessage = null
                    },
                    label = { Text("PIN Pessoal (6 a 8 dígitos) *") },
                    placeholder = { Text("Digite o seu PIN pessoal") },
                    singleLine = true,
                    visualTransformation = if (showLoginPin) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showLoginPin = !showLoginPin }) {
                            Icon(
                                imageVector = if (showLoginPin) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (showLoginPin) "Ocultar PIN" else "Mostrar PIN",
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_login_pin_input"),
                )

                AnimatedVisibility(visible = requiresLegacyAccountInput) {
                    OutlinedTextField(
                        value = legacyAccountInput,
                        onValueChange = {
                            legacyAccountInput = InputSanitizer.sanitizeAccountNumber(it)
                            errorMessage = null
                        },
                        label = { Text("Nº de Conta da Carteira *") },
                        placeholder = { Text("Ex: AM-123456") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_login_legacy_account_input"),
                    )
                }

                if (errorMessage != null) {
                    Text(
                        text = errorMessage ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Button(
                    onClick = {
                        val clean = phoneInput.filter { it.isDigit() }
                        if (clean.length < 9) {
                            errorMessage = "Por favor, insira um número de telefone válido com 9 dígitos."
                            return@Button
                        }
                        if (!requiresLegacyAccountInput && !InputSanitizer.isValidSellerPin(loginPinInput)) {
                            errorMessage = "Insira o seu PIN pessoal de ${InputSanitizer.MIN_SELLER_PIN} a ${InputSanitizer.MAX_SELLER_PIN} dígitos."
                            return@Button
                        }
                        if (requiresLegacyAccountInput && legacyAccountInput.trim().length < 4) {
                            errorMessage = "Informe o seu Nº de Conta da Carteira (ex: AM-123456)."
                            return@Button
                        }
                        isLoading = true
                        errorMessage = null
                        scope.launch {
                            val result = onVerifySellerRecovery?.invoke(
                                phoneInput,
                                loginPinInput,
                                legacyAccountInput,
                            )
                            val outcome = result?.getOrNull()
                            isLoading = false
                            if (outcome?.ok == true && outcome.seller != null) {
                                if (outcome.needsPinSetup) {
                                    targetFoundSeller = outcome.seller
                                    personalPin = ""
                                    confirmPersonalPin = ""
                                    showPersonalPin = false
                                    errorMessage = null
                                    mode = "LEGACY_SET_PIN"
                                } else {
                                    onLoginSeller?.invoke(outcome.seller)
                                    Toast.makeText(
                                        context,
                                        "Sessão iniciada com sucesso! Bem-vindo, ${outcome.seller.name}.",
                                        Toast.LENGTH_LONG,
                                    ).show()
                                    onDismiss?.invoke()
                                }
                            } else {
                                if (outcome?.requiresLegacyAccount == true) {
                                    requiresLegacyAccountInput = true
                                }
                                errorMessage = outcome?.error?.ifBlank { null }
                                    ?: result?.exceptionOrNull()?.message
                                    ?: "Telefone ou PIN incorretos. Verifique os seus dados ou cadastre uma nova conta."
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
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("A validar conta...")
                    } else {
                        Text("Entrar na Conta", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TextButton(onClick = { mode = "CHOICE" }) {
                        Text("Voltar às opções")
                    }
                    TextButton(onClick = {
                        errorMessage = null
                        inviteCode = ""
                        mode = "REGISTER_TIERS"
                    }) {
                        Text("Não tem conta? Cadastrar")
                    }
                }
            }

            // ==========================================
            // 3. REGISTER TIERS: Básico vs Verificado vs Empresa
            // ==========================================
            "REGISTER_TIERS" -> {
                AuthStepHeader(
                    title = "Escolha o Tipo de Conta",
                    subtitle = "Selecione o plano desejado para começar com 7 dias grátis:",
                    onBack = { mode = "CHOICE" },
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TierChoiceCard(
                        title = "1. Vendedor Básico",
                        quota = "${ProductRepository.BASIC_DAILY_LIMIT} anúncios / dia",
                        perks = "Ativa na hora • 7 dias grátis • Sem enviar BI",
                        isVerified = false,
                        isCompany = false,
                        selected = selectedTier == SellerTier.BASIC,
                        onClick = {
                            selectedTier = SellerTier.BASIC
                            errorMessage = null
                            mode = "REGISTER_FORM"
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_tier_basic_button"),
                    )
                    TierChoiceCard(
                        title = "2. Vendedor Verificado",
                        quota = "${ProductRepository.VERIFIED_DAILY_LIMIT} anúncios / dia",
                        perks = "Selo azul ✓ • Prioridade Vitrine • BI + Selfie ao vivo",
                        isVerified = true,
                        isCompany = false,
                        selected = selectedTier == SellerTier.VERIFIED,
                        onClick = {
                            selectedTier = SellerTier.VERIFIED
                            errorMessage = null
                            mode = "REGISTER_FORM"
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_tier_verified_button"),
                    )
                    TierChoiceCard(
                        title = "3. Conta Empresa",
                        quota = "Até 10 anúncios / dia",
                        perks = "Perfil comercial / Loja • NIF opcional • Selo Empresa Verificada ✓ após BI",
                        isVerified = false,
                        isCompany = true,
                        selected = selectedTier == SellerTier.COMPANY,
                        onClick = {
                            selectedTier = SellerTier.COMPANY
                            errorMessage = null
                            mode = "REGISTER_FORM"
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_tier_company_button"),
                    )
                }

                TextButton(
                    onClick = { mode = "CHOICE" },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Voltar às opções")
                }
            }

            // ==========================================
            // 3.1 REGISTER FORM: Fill form tailored to selected tier
            // ==========================================
            "REGISTER_FORM" -> {
                val formHeaderTitle = when (selectedTier) {
                    SellerTier.VERIFIED -> "Formulário - Vendedor Verificado"
                    SellerTier.COMPANY -> "Formulário - Conta Empresa"
                    else -> "Formulário - Vendedor Básico"
                }
                AuthStepHeader(
                    title = formHeaderTitle,
                    subtitle = "Preencha os seus dados para ativar os seus 7 dias grátis:",
                    onBack = { mode = "REGISTER_TIERS" },
                )

                // Avatar row (optional photo/logo)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                            .clickable {
                                pickAvatarLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (avatarUri != null) {
                            AsyncImage(
                                model = ImageRequest.Builder(context).data(avatarUri).crossfade(true).build(),
                                contentDescription = "Foto de perfil",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.AddAPhoto,
                                contentDescription = "Adicionar foto",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Foto de perfil / logótipo (opcional)",
                            style = MaterialTheme.typography.labelMedium,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    pickAvatarLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    )
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Galeria", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = { launchCameraFor("AVATAR") },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Câmara", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorMessage = null
                    },
                    label = { Text("Nome próprio ou da Loja *") },
                    placeholder = { Text("Ex: Manuel Silva ou Bazar Luanda") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gate_seller_name_input"),
                )

                OutlinedTextField(
                    value = contact,
                    onValueChange = {
                        contact = it
                        errorMessage = null
                    },
                    label = { Text("Telefone / WhatsApp *") },
                    placeholder = { Text("Ex: 923 000 000") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gate_seller_contact_input"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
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
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth(),
                        )
                        ExposedDropdownMenu(
                            expanded = provinceExpanded,
                            onDismissRequest = { provinceExpanded = false },
                        ) {
                            AngolaGeography.provinces.forEach { prov ->
                                DropdownMenuItem(
                                    text = { Text(prov) },
                                    onClick = {
                                        province = prov
                                        municipality = AngolaGeography.getMunicipalities(prov).firstOrNull() ?: prov
                                        provinceExpanded = false
                                    },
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
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryEditable)
                                .fillMaxWidth(),
                        )
                        ExposedDropdownMenu(
                            expanded = munExpanded,
                            onDismissRequest = { munExpanded = false },
                        ) {
                            municipalities.forEach { mun ->
                                DropdownMenuItem(
                                    text = { Text(mun) },
                                    onClick = {
                                        municipality = mun
                                        munExpanded = false
                                    },
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = inviteCode,
                    onValueChange = { raw ->
                        inviteCode = InputSanitizer.sanitizeAccountNumber(raw)
                        errorMessage = null
                    },
                    label = { Text("Código de Convite (opcional)") },
                    placeholder = { Text("Ex: AM-1234567") },
                    supportingText = {
                        Text("Se foi convidado, o seu amigo ganha +100 DT (Básico ou Verificado).")
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gate_invite_code_input"),
                )

                AnimatedVisibility(visible = selectedTier == SellerTier.COMPANY) {
                    OutlinedTextField(
                        value = companyNif,
                        onValueChange = { raw ->
                            companyNif = InputSanitizer.clampInput(raw, 30)
                            errorMessage = null
                        },
                        label = { Text("NIF da Empresa (opcional)") },
                        placeholder = { Text("Ex: 5401234567") },
                        supportingText = {
                            Text("Destaque comercial para lojas e empresas em Angola.")
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("gate_company_nif_input"),
                    )
                }

                // VERIFIED & OPTIONAL COMPANY: STRICT BI CAMERA VERIFICATION (NO GALLERY ALLOWED)
                AnimatedVisibility(visible = selectedTier == SellerTier.VERIFIED || selectedTier == SellerTier.COMPANY) {
                    val biRequired = selectedTier == SellerTier.VERIFIED
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(0xFF1E88E5).copy(alpha = 0.5f), MaterialTheme.shapes.large),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Outlined.Badge, contentDescription = null, tint = Color(0xFF1E88E5))
                                Text(
                                    text = if (biRequired) {
                                        "Documentos BI & Selfie (Apenas Câmara na hora)"
                                    } else {
                                        "BI do Responsável (opcional agora — libera 10 anúncios/dia)"
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                            Text(
                                text = if (biRequired) {
                                    "Por segurança, fotos da galeria ou PDF NÃO são permitidos. Tire as fotos da Frente, Verso e Selfie ao vivo."
                                } else {
                                    "Pode enviar o BI agora pela câmara ou mais tarde em Menu > Plano para ativar 10 anúncios/dia e selo Empresa Verificada ✓."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            OutlinedTextField(
                                value = biNumber,
                                onValueChange = {
                                    biNumber = it.uppercase()
                                    errorMessage = null
                                },
                                label = { Text("Número do Bilhete de Identidade *") },
                                placeholder = { Text("Ex: 001234567LA041") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("gate_bi_number_input"),
                            )

                            // Frente e Verso (Camera only)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                CameraOnlyDocSlot(
                                    label = "Frente do BI *",
                                    previewUri = biFrontUri,
                                    onCameraClick = { launchCameraFor("BI_FRONT") },
                                    testTag = "gate_bi_front_camera_button",
                                    modifier = Modifier.weight(1f),
                                )
                                CameraOnlyDocSlot(
                                    label = "Verso do BI *",
                                    previewUri = biBackUri,
                                    onCameraClick = { launchCameraFor("BI_BACK") },
                                    testTag = "gate_bi_back_camera_button",
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            // Live Selfie Camera Only
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    if (selfieUri != null) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(context).data(selfieUri).build(),
                                            contentDescription = "Selfie",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(54.dp)
                                                .clip(CircleShape)
                                                .border(2.dp, Color(0xFF2E7D32), CircleShape),
                                        )
                                    } else {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier.size(54.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Face,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                )
                                            }
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Selfie ao Vivo *",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        )
                                        Text(
                                            text = if (selfieUri == null) "Tirada na hora com boa luz" else "Selfie capturada ✓",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (selfieUri != null) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Button(
                                        onClick = { launchCameraFor("SELFIE") },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("gate_selfie_camera_button"),
                                    ) {
                                        Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (selfieUri == null) "Tirar Selfie" else "Repetir")
                                    }
                                }
                            }
                        }
                    }
                }

                if (errorMessage != null) {
                    Text(
                        text = errorMessage ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Button(
                    onClick = {
                        val cleanName = name.trim()
                        val cleanContact = contact.trim()
                        if (cleanName.isBlank()) {
                            errorMessage = "Por favor, insira o seu nome ou o nome da loja."
                            return@Button
                        }
                        if (cleanContact.filter { it.isDigit() }.length < 9) {
                            errorMessage = "Por favor, insira um número de WhatsApp válido com 9 dígitos."
                            return@Button
                        }
                        val companyStartedBi = selectedTier == SellerTier.COMPANY && (
                            biNumber.trim().isNotEmpty() || biFrontUri != null || biBackUri != null || selfieUri != null
                            )
                        if (selectedTier == SellerTier.VERIFIED || companyStartedBi) {
                            if (biNumber.trim().length < 6) {
                                errorMessage = "Por favor, insira o número do Bilhete de Identidade válido."
                                return@Button
                            }
                            if (biFrontUri == null) {
                                errorMessage = "Capture a foto da Frente do BI com a câmara."
                                return@Button
                            }
                            if (biBackUri == null) {
                                errorMessage = "Capture a foto do Verso do BI com a câmara."
                                return@Button
                            }
                            if (selfieUri == null) {
                                errorMessage = "Tire a sua Selfie ao vivo com a câmara."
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
                            errorMessage = "Não foi possível abrir o WhatsApp neste dispositivo. Confirme se o WhatsApp está instalado e associado ao número $cleanContact."
                        }
                    },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("gate_submit_seller_button"),
                ) {
                    Text("Avançar e Confirmar WhatsApp", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }

                TextButton(
                    onClick = { mode = "REGISTER_TIERS" },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Trocar tipo de vendedor")
                }
            }

            // ==========================================
            // 3.2 REGISTER PIN (Etapa 1/2): Confirm 4-digit WhatsApp code
            // ==========================================
            "REGISTER_PIN" -> {
                AuthStepHeader(
                    title = "Etapa 1/2 • Confirmar Código do WhatsApp",
                    subtitle = "Abrimos o WhatsApp deste dispositivo para o número $contact com o seu código de 4 dígitos.",
                    onBack = { mode = "REGISTER_FORM" },
                )

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f), MaterialTheme.shapes.medium),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "Verifique a mensagem preparada no WhatsApp do número $contact neste dispositivo e digite os 4 dígitos abaixo. Se o código estiver errado, não será possível continuar.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }

                OutlinedTextField(
                    value = enteredPin,
                    onValueChange = { raw ->
                        enteredPin = InputSanitizer.sanitizeDigits(raw, 4)
                        errorMessage = null
                    },
                    label = { Text("Código de Confirmação (4 dígitos) *") },
                    placeholder = { Text("Digite os 4 dígitos") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_register_pin_input"),
                )

                if (errorMessage != null) {
                    Text(
                        text = errorMessage ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Button(
                    onClick = {
                        val cleanCode = enteredPin.trim()
                        if (cleanCode.length != 4) {
                            errorMessage = "Digite os 4 dígitos enviados no WhatsApp."
                            return@Button
                        }
                        if (cleanCode == expectedPin && expectedPin.length == 4) {
                            errorMessage = null
                            personalPin = ""
                            confirmPersonalPin = ""
                            showPersonalPin = false
                            mode = "REGISTER_SECURITY_PIN"
                        } else {
                            errorMessage = "Código incorreto. Verifique o código no WhatsApp do número $contact ou toque em \"Corrigir número\"."
                        }
                    },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("auth_register_confirm_button"),
                ) {
                    Text("Verificar Código e Avançar", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TextButton(onClick = {
                        val newCode = (1000..9999).random().toString()
                        val opened = sendWhatsAppVerification(contact, newCode)
                        if (opened) {
                            expectedPin = newCode
                            enteredPin = ""
                            errorMessage = null
                        } else {
                            errorMessage = "Não foi possível abrir o WhatsApp neste dispositivo."
                        }
                    }) {
                        Text("Reabrir WhatsApp")
                    }
                    TextButton(onClick = {
                        errorMessage = null
                        mode = "REGISTER_FORM"
                    }) {
                        Text("Corrigir número")
                    }
                }
            }

            // ==========================================
            // 3.3 REGISTER SECURITY PIN (Etapa 2/2): Define 6-8 digit Personal PIN
            // ==========================================
            "REGISTER_SECURITY_PIN" -> {
                AuthStepHeader(
                    title = "Etapa 2/2 • Defina o teu PIN Pessoal",
                    subtitle = "Defina o teu PIN pessoal para acessar a tua conta a partir de qualquer dispositivo.",
                    onBack = { mode = "REGISTER_PIN" },
                )

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF2E7D32),
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "WhatsApp $contact confirmado! Crie um PIN numérico de 6 a 8 dígitos. Vai usá-lo com o seu número para fazer login em qualquer telefone.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }

                OutlinedTextField(
                    value = personalPin,
                    onValueChange = { raw ->
                        personalPin = InputSanitizer.sanitizeDigits(raw, InputSanitizer.MAX_SELLER_PIN)
                        errorMessage = null
                    },
                    label = { Text("PIN Pessoal (6 a 8 dígitos) *") },
                    placeholder = { Text("Ex: 6 a 8 dígitos numéricos") },
                    singleLine = true,
                    visualTransformation = if (showPersonalPin) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPersonalPin = !showPersonalPin }) {
                            Icon(
                                imageVector = if (showPersonalPin) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (showPersonalPin) "Ocultar PIN" else "Mostrar PIN",
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_register_personal_pin_input"),
                )

                OutlinedTextField(
                    value = confirmPersonalPin,
                    onValueChange = { raw ->
                        confirmPersonalPin = InputSanitizer.sanitizeDigits(raw, InputSanitizer.MAX_SELLER_PIN)
                        errorMessage = null
                    },
                    label = { Text("Confirmar PIN Pessoal *") },
                    placeholder = { Text("Repita o PIN de 6 a 8 dígitos") },
                    singleLine = true,
                    visualTransformation = if (showPersonalPin) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_register_confirm_pin_input"),
                )

                if (errorMessage != null) {
                    Text(
                        text = errorMessage ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Button(
                    onClick = {
                        if (!InputSanitizer.isValidSellerPin(personalPin)) {
                            errorMessage = "O PIN pessoal deve ter entre ${InputSanitizer.MIN_SELLER_PIN} e ${InputSanitizer.MAX_SELLER_PIN} dígitos numéricos."
                            return@Button
                        }
                        if (personalPin != confirmPersonalPin) {
                            errorMessage = "Os dois PINs não coincidem. Digite exatamente o mesmo PIN."
                            return@Button
                        }
                        isLoading = true
                        errorMessage = null
                        onRegisterSeller(
                            selectedTier,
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
                            res.onSuccess {
                                Toast.makeText(
                                    context,
                                    "Conta criada! Guarde o seu PIN pessoal para entrar em qualquer dispositivo.",
                                    Toast.LENGTH_LONG,
                                ).show()
                                onDismiss?.invoke()
                            }.onFailure { err ->
                                errorMessage = err.message ?: "Erro ao criar perfil de vendedor."
                            }
                        }
                    },
                    enabled = !isLoading,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("auth_register_pin_submit_button"),
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("A criar conta...")
                    } else {
                        Text(
                            text = if (selectedTier == SellerTier.VERIFIED) "Guardar PIN e Ativar Verificado (7 Dias)" else "Guardar PIN e Ativar Conta (7 Dias)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
            }

            // ==========================================
            // 4. RECOVER: Phone + Personal PIN (or Legacy Account Number) from ANY device
            // ==========================================
            "RECOVER" -> {
                AuthStepHeader(
                    title = "Recuperar Conta noutro Dispositivo",
                    subtitle = "Recupere a sua conta em qualquer dispositivo usando o telefone registado e o seu PIN pessoal:",
                    onBack = { mode = "CHOICE" },
                )

                OutlinedTextField(
                    value = phoneInput,
                    onValueChange = {
                        phoneInput = InputSanitizer.sanitizePhone(it)
                        errorMessage = null
                    },
                    label = { Text("Número de Telefone / WhatsApp Registado *") },
                    placeholder = { Text("Ex: 923 000 000") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_recover_phone_input"),
                )

                AnimatedVisibility(visible = !requiresLegacyAccountInput) {
                    OutlinedTextField(
                        value = loginPinInput,
                        onValueChange = {
                            loginPinInput = InputSanitizer.sanitizeDigits(it, InputSanitizer.MAX_SELLER_PIN)
                            errorMessage = null
                        },
                        label = { Text("PIN Pessoal (6 a 8 dígitos) *") },
                        placeholder = { Text("Digite o seu PIN pessoal") },
                        singleLine = true,
                        visualTransformation = if (showLoginPin) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showLoginPin = !showLoginPin }) {
                                Icon(
                                    imageVector = if (showLoginPin) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (showLoginPin) "Ocultar PIN" else "Mostrar PIN",
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_recover_pin_input"),
                    )
                }

                AnimatedVisibility(visible = requiresLegacyAccountInput) {
                    OutlinedTextField(
                        value = legacyAccountInput,
                        onValueChange = {
                            legacyAccountInput = InputSanitizer.sanitizeAccountNumber(it)
                            errorMessage = null
                        },
                        label = { Text("Nº de Conta da Carteira *") },
                        placeholder = { Text("Ex: AM-123456") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_recover_account_input"),
                    )
                }

                if (errorMessage != null) {
                    Text(
                        text = errorMessage ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Button(
                    onClick = {
                        val clean = phoneInput.filter { it.isDigit() }
                        if (clean.length < 9) {
                            errorMessage = "Por favor, insira um número de telefone válido com 9 dígitos."
                            return@Button
                        }
                        if (!requiresLegacyAccountInput && !InputSanitizer.isValidSellerPin(loginPinInput)) {
                            errorMessage = "Insira o seu PIN pessoal de ${InputSanitizer.MIN_SELLER_PIN} a ${InputSanitizer.MAX_SELLER_PIN} dígitos."
                            return@Button
                        }
                        if (requiresLegacyAccountInput && legacyAccountInput.trim().length < 4) {
                            errorMessage = "Informe o seu Nº de Conta da Carteira (ex: AM-123456)."
                            return@Button
                        }
                        isLoading = true
                        errorMessage = null
                        scope.launch {
                            val result = onVerifySellerRecovery?.invoke(
                                phoneInput,
                                if (requiresLegacyAccountInput) "" else loginPinInput,
                                legacyAccountInput,
                            )
                            val outcome = result?.getOrNull()
                            isLoading = false
                            if (outcome?.ok == true && outcome.seller != null) {
                                if (outcome.needsPinSetup) {
                                    targetFoundSeller = outcome.seller
                                    personalPin = ""
                                    confirmPersonalPin = ""
                                    showPersonalPin = false
                                    errorMessage = null
                                    mode = "LEGACY_SET_PIN"
                                } else {
                                    onLoginSeller?.invoke(outcome.seller)
                                    Toast.makeText(
                                        context,
                                        "Conta de ${outcome.seller.name} recuperada com sucesso!",
                                        Toast.LENGTH_LONG,
                                    ).show()
                                    onDismiss?.invoke()
                                }
                            } else {
                                if (outcome?.requiresLegacyAccount == true) {
                                    requiresLegacyAccountInput = true
                                }
                                errorMessage = outcome?.error?.ifBlank { null }
                                    ?: result?.exceptionOrNull()?.message
                                    ?: "Nenhuma conta encontrada ou dados incorretos."
                            }
                        }
                    },
                    enabled = !isLoading,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("auth_recover_advance_button"),
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("A recuperar conta...")
                    } else {
                        Text("Recuperar e Entrar", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TextButton(onClick = {
                        requiresLegacyAccountInput = !requiresLegacyAccountInput
                        errorMessage = null
                    }) {
                        Text(if (requiresLegacyAccountInput) "Usar PIN Pessoal" else "Conta antiga sem PIN?")
                    }
                    TextButton(onClick = { mode = "CHOICE" }) {
                        Text("Voltar às opções")
                    }
                }
            }

            // ==========================================
            // 4.1 LEGACY_SET_PIN: Define Personal PIN for legacy accounts recovered via AM-XXXXXX
            // ==========================================
            "LEGACY_SET_PIN" -> {
                AuthStepHeader(
                    title = "Defina o teu PIN Pessoal",
                    subtitle = "Defina o teu PIN pessoal (6 a 8 dígitos) para acessar a tua conta a partir de qualquer dispositivo.",
                    onBack = { mode = "CHOICE" },
                )

                OutlinedTextField(
                    value = personalPin,
                    onValueChange = { raw ->
                        personalPin = InputSanitizer.sanitizeDigits(raw, InputSanitizer.MAX_SELLER_PIN)
                        errorMessage = null
                    },
                    label = { Text("Novo PIN Pessoal (6 a 8 dígitos) *") },
                    placeholder = { Text("Ex: 6 a 8 dígitos numéricos") },
                    singleLine = true,
                    visualTransformation = if (showPersonalPin) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPersonalPin = !showPersonalPin }) {
                            Icon(
                                imageVector = if (showPersonalPin) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (showPersonalPin) "Ocultar PIN" else "Mostrar PIN",
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_legacy_pin_input"),
                )

                OutlinedTextField(
                    value = confirmPersonalPin,
                    onValueChange = { raw ->
                        confirmPersonalPin = InputSanitizer.sanitizeDigits(raw, InputSanitizer.MAX_SELLER_PIN)
                        errorMessage = null
                    },
                    label = { Text("Confirmar Novo PIN Pessoal *") },
                    placeholder = { Text("Repita o PIN de 6 a 8 dígitos") },
                    singleLine = true,
                    visualTransformation = if (showPersonalPin) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_legacy_confirm_pin_input"),
                )

                if (errorMessage != null) {
                    Text(
                        text = errorMessage ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Button(
                    onClick = {
                        if (!InputSanitizer.isValidSellerPin(personalPin)) {
                            errorMessage = "O PIN pessoal deve ter entre ${InputSanitizer.MIN_SELLER_PIN} e ${InputSanitizer.MAX_SELLER_PIN} dígitos numéricos."
                            return@Button
                        }
                        if (personalPin != confirmPersonalPin) {
                            errorMessage = "Os dois PINs não coincidem."
                            return@Button
                        }
                        isLoading = true
                        errorMessage = null
                        val setter = onSetSellerPin
                        if (setter != null) {
                            setter("", personalPin) { res ->
                                isLoading = false
                                res.onSuccess { updatedSeller ->
                                    onLoginSeller?.invoke(updatedSeller)
                                    Toast.makeText(
                                        context,
                                        "PIN pessoal definido! Conta de ${updatedSeller.name} pronta.",
                                        Toast.LENGTH_LONG,
                                    ).show()
                                    onDismiss?.invoke()
                                }.onFailure { err ->
                                    errorMessage = err.message ?: "Não foi possível guardar o PIN."
                                }
                            }
                        } else {
                            isLoading = false
                            targetFoundSeller?.let { onLoginSeller?.invoke(it) }
                            onDismiss?.invoke()
                        }
                    },
                    enabled = !isLoading,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("auth_legacy_save_pin_button"),
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("A guardar PIN...")
                    } else {
                        Text("Guardar PIN e Entrar", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }

    if (showCameraRationale) {
        AlertDialog(
            onDismissRequest = {
                showCameraRationale = false
                pendingCaptureTarget = null
            },
            title = { Text("Acesso à Câmara") },
            text = { Text("Precisamos da câmara para capturar o documento ou a sua selfie em tempo real.") },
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
private fun AuthStepHeader(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Voltar")
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TierChoiceCard(
    title: String,
    quota: String,
    perks: String,
    isVerified: Boolean,
    isCompany: Boolean = false,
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
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant,
                shape = MaterialTheme.shapes.medium,
            )
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f),
                )
                if (isVerified) {
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = null,
                        tint = Color(0xFF1E88E5),
                        modifier = Modifier.size(16.dp),
                    )
                } else if (isCompany) {
                    Icon(
                        imageVector = Icons.Outlined.Storefront,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Text(
                text = quota,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = accent,
            )
            Text(
                text = perks,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CameraOnlyDocSlot(
    label: String,
    previewUri: Uri?,
    onCameraClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            )
            if (previewUri != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context).data(previewUri).build(),
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .clip(RoundedCornerShape(8.dp)),
                )
            }
            Button(
                onClick = onCameraClick,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(testTag),
            ) {
                Icon(Icons.Outlined.CameraAlt, contentDescription = "Câmara", modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (previewUri == null) "Tirar Foto" else "Repetir", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
